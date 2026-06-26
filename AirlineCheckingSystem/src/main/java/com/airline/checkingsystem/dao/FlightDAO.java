package com.airline.checkingsystem.dao;

import com.airline.checkingsystem.db.ConnectionManager;
import com.airline.checkingsystem.model.Flight;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Demonstrates plain read queries against the FLIGHTS table. Each method opens
 * its own connection in a try-with-resources block, so connections are always
 * closed even if an exception occurs.
 */
public class FlightDAO {
	private final ConnectionManager cm;

	public FlightDAO(ConnectionManager cm) {
		this.cm = cm;
	}

	public List<Flight> getAllFlights() throws SQLException, InterruptedException {
		String sql = "SELECT flight_id, flight_number, origin, destination, total_seats, available_seats, version "
				+ "FROM flights ORDER BY flight_number";

		List<Flight> flights = new ArrayList<>();
		Connection conn = cm.pollConnection();
		try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				flights.add(mapRow(rs));
			}
		} finally {
			cm.releaseConnection(conn);
		}
		return flights;
	}

	public Flight getFlightByNumber(String flightNumber) throws SQLException, InterruptedException {
		String sql = "SELECT flight_id, flight_number, origin, destination, total_seats, available_seats, version "
				+ "FROM flights WHERE flight_number = ?";
		Connection conn = cm.pollConnection();

		try (PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setString(1, flightNumber);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return mapRow(rs);
				}
			}
		} finally {
			cm.releaseConnection(conn);
		}
		return null; // not found
	}

	private Flight mapRow(ResultSet rs) throws SQLException {
		return new Flight(rs.getInt("flight_id"), rs.getString("flight_number"), rs.getString("origin"),
				rs.getString("destination"), rs.getInt("total_seats"), rs.getInt("available_seats"),
				rs.getInt("version"));
	}
}
