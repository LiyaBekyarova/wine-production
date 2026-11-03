# wine-production
Spring Boot winery management system: grape and bottle inventory, wine recipes, optimal bottling, date-range reports, low-stock alerts and role-based access for admins, winemakers and warehouse keepers.
# 🍷 Winery Production Management System

A Spring Boot information system for organizing wine production, from grape intake to bottling. It tracks grape varieties, bottle stock and finished wines, and warns when supplies run low.

> Course project for **[Course name]**, [University name], [Faculty], [Department].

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
[Describe your AI feature here, for example: forecasting when grape or bottle stock will hit the critical minimum based on past consumption, or an assistant that answers questions about stock and production.] It is available from the user interface.

---

## Tech stack

- **Java [17/21]**, **Spring Boot**
- **Spring Data JPA / Hibernate**
- **Spring Security** (role-based access)
- **[PostgreSQL / MySQL]**
- **[Thymeleaf / React / ...]** for the UI
- **Log4j2** for event logging
- **JUnit 5**, **Mockito**, **Spring Boot Test** for testing
- **springdoc-openapi (Swagger UI)** for API documentation
- **Maven** / **Gradle**

---
