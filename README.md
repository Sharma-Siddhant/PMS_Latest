# Financial Portfolio Management System

Spring Boot REST API + simple web UI for portfolio management, with external stock price integration (Alpha Vantage).

## Tech stack

- **Backend:** Java 17, Spring Boot 3.2, Spring Data JPA, Spring Security
- **Database:** MySQL
- **Frontend:** HTML, CSS, JavaScript, Chart.js
- **Stock data:** Alpha Vantage API (configurable key)

## Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8+

## Setup

1. **MySQL**

   Create a database (optional; app can create it if `createDatabaseIfNotExist=true`):

   ```sql
   CREATE DATABASE portfolio_manager;
   ```

   Update `src/main/resources/application.yml` if needed:

   - `spring.datasource.url`, `username`, `password`

2. **Schema and sample data**

   - With `spring.jpa.hibernate.ddl-auto: update`, tables are created/updated by JPA.
   - For a clean install with sample users and holdings, run once:
     - `src/main/resources/schema.sql` (optional; use if you prefer DDL over JPA)
     - `src/main/resources/data.sql` (inserts users, bank accounts, portfolios, stocks, investments)

   Sample users (after running `data.sql`):

   - **User 1:** john.doe@example.com / **password:** `password`
   - **User 2:** jane.smith@example.com / **password:** `password`

3. **Alpha Vantage API key (optional)**

   - Get a free key: https://www.alphavantage.co/support/#api-key
   - Set env: `ALPHA_VANTAGE_API_KEY=your_key`  
   - Or in `application.yml`: `app.stock-api.alpha-vantage.api-key: your_key`  
   - If not set, the app uses `demo` (limited requests).

## Run

```bash
mvn spring-boot:run
```

- API: http://localhost:8080/api/v1/
- Web UI: http://localhost:8080/

## API overview

| Area | Endpoints |
|------|-----------|
| Users | `POST /api/v1/users/register`, `POST /api/v1/users/login`, `GET/PUT /api/v1/users/{id}`, `GET /api/v1/users/{id}/profile` |
| Bank | `GET /api/v1/bank-accounts/user/{userId}` |
| Portfolio | `GET /api/v1/portfolios/user/{userId}`, `GET /api/v1/portfolios/user/{userId}/analytics` |
| Investments | `GET /api/v1/portfolios/{portfolioId}/investments`, `GET /api/v1/investments/{id}`, `POST /api/v1/investments/buy`, `POST /api/v1/investments/sell` |
| Stocks | `GET /api/v1/stocks/price/{symbol}`, `GET /api/v1/stocks/search?q=`, `GET /api/v1/stocks/trending` |

## Project structure

- `src/main/java/com/yourorg/portfolio/` — Application code (config, controller, service, repository, model, dto, exception, util)
- `src/main/resources/` — `application.yml`, `schema.sql`, `data.sql`, `static/` (HTML, CSS, JS)
- Package names are unchanged as specified.

## Design notes

- **No current price in DB:** Investments store symbol, quantity, buy price, buy date only; current price is fetched at runtime from the stock API.
- **Portfolio value:** Sum of (quantity × current price) for all holdings; cash from bank account.
- **Buy/sell:** Buy deducts from bank balance and creates/updates investment; sell credits balance and reduces position.
- **Future-ready:** APIs and structure allow adding JWT, AI insights, and analytics later without changing package layout.




now baby everything is working fine, now make my UI extremely beautiful and make sure all the basic calculation functions are working correctly and money debit-credit are showing correct, i feel it was not working fine and do necessary changes with respect to frontend to the back end, dont un necessarily change the backend....