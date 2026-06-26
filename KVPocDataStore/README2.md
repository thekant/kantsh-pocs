# KVPocDataStore

Spring Boot 4.1.0 POC for a PostgreSQL-backed Key-Value store with composite key and TTL support.

## Project Layout

KVPocDataStore/
├── pom.xml
└── src/main/
    ├── java/com/poc/kvstore/
    │   ├── KVPocDataStoreApplication.java
    │   ├── model/KVRecordId.java
    │   ├── model/KVRecord.java
    │   ├── repository/KVRecordRepository.java
    │   ├── service/KVRecordService.java
    │   └── controller/KVRecordController.java
    └── resources/
        ├── application.properties
        ├── schema.sql
        └── static/index.html

## Prerequisites

- JDK 17+
- Maven 3.6+ (or Eclipse m2e)
- Docker with PostgreSQL container running

## 1. Create the Database

```bash
docker exec -it airline-postgres psql -U postgres -c "CREATE DATABASE kv_poc_data_store_001;"
```

## 2. Configure Credentials

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/kv_poc_data_store_001
spring.datasource.username=postgres
spring.datasource.password=postgres
```

## 3. Import into Eclipse

1. `File → Import → Maven → Existing Maven Projects`
2. Point to the `KVPocDataStore` folder containing `pom.xml`
3. Run `KVPocDataStoreApplication` as Java Application
4. Table is created automatically on first startup via `schema.sql`
5. UI available at `http://localhost:8080`

## API Reference

| Method | URL | Description |
|--------|-----|-------------|
| `PUT` | `/api/kv` | Upsert a record |
| `GET` | `/api/kv/{primaryKey}/{sortKey}` | Get single record |
| `GET` | `/api/kv/{primaryKey}` | Get all records for a primary key |
| `DELETE` | `/api/kv/{primaryKey}/{sortKey}` | Delete a record |

## PUT Request Body

```json
{
  "primaryKey": "user#123",
  "sortKey": "profile",
  "value": { "name": "Alice" },
  "ttlSeconds": 3600
}
```

`ttlSeconds` is optional — omit for no expiry.

## TTL

- Records are filtered out on GET if `expire_at` has passed
- A background job hard-deletes expired records from DB every 60 seconds