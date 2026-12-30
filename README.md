# MyStore — Full Stack E-Commerce Website

An original beginner-friendly learning project with **Java 17, Spring Boot, Spring Data JPA, Spring Security, MySQL, HTML, CSS and vanilla JavaScript**.

## Features
- 68 sample products across five categories, loaded from the database
- Search, category pages and price/name sorting
- Registration and session-based login/logout with BCrypt password hashing and CSRF protection
- Database-backed, per-account cart and wishlist
- Quantity changes, removal, server-calculated totals and form validation
- Demo checkout, order confirmation and persistent order history
- Stock tracking, stock validation and transactional checkout
- Role-protected admin panel: add, edit, archive or restore products
- Responsive design and automated frontend/API tests

**Learning demo:** no real payment gateway, shipping or production deployment. The form validates sample delivery information, but does not store it. Use sample details. Order history saves purchased products, quantities, total, date and demo payment method. Only account name, email and password hash are stored for authentication. Production use would also require HTTPS, rate limiting, monitoring and other hardening.

## 1. Requirements
Install JDK 17 or later, Maven 3.9+, MySQL Server 8 and VS Code / IntelliJ.
Check with `java -version` and `mvn -v`.

## Quick start: without MySQL (local demo)

Open the project folder in VS Code with JDK 17+ and Maven installed:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Open http://localhost:8080 and create a shopper account. The demo uses an embedded H2 database stored in `data/` so accounts, products and orders survive restarts. This is separate from the MySQL mode.

### Enable the admin panel (optional)

Before first start, set a new administrator email and a strong password (12–72 bytes):

```powershell
$env:ADMIN_EMAIL="admin@example.com"
$env:ADMIN_PASSWORD="ChooseYourOwnLongPassword"
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

For MySQL mode use the same environment variables and the MySQL command below. Sign in with the configured administrator account; the **Admin** link appears in the navigation. The admin is created only once in that database. If the email is already a normal shopper account, choose a different email. Admin credentials are not hardcoded. Images can be assigned using bundled filenames (or leave blank); the panel does not upload image files.

## 2. Create the MySQL database
Start MySQL. Open MySQL Workbench and run `database.sql` after setting your own strong database password. It creates the database and a restricted MySQL user. Use a fresh database for this version; it does not migrate the unfinished backend schema. Spring Data JPA creates the required tables at startup, and the 68 sample products are seeded automatically.

## 3. Configure and run (Windows PowerShell)
Open the project folder in VS Code, then use the terminal:

```powershell
$env:MYSQL_URL="jdbc:mysql://localhost:3306/mystore"
$env:MYSQL_USER="mystore"
$env:MYSQL_PASSWORD="YOUR_MYSQL_PASSWORD"
mvn spring-boot:run
```

On macOS/Linux, use:
```bash
export MYSQL_URL="jdbc:mysql://localhost:3306/mystore"
export MYSQL_USER="mystore"
export MYSQL_PASSWORD="YOUR_MYSQL_PASSWORD"
mvn spring-boot:run
```

Open **http://localhost:8080**. Do not open index.html with Live Server; the frontend uses the Spring Boot APIs. Never commit your actual database password. The application uses development schema updates locally; use database migrations for production.

## 4. Test the flow
1. Create a new account and sign in.
2. Browse products, search and sort.
3. Save a wishlist item and add a product to cart.
4. Change the quantity and check the total.
5. Submit checkout with sample delivery details and demo COD or UPI.
6. View your saved order. Sign out and sign back in to see your data.

## 5. Automated tests
```bash
mvn test
node --test tests.js
```
Java integration tests use H2 (MySQL compatibility mode), with isolated test data, and do not require your MySQL server. Node tests check products, page asset links, filtering and API request construction.

## Structure
```
MyStore/
├── index.html, mobile.html, laptop.html, ...  # Frontend pages
├── style.css                               # Common styles
├── script.js                               # Fetch API and UI functions
├── database.sql                            # MySQL setup
├── pom.xml                                 # Maven dependencies
├── src/main/java/com/mystore/
│   ├── MyStoreApplication.java
│   ├── controller/                         # REST endpoints
│   ├── service/                            # Shopping business logic
│   ├── repository/                         # Database access using JPA
│   ├── model/                              # Database entities
│   └── config/                             # Security, admin and product seed
├── src/main/resources/
│   ├── application.properties
│   └── products.json                       # Initial catalog
├── src/test/                               # Spring integration tests
└── tests.js                                # Frontend tests
```

## API routes (examples)
| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/products | List products |
| POST | /api/register | Create account |
| GET | /api/csrf | Fetch CSRF token |
| POST | /api/login | Sign in (form-encoded) |
| GET | /api/me | Account session details |
| POST | /api/logout | Sign out |
| GET | /api/cart | View account cart |
| POST | /api/cart/{id} | Add one product |
| PUT | /api/cart/{id} | Set quantity (0 removes) |
| GET | /api/wishlist | View saved products |
| POST | /api/wishlist/{id} | Toggle saved product |
| POST | /api/orders | Create demo order from cart |
| GET | /api/orders | Account order history |
| GET, POST | /api/admin/products | List/create products (admin only) |
| PUT, DELETE | /api/admin/products/{id} | Update/archive a product (admin only) |

Backend accounts are independent: existing browser localStorage data from the frontend-only version is not imported. The old version remains in the GitHub backup branch. Product photos from the previous repository are retained; items without local photos use a clearly labeled placeholder.
