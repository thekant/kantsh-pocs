package com.airline.checkingsystem.model;

import java.sql.Timestamp;

public class Booking {

	private int bookingId;
	private String flightNumber;
	private String passengerName;
	private String passportNumber;
	private Timestamp bookingTime;
	private int seatCount;

	public Booking() {
	}

	public Booking(int bookingId, String flightNumber, String passengerName, String passportNumber,
			Timestamp bookingTime, int seatCount) {
		this.bookingId = bookingId;
		this.flightNumber = flightNumber;
		this.passengerName = passengerName;
		this.passportNumber = passportNumber;
		this.bookingTime = bookingTime;
		this.seatCount = seatCount;
	}

	public int getBookingId() {
		return bookingId;
	}

	public void setBookingId(int bookingId) {
		this.bookingId = bookingId;
	}

	public String getFlightNumber() {
		return flightNumber;
	}

	public void setFlightNumber(String flightNumber) {
		this.flightNumber = flightNumber;
	}

	public String getPassengerName() {
		return passengerName;
	}

	public void setPassengerName(String passengerName) {
		this.passengerName = passengerName;
	}

	public String getPassportNumber() {
		return passportNumber;
	}

	public void setPassportNumber(String passportNumber) {
		this.passportNumber = passportNumber;
	}

	public Timestamp getBookingTime() {
		return bookingTime;
	}

	public void setBookingTime(Timestamp bookingTime) {
		this.bookingTime = bookingTime;
	}

	public int getSeatCount() {
		return seatCount;
	}

	public void setSeatCount(int seatCount) {
		this.seatCount = seatCount;
	}

	@Override
	public String toString() {
		return "Booking{" + "bookingId=" + bookingId + ", flightNumber='" + flightNumber + '\'' + ", passengerName='"
				+ passengerName + '\'' + ", passportNumber='" + passportNumber + '\'' + ", bookingTime=" + bookingTime
				+ '\'' + ", seatCount=" + seatCount + '}';
	}
}
