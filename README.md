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
- **Spring Data JPA / Hibernate**
- **Spring Security** (role-based access)
- **PostgreSQL** (H2 in memory for tests)
- **Thymeleaf** for the UI
- **Log4j2** for event logging
- **JUnit 5**, **Spring Boot Test**, **MockMvc** for testing

---

## Running

```bash
docker compose up -d      # PostgreSQL on localhost:5432 (winery / winery)
./mvnw spring-boot:run    # http://localhost:8080
```

On first start an administrator `admin` / `admin` is created
(override with the `ADMIN_USERNAME` and `ADMIN_PASSWORD` environment variables).

```bash
./mvnw test               # uses in-memory H2, Docker is not needed
```

Events are logged to the console and to `logs/winery.log`.

## Project structure

Layered MVC architecture in package `com.winery`:

| Package      | Contents                                               |
|--------------|--------------------------------------------------------|
| `model`      | JPA entities                                           |
| `repository` | Spring Data JPA repositories                           |
| `service`    | business logic                                         |
| `web`        | controllers and forms; views in `resources/templates`  |
| `config`     | security, initial data                                 |

The development plan is in [docs/PLAN.md](docs/PLAN.md).
