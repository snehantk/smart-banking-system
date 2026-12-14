# Smart Banking & Financial Management System (SmartBank)

> **Project Team:** SHRADHA (`3GN24CS139`), SHREYA (`3GN24CS140`), SNEHA (`3GN24CS147`)  
> **Project Guide:** MRS. ASHA

A full-stack academic digital banking and personal financial management web application combining simulated banking operations, personal expense/income tracking, monthly budgeting, savings goals, financial analytics, interactive 3D visuals, and role-based administration.

> **Academic Demonstration Notice:** All banking transactions, accounts, and balances are strictly simulated for academic demonstration. This system does not connect to real banking networks or process real money.

---

## Technology Stack

- **Frontend:** HTML5, CSS3, Vanilla JavaScript, Bootstrap Icons, Three.js (`r128` 3D visuals), Chart.js (`v4.4` interactive charts), jsPDF (`v2.5` PDF report export)
- **Backend:** Java, Spring Boot (`2.7.18`), Spring Security (JWT + BCrypt), Spring Data JPA / Hibernate, Bean Validation
- **Database:** MySQL (`smart_banking_db`) — compatible with MySQL 8.0+ and MariaDB / XAMPP

---

## Project Structure

```text
banking/
├── frontend/
│   ├── index.html          # Landing page with 3D SmartVault & ambient mesh
│   ├── login.html          # Customer & Admin portal login
│   ├── register.html       # New customer registration
│   ├── dashboard.html      # User dashboard with 3D SmartCard & live KPIs
│   ├── accounts.html       # Multi-account view, 3D card preview, support tickets
│   ├── transactions.html   # Simulated deposit, withdraw, atomic transfer & receipts
│   ├── expenses.html       # Income & expense CRUD + spending pattern chart
│   ├── budgets.html        # Monthly category budgets & threshold alerts
│   ├── savings.html        # Savings goals & account-linked contributions
│   ├── reports.html        # Interactive charts, date-range filter, CSV & PDF export
│   ├── admin.html          # Role-secured Admin Control Center
│   ├── css/
│   ├── js/
│   └── assets/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/smartbanking/
│       │   ├── config/     # SecurityConfig, JwtUtil, JwtAuthenticationFilter, WebConfig, DataInitializer
│       │   ├── controller/ # REST Controllers
│       │   ├── dto/        # Request/Response DTOs with Bean Validation
│       │   ├── entity/     # JPA Entities (9 tables)
│       │   ├── exception/  # GlobalExceptionHandler & custom exceptions
│       │   ├── repository/ # Spring Data JPA Repositories
│       │   └── service/    # Business logic & @Transactional atomic operations
│       └── main/resources/
│           ├── application.properties
│           └── application-h2.properties
└── database/
    ├── schema.sql          # Standalone MySQL DDL (9 tables + constraints + indexes)
    └── sample-data.sql     # Academic demo seed data
```

---

## Database Setup (MySQL / XAMPP)

1. Start **MySQL** (via MySQL Server or **XAMPP Control Panel -> Start MySQL** on port `3306`).
2. Optionally import the schema manually in MySQL Workbench or phpMyAdmin:
   - Run `database/schema.sql` to create `smart_banking_db` and all 9 tables (`users`, `accounts`, `transactions`, `income`, `expenses`, `budgets`, `savings_goals`, `complaints`, `activity_logs`).
   - Run `database/sample-data.sql` (or let Spring Boot's `DataInitializer` auto-seed on first startup when `users` is empty).
3. Configure credentials in `backend/src/main/resources/application.properties` (or via environment variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`):
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/smart_banking_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   spring.datasource.username=root
   spring.datasource.password=
   ```

---

## Running Locally

### 1. Build & Run the Spring Boot Backend
From the `backend/` folder:

```bash
mvn spring-boot:run
```

> **Quick Offline / In-Memory Demo Mode (without MySQL):**
> ```bash
> mvn spring-boot:run -Dspring-boot.run.profiles=h2
> ```

The backend starts on **`http://localhost:8080`** and automatically serves the `frontend/` directory at **`http://localhost:8080/`**!

### 2. Open the Application
Visit **`http://localhost:8080/index.html`** in your browser.
*(If you prefer serving `frontend/` separately via VS Code Live Server on port `5500`, CORS is enabled and `frontend/js/api.js` automatically targets `http://localhost:8080/api`.)*

---

## Demo Login Credentials

| Role | Email | Password | Notes |
|---|---|---|---|
| **Customer** | `aarav@smartbank.demo` | `Demo@123` | Pre-loaded with Savings & Current accounts, transactions, budgets & goals |
| **Customer 2** | `priya@smartbank.demo` | `Demo@123` | Account `SB1000389120` (great for testing cross-account transfers!) |
| **Admin** | `admin@smartbank.demo` | `Admin@123` | Use the **Admin Portal** tab on `login.html` |

---

## Running Automated Tests

```bash
cd backend
mvn test
```

Integration tests run against an isolated H2 database (`h2` profile) covering registration, duplicate email protection, atomic deposits/withdrawals/transfers, insufficient balance checks, income/expense/budget/savings logic, and role-based access control (`401` / `403`).
