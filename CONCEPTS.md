# Shramii Backend – Technical Concepts

## 1. Authentication vs Authorization

- **Authentication** verifies who a user is.
- **Authorization** checks what an authenticated user is allowed to do.

In Shramii, users log in using email and password. After successful authentication, the backend generates a JWT token. Authorization is handled using roles such as ADMIN, AGENT, and CUSTOMER.

## 2. JWT and Frontend Storage Risks

JWT (JSON Web Token) is used to securely transfer user identity and claims between the frontend and backend.

In Shramii:
- The user logs in and receives a JWT.
- The frontend sends the token in the `Authorization: Bearer <token>` header.
- The backend validates the token before allowing access to protected APIs.
- Expired or invalid tokens are rejected.

**Storage risks:**
- Local Storage can be accessed by JavaScript, so an XSS attack may steal tokens.
- Cookies without proper security settings can also be vulnerable.
- Tokens should be transmitted over HTTPS in production.
- Short token expiry and secure storage practices reduce risk.

## 3. WebSocket vs Polling

**Polling:** The client repeatedly sends HTTP requests to check whether new data is available.

**WebSocket:** Creates a persistent connection that allows both client and server to exchange messages in real time.

Shramii uses WebSocket for live delivery tracking:
- An agent sends location updates to `/app/location`.
- The backend publishes updates to `/topic/order/{id}`.
- The customer subscribed to that order receives updates immediately.

WebSocket reduces repeated HTTP requests and is suitable for real-time tracking.

## 4. SQL vs MongoDB vs SQLite

| Database | Type | Use |
|---|---|---|
| PostgreSQL | Relational SQL | Users, orders and payments |
| MongoDB | NoSQL document database | Delivery location history |
| SQLite | Lightweight relational database | Can be used for lightweight local testing |

**Why PostgreSQL?**
It provides relationships, transactions, constraints and structured data management.

**Why MongoDB?**
It stores flexible location documents and supports TTL indexes to automatically expire old location records.

**Why SQLite?**
It is lightweight and does not require a separate database server.

## 5. Payment Authenticity and Webhook Security

A payment success response from the frontend cannot be trusted by itself.

The backend must verify payment authenticity using the payment provider's signature or webhook verification mechanism.

Important security practices:
- Verify payment signatures on the backend.
- Never trust an amount or payment status sent only by the frontend.
- Store payment transaction IDs.
- Prevent duplicate webhook processing using idempotency.
- Keep payment API secrets in environment variables.

## 6. Three Important Security Risks

1. **Broken Access Control:** A customer accesses another customer's order. Shramii checks order ownership before returning customer-specific data.
2. **Weak Password Security:** Plain-text passwords can be exposed. Shramii uses BCrypt password hashing.
3. **Token Theft or Misuse:** A stolen JWT can be misused. Token validation, expiration and HTTPS help reduce this risk.

## 7. Microservices – Advantages and Disadvantages

**Advantages:**
- Services can be developed and deployed independently.
- Individual services can scale separately.
- Different services can use different technologies.
- Failures can sometimes be isolated.

**Disadvantages:**
- More complex communication between services.
- Distributed debugging is difficult.
- Deployment and monitoring become more complicated.
- Data consistency across services requires additional planning.

Shramii is currently implemented as a Spring Boot backend rather than a full microservices architecture.

## 8. Three AWS Services

1. **Amazon EC2:** Provides virtual servers for hosting backend applications.
2. **Amazon RDS:** Provides managed relational databases such as PostgreSQL and MySQL.
3. **Amazon S3:** Provides object storage for files, images and documents.

## 9. Unit Testing vs Integration Testing

**Unit Testing:** Tests a small part of the application independently, usually by mocking dependencies.

**Integration Testing:** Tests how multiple application components work together.

Shramii uses JUnit and Mockito to test authentication and authorization behaviour. Examples include successful login, failed login and access denied for an unauthorized role.

## 10. N+1 Query Problem

The N+1 problem occurs when the application executes:
- One query to fetch a list of records.
- Additional queries for related data for every record.

For example, fetching 10 orders and then separately fetching customer and agent details for each order can generate unnecessary database queries.

Shramii uses JPA `@EntityGraph` to fetch related customer and agent entities along with the order query, reducing unnecessary lazy-loading queries.

## 11. AI-Generated Code

AI tools can help with code generation, debugging, documentation and understanding technical concepts.

However, AI-generated code should never be accepted without review.

In Shramii, AI assistance was used for implementation guidance, debugging, test development and documentation. Generated code was reviewed, adapted to the project, and tested using Maven and Postman.

Developers remain responsible for security, correctness, testing and maintainability.