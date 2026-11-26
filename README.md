# Winery Production Management System 🍷

A Spring Boot information system for organizing wine production, from grape intake to bottling. It tracks grape varieties, bottle stock and finished wines, and warns when supplies run low.

---

## Features

### User roles
| Role | Access |
|------|--------|
| **Administrator** | Creates and manages operators and warehouse keepers |
| **Operator (winemaker)** | Defines wine types and recipes, runs production and bottling |
| **Warehouse keeper** | Registers grape and bottle stock, views reports and alerts |

### Production
- Register grape varieties and their stock in kg, split into **white** and **red** categories
- Define the wine yield (liters) per kilogram of each variety
- Register bottle types and quantities: **750 ml, 375 ml, 200 ml, 187 ml**
- Define wine types made from one or more varieties, with the required quantity of each
- Bottle produced wine, with **automatic optimal bottle allocation** (minimizes leftover wine while respecting available bottle stock)

### Reports (for any date range)
- Grape variety stock
- Bottle stock by type
- Bottled wine stock by wine type

### Notifications
- Critical minimum and out-of-stock alerts for grape varieties
- Critical minimum and out-of-stock alerts for bottle types

### AI feature
- **Stock depletion forecast**: a linear regression over the last 60 days of stock movements predicts the date on which each grape variety or bottle type will reach its critical minimum. Shown on the Notifications page.
---

## Tech stack

- **Java 25**, **Spring Boot 4.2** (Maven)
- **REST API** with `ResponseEntity`, request/response **DTOs**, **Lombok** and **ModelMapper**
- **Bean Validation** with a custom validator and a global exception handler
- **Spring Data JPA / Hibernate**, **PostgreSQL** (H2 in memory for tests)
- **Spring Security** with **JWT** and method-level role checks
- **HTML, CSS and JavaScript** single-page UI served by the application
- **Log4j2** for event logging
- **springdoc-openapi (Swagger UI)** for API documentation
- **JUnit 5**, **Spring Boot Test**, **MockMvc** for testing

---

## Running

```bash
docker compose up -d      # PostgreSQL on localhost:5432 (winery / winery)
./mvnw spring-boot:run    # http://localhost:8080
```

On first start an administrator `admin` / `admin` is created
(override with the `ADMIN_USERNAME`, `ADMIN_PASSWORD` and `ADMIN_EMAIL` environment variables).
Set `JWT_SECRET` to a Base64 key of at least 32 bytes outside local development.

The API documentation is at `http://localhost:8080/swagger-ui.html`.

```bash
./mvnw test               # uses in-memory H2, Docker is not needed
```

Events are logged to the console and to `logs/winery.log`.

## Project structure

Layered architecture in package `com.winery`:

| Package      | Contents                                                    |
|--------------|-------------------------------------------------------------|
| `controller` | REST controllers                                            |
| `dto`        | request and response objects                                |
| `service`    | service interfaces, implementations in `service.impl`       |
| `repository` | Spring Data JPA repositories                                |
| `entity`     | JPA entities                                                |
| `security`   | JWT provider, filter, entry point, `UserDetailsService`     |
| `exception`  | custom exceptions and `GlobalExceptionHandler`              |
| `validation` | custom validators                                           |
| `util`       | bottle allocation and linear regression                     |
| `config`     | security, ModelMapper, initial data                         |

The UI is in `src/main/resources/static`.

The development plan is in [docs/PLAN.md](docs/PLAN.md).
