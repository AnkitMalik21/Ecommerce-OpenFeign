# ShopSync: E-Commerce Microservices Project Notes (OpenFeign Edition)

This document provides complete details on the architecture, setup, code flow, and testing procedures for the **ShopSync E-Commerce Microservices System**.

---

## 🏗️ 1. Architecture Overview

ShopSync is built using a **Spring Cloud** microservices architecture with a **Shared Database**, a **Gateway-Authenticated JWT** security model, and **OpenFeign** for service-to-service communication.

```mermaid
graph TD
    Client[Client / Postman] -->|1. Request with Bearer Token| Gateway[API Gateway :8080]
    
    Gateway -->|2. Validates JWT via Secret Key| Gateway
    Gateway -->|3. Extracts username & role| Gateway
    
    Gateway -->|4. Appends headers & forwards| Downstream{Service Router}
    
    Eureka[Eureka Server :8761] <-->|Discovery| Gateway
    Eureka <-->|Registration| AuthService
    Eureka <-->|Registration| ProductService
    Eureka <-->|Registration| OrderService

    Downstream -->|X-User-Name, X-User-Roles| AuthService[Auth Service :8081]
    Downstream -->|X-User-Name, X-User-Roles| ProductService[Product Service :8082]
    Downstream -->|X-User-Name, X-User-Roles| OrderService[Order Service :8083]

    OrderService -->|5. Declarative OpenFeign Request| ProductService
    
    subgraph OpenFeign Header Propagation
        OrderService -.->|Copies thread headers| FeignInterceptor[Feign Request Interceptor]
        FeignInterceptor -->|Injects headers X-User-Name, X-User-Roles| ProductService
    end

    AuthService -->|Tables: users| DB[(Local PostgreSQL: ecommerce_db)]
    ProductService -->|Tables: products| DB
    OrderService -->|Tables: orders| DB
```

### 🛰️ Service Port Mapping

| Service Name | Port | Database | Purpose |
| :--- | :--- | :--- | :--- |
| **`eureka-server`** | `8761` | None | Service Discovery & Registry |
| **`api-gateway`** | `8080` | None | API Entry Point, Router & JWT Validator |
| **`auth-service`** | `8081` | `ecommerce_db` | User Registration, Login & JWT Issuer |
| **`product-service`** | `8082` | `ecommerce_db` | Product Catalog & Inventory Stock Audits |
| **`order-service`** | `8083` | `ecommerce_db` | Order Placement (Invokes OpenFeign) |

---

## 🔗 2. OpenFeign & Header Propagation Interceptor

### OpenFeign declarative client (`ProductFeignClient`):
Rather than writing verbose HTTP client templates (`WebClient`), OpenFeign allows us to define standard interfaces that mimic Spring MVC controllers. Spring dynamically generates the implementation at runtime.

### Automatic Header Propagation (`FeignConfig`):
Because OpenFeign calls run in separate client threads, downstream services (like `product-service`) would reject requests because they are missing the gateway-injected headers (`X-User-Name`, `X-User-Roles`).

To solve this, we register a **Feign Request Interceptor** in `order-service`. This interceptor:
1. Catches every outgoing Feign HTTP request.
2. Reads the `X-User-Name` and `X-User-Roles` from the current thread's HTTP request attributes.
3. Automatically copies and injects them as headers into the outgoing Feign request.

This ensures full security context propagation throughout our entire microservices ecosystem.

---

## 🗄️ 3. Database Schema

All microservices connect to a single local PostgreSQL database named `ecommerce_db` on port `5432`. Spring Boot automatically creates these tables using `spring.jpa.hibernate.ddl-auto: update`:

### `users` Table (Managed by `auth-service`)
* `id` (Primary Key, Serial)
* `username` (VARCHAR, Unique, Not Null)
* `password` (VARCHAR, Not Null - BCrypt hashed)
* `role` (VARCHAR, Not Null - e.g., `ROLE_CUSTOMER`, `ROLE_ADMIN`)

