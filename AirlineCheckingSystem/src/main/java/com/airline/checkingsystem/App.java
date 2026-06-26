package com.airline.checkingsystem;

import com.airline.checkingsystem.dao.BookingDAO;
import com.airline.checkingsystem.dao.FlightDAO;
import com.airline.checkingsystem.db.ConnectionManager;
import com.airline.checkingsystem.model.Booking;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Entry point that exercises both the query path (FlightDAO) and the
 * transactional path (BookingDAO) so you can confirm the DB wiring works end to
 * end before building real airline check-in logic on top of it.
 */
public class App {

	static class UserBooker implements Runnable {
		private BookingDAO bookingDAO;
		private String userId;
		private Random rand = new Random();

		public UserBooker(String userId, BookingDAO bookingDAO) {
			this.bookingDAO = bookingDAO;
			this.userId = userId;
		}

		@Override
		public void run() {
			try {
				bookingDAO.bookSeat("AI202", userId, UUID.randomUUID().toString().substring(0, 10), 1);
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}

	public static void main(String[] args) throws IOException, SQLException, InterruptedException {
		ConnectionManager cm = new ConnectionManager();
		FlightDAO flightDAO = new FlightDAO(cm);
		BookingDAO bookingDAO = new BookingDAO(cm);
		ExecutorService workerPool = Executors.newVirtualThreadPerTaskExecutor();

		long startTime = System.currentTimeMillis();
		for (int i = 0; i < 5000; i++) {
			workerPool.execute(new UserBooker("user_" + i, bookingDAO));
		}

		workerPool.shutdown();
		try {
			if (!workerPool.awaitTermination(60, TimeUnit.SECONDS)) {
				workerPool.shutdownNow();
				if (!workerPool.awaitTermination(60, TimeUnit.SECONDS)) {
					System.err.println("Pool did not terminate");
				}
			}
		} catch (InterruptedException ie) {
			workerPool.shutdownNow();
			Thread.currentThread().interrupt();
		}

		long endTime = System.currentTimeMillis();
		System.out.printf("\nstart: %d  end: %d  Total time: %d ms \n", startTime, endTime,
				TimeUnit.MILLISECONDS.toMillis(endTime - startTime));

		try {

			boolean booked = bookingDAO.bookSeat("AI202", "John Doe", UUID.randomUUID().toString().substring(0, 10), 1);

//			System.out.println("Summary of Bookings");
//			List<Booking> bookings = bookingDAO.showBookings("AI202");
//			for (Booking booking : bookings) {
//				System.out.println(booking);
//			}

			System.out.println("Flight's status");
			System.out.println(flightDAO.getFlightByNumber("AI202"));

		} catch (SQLException e) {
			System.err.println("Database error: " + e.getMessage());
			e.printStackTrace();
		}
	}
}
