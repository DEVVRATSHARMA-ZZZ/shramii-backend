# Shramii Backend – Database and Performance Optimizations

## 1. Database Indexing

**Problem:**

As the number of orders increases, searching orders using customer and agent IDs can become slower.

**Optimization:**

Added database indexes on:

- `customer_id`
- `agent_id`

These indexes help PostgreSQL locate related orders more efficiently.

**Implementation:**

Used JPA `@Index` annotations in the Order entity.

**Expected Benefit:**

Faster filtering of orders by customer and assigned agent, especially as the table grows.

## 2. Pagination

**Problem:**

Fetching all orders in a single request can consume more memory and increase response time when the database contains many records.

**Optimization:**

Implemented pagination using Spring Data JPA.

- Default page: 0
- Default page size: 10
- Maximum page size: 100

**Implementation:**

Used `Pageable`, `PageRequest` and `Page` in the order APIs.

**Expected Benefit:**

Only a limited number of records are retrieved per request, reducing unnecessary data transfer and memory usage.

## 3. Preventing the N+1 Query Problem

**Problem:**

Orders contain related customer and agent information. Lazy loading can cause additional SQL queries when these relationships are accessed for every order.

**Optimization:**

Used JPA `@EntityGraph` to fetch customer and agent relationships along with order queries.

**Implementation:**

Applied the JPA EntityGraph annotation with `customer` and `agent` as its attribute paths to relevant repository methods.

**Expected Benefit:**

Reduces unnecessary additional database queries when converting orders into response DTOs by fetching related entities as part of the relevant order query.

## 4. Performance Measurement (Before vs After)

### 4.1 Database Indexing Benchmark

A PostgreSQL benchmark was performed using 10,001 orders, including temporary test records.

**Query tested:**

```sql
SELECT id
FROM orders
WHERE customer_id = 1;
```

**Before – Index scans disabled:**

- Query plan: Sequential Scan
- Rows returned: 5,001
- Rows removed by filter: 5,000
- Execution time: 1.915 ms
- Planning time: 0.216 ms

**After – Normal index settings:**

- Query plan: Bitmap Heap Scan
- Index used: `idx_orders_customer_id`
- Rows returned: 5,001
- Execution time: 1.354 ms
- Planning time: 0.235 ms

**Observed Result:**

Execution time decreased by 0.561 ms (approximately 29.3%) in this benchmark run.

PostgreSQL used the customer ID index through a Bitmap Index Scan.

**Important Limitation:**

This result represents a single local benchmark run on 10,001 rows, with 5,001 matching records. The comparison was performed by disabling index scans before restoring normal PostgreSQL planner settings. It is not a guarantee of the same improvement on larger or production datasets.

Results can vary depending on caching, database load and data distribution.

### 4.2 N+1 Query Prevention

The N+1 optimization is implemented using JPA EntityGraph.

It is applied to relevant order-fetching repository methods to fetch customer and agent relationships along with order records.

This helps avoid additional queries when converting orders into response DTOs.

**Measurement Status:**

Implementation verified through repository inspection. A controlled before-and-after SQL query-count benchmark has not yet been performed.

### 4.3 Pagination Verification

Pagination was verified through Postman.

| Test | Result |
|---|---|
| First page (`page=0&size=5`) | Passed |
| Second page (`page=1&size=5`) | Passed; empty content as expected |
| Oversized request (`size=500`) | Capped at 100 |

Pagination limits unnecessary data retrieval by returning a controlled number of records per request.

## 5. Conclusion

The Shramii backend implements three database optimization techniques:

1. Database indexing for efficient customer and agent order lookups.
2. Pagination to control the amount of data retrieved per request.
3. JPA EntityGraph to reduce unnecessary queries caused by lazy loading.

The indexing benchmark demonstrated an approximately 29.3% lower execution time in one local test run. Pagination was verified through API testing, while N+1 prevention was verified through repository implementation.

Further controlled benchmarking can be performed to measure query counts and performance under larger workloads.