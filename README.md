# GoLancer

GoLancer is a freelance marketplace web application built with Java 21 and Spring. The platform supports two user roles — clients and freelancers — and covers the full lifecycle of freelance work: posting jobs, submitting applications, listing services, placing orders, creating contracts, and managing wallet-based payments.

---

## Technology Stack

### Core Framework

The application uses **Spring Boot 3.5** as the runtime host but deliberately disables Spring Boot's autoconfiguration. All beans — the data source, the transaction manager, the Thymeleaf engine, the Spring Security filter chain, and the DispatcherServlet itself — are registered manually through `AppConfig` and `WebConfig`. This is a conscious architectural choice to demonstrate understanding of the Spring container without relying on convention-based wiring.

Spring Boot's embedded **Tomcat 10.1** is used as the servlet container. The `TomcatServletWebServerFactory` is configured programmatically: a fresh `AnnotationConfigWebApplicationContext` is created, `AppConfig` and `WebConfig` are registered into it, and the `DispatcherServlet` is bound to that context before being mounted at `/`.

### Web Layer

**Spring MVC** handles HTTP routing. All controllers are annotated with `@Controller` and return Thymeleaf view names or perform redirects. The following controllers are present:

- `AuthController` — registration and login pages
- `MainController` — landing page
- `ClientJobController` — CRUD for client-posted jobs
- `FreelanceOfferController` — CRUD for freelancer-posted service offers
- `ApplicationController` — job applications submitted by freelancers
- `OrderController` — orders placed by clients on freelancer offers
- `ContractController` — contract creation and status management
- `WalletController` — wallet linking, balance top-up, and fund transfers
- `UserController` — public user profiles
- `SettingsController` — account settings, profile edits, and password changes
- `AdminController` — user listing, banning, and unbanning (admin-only)

`GlobalModelAdvice` is a `@ControllerAdvice` that injects the authenticated user and their wallet into every model before rendering, so templates always have access to the current session context.

### Template Engine

**Thymeleaf 3.1** renders all HTML views. The template resolver is configured manually via `SpringResourceTemplateResolver`, loading from `classpath:/templates/`. The `thymeleaf-extras-springsecurity6` integration is included, which allows security expressions such as `sec:authorize` directly in templates.

The application supports **two languages (English and Russian)**. Locale resolution is cookie-based (`CookieLocaleResolver` with a 30-day TTL). The locale switches at runtime via a `lang` query parameter intercepted by `LocaleChangeInterceptor`. Message bundles are organized into named groups: `messages`, `common`, `services`, `jobs`, `validation`, and `toast`.

### Security

**Spring Security 6** manages authentication and authorization. The configuration is declared in `SecurityConfig`:

- Public routes: `/`, `/login`, `/register`, and all static assets.
- All other routes require authentication.
- Form login is enabled with a custom `AuthenticationSuccessHandler` that redirects clients and freelancers to different dashboards after login.
- Logout redirects to `/login?logout`.
- `@EnableMethodSecurity` is active, which allows `@PreAuthorize` annotations on service or controller methods for role-based access control.

Authentication is backed by `CustomUserDetailsService`, which loads a `CustomUserDetails` object (wrapping the `User` model) from the database. Passwords are hashed with `BCryptPasswordEncoder`.

### Database and JDBC

The database is **PostgreSQL**. All SQL is hand-written — there is no ORM. The DAO layer uses raw JDBC via `PreparedStatement` and `ResultSet`.

**Connection pooling** is implemented from scratch. `CustomDataSource` implements `javax.sql.DataSource` and manages a fixed pool of 20 connections stored in a `LinkedBlockingQueue`. The singleton instance is obtained through double-checked locking. Connections are wrapped in `PooledConnection`, which overrides `close()` to return the connection to the pool rather than closing it physically.

`BaseDao` is an abstract base class for all DAOs. It uses Spring's `DataSourceUtils.getConnection()` and `DataSourceUtils.releaseConnection()` to participate in Spring's transaction synchronization — meaning connections are bound to the current transaction when `@Transactional` is active.

**Spring's `DataSourceTransactionManager`** is registered as the `PlatformTransactionManager`. `@EnableTransactionManagement` activates AOP-based transaction handling.

Each DAO has a corresponding **mapper** class (e.g., `UserMapper`, `ClientJobMapper`) responsible for converting `ResultSet` rows into domain model objects.

### Domain Model

The domain is organized around seven entities:

- `User` — platform account with role (`CLIENT`, `FREELANCER`, `ADMIN`), preferred language, and active flag
- `ClientJob` — a job posting by a client, with job type (`FIXED_PRICE`, `HOURLY_RATE`), experience level, budget, and status
- `JobApplication` — a freelancer's application to a client job, with a proposed price and cover letter
- `FreelanceOffer` — a service listing by a freelancer, with an hourly rate and status
- `OfferOrder` — a client's order placed on a freelancer's offer, with estimated hours and status
- `Contract` — a contract linking a client and a freelancer, created either from an accepted application or an accepted order; uses a polymorphic `source_type` / `source_id` pair to reference its origin
- `Wallet` — a user's virtual wallet with a generated card number and balance, with a balance check constraint in the database