### `products` Table (Managed by `product-service`)
* `id` (Primary Key, Serial)
* `name` (VARCHAR, Not Null)
* `price` (DOUBLE PRECISION, Not Null)
* `stock` (INTEGER, Not Null)

### `orders` Table (Managed by `order-service`)
* `id` (Primary Key, Serial)
* `username` (VARCHAR, Not Null - tracks who placed the order)
* `product_id` (BIGINT, Not Null)
* `product_name` (VARCHAR, Not Null)
* `quantity` (INTEGER, Not Null)
* `total_cost` (DOUBLE PRECISION, Not Null)

---

## 🚀 4. Local Setup Guide

### Step 1: Create the Database
Open your pgAdmin or PostgreSQL terminal (`psql`) and run:
```sql
CREATE DATABASE ecommerce_db;
```

### Step 2: Configure Credentials (Optional)
If your local PostgreSQL username/password is different from the default (`postgres` / `Malik@1`), edit the credentials in the database settings of all three service `application.yml` files.

### Step 3: Run the Services
Import the project into your IDE (IntelliJ IDEA or Eclipse/STS) as a Maven project. Run each application class as a Java Application in this order:
1. **`EurekaServerApplication`** (port 8761)
2. **`ApiGatewayApplication`** (port 8080)
3. **`AuthServiceApplication`** (port 8081)
4. **`ProductServiceApplication`** (port 8082)
5. **`OrderServiceApplication`** (port 8083)

Verify all services register successfully at: [http://localhost:8761](http://localhost:8761)

---

## 🧪 5. Testing & API Walkthrough

Use Postman or Curl to test the workflow. **All requests should go through the API Gateway (port 8080).**

### 1. User Registration (Admin)
* **POST** `http://localhost:8080/auth/register`
* **JSON Body:**
```json
{
  "username": "shop_admin",
  "password": "AdminPassword123",
  "role": "ADMIN"
}
```

### 2. User Login (Admin)
* **POST** `http://localhost:8080/auth/login`
* **JSON Body:**
```json
{
  "username": "shop_admin",
  "password": "AdminPassword123"
}
```
*Save the returned token.*

### 3. Add a Product (Requires Admin Token)
* **POST** `http://localhost:8080/api/products`
* **Header:** `Authorization: Bearer <ADMIN_TOKEN>`
* **JSON Body:**
```json
{
  "name": "Sony WH-1000XM5 Headphones",
  "price": 349.99,
  "stock": 50
}
```
* **Response:** Returns the saved product details with `id` (e.g. `1`).

### 4. User Registration (Customer)
* **POST** `http://localhost:8080/auth/register`
* **JSON Body:**
```json
{
  "username": "alice",
  "password": "CustomerPassword123",
  "role": "CUSTOMER"
}
```

### 5. User Login (Customer)
* **POST** `http://localhost:8080/auth/login`
* **JSON Body:**
```json
{
  "username": "alice",
  "password": "CustomerPassword123"
}
```
*Save the customer token.*

### 6. Place an Order (Requires Customer Token)
Place an order. The `order-service` calls `product-service` via OpenFeign (passing the user details via the Feign Request Interceptor) to check the product and automatically deduct its stock:
* **POST** `http://localhost:8080/api/orders`
* **Header:** `Authorization: Bearer <CUSTOMER_TOKEN>`
* **JSON Body:**
```json
{
  "productId": 1,
  "quantity": 2
}
```
* **Response:**
```json
{
  "id": 1,
  "username": "alice",
  "productId": 1,
  "productName": "Sony WH-1000XM5 Headphones",
  "quantity": 2,
  "totalCost": 699.98
}
```

### 7. Verify Product Stock Deduction
Query the product to verify the remaining stock has decreased from `50` to `48`:
* **GET** `http://localhost:8080/api/products/1`
* **Header:** `Authorization: Bearer <CUSTOMER_TOKEN>`
* **Response:** Check the `"stock"` value!
