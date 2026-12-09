# CreatorHub Backend

Spring Boot 4 (Java 21) + MySQL 8 REST API for the CreatorHub frontend.

## Run

1. Start MySQL. The database `creatorhub` is created on first start.
2. Set your MySQL login, then start the API (port 8080):

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-mysql-password"
cd Backend
.\mvnw.cmd spring-boot:run
```

3. Start the frontend in another terminal. Vite forwards `/api` and `/uploads` to the backend:

```powershell
cd Frontend
npm install
npm run dev
```

Optional settings (environment variables): `DB_URL`, `SERVER_PORT`, `UPLOAD_DIR` (default `uploads/`), `BACKEND_URL` (for Vite, default `http://localhost:8080`).

On startup the app creates the root admin if it does not exist: username `admin`, password `admin123` (override with `ADMIN_USERNAME` / `ADMIN_PASSWORD`). It also adds six starting categories to an empty database. There is no demo data. Existing passwords are never overwritten.

## How it works

- **Sign-in:** `POST /api/auth/login` returns a random token. The frontend sends it as `Authorization: Bearer <token>`. The database stores only a SHA-256 hash. Tokens last 12 hours. Passwords use BCrypt.
- **Roles:** `customer`, `creator`, `admin`. Checked on the server with `@PreAuthorize`.
- **Money:** `DECIMAL` columns and `BigDecimal`. Prices always come from the database. Commission is 10%.
- **Files:** preview images are public under `/uploads/images/`. Downloadable files are never served directly. A buyer calls `POST /api/downloads/{productId}` and gets a 5-minute link `/api/files/{ticket}`.
- **Concurrency:** payouts, checkout completion, refunds and coupon limits lock the affected rows, so parallel requests cannot overspend.

## Endpoints (all under `/api`, all need sign-in except login and file tickets)

| Area | Endpoints |
| --- | --- |
| Auth | `POST /auth/login` (`{login, password}`, login is a username or email), `POST /auth/logout`, `GET/PATCH /profile` |
| Catalog | `GET /products`, `GET /products/{id}`, `GET /categories` |
| Reviews | `GET /products/{id}/reviews`, `PUT/DELETE /products/{id}/review` (buyers), `DELETE /reviews/{id}` (admin) |
| Shopping | `POST /checkout`, `POST /checkout/{id}/demo`, `GET /orders`, `GET /library`, `POST /downloads/{productId}`, `GET /files/{ticket}` |
| Refunds | `POST /orders/{id}/refund` (customer), `PATCH /orders/{id}/refund` (admin) |
| Creator | `POST/PATCH/DELETE /products` (multipart), `GET /manage`, `GET /analytics`, `POST/DELETE /coupons`, `POST /payouts` |
| Admin | `PATCH /moderate/{id}`, `PATCH /users/{id}`, `POST/DELETE /categories`, `PATCH /payouts/{id}` |

Errors are always `{"message": "..."}`.
