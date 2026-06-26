package com.airline.checkingsystem.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import com.airline.checkingsystem.db.ConnectionManager;
import com.airline.checkingsystem.model.Booking;

/**
 * Demonstrates a transactional unit of work comparing PCC vs OCC.
 * OCC now includes a retry mechanism with jittered backoff to resolve collisions.
 */
public class BookingDAO {
	
	private final ConnectionManager cm;

	public BookingDAO(ConnectionManager cm) {
		this.cm = cm;
	}

	public List<Booking> showBookings(String flightNumber) throws SQLException, InterruptedException {
		String sql = "SELECT booking_id, flight_number, passenger_name, passport_number, booking_time, seat_count "
				+ "FROM bookings WHERE flight_number = ? ORDER BY booking_time";

		List<Booking> bookings = new ArrayList<>();
		Connection conn = cm.pollConnection();
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, flightNumber);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					bookings.add(new Booking(rs.getInt("booking_id"), rs.getString("flight_number"),
							rs.getString("passenger_name"), rs.getString("passport_number"),
							rs.getTimestamp("booking_time"), rs.getInt("seat_count")));
				}
			}
		} finally {
			cm.releaseConnection(conn);
		}
		return bookings;
	}
	
	/**
	 * PESSIMISTIC CONCURRENCY CONTROL (PCC)
	 * Locks the flight row immediately using 'FOR UPDATE'.
	 */
	public boolean bookSeatPCC(String flightNumber, String passengerName, String passportNumber, int numSeats)
			throws SQLException, InterruptedException {

		String lockFlightSql = "SELECT available_seats, version FROM flights WHERE flight_number = ? FOR UPDATE";
		String decrementSeatSql = "UPDATE flights SET available_seats = available_seats - ?, version = version + 1 WHERE flight_number = ?";
		String insertBookingSql = "INSERT INTO bookings (flight_number, passenger_name, passport_number, seat_count) VALUES (?, ?, ?, ?)";

		Connection conn = null;
		try {
			conn = cm.pollConnection();
			conn.setAutoCommit(false);

			int availableSeats = -1;

			try (PreparedStatement ps = conn.prepareStatement(lockFlightSql)) {
				ps.setString(1, flightNumber);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						throw new SQLException("No such flight: " + flightNumber);
					}
					availableSeats = rs.getInt("available_seats");
				}
			}

			if (availableSeats < numSeats) {
				conn.rollback();
				return false; 
			}

			try (PreparedStatement ps = conn.prepareStatement(decrementSeatSql)) {
				ps.setInt(1, numSeats);
				ps.setString(2, flightNumber);
				ps.executeUpdate();
			}

			try (PreparedStatement ps = conn.prepareStatement(insertBookingSql)) {
				ps.setString(1, flightNumber);
				ps.setString(2, passengerName);
				ps.setString(3, passportNumber);
				ps.setInt(4, numSeats);
				ps.executeUpdate();
			}

			conn.commit(); 
			return true;

		} catch (SQLException e) {
			if (conn != null) {
				try { conn.rollback(); } catch (SQLException rollbackEx) { e.addSuppressed(rollbackEx); }
			}
			throw e;
		} finally {
			if (conn != null) {
				try {
					conn.setAutoCommit(true);
					cm.releaseConnection(conn);
				} catch (SQLException ignored) {}
			}
		}
	}
	
	/**
	 * OPTIMISTIC CONCURRENCY CONTROL (OCC) WITH RETRY LOGIC
	 * Does not lock the row during read. If the update fails due to a version mismatch,
	 * it retries with an exponential backoff up to a maximum limit.
	 */
	public boolean bookSeatOCC(String flightNumber, String passengerName, String passportNumber, int numSeats)
			throws InterruptedException {

		String selectFlightSql = "SELECT available_seats, version FROM flights WHERE flight_number = ?";
		String decrementSeatSql = "UPDATE flights SET available_seats = available_seats - ?, version = version + 1 "
				+ "WHERE flight_number = ? AND version = ?";
		String insertBookingSql = "INSERT INTO bookings (flight_number, passenger_name, passport_number, seat_count) "
				+ "VALUES (?, ?, ?, ?)";

		int maxRetries = 15; // Upper ceiling to protect against infinite loops under heavy contention
		int attempt = 0;
		
		// Exponential backoff configurations [1]
		long baseWaitMs = 5; 
		long maxWaitMs = 100;

		while (attempt < maxRetries) {
			Connection conn = null;
			try {
				conn = cm.pollConnection();
				conn.setAutoCommit(false);

				int availableSeats = -1;
				int version = -1;

				// Step 1: Optimistic Read (No FOR UPDATE lock)
				try (PreparedStatement ps = conn.prepareStatement(selectFlightSql)) {
					ps.setString(1, flightNumber);
					try (ResultSet rs = ps.executeQuery()) {
						if (!rs.next()) {
							conn.rollback();
							return false; // Flight doesn't exist
						}
						availableSeats = rs.getInt("available_seats");
						version = rs.getInt("version");
					}
				}

				// Business validation check
				if (availableSeats < numSeats) {
					conn.rollback();
					return false; // Legitimate failure: Out of seats, no point retrying
				}

				// Step 2: Conditional Update checking the 'version'
				int rowsUpdated = 0;
				try (PreparedStatement ps = conn.prepareStatement(decrementSeatSql)) {
					ps.setInt(1, numSeats);
					ps.setString(2, flightNumber);
					ps.setInt(3, version);
					rowsUpdated = ps.executeUpdate();
				}

				// If rowCount is 0, someone else updated this flight row first!
				if (rowsUpdated == 0) {
					conn.rollback();
					attempt++;
					
					// Apply a jittered exponential backoff to desynchronize competing threads [1]
					long backoff = Math.min(maxWaitMs, baseWaitMs * (1L << attempt));
					long jitter = ThreadLocalRandom.current().nextLong(0, backoff / 2 + 1);
					Thread.sleep(backoff + jitter);
					
					continue; // Jump back to the top of the loop and try again
				}

				// Step 3: Record the booking since the flight version check succeeded
				try (PreparedStatement ps = conn.prepareStatement(insertBookingSql)) {
					ps.setString(1, flightNumber);
					ps.setString(2, passengerName);
					ps.setString(3, passportNumber);
					ps.setInt(4, numSeats);
					ps.executeUpdate();
				}

				conn.commit(); 
				return true; // Successfully booked!

			} catch (SQLException e) {
				// Handle database deadlocks / serialization errors as a transient collision and retry
				if (conn != null) {
					try { conn.rollback(); } catch (SQLException ignored) {}
				}
				attempt++;
				try { Thread.sleep(baseWaitMs * attempt); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); throw ie; }
			} finally {
				if (conn != null) {
					try {
						conn.setAutoCommit(true);
						cm.releaseConnection(conn);
					} catch (SQLException ignored) {}
				}
			}
		}
		
		return false; // Exceeded max retries due to high version collision density
	}

	public boolean bookSeat(String flightNumber, String passengerName, String passportNumber, int numSeats) throws SQLException, InterruptedException {
		return bookSeatOCC(flightNumber, passengerName, passportNumber, numSeats);
	}
}
