package com.airline.checkingsystem.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Loads DB credentials from src/main/resources/db.properties and hands out
 * plain JDBC connections via DriverManager.
 *
 * For a POC this is intentionally simple (one connection per call, no pool). If
 * you later need connection pooling for performance, swap this class out for
 * HikariCP/Apache DBCP without changing any DAO code, since DAOs only depend on
 * ConnectionManager.getConnection().
 */
public final class ConnectionManager {

	private static final String CONFIG_FILE = "db.properties";

	private static final String URL;
	private static final String USERNAME;
	private static final String PASSWORD;
	private static final int CAPACITY = 500;
	private ArrayBlockingQueue<Connection> connectionPool = new ArrayBlockingQueue<Connection>(CAPACITY);

	static {
		Properties props = new Properties();
		try (InputStream input = ConnectionManager.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
			if (input == null) {
				throw new IllegalStateException("Could not find " + CONFIG_FILE + " on the classpath");
			}
			props.load(input);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to load " + CONFIG_FILE, e);
		}

		URL = props.getProperty("db.url");
		USERNAME = props.getProperty("db.username");
		PASSWORD = props.getProperty("db.password");
	}

	public ConnectionManager() throws SQLException {
		// utility class, no instances
		for (int i = 1; i <= CAPACITY; i++) {
			connectionPool.add(DriverManager.getConnection(URL, USERNAME, PASSWORD));
		}
	}


	public Connection pollConnection() throws SQLException, InterruptedException {
		return connectionPool.poll(10000, TimeUnit.MILLISECONDS);
	}

	public void releaseConnection(Connection connection) throws SQLException {
		connectionPool.offer(connection);
	}

}
