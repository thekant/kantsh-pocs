# AirlineCheckingSystem

A minimal Maven/Java skeleton for a PostgreSQL-backed POC. It demonstrates:

- A plain JDBC connection layer (`ConnectionManager`) configured via a properties file
- A read-only query example (`FlightDAO`)
- A multi-statement transaction example with commit/rollback (`BookingDAO`)
- A `main()` (`App`) that exercises both

## Project layout

```
AirlineCheckingSystem/
├── pom.xml
└── src
    ├── main
    │   ├── java/com/airline/checkingsystem
    │   │   ├── App.java                 # demo entry point
    │   │   ├── db/ConnectionManager.java # hands out JDBC connections
    │   │   ├── dao/FlightDAO.java        # SELECT examples
    │   │   ├── dao/BookingDAO.java       # transactional example
    │   │   └── model/Flight.java         # POJO
    │   └── resources
    │       ├── db.properties             # DB connection settings
    │       └── schema.sql                # sample tables + seed data
    └── test/java/com/airline/checkingsystem  # empty, ready for tests
```

## Prerequisites

- JDK 17+
- Maven 3.6+ (or just Eclipse's built-in m2e, which bundles Maven)
- A running PostgreSQL instance
- Eclipse with the m2e plugin (bundled with Eclipse IDE for Java/Enterprise Developers)

## 1. Create the database and tables

```bash
#Load
docker exec -i airline-postgres psql -U postgres -d airline_db < schema.sql

#Query
docker exec -i airline-postgres psql -U postgres -d airline_db -c "SELECT * FROM flights;" 
```

This creates `flights` and `bookings` tables and seeds two sample flights (`AI202`, `AI505`).

## 2. Configure credentials

Edit `src/main/resources/db.properties`:

```properties
db.url=jdbc:postgresql://localhost:5432/airline_db
db.username=postgres
db.password=postgres
```

## 3. Import into Eclipse

1. `File → Import → Maven → Existing Maven Projects`
2. Browse to the `AirlineCheckingSystem` folder (the one containing `pom.xml`) and select it
3. Eclipse/m2e will download the PostgreSQL driver from Maven Central and resolve the project
4. Right-click `App.java` → `Run As → Java Application`

If Maven dependencies don't resolve automatically, right-click the project → `Maven → Update Project` (Alt+F5).

## 4. Run from the command line (optional)

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass=com.airline.checkingsystem.App
```


#Other commands to deal with Postgres: 
```
# reset Bookings Table
docker exec -i airline-postgres psql -U postgres -d airline_db -c \
    "TRUNCATE TABLE bookings RESTART IDENTITY;"

#check Bookings Table
docker exec -i airline-postgres psql -U postgres -d airline_db -c "SELECT * FROM Bookings;"

#reset/set seat data in db
docker exec -i airline-postgres psql -U postgres -d airline_db -c "update Flights set total_seats = 50  where flight_id=2;"
docker exec -i airline-postgres psql -U postgres -d airline_db -c "update Flights set available_seats = 50  where flight_id=2;"
docker exec -i airline-postgres psql -U postgres -d airline_db -c "update Flights set total_seats = 50  where flight_id=1;"
docker exec -i airline-postgres psql -U postgres -d airline_db -c "update Flights set available_seats = 50  where flight_id=1;"

 
```
    

## How the pieces fit together

- **ConnectionManager** reads `db.properties` once (static initializer) and returns a fresh
  `Connection` on each call via `DriverManager.getConnection(...)`. This is intentionally a
  plain, unpooled connection per call — fine for a POC. If you later need pooling for load
  testing or production, swap the internals for HikariCP/Apache DBCP; DAOs won't need to change
  since they only depend on `ConnectionManager.getConnection()`.

- **FlightDAO** shows read-only query patterns: `PreparedStatement` + `ResultSet`, with
  try-with-resources so connections/statements/result sets always close.

- **BookingDAO.bookSeat(...)** shows a transaction spanning two writes (decrement seat count,
  insert booking row):
  - `conn.setAutoCommit(false)` starts the transaction
  - `SELECT ... FOR UPDATE` locks the flight row to avoid a race between concurrent bookings
  - `conn.commit()` persists both writes together
  - Any `SQLException` triggers `conn.rollback()` so partial writes are never left behind

## Extending this for the real check-in system

- Add more DAOs (e.g. `PassengerDAO`, `CheckInDAO`) following the same pattern
- Consider a connection pool (HikariCP) once you move beyond a single-user POC
- Consider an ORM (Hibernate/JPA) if the schema grows complex — this skeleton intentionally
  uses raw JDBC so the mechanics of connections/transactions are fully visible
