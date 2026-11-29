# FreshCart Logistics – Spring Boot microservices

Java 17 · Spring Boot 3.3.5 · Spring Cloud 2023.0.3 · PostgreSQL · JWT (jjwt 0.12.6)

## Architecture

| Module | Port | Database | Role |
|---|---|---|---|
| discovery-server | 8761 | – | Netflix Eureka registry |
| api-gateway | 8080 | – | Single entry point, routes by `lb://service-name`, validates JWT |
| user-service | 8081 | freshcart_user | Register / login (issues JWT), user profiles |
| product-service | 8082 | freshcart_product | Product catalogue CRUD (perishable flag, shelf life) |
| inventory-service | 8083 | freshcart_inventory | Stock per dark store, reserve/release, low-stock, expiry |
| cart-service | 8084 | freshcart_cart | Per-user cart (calls product-service for price) |
| order-service | 8085 | freshcart_order | Order workflow, cancel, status (calls cart + inventory + notification) |
| notification-service | 8086 | freshcart_notification | Stores/logs order notifications |

Security: JWT is issued only by user-service. The gateway rejects requests without a valid token
(except `/api/auth/**`), and every service validates the token again (same `jwt.secret`).
Roles: `CUSTOMER`, `ADMIN`. Write operations on products/inventory and admin reports need ADMIN.
`/internal/**` endpoints (stock reserve/release, notification create) are NOT routed by the gateway.

Order flow: read cart -> reserve stock (row locks, all-or-nothing) -> save order -> clear cart -> notify.
If saving the order fails after reserving, stock is released (compensation). Cancelling releases stock too.

## 1. Databases (pgAdmin)
Open `database/create-databases.sql` in pgAdmin Query Tool and run each `CREATE DATABASE` line one at a time
(or create them via right-click > Create > Database). Tables are created automatically on first start.
User `postgres`, host `localhost:5432`. The password is read from env var `DB_PASSWORD`
and falls back to the value in each `application.yml`.

## 2. Import into Spring Tool Suite 4
`File > Import > Maven > Existing Maven Projects` > choose the `freshcart-logistics` folder > select all 8 projects > Finish.
Use JDK 17+ (Window > Preferences > Java > Installed JREs). If needed: right-click project > Maven > Update Project.

## 3. Start order (Boot Dashboard or right-click > Run As > Spring Boot App)
1. discovery-server -> http://localhost:8761
2. user-service, product-service, inventory-service, cart-service, order-service, notification-service (any order)
3. api-gateway (last)

All services should appear in the Eureka dashboard.

## 4. Postman
Import `postman/FreshCart-Logistics.postman_collection.json`. Base URL is `http://localhost:8080` (gateway).
Run in this order: Register customer -> Login customer -> Login admin -> Cart: add items -> Orders: place order.
Demo data: admin `admin@freshcart.com` / `Admin@123`; 5 seeded products (ids 1-5) with 100 units each in store `DS-001`.

## 5. Load balancing demo
Start a second copy of a service on another port: Run Configurations > (product-service) > Arguments > VM arguments:
`-Dserver.port=8092`. Eureka then lists two instances of PRODUCT-SERVICE and both the gateway and
`RestTemplate` calls (cart -> product) round-robin between them (see each console's logs).

## 6. Tests
Unit + integration tests use an in-memory H2 database (profile `test`, Eureka disabled), so no PostgreSQL is needed:
run `mvn test` inside a service folder, or right-click a service > Run As > JUnit Test.
- user-service: JwtServiceTest (unit), AuthIntegrationTest
- product-service: ProductApiIntegrationTest
- inventory-service: InventoryServiceTest (reserve/release/expiry/low-stock)
- cart-service: CartApiIntegrationTest (product-service mocked)
- order-service: OrderServiceTest (Mockito, incl. compensation)
- notification-service: NotificationApiIntegrationTest

## Security notes
The JWT secret and admin password here are demo values. Before any real deployment, move them to environment
variables / a secrets store and rotate them.
