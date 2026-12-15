# Leave Management System — Spring Boot Project

This archive is organized as a standard Maven-based Spring Boot project.

## Project structure

- `pom.xml` — Maven dependencies and build configuration
- `mvnw`, `mvnw.cmd`, `.mvn/` — Maven Wrapper
- `src/main/java/com/lms/leave_management_system/`
  - `config/` — application and security configuration
  - `controller/` — REST controllers
  - `dto/` — request and response DTOs
  - `entity/` — JPA entities
  - `enums/` — role and leave status/type enums
  - `exception/` — application exception handling
  - `repository/` — Spring Data repositories
  - `security/` — JWT and user authentication components
  - `service/`, `service/impl/` — business logic
  - `util/` — leave calculation utility
- `src/main/resources/` — application properties and frontend static files
- `src/test/` — project test source
- `Leave_management_system(Sql).sql` — supplied SQL file

## Development update mapping

1. Database and entity development: database configuration, entities, enums, and repositories.
2. Frontend development: HTML, CSS, JavaScript, and API integration files under `src/main/resources/static/`.
3. Authentication and security: JWT classes and configuration under `security/` and `config/`.
4. API and application logic: controllers, DTOs, services, and supporting classes.

Supporting repository, service, exception, and utility classes are retained because the Spring Boot application references them and they are needed for a coherent project structure.

## Before running

1. Install JDK 25 and MySQL.
2. Create the database `leave_management_db` (or import the supplied SQL file if appropriate for your environment).
3. Set environment variables before starting the application:
   - `DB_PASSWORD` — MySQL password
   - `JWT_SECRET` — Base64-encoded JWT secret of suitable length
   - `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`, `BOOTSTRAP_ADMIN_CODE`, `BOOTSTRAP_ADMIN_NAME` if bootstrap admin is enabled
4. Review `src/main/resources/application.properties` for your local database settings.
5. Run on Windows: `mvnw.cmd spring-boot:run`
   Run on macOS/Linux: `./mvnw spring-boot:run`

The original database password and JWT secret have been replaced with environment-variable placeholders in this packaged copy. The original uploaded ZIP is unchanged.
