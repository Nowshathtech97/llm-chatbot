# CashFlow AI — Backend

**Intelligence That Moves With You**

A secure, multi-currency personal and business finance platform with an AI assistant, built with
**Java 21, Spring Boot 4.1.2, Spring JDBC, Spring Security (JWT), Spring AI (Google Gemini),
Flyway and PostgreSQL 16**. The REST API is consumed by a separate React front end
(`S:\CHATBOT\llm-chatbot-frontend`).

---

## Key Highlights

- JWT authentication and authorization (stateless, BCrypt password storage).
- Strict per-user data isolation (every query is scoped to the authenticated user).
- Multi-currency amounts using `NUMERIC(18,2)`; currencies are never silently converted or summed across.
- Version-controlled, additive Flyway migrations (no destructive schema changes).
- AI assistant grounded in the user's own recorded data (Google Gemini).
- Interactive API documentation via Swagger / OpenAPI.
- Unit + integration tests (JUnit 5, Mockito, Spring Boot Test).
- Docker Compose deployment with a PostgreSQL 16 container.

---

## Technology Stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.2 |
| Web / Persistence | Spring MVC, Spring JDBC (`JdbcTemplate`) |
| Security | Spring Security + JWT (jjwt 0.12.6), BCrypt |
| AI | Spring AI — Google GenAI (Gemini) |
| Database | PostgreSQL 16 |
| Migrations | Flyway (V1–V8) |
| API Docs | springdoc-openapi (Swagger UI) |
| Build | Apache Maven (Maven Wrapper) |
| Containers | Docker / Docker Compose |
| Testing | JUnit 5 + Mockito |

---

## Modules

| Module | Description |
|---|---|
| **Authentication** | Register and log in; issues JWT access tokens. |
| **Financial Profile** | Per-user account type (personal / business), currency and preferences. |
| **Transactions** | Income/expense records with categories, payment methods, filtering and pagination. |
| **Dashboard** | Aggregated balances, recent activity and headline metrics. |
| **Analytics** | Period-based income/expense summaries and category breakdowns (per currency). |
| **Savings Planner** | Goal tracking with capacity derived from cash-flow history (not a bank balance). |
| **Financial Reports** | Weekly/monthly/yearly, cash-flow, credit-card, loan, investment and business reports. |
| **CSV Export** | UTF-8, fully quoted export with spreadsheet formula-injection protection. |
| **AI Financial Intelligence** | Gemini-generated explanations grounded only in the user's data, per currency. |
| **Smart Reminders** | Card bills, loan EMIs, invoices, bills and goals with preferences and read state. |
| **Credit Cards** | Cards, billing cycles, statements and settlement tracking. |
| **Loans and EMI** | Loan principal/interest separation and payment schedules. |
| **Investments** | Holdings and valuations, excluded from ordinary expense totals. |
| **Business Customers** | Customer records and payments received. |
| **Invoices** | Issued invoices with issue-vs-collection separation. |
| **Suppliers** | Supplier records. |
| **Bills** | Supplier bills and payment tracking. |
| **AI Chat** | Conversational assistant scoped to the authenticated user. |
| **Conversation History** | Conversation list/detail with pagination and auto-titling. |

---

## Architecture Overview

Layered architecture:

- **Controller** — REST endpoints and request validation.
- **Service** — business logic (accounting rules, per-currency isolation, AI grounding).
- **Repository** — PostgreSQL access via `JdbcTemplate` (parameterized SQL).
- **Security** — JWT filter chain, BCrypt, stateless authorization.
- **AI Integration** — Spring AI Google GenAI client with a per-user context builder.
- **Database** — users, financial records, conversations and chat memory.

---

## Prerequisites

- Java JDK 21
- Apache Maven 3.9+ (or use the included `mvnw` wrapper)
- Docker Desktop (recommended)
- A Google Gemini API key (required only for AI features)

---

## Environment Configuration

Create a `.env` file in the project root (never commit it). Required variables:

```properties
GEMINI_API_KEY=your_gemini_api_key
DB_PASSWORD=your_database_password
APP_JWT_SECRET=your_base64_jwt_secret
```

| Variable | Used by | Purpose |
|---|---|---|
| `GEMINI_API_KEY` | `spring.ai.google.genai.api-key` | Google Gemini access for AI features. |
| `DB_PASSWORD` | `spring.datasource.password`, `POSTGRES_PASSWORD` | PostgreSQL password (app and DB container). |
| `APP_JWT_SECRET` | `app.jwt.secret` | Base64 HMAC signing key for JWT. |

Optional override (local runs connecting to a database on another host/port):

```properties
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/llm_chatbot
```

**Security note:** never commit `.env` or expose API keys, database passwords or JWT secrets.

---

## Running with Docker Compose (recommended)

```bash
# 1) Build and start the database and application
docker compose up --build -d

# 2) Check container status
docker compose ps

# 3) Follow application logs
docker compose logs -f chatbot

# 4) Stop
docker compose down
```

