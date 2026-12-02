# Shramii – Delivery Management Backend

A Spring Boot REST API backend for a delivery management system. It supports role-based access, order management, real-time delivery tracking, Razorpay payment integration and database optimizations.

## Tech Stack

- **Backend:** Java 17, Spring Boot 3.5.16
- **Security:** Spring Security, JWT, BCrypt
- **Databases:** PostgreSQL, MongoDB
- **ORM:** Spring Data JPA, Hibernate
- **Real-time Communication:** WebSocket, STOMP
- **Payment Gateway:** Razorpay (Test Mode)
- **API Documentation:** Swagger / OpenAPI
- **Testing:** JUnit 5, Mockito, Spring Boot Test
- **Build Tool:** Maven

## User Roles

| Role | Permissions |
|---|---|
| ADMIN | View all orders and assign delivery agents |
| AGENT | View assigned orders, update delivery status and share live location |
| CUSTOMER | Create orders, view own orders and track deliveries |

## Implemented Features

- User signup and login using JWT authentication.
- BCrypt password hashing.
- Role-based authorization for ADMIN, AGENT and CUSTOMER.
- Order creation and management.
- Customer ownership checks to prevent unauthorized order access.
- Agent assignment by administrators.
- Order status management.
- Real-time delivery tracking using WebSocket and STOMP.
- MongoDB location history with automatic TTL expiration.
- PostgreSQL persistence using Spring Data JPA.
- Pagination with configurable page size and a maximum limit of 100.
- Database indexes for customer and agent order lookups.
- JPA EntityGraph to reduce unnecessary lazy-loading queries.
- Razorpay test-mode payment order creation.
- Payment signature verification.
- Idempotent handling of repeated successful payment verification requests.
- Centralized exception handling and request validation.
- Automated unit and security tests.

## API Endpoints

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/signup` | Register a customer |
| POST | `/auth/login` | Login and receive JWT |

### Orders

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders` | Create an order |
| GET | `/api/orders/my` | View customer's orders |
| GET | `/api/orders/assigned` | View agent's assigned orders |
| GET | `/api/orders/{orderId}` | View own order |
| GET | `/api/orders` | Admin views all orders |
| PATCH | `/api/orders/{orderId}/assign` | Admin assigns an agent |
| PATCH | `/api/orders/{orderId}/status` | Agent updates order status |

### Payments

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/payments/create/{orderId}` | Create a Razorpay payment order |
| POST | `/api/payments/verify` | Verify payment signature |

Order listing endpoints support pagination using `page` and `size` parameters.

Example:

```http
GET /api/orders/my?page=0&size=5
```

Protected endpoints require a JWT in the Authorization header:

```http
Authorization: Bearer <your-token>
```

## WebSocket Live Tracking

- **WebSocket endpoint:** `/ws`
- **Agent sends location:** `/app/location`
- **Customer subscribes to:** `/topic/order/{orderId}`

The backend validates the connected user's JWT and checks order ownership before allowing customer subscriptions. Agents can share location only for orders assigned to them.

## Database Design

### PostgreSQL

- Stores users, orders and payment records.
- Uses JPA and Hibernate.
- Includes indexes on customer and agent foreign keys.
- Supports paginated order retrieval.
- Stores payment status and Razorpay transaction references.

### MongoDB

- Stores delivery location history.
- Uses a TTL index to automatically expire old location records after 24 hours.

## Local Setup

### Prerequisites

- Java 17
- Maven 3.9+
- PostgreSQL
- MongoDB

### 1. Clone the repository

```bash
git clone https://github.com/DEVVRATSHARMA-ZZZ/shramii-backend.git
cd shramii-backend
```

### 2. Create PostgreSQL database

```sql
CREATE DATABASE shramii_db;
```

### 3. Configure environment variables

Configure the following variables in your environment or IntelliJ Run Configuration:

```env
DB_URL=jdbc:postgresql://localhost:5432/shramii_db
DB_USERNAME=postgres
DB_PASSWORD=your_database_password

JWT_SECRET=your_secure_secret_at_least_32_bytes

MONGODB_URI=mongodb://localhost:27017/shramii

RAZORPAY_KEY_ID=your_razorpay_test_key_id
RAZORPAY_KEY_SECRET=your_razorpay_test_key_secret
```

Do not commit actual database passwords, JWT secrets or Razorpay credentials.

The project includes an `.env.example` file for configuration reference.

Ensure PostgreSQL and MongoDB are running locally.

### 4. Run the application

```bash
mvn spring-boot:run
```

The backend starts at:

`http://localhost:8080`

### 5. Swagger API Documentation

After starting the application, access:

`http://localhost:8080/swagger-ui/index.html`

## Running Tests

Run all tests using:

```bash
mvn clean test
```

The project uses H2 as an in-memory database for tests, keeping test database configuration separate from the main PostgreSQL configuration.

**Latest test result:**

- Tests run: 8
- Failures: 0
- Errors: 0
- Skipped: 0
- Build: SUCCESS

Tests cover authentication, invalid credentials, application context loading, role-based access restrictions and payment verification scenarios.

## Database and Performance Optimizations

The project includes three main database optimizations:

1. **Database Indexing:** Indexes on `customer_id` and `agent_id` for order lookups.
2. **Pagination:** Limits the number of records retrieved per request.
3. **N+1 Query Prevention:** Uses JPA `@EntityGraph` to fetch customer and agent relationships with relevant order queries.

### Measured Indexing Benchmark

A local PostgreSQL benchmark was performed using 10,001 orders.

| Measurement | Without index scans | Normal index settings |
|---|---:|---:|
| Query plan | Sequential Scan | Bitmap Heap Scan |
| Execution time | 1.915 ms | 1.354 ms |
| Rows returned | 5,001 | 5,001 |

The observed execution time decreased by approximately 29.3% in this benchmark run.

This is a local test result, not a guaranteed production performance improvement. Actual results depend on data distribution, database load and caching.

The N+1 optimization has been implemented through repository-level `@EntityGraph` configuration. A separate before-and-after SQL query-count benchmark has not yet been performed.

See `OPTIMIZATION.md` for implementation and measurement details.

## Security

- Passwords are hashed using BCrypt.
- JWT tokens are validated on protected requests.
- Role-based authorization protects endpoints.
- Customers cannot access other customers' orders.
- Payment operations are restricted to the order owner.
- Payment signatures are verified before marking payments as successful.
- WebSocket connections and subscriptions are authenticated and authorized.
- Secrets are configured through environment variables.

## Payment Integration

The project integrates Razorpay in Test Mode.

Implemented functionality:

- Creating Razorpay payment orders for customer orders.
- Converting order amounts from INR to paise.
- Returning Razorpay order details to the client.
- Verifying payment signatures using the Razorpay Java SDK.
- Rejecting invalid payment signatures.
- Preventing duplicate successful payment verification.
- Restricting payment operations to the customer who owns the order.

**Testing status:**

- Razorpay test-mode order creation: tested successfully.
- Invalid payment signature rejection: tested successfully.
- Payment verification scenarios: covered by automated tests.
- Successful end-to-end Razorpay Checkout transaction: not yet demonstrated.
- Webhook integration: not implemented.

## Live Location Tracking – Local Testing

Shramii supports real-time delivery location tracking using WebSocket and STOMP.

1. Start the Spring Boot application.
2. Open the local test page:

   `http://localhost:8080/ws-test.html`

3. Log in as an agent and connect using the JWT token.
4. Log in as a customer and connect using the JWT token.
5. Subscribe the customer to the relevant order.
6. Send location coordinates from the agent side.
7. Verify that the customer's page receives live location updates.

### Features

- JWT-authenticated WebSocket connections.
- Agent assignment validation before sharing location.
- Customer order ownership validation before subscription.
- Location history stored in MongoDB.
- Automatic expiration of old location records using a TTL index.

**Note:** The test page is available locally while the Spring Boot application is running. It is not a publicly hosted webpage.

## Documentation

- `CONCEPTS.md` – Technical concepts used in the project.
- `OPTIMIZATION.md` – Database and performance optimizations.
- `.env.example` – Example environment configuration.

## AI Usage

AI tools were used for implementation guidance, debugging, test development and documentation. Generated code was reviewed, adapted and tested during development.

## Project Status

Core authentication, order management, role-based access, PostgreSQL and MongoDB integration, WebSocket tracking, Razorpay payment order creation and signature verification, pagination, database indexing and automated tests have been implemented.

A successful end-to-end Razorpay Checkout demonstration and a separate before-and-after SQL query-count benchmark for N+1 prevention remain outstanding.
