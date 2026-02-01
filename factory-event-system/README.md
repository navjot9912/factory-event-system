# Factory Event Management System

This project is a backend system for managing machine events in a factory. It handles event ingestion, deduplication, validation, and provides statistics.

## Architecture
The application is built using Spring Boot. It follows a standard layered architecture:
- **Controller**: Handles HTTP requests and responses.
- **Service**: Contains the business logic (validation, deduplication, stats calculation).
- **Repository**: Manages data persistence using Spring Data JPA.
- **Model/DTO**: Defines the data structures.

The system uses an H2 in-memory database for fast local execution and testing.

## Deduplication and Update Logic
When a batch of events is received:
1. Each event is checked against the database by its `eventId`.
2. If the `eventId` exists:
   - If the payload is identical to the stored event, it is ignored (deduped).
   - If the payload is different, the existing record is updated with the new data.
3. If the `eventId` does not exist, a new record is created.

## Thread-Safety
The `processBatch` method in `EventService` is marked as `synchronized` and `@Transactional`. This ensures that concurrent requests do not cause race conditions when checking for existing events or updating records. In a production environment with multiple instances, database-level constraints or distributed locks would be used.

## Data Model
The `Event` entity consists of:
- `eventId` (Primary Key)
- `eventTime` (Time of the event)
- `receivedTime` (Time the event was processed by the system)
- `machineId`, `lineId`, `factoryId`
- `durationMs`
- `defectCount`

## Performance Strategy
To process 1000 events within 1 second:
- Used JPA batching (implicit in the loop with a single transaction).
- Minimized database round-trips by using an in-memory database.
- Optimized the validation and comparison logic to be O(1) per event.

## Setup and Run
1. Ensure you have Java 17 and Maven installed.
2. Run the application:
   ```bash
   mvn spring-boot:run
   ```
3. Access the dashboard at: `http://localhost:8080/index.html`
4. H2 Console is available at: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:factorydb`)

## Future Improvements
- Implement database-level unique constraints for better concurrency handling.
- Add more granular error reporting for batch rejections.
- Use a persistent database like PostgreSQL for production.
- Implement caching for frequently accessed statistics.
