package com.airline.checkingsystem.model;

/**
 * Simple POJO representing a row in the FLIGHTS table.
 */
public class Flight {

	private int flightId;
	private String flightNumber;
	private String origin;
	private String destination;
	private int totalSeats;
	private int availableSeats;
	private int version;

	public Flight() {
	}

	public Flight(int flightId, String flightNumber, String origin, String destination, int totalSeats,
			int availableSeats, int version) {
		this.flightId = flightId;
		this.flightNumber = flightNumber;
		this.origin = origin;
		this.destination = destination;
		this.totalSeats = totalSeats;
		this.availableSeats = availableSeats;
		this.version = version;
	}

	public int getFlightId() {
		return flightId;
	}

	public void setFlightId(int flightId) {
		this.flightId = flightId;
	}

	public String getFlightNumber() {
		return flightNumber;
	}

	public void setFlightNumber(String flightNumber) {
		this.flightNumber = flightNumber;
	}

	public String getOrigin() {
		return origin;
	}

	public void setOrigin(String origin) {
		this.origin = origin;
	}

	public String getDestination() {
		return destination;
	}

	public void setDestination(String destination) {
		this.destination = destination;
	}

	public int getTotalSeats() {
		return totalSeats;
	}

	public void setTotalSeats(int totalSeats) {
		this.totalSeats = totalSeats;
	}

	public int getAvailableSeats() {
		return availableSeats;
	}

	public void setAvailableSeats(int availableSeats) {
		this.availableSeats = availableSeats;
	}
	
	public int getVersion() {
		return version;
	}
	
	public void setVersion(int version) {
		this.version = version;
	}

	@Override
	public String toString() {
		return "Flight{" + "flightId=" + flightId + ", flightNumber='" + flightNumber + '\'' + ", origin='" + origin
				+ '\'' + ", destination='" + destination + '\'' + ", totalSeats=" + totalSeats + ", availableSeats="
				+ availableSeats +  ", version="
						+ version + '}';
	}
}
