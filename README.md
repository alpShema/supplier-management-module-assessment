# Supplier Management Module

A Spring Boot 3.x REST API for managing suppliers with JWT authentication, role-based access control, Kafka event publishing, and PostgreSQL persistence.

---

## Table of Contents

- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Environment Setup (.env)](#environment-setup-env)
- [Running with Docker](#running-with-docker)
- [Running Locally (without Docker)](#running-locally-without-docker)
- [Running Tests](#running-tests)
- [API Endpoints](#api-endpoints)
- [Authentication — Register & Login](#authentication--register--login)
- [Using the JWT Token](#using-the-jwt-token)
- [Role-Based Access Control](#role-based-access-control)
- [Supplier Endpoints — Request & Response Examples](#supplier-endpoints--request--response-examples)
- [Kafka Events](#kafka-events)
- [Verifying Kafka (Producer & Consumer)](#verifying-kafka-producer--consumer)
- [Swagger UI](#swagger-ui)
- [Environment Variables Reference](#environment-variables-reference)

---

## Technology Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.4.5 |
| Language | Java 21 |
| Database | PostgreSQL 16 |
| ORM | JPA / Hibernate |
| Messaging | Apache Kafka |
| Security | Spring Security + JWT (jjwt 0.12.6) |
| API Docs | Swagger / OpenAPI 3.0 |
| Build | Maven |
| Containerisation | Docker + Docker Compose |

---

## Architecture

```
src/main/java/com/shema/supplier_management_module_assessment/
├── config/          SecurityConfig, KafkaConfig, SwaggerConfig
├── controller/      AuthController, SupplierController
├── dtos/            ApiResponse, AuthDto, SupplierDto
├── entity/          User, Supplier, Role
├── eventModel/      SupplierEvent
├── eventPublisher/  SupplierKafkaProducer
├── eventListener/   SupplierKafkaConsumer
├── exception/       GlobalExceptionHandler + custom exceptions
├── repository/      UserRepository, SupplierRepository
├── security/        JwtUtil, JwtFilter
└── services/        AuthService(Impl), SupplierService(Impl)
```

---

## Environment Setup (.env)

The project uses a `.env` file to keep credentials out of source code. A `.env.example` file is committed to the repository as a template — it contains all the required variable names with comments explaining each one.

### Step 1 — Copy the example file

```bash
cp .env.example .env
```

On Windows (PowerShell):

```powershell
Copy-Item .env.example .env
```

### Step 2 — Fill in your values

Open `.env` and replace the placeholders with your actual credentials:

```env
# ── Database ─────────────────────────────────────────────────────────────────
DB_URL=jdbc:postgresql://localhost:5432/supplier_db
DB_USERNAME=postgres
DB_PASSWORD=your_actual_password

# ── Kafka ─────────────────────────────────────────────────────────────────────
KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# ── JWT ───────────────────────────────────────────────────────────────────────
# Must be at least 32 characters long
JWT_SECRET=your-secret-key-minimum-32-characters-long
# Token expiry in milliseconds — 86400000 = 24 hours
JWT_EXPIRATION=86400000
```

### Rules

- `.env` is listed in `.gitignore` — it will **never** be committed
- `.env.example` is committed and should **never** contain real credentials
- If you add a new environment variable, add it to `.env.example` with a placeholder and a comment

---

## Running with Docker

This is the recommended way to run the full stack (PostgreSQL + Kafka + the app) with a single command.

### Prerequisites

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) installed and running

### Step 1 — Set up your environment variables

Copy the example file and fill in your values:

```bash
cp .env.example .env
```

Then edit `.env` with your credentials:

```env
DB_USERNAME=postgres
DB_PASSWORD=your_db_password
JWT_SECRET=your-secret-key-minimum-32-characters-long
JWT_EXPIRATION=86400000
KAFKA_BOOTSTRAP_SERVERS=localhost:9092
```

> `.env` is listed in `.gitignore` and will never be committed. Never commit real credentials.

### Option A — Run everything (app + Kafka + PostgreSQL)

```bash
docker-compose up --build
```

This starts:

| Service | Container | Port |
|---|---|---|
| Spring Boot app | `supplier_app` | `8081` |
| PostgreSQL | `supplier_postgres` | `5432` |
| Kafka | `supplier_kafka` | `9092` |
| Zookeeper | `supplier_zookeeper` | internal only |

> The app waits for both PostgreSQL and Kafka to be healthy before starting.

### Option B — Run only Kafka + PostgreSQL (app runs locally)

Use this when you want to run the Spring Boot app from your IDE or terminal while Kafka and the database run in Docker.

```bash
docker-compose up -d zookeeper kafka postgres
```

Then start the app:

```bash
./mvnw spring-boot:run
```

The app runs on `http://localhost:8081` (configured in `application.properties`).

### Override the JWT secret

```bash
JWT_SECRET=my-production-secret-min-32-chars docker-compose up --build
```

### Stop and clean up

```bash
docker-compose down          # stop all containers
docker-compose down -v       # stop and wipe the database volume
```

---

## Running Locally (without Docker)

### Prerequisites

- Java 21
- Maven 3.9+
- PostgreSQL running on `localhost:5432` with a database named `supplier_db`
- Kafka running on `localhost:9092`

### Set environment variables

Copy the example file and fill in your values:

```bash
cp .env.example .env
```

Then export them in your terminal:

```bash
export $(cat .env | xargs)
```

Or set them individually:

```bash
export DB_USERNAME=postgres
export DB_PASSWORD=your_db_password
export JWT_SECRET=your-secret-key-minimum-32-characters-long
export JWT_EXPIRATION=86400000
```

### Build and run

```bash
./mvnw clean package -DskipTests
java -jar target/supplier-management-module-assessment-0.0.1-SNAPSHOT.jar
```

The app starts on `http://localhost:8081`.

---

## Running Tests

Tests use an H2 in-memory database and an embedded Kafka broker — no external services needed.

```bash
./mvnw test
```

Expected output:

```
Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## API Endpoints

### Authentication (public — no token required)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/auth/register` | Register a new user account |
| POST | `/api/v1/auth/login` | Login and receive a JWT token |

### Suppliers (JWT required)

| Method | Endpoint | Required Role | Kafka Event |
|---|---|---|---|
| POST | `/api/v1/suppliers/add` | `ROLE_ADMIN` | `SUPPLIER_CREATED` |
| PUT | `/api/v1/suppliers/update/{id}` | `ROLE_ADMIN` | `SUPPLIER_UPDATED` |
| GET | `/api/v1/suppliers/{id}` | `ROLE_USER` or `ROLE_ADMIN` | `SUPPLIER_RETRIEVED` |
| DELETE | `/api/v1/suppliers/delete/{id}` | `ROLE_ADMIN` | `SUPPLIER_DELETED` |

---

## Authentication — Register & Login

### Register a ROLE_USER account

**Request:**
```bash
curl -X POST http://localhost:8081/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "johndoe",
    "email": "john@example.com",
    "password": "password123"
  }'
```

**Response `201 Created`:**
```json
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "username": "johndoe",
    "role": "ROLE_USER",
    "expiresIn": 86400000
  },
  "timestamp": "2026-05-06T13:00:00Z"
}
```

> The `role` field is optional. Omitting it defaults to `ROLE_USER`.

---

### Register a ROLE_ADMIN account

**Request:**
```bash
curl -X POST http://localhost:8081/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "adminuser",
    "email": "admin@example.com",
    "password": "adminpass123",
    "role": "ROLE_ADMIN"
  }'
```

**Response `201 Created`:**
```json
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "username": "adminuser",
    "role": "ROLE_ADMIN",
    "expiresIn": 86400000
  },
  "timestamp": "2026-05-06T13:00:00Z"
}
```

---

### Login

**Request:**
```bash
curl -X POST http://localhost:8081/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "adminuser",
    "password": "adminpass123"
  }'
```

**Response `200 OK`:**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "username": "adminuser",
    "role": "ROLE_ADMIN",
    "expiresIn": 86400000
  },
  "timestamp": "2026-05-06T13:00:00Z"
}
```

---

### Validation Errors `400 Bad Request`

Triggered when required fields are missing or invalid:

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "email": "Invalid email format",
    "password": "Password must be at least 8 characters"
  },
  "timestamp": "2026-05-06T13:00:00Z"
}
```

### Duplicate Username `409 Conflict`

```json
{
  "success": false,
  "message": "Username 'johndoe' is already taken",
  "data": null,
  "timestamp": "2026-05-06T13:00:00Z"
}
```

---

## Using the JWT Token

Every supplier endpoint requires a `Bearer` token in the `Authorization` header.

Copy the `token` value from the register or login response and pass it with every request:

```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**cURL example:**
```bash
curl -X GET http://localhost:8081/api/v1/suppliers/1 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

**Token expiry:** 24 hours by default (`86400000` ms). After expiry, log in again to get a new token.

**No token or invalid token — `401 Unauthorized`:**
```json
{
  "success": false,
  "message": "Authentication failed: ...",
  "data": null,
  "timestamp": "2026-05-06T13:00:00Z"
}
```

---

## Role-Based Access Control

There are two roles: `ROLE_USER` and `ROLE_ADMIN`.

| Endpoint | ROLE_USER | ROLE_ADMIN |
|---|---|---|
| `POST /api/v1/suppliers/add` | 403 Forbidden | 201 Created |
| `PUT /api/v1/suppliers/update/{id}` | 403 Forbidden | 200 OK |
| `GET /api/v1/suppliers/{id}` | 200 OK | 200 OK |
| `DELETE /api/v1/suppliers/delete/{id}` | 403 Forbidden | 200 OK |

### Testing role behaviour

**Step 1 — Create a USER account and log in:**
```bash
curl -X POST http://localhost:8081/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","email":"user@example.com","password":"password123"}'
```
Save the token → `USER_TOKEN`

**Step 2 — Create an ADMIN account and log in:**
```bash
curl -X POST http://localhost:8081/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testadmin","email":"admin@example.com","password":"password123","role":"ROLE_ADMIN"}'
```
Save the token → `ADMIN_TOKEN`

**Step 3 — Try adding a supplier as USER (expect 403):**
```bash
curl -X POST http://localhost:8081/api/v1/suppliers/add \
  -H "Authorization: Bearer $USER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Acme","email":"acme@example.com","phone":"+1234567890","address":"123 Main St","contactPerson":"Jane"}'
```

**Step 4 — Add the same supplier as ADMIN (expect 201):**
```bash
curl -X POST http://localhost:8081/api/v1/suppliers/add \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Acme","email":"acme@example.com","phone":"+1234567890","address":"123 Main St","contactPerson":"Jane"}'
```

**Step 5 — Retrieve the supplier as USER (expect 200):**
```bash
curl -X GET http://localhost:8081/api/v1/suppliers/1 \
  -H "Authorization: Bearer $USER_TOKEN"
```

**`403 Forbidden` response:**
```json
{
  "success": false,
  "message": "Access denied: you do not have permission to perform this action",
  "data": null,
  "timestamp": "2026-05-06T13:00:00Z"
}
```

---

## Supplier Endpoints — Request & Response Examples

### POST `/api/v1/suppliers/add` — Add a supplier

**Request:**
```bash
curl -X POST http://localhost:8081/api/v1/suppliers/add \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Acme Corp",
    "email": "acme@example.com",
    "phone": "+1234567890",
    "address": "123 Main Street, New York, NY",
    "contactPerson": "Jane Smith"
  }'
```

**Response `201 Created`:**
```json
{
  "success": true,
  "message": "Supplier created successfully",
  "data": {
    "id": 1,
    "name": "Acme Corp",
    "email": "acme@example.com",
    "phone": "+1234567890",
    "address": "123 Main Street, New York, NY",
    "contactPerson": "Jane Smith",
    "createdAt": "2026-05-06T13:00:00Z",
    "updatedAt": "2026-05-06T13:00:00Z"
  },
  "timestamp": "2026-05-06T13:00:00Z"
}
```

**Duplicate email `409 Conflict`:**
```json
{
  "success": false,
  "message": "Email 'acme@example.com' is already registered to another supplier",
  "data": null,
  "timestamp": "2026-05-06T13:00:00Z"
}
```

---

### PUT `/api/v1/suppliers/update/{id}` — Update a supplier

**Request:**
```bash
curl -X PUT http://localhost:8081/api/v1/suppliers/update/1 \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Acme Corporation",
    "email": "acme-new@example.com",
    "phone": "+9876543210",
    "address": "456 New Avenue, Boston, MA",
    "contactPerson": "John Smith"
  }'
```

**Response `200 OK`:**
```json
{
  "success": true,
  "message": "Supplier updated successfully",
  "data": {
    "id": 1,
    "name": "Acme Corporation",
    "email": "acme-new@example.com",
    "phone": "+9876543210",
    "address": "456 New Avenue, Boston, MA",
    "contactPerson": "John Smith",
    "createdAt": "2026-05-06T13:00:00Z",
    "updatedAt": "2026-05-06T13:05:00Z"
  },
  "timestamp": "2026-05-06T13:05:00Z"
}
```

**Not found `404`:**
```json
{
  "success": false,
  "message": "Supplier not found with id: 99",
  "data": null,
  "timestamp": "2026-05-06T13:05:00Z"
}
```

---

### GET `/api/v1/suppliers/{id}` — Get a supplier

**Request:**
```bash
curl -X GET http://localhost:8081/api/v1/suppliers/1 \
  -H "Authorization: Bearer $USER_TOKEN"
```

**Response `200 OK`:**
```json
{
  "success": true,
  "message": "Supplier retrieved successfully",
  "data": {
    "id": 1,
    "name": "Acme Corporation",
    "email": "acme-new@example.com",
    "phone": "+9876543210",
    "address": "456 New Avenue, Boston, MA",
    "contactPerson": "John Smith",
    "createdAt": "2026-05-06T13:00:00Z",
    "updatedAt": "2026-05-06T13:05:00Z"
  },
  "timestamp": "2026-05-06T13:10:00Z"
}
```

---

### DELETE `/api/v1/suppliers/delete/{id}` — Delete a supplier

**Request:**
```bash
curl -X DELETE http://localhost:8081/api/v1/suppliers/delete/1 \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Response `200 OK`:**
```json
{
  "success": true,
  "message": "Supplier deleted successfully",
  "data": null,
  "timestamp": "2026-05-06T13:15:00Z"
}
```

---

## Kafka Events

Every supplier operation publishes a JSON event to the `supplier-events` topic. The consumer logs every received event to the application console.

### Event payload structure

```json
{
  "eventType": "SUPPLIER_CREATED",
  "supplierId": 1,
  "supplierName": "Acme Corp",
  "supplierEmail": "acme@example.com",
  "timestamp": "2026-05-06T13:00:00Z"
}
```

### Event types

| Operation | Event Type |
|---|---|
| Add supplier | `SUPPLIER_CREATED` |
| Update supplier | `SUPPLIER_UPDATED` |
| Get supplier | `SUPPLIER_RETRIEVED` |
| Delete supplier | `SUPPLIER_DELETED` |

> Kafka failures (e.g., broker unavailable) are logged as errors but do **not** affect the API response — supplier operations succeed regardless.

---

## Verifying Kafka (Producer & Consumer)

### 1. Start Kafka via Docker

```bash
docker-compose up -d zookeeper kafka
```

Wait ~15 seconds, then confirm both containers are healthy:

```bash
docker-compose ps
```

Both `supplier_zookeeper` and `supplier_kafka` should show `Up (healthy)`.

### 2. Watch messages in real-time (verify producer)

Open a terminal and start a console consumer. Every event your app publishes will appear here immediately:

```bash
docker exec -it supplier_kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic supplier-events \
  --from-beginning
```

Now call any supplier endpoint. You should see the event JSON appear:

```json
{"eventType":"SUPPLIER_CREATED","supplierId":1,"supplierName":"Acme Corp","supplierEmail":"acme@example.com","timestamp":"2026-05-06T13:00:00Z"}
```

### 3. Verify the consumer/listener in app logs

When the app starts and connects to Kafka you should see:

```
INFO  KafkaMessageListenerContainer - partitions assigned: [supplier-events-0, supplier-events-1, supplier-events-2]
```

After each supplier operation the consumer logs:

```
INFO  SupplierKafkaConsumer - Received Kafka event: type=SUPPLIER_CREATED, supplierId=1
```

### 4. Check consumer group lag

Lag shows how many messages the consumer is behind. A value of `0` means all messages have been processed.

```bash
docker exec -it supplier_kafka kafka-consumer-groups \
  --bootstrap-server localhost:9092 \
  --describe \
  --group supplier-group
```

Expected output (healthy):

```
GROUP           TOPIC            PARTITION  CURRENT-OFFSET  LOG-END-OFFSET  LAG
supplier-group  supplier-events  0          5               5               0
supplier-group  supplier-events  1          3               3               0
supplier-group  supplier-events  2          2               2               0
```

### 5. List topics and inspect partitions

```bash
# List all topics
docker exec -it supplier_kafka kafka-topics \
  --bootstrap-server localhost:9092 \
  --list

# Describe the supplier-events topic
docker exec -it supplier_kafka kafka-topics \
  --bootstrap-server localhost:9092 \
  --describe \
  --topic supplier-events
```

---

## Swagger UI

After starting the app, open the interactive API docs in your browser:

```
http://localhost:8081/swagger-ui.html
```

**How to authenticate in Swagger:**

1. Call `POST /api/v1/auth/register` or `POST /api/v1/auth/login`
2. Copy the `token` value from the response
3. Click the **Authorize** button (top right)
4. Enter `Bearer <your-token>` and click **Authorize**
5. All protected endpoints are now unlocked — click **Try it out** on any endpoint

---

## Environment Variables Reference

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/supplier_db` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `ALPHONSE@0785150344` | Database password |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker address |
| `JWT_SECRET` | `s3cr3t-supplier-mgmt-jwt-key-must-be-32-chars-min!` | JWT signing secret — **change in production** |
| `JWT_EXPIRATION` | `86400000` | Token expiry in milliseconds (24 hours) |

---

## Common Error Responses

| HTTP Status | Meaning | When it occurs |
|---|---|---|
| `400 Bad Request` | Validation failed | Missing or invalid request fields |
| `401 Unauthorized` | No token / invalid token | Missing, expired, or malformed JWT |
| `403 Forbidden` | Insufficient role | `ROLE_USER` attempting an admin-only action |
| `404 Not Found` | Resource not found | Supplier ID does not exist |
| `409 Conflict` | Duplicate entry | Username, email already registered |
| `500 Internal Server Error` | Unexpected error | Unhandled server-side exception |