- The application is exposed on **http://localhost:8082**.
- The PostgreSQL container is published on host port **5433** (mapped to the container's 5432).
  The application container reaches the database internally at `postgres:5432`.

---

## Running Locally (without Docker)

```bash
# Start only the database container
docker compose up -d postgres

# Run the application with the Maven wrapper
./mvnw spring-boot:run        # macOS/Linux
mvnw.cmd spring-boot:run      # Windows
```

> The default `spring.datasource.url` is `jdbc:postgresql://localhost:5432/llm_chatbot`. When using the
> Compose database you must point at the published port, e.g.
> `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/llm_chatbot`. See Troubleshooting.

---

## API Documentation

- Swagger UI: **http://localhost:8082/swagger-ui/index.html**
- OpenAPI JSON: **http://localhost:8082/v3/api-docs**

Swagger UI supports JWT Bearer authentication — call `POST /api/auth/login`, copy the token, then
use "Authorize".

---

## API Endpoints Overview

**Base URL:** `http://localhost:8082`  · All endpoints except the two public ones require a valid JWT Bearer token.

### Authentication (public)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a new user. |
| POST | `/api/auth/login` | Authenticate and receive a JWT. |

### Financial and assistant endpoints (protected)

| Method | Endpoint | Description |
|---|---|---|
| GET/PUT | `/api/financial-profile` | Get / update the user's financial profile. |
| GET/POST/PUT/DELETE | `/api/transactions` | Manage transactions (filtering, sorting, pagination). |
| GET/POST/PUT/DELETE | `/api/transaction-categories` | Manage categories. |
| GET | `/api/dashboard/overview` | Dashboard summary. |
| GET | `/api/analytics/overview` | Period analytics summary. |
| GET | `/api/reports/overview` | Financial reports overview (`currency`, `startDate`, `endDate`, `recentLimit`). |
| GET | `/api/reports/export.csv` | CSV export of the report. |
| GET/POST/PUT/DELETE | `/api/savings-goals` | Savings planner goals. |
| GET/POST/PUT/DELETE | `/api/credit-cards` | Credit cards, statements and settlement. |
| GET/POST/PUT/DELETE | `/api/loans` | Loans and EMI payments. |
| GET/POST/PUT/DELETE | `/api/investments` | Investments and valuations. |
| GET/POST/PUT/DELETE | `/api/business/**` | Business customers, invoices, suppliers and bills. |
| GET/POST/PUT | `/api/reminders` | Smart reminders and preferences. |
| POST | `/api/chat` | Send a message to the AI assistant. |
| GET/POST/DELETE | `/api/conversations` | Manage conversation history. |

> Exact paths and request/response schemas are authoritative in Swagger UI.

---

## Database and Migrations

- Flyway runs on startup (`spring.flyway.enabled=true`, `locations=classpath:db/migration`).
- The existing schema is **baselined at version 0** (`baseline-on-migrate=true`) so migrations apply
  safely to databases that already contain data.
- Migrations are **additive** — they never drop or truncate user data. Current version: **V8**.
- Docker initialization scripts live in `src/main/resources/db/init/` and run only on an empty volume.

PostgreSQL stores users, financial records, conversations and AI chat memory in a persistent
Docker volume (`postgres_data`).

---

## Running Tests

```bash
mvnw.cmd clean test        # Windows
./mvnw clean test          # macOS/Linux
```

Build the runnable jar (runs tests, then repackages):

```bash
mvnw.cmd clean package
```

Skip tests during packaging:

```bash
mvnw.cmd clean package -DskipTests
```

---

## Project Structure

```text
llm-chatbot/
├── src/
│   ├── main/
│   │   ├── java/com/nowshath/llm/chatbot/
│   │   │   ├── LlmChatbotApplication.java
│   │   │   ├── ai/            # Gemini integration + per-user context builder
│   │   │   ├── config/        # Security, password encoder, utilities
│   │   │   ├── controller/    # REST controllers
│   │   │   ├── dto/           # Request/response records
│   │   │   ├── entity/        # Domain entities and enums
│   │   │   ├── exception/     # Centralized error handling
│   │   │   ├── repository/    # JDBC repositories
│   │   │   ├── security/      # JWT service and filter
│   │   │   └── service/       # Business logic
│   │   └── resources/
│   │       ├── application.properties
│   │       └── db/
│   │           ├── init/       # Docker entrypoint init scripts
│   │           └── migration/  # Flyway migrations (V1..V8)
│   └── test/java/com/nowshath/llm/chatbot/   # Unit + integration tests
├── Dockerfile
├── compose.yaml
├── .dockerignore
├── .gitignore
├── pom.xml
└── README.md
```

---

## Known Limitations

- **AI provider:** live AI responses require a valid `GEMINI_API_KEY`; provider errors/timeouts are handled gracefully.
- **Reminders:** generation and in-app display only — no email/push/SMS delivery.
- **Time zone:** reminder dates use the server/JVM default time zone (no per-user time zone yet).
- **Reports:** PDF export is not implemented (CSV only).
- **Ports:** the Compose database is published on `5433`, while the app's default URL targets `5432`.

---

## Troubleshooting

| Symptom | Likely cause / fix |
|---|---|
| App fails to start with a DB connection error | The database is not reachable at `spring.datasource.url`. In Docker, the app uses `postgres:5432`; for local runs against the Compose DB use `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/llm_chatbot`. |
| `Set DB_PASSWORD in .env` on `docker compose up` | The `.env` file is missing or does not define the required variables. |
| Protected endpoints return 403 | Missing, expired or invalid Bearer token — log in and pass `Authorization: Bearer <token>`. |
| AI endpoints return errors | `GEMINI_API_KEY` is missing/invalid, or the provider is unavailable. |
| Wrong host port for the database | Compose maps host `5433` → container `5432`. |

---

## Author

**NOWSHATH M**

Software Engineer | Java | Spring Boot | Full-Stack Development

- GitHub: [Nowshathtech97](https://github.com/Nowshathtech97)
- LinkedIn: [Nowshath M](https://www.linkedin.com/in/nowshathm/)

## License

This project is developed for learning and portfolio purposes.