All models use **Lombok** for builder patterns, getters, setters, and constructors.

DTOs are separated from domain models and organized by feature (`dto/clientJob/`, `dto/user/`, etc.), with distinct Create, Update, Preview, and Summary variants.

### Contract Source Resolution (Strategy Pattern)

Contracts can originate from two sources: a job application or a service order. To resolve the source details at runtime, the application uses the **Strategy pattern**:

- `ContractSourceResolver` is the interface
- `ApplicationContractSourceResolver` and `OrderContractSourceResolver` are the implementations, each annotated as `@Component`
- `ContractSourceResolverFactory` injects the list of all `ContractSourceResolver` beans at startup and builds a `Map<SourceType, ContractSourceResolver>` from them

When a contract is loaded, the factory selects the correct resolver based on the `source_type` enum value, and the resolver fetches the relevant linked entity to provide display metadata.

### Environment Configuration

Database credentials and other secrets are loaded from a `.env` file using **dotenv-java** (`io.github.cdimascio:dotenv-java`). The `Dotenv` instance is a Spring bean, and `AppConfig` reads `DB_URL`, `DB_USER`, and `DB_PASS` from it when constructing the `CustomDataSource`.

### Build Tool

**Maven** is used. The project produces a single fat JAR (`GoLancer-1.0-SNAPSHOT.jar`) via the Spring Boot Maven plugin. The compiler is set to Java 21 (`--release 21`).

---

## Testing

The test suite is split into two layers: **unit tests** for the service layer and **integration tests** for the DAO layer.

### Unit Tests (Service Layer)

All seven service classes are covered with unit tests written using **JUnit 5**, **Mockito 5**, and **AssertJ 3**.

Each test class uses `@ExtendWith(MockitoExtension.class)`. DAOs and collaborating services are mocked with `@Mock`. Mappers that have no external dependencies are injected as `@Spy` so their real logic runs. The service under test is created with `@InjectMocks`.

The test classes and what they cover:

**`UserServiceTest`** (22 tests)
Covers: finding a user by ID and email, returning `UserNotFoundException` when missing, wrapping unexpected `SQLException` in `DatabaseException`, building a `UserPreviewDto` from a `User`, banning and unbanning accounts, paginated user listing with correct total page count calculation, creating a new user (verifying BCrypt encoding and DAO call), detecting duplicate email via SQL state `23505` and throwing `UserAlreadyExistsException`, changing a password (correct old password, wrong old password, same-as-old rejection), updating a profile (name, email, language), and deleting an account (verifying wallet is detached and the account is deactivated).

**`WalletServiceTest`** (37 tests)
Covers: retrieving a wallet by user ID (present and absent), linking a wallet to a user (normalized card number lookup, already-in-use check, wallet not found), unlinking a wallet, topping up balance, transferring funds between users (success, insufficient balance, sender or receiver wallet not found), assigning wallet to user, and consistent `DatabaseException` wrapping for all DAO-level `SQLException`s.

**`ContractServiceTest`** (17 tests)
Covers: listing contracts for a client and a freelancer, getting a contract by ID with authorization check, creating a contract from an application (verifying deduction from client wallet and payment to freelancer wallet), completing a contract, cancelling a contract, and `DatabaseException` propagation.

**`JobApplicationServiceTest`** (26 tests)
Covers: submitting an application (success and duplicate check via `DuplicateApplicationException`), retrieving applications by job and by freelancer, accepting and rejecting an application, listing applicant previews, and access-control checks.

**`OfferOrderServiceTest`** (20 tests)
Covers: placing an order, retrieving orders by offer and by client, accepting and rejecting an order, and associated error paths.

**`ClientJobServiceTest`** (10 tests)
Covers: creating, retrieving, updating, and deleting client jobs, with not-found and database error scenarios.

**`FreelanceOfferServiceTest`** (9 tests)
Covers: creating, retrieving, updating, and archiving freelancer offers.

### Integration Tests (DAO Layer)

Eight DAO classes are tested against a real PostgreSQL database using **Flyway** for schema migration and the custom `CustomDataSource` for connection management. These tests do not use Testcontainers — they connect to a separate test database defined by the `TEST_DB_URL`, `TEST_DB_USER`, and `TEST_DB_PASS` variables in the `.env` file.

`BaseDaoTest` is the abstract parent for all DAO tests. In a static initializer it loads the `.env`, creates the `CustomDataSource`, and runs Flyway migrations from `classpath:db/migration`. A `@BeforeEach` method truncates all tables and restarts all identity sequences using `RESTART IDENTITY CASCADE`, so every test starts with a clean state.

The DAO test classes and what they cover:

**`UserDaoTest`** (19 tests): saving a user (ID assignment, field persistence, duplicate email error), finding by ID and email, updating fields, updating the active flag, counting users excluding one, paginated listing.

**`ClientJobDaoTest`** (13 tests): saving a job, finding by ID, listing by client, paginated open job listing with filter combinations (language, experience level, job type, search keyword), updating, deleting.

**`FreelanceOfferDaoTest`** (9 tests): saving an offer, finding by ID, listing by freelancer, paginated active offer listing with search, updating status.

**`JobApplicationDaoTest`** (16 tests): saving an application, finding by ID, finding by job and freelancer, checking for duplicates, listing applicant previews, updating status.

**`OfferOrderDaoTest`** (13 tests): saving an order, finding by ID, listing by offer and by client (with `OrderCustomerPreviewDto`), updating status.

**`ContractDaoTest`** (10 tests): saving a contract, finding by ID, checking uniqueness of `(source_type, source_id)`, listing by client and freelancer (`ContractSummaryDto`), updating status.

**`WalletDaoTest`** (18 tests): saving a wallet, finding by user ID (optional), finding by card number, updating user assignment, updating balance, balance check constraint enforcement.

### Coverage Reporting

**JaCoCo** is configured to run during the `test` phase and generate an HTML report. Coverage is measured only for `com/golancer/dao/**` and `com/golancer/service/**`. The report is generated at `target/site/jacoco/index.html`.

---

## Running the Application

### Prerequisites

- Java 21 or later
- Maven 3.8 or later
- PostgreSQL 15 or later

### Step 1: Create the Database

Connect to your PostgreSQL instance and create a dedicated database:

```sql
CREATE DATABASE golancer;
```

Then run the schema script to create all tables and sequences:

```bash
psql -U your_username -d golancer -f schema.sql
```

The schema creates the following tables: `users`, `client_jobs`, `job_applications`, `freelance_offers`, `offer_orders`, `contracts`, and `wallets`, along with a `wallet_card_number_seq` sequence used to generate card numbers.

### Step 2: Create the .env File

Create a file named `.env` in the project root directory (next to `pom.xml`). The application reads credentials from this file at startup using dotenv-java.

```
DB_URL=jdbc:postgresql://localhost:5432/golancer
DB_USER=your_postgres_username
DB_PASS=your_postgres_password
```

### Step 3: Build and Run

```bash
mvn clean package -DskipTests
java -jar target/GoLancer-1.0-SNAPSHOT.jar
```

The application starts on port `8080`. Open `http://localhost:8080` in a browser.

To run with tests included (requires the test database configuration described below):

```bash
mvn clean package
```

---

## Running the Tests

### Setting Up the Test Database

The DAO integration tests connect to a separate database to avoid touching production data. Create a second PostgreSQL database for testing:

```sql
CREATE DATABASE golancer_test;
```

The test schema is applied automatically by Flyway when the tests run (from `src/test/resources/db/migration/V1__init_schema.sql`), so you do not need to run any SQL manually for the test database.

Add the following variables to your `.env` file:

```
TEST_DB_URL=jdbc:postgresql://localhost:5432/golancer_test
TEST_DB_USER=your_postgres_username
TEST_DB_PASS=your_postgres_password
```

### Running the Tests

```bash
mvn test
```

After the run completes, the JaCoCo HTML coverage report is available at:

```
target/site/jacoco/index.html
```

Open it in a browser to see line-by-line coverage for the `dao` and `service` packages.

---

## Project Structure

```
src/
  main/
    java/com/golancer/
      config/         -- AppConfig, WebConfig, SecurityConfig, LocalDevConfig
      contract/       -- Strategy pattern for contract source resolution
      controller/     -- Spring MVC controllers
      dao/            -- JDBC-based data access objects
      data/
        enums/        -- Domain enumerations (UserRole, JobStatus, etc.)
        model/        -- Domain model classes
      database/       -- CustomDataSource and PooledConnection
      dto/            -- Data transfer objects grouped by feature
      exception/      -- Domain-specific exception hierarchy
      handler/        -- AuthenticationSuccessHandler, GlobalExceptionHandler
      mapper/         -- ResultSet-to-model mapper classes
      service/        -- Business logic layer
    resources/
      messages/       -- i18n property files (EN and RU)
      static/         -- CSS, JS, fonts, images
      templates/      -- Thymeleaf HTML templates
  test/
    java/com/golancer/
      dao/            -- Integration tests for all DAO classes
      service/        -- Unit tests for all service classes
    resources/
      db/migration/   -- Flyway schema for the test database
schema.sql            -- Production schema DDL
```