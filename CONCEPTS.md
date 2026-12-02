# Shramii Backend – Technical Concepts

## 1. Authentication vs Authorization

- **Authentication** verifies who a user is.
- **Authorization** checks what an authenticated user is allowed to do.

In Shramii, users log in using email and password. After successful authentication, the backend generates a JWT token.

Authorization is handled using roles such as ADMIN, AGENT and CUSTOMER.

For example:
- ADMIN can view all orders and assign delivery agents.
- AGENT can view assigned orders and update delivery status.
- CUSTOMER can create orders and view their own orders.

## 2. JWT and Frontend Storage Risks

JWT (JSON Web Token) is used to securely transfer user identity and claims between the frontend and backend.

In Shramii:
- The user logs in and receives a JWT.
- The frontend sends the token in the `Authorization: Bearer <token>` header.
- A JWT authentication filter validates the token on protected requests.
- Expired or invalid tokens are rejected.
- Spring Security uses the authenticated user's identity and roles to authorize requests.

**Storage Risks:**

- Local Storage can be accessed by JavaScript, so an XSS attack may steal tokens.
- Cookies without proper security settings can also be vulnerable.
- Tokens should be transmitted over HTTPS in production.
- Short token expiry and secure storage practices reduce risk.

## 3. WebSocket vs Polling

**Polling:** The client repeatedly sends HTTP requests to check whether new data is available.

**WebSocket:** Creates a persistent connection that allows both client and server to exchange messages in real time.

Shramii uses WebSocket with STOMP for live delivery tracking:

- WebSocket endpoint: `/ws`
- An agent sends location updates to `/app/location`.
- The backend publishes updates to `/topic/order/{orderId}`.
- The customer subscribed to that order receives updates immediately.

The backend validates JWT authentication and checks whether the agent is assigned to the order before accepting location updates. It also verifies customer ownership before allowing subscriptions.

WebSocket reduces repeated HTTP requests and is suitable for real-time tracking.

## 4. PostgreSQL vs MongoDB

| Database | Type | Use in Shramii |
|---|---|---|
| PostgreSQL | Relational SQL database | Users, orders and payments |
| MongoDB | NoSQL document database | Delivery location history |

**Why PostgreSQL?**

- Supports relationships between tables.
- Provides transactions and data constraints.
- Suitable for structured data such as users, orders and payments.
- Supports indexing and efficient querying.

**Why MongoDB?**

- Stores flexible document-based data.
- Suitable for delivery location history.
- Supports TTL indexes to automatically expire old location records.

Shramii uses both databases for different types of application data.

## 5. Spring Boot, Spring Security and REST APIs

**Spring Boot:**

Spring Boot simplifies Java application development by providing auto-configuration, starter dependencies and embedded server support.

**REST APIs:**

REST APIs allow the frontend and backend to communicate using HTTP methods.

Common methods used in Shramii include:

- `POST` – Create users, orders and payment requests.
- `GET` – Retrieve orders and other information.
- `PATCH` – Update order assignment and delivery status.

**Spring Security:**

Spring Security protects application endpoints using authentication and authorization.

Shramii uses JWT-based authentication, BCrypt password hashing and role-based access control.

## 6. JPA and Hibernate

**JPA (Java Persistence API):**

JPA is a Java specification for managing relational database operations using Java objects.

**Hibernate:**

Hibernate is an implementation of JPA that handles object-relational mapping between Java entities and database tables.

In Shramii:
- Entities represent database tables.
- Repositories provide database operations.
- Relationships connect users, orders and payments.
- Hibernate manages SQL generation and entity persistence.

This reduces the need to write repetitive SQL queries manually.

## 7. Payment Authenticity and Idempotency

A payment success response from the frontend cannot be trusted by itself.

The backend must verify payment authenticity before marking an order payment as successful.

Shramii uses Razorpay Test Mode.

Implemented payment functionality:

- Creates Razorpay payment orders.
- Converts order amounts from INR into paise.
- Verifies payment signatures on the backend using the Razorpay Java SDK.
- Stores Razorpay order and payment references.
- Updates payment status only after successful signature verification.
- Restricts payment operations to the customer who owns the order.

**Idempotency:**

Idempotency means processing the same successful operation repeatedly should not create duplicate effects.

Shramii handles repeated successful payment verification requests without marking the same payment as completed again.

**Important Security Practices:**

- Never trust payment status sent only by the frontend.
- Verify payment signatures on the backend.
- Store payment transaction references.
- Keep payment API secrets in environment variables.
- Use HTTPS in production.

**Implementation Limitation:**

Razorpay order creation and invalid-signature rejection have been tested. A successful end-to-end Checkout transaction has not yet been demonstrated. Webhook integration has not been implemented.

## 8. Three Important Security Risks

1. **Broken Access Control:** A customer accesses another customer's order. Shramii checks order ownership before returning customer-specific data.
2. **Weak Password Security:** Plain-text passwords can be exposed. Shramii uses BCrypt password hashing.
3. **Token Theft or Misuse:** A stolen JWT can be misused. Token validation, expiration and HTTPS help reduce risk.

## 9. Microservices – Advantages and Disadvantages

**Advantages:**

- Services can be developed and deployed independently.
- Individual services can scale separately.
- Different services can use different technologies.
- Failures can sometimes be isolated.

**Disadvantages:**

- Communication between services becomes more complex.
- Distributed debugging is difficult.
- Deployment and monitoring become more complicated.
- Data consistency across services requires additional planning.

Shramii is currently implemented as a Spring Boot backend rather than a full microservices architecture.

## 10. Three AWS Services

1. **Amazon EC2:** Provides virtual servers for hosting backend applications.
2. **Amazon RDS:** Provides managed relational databases such as PostgreSQL and MySQL.
3. **Amazon S3:** Provides object storage for files, images and documents.

## 11. Unit Testing vs Integration Testing

**Unit Testing:**

Tests a small part of the application independently, usually by mocking dependencies.

**Integration Testing:**

Tests how multiple application components work together.

Shramii uses JUnit 5 and Mockito for automated testing.

Examples include:

- Successful authentication.
- Failed login with invalid credentials.
- Role-based access restrictions.
- Successful payment signature verification.
- Rejection of invalid payment signatures.
- Prevention of unauthorized payment verification.

The complete Maven test suite passed with 8 tests, 0 failures and 0 errors in the latest reported run.

## 12. N+1 Query Problem

The N+1 problem occurs when the application executes:

- One query to fetch a list of records.
- Additional queries for related data for every record.

For example, fetching 10 orders and then separately fetching customer and agent details for each order can generate unnecessary database queries.

Shramii uses JPA `@EntityGraph` to fetch related customer and agent entities along with relevant order queries, helping reduce unnecessary lazy-loading queries.

A separate before-and-after SQL query-count benchmark has not yet been performed.

## 13. Database Indexing and Pagination

**Database Indexing:**

An index helps the database locate records more efficiently without scanning every row.

Shramii uses indexes on `customer_id` and `agent_id` to improve order lookups.

A local PostgreSQL benchmark showed an approximately 29.3% lower execution time in one test run when comparing a sequential scan with normal index settings.

**Pagination:**

Pagination divides a large result set into smaller pages.

Shramii uses Spring Data JPA components such as `Pageable`, `PageRequest` and `Page`.

- Default page: 0
- Default page size: 10
- Maximum page size: 100

This helps limit unnecessary data retrieval and response sizes.

## 14. MongoDB TTL Index

A TTL (Time To Live) index automatically removes documents after a specified period.

Shramii uses a TTL index on the location history timestamp to automatically expire old delivery location records after 24 hours.

This helps prevent location history from growing indefinitely.

## 15. AI-Generated Code

AI tools can help with code generation, debugging, documentation and understanding technical concepts.

However, AI-generated code should never be accepted without review.

In Shramii, AI assistance was used for implementation guidance, debugging, test development and documentation.

Generated code was reviewed, adapted to the project and tested using Maven and Postman.

Developers remain responsible for security, correctness, testing and maintainability.