# Mini Loan Origination Application

A menu-driven **Core Java 17 + Pure JDBC + MySQL** console application that manages the end-to-end retail loan origination lifecycle—from customer onboarding and `DRAFT` application capture to automated EMI/FOIR eligibility assessment, underwriting review, credit approval with Application Form generation, simulated disbursement, and Core Banking synchronization.

---

## Tech Stack & Scope

- **Language:** Core Java 17 (SE) — no Spring, Servlets, JSP, or web frameworks
- **Database:** MySQL 8.0+ (`loan_origination_db`, `utf8mb4`)
- **Data Access:** Pure JDBC (`java.sql.*`, `mysql-connector-j 8.4.0`) with `PreparedStatement` and explicit transaction management
- **Build Tool:** Apache Maven (`maven-shade-plugin` for runnable fat JAR)
- **Concurrency:** `ScheduledExecutorService` for automated daily and continuous background utilities
- **Security:** Salted **SHA-256** password hashing and two-layer Role-Based Access Control (RBAC)

---

## Project Structure

```text
mini-loan-origination/
├── config/
│   └── application.properties      # DB credentials, business date, product rules, schedules
├── docs/
│   ├── Design_Document.md          # Architecture & design documentation
│   ├── ER_Diagram.md               # Mermaid ER diagram & database constraints
│   └── Test_Case_Document.md       # 12 mandatory verification test cases
├── output/
│   ├── application_forms/          # Generated ApplicationForm_<AppNo>.txt files
│   └── reports/                    # Exported pending_reviews_YYYYMMDD.csv files
├── sql/
│   ├── schema.sql                  # DDL for all 8 tables, FKs, UNIQUE & CHECK constraints
│   └── reports.sql                 # All 6 parameterised SQL report queries
├── src/main/java/com/newgen/lending/
│   ├── Main.java                   # Application bootstrap, seeding & scheduler startup
│   ├── config/                     # AppConfig, DatabaseManager
│   ├── console/                    # ConsoleApp, ConsoleHelper & 8 role-filtered menu classes
│   ├── dao/                        # 9 pure JDBC repositories (User, Customer, Loan, etc.)
│   ├── exception/                  # Custom runtime exception hierarchy
│   ├── model/                      # Domain entities & workflow/role enums
│   ├── service/                    # Business logic, eligibility engine & background services
│   └── util/                       # Formatting, hashing, CSV/form export, scheduler, self-tests
├── pom.xml
├── .gitignore
└── README.md
```

---

## Prerequisites

- **JDK 17** or higher
- **Apache Maven 3.8+**
- **MySQL 8.0+**

---

## Setup & Run Instructions

### 1. Initialize the MySQL Database
Run the schema script to create `loan_origination_db` and all 8 tables:

```bash
mysql -u root -p < sql/schema.sql
```

### 2. Configure Database & Business Settings
Update `config/application.properties` with your MySQL credentials:

```properties
db.url=jdbc:mysql://localhost:3306/loan_origination_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata
db.username=root
db.password=your_password
```

*(Optional: set `business.date=YYYY-MM-DD` or leave blank to default to today's system date.)*

### 3. Build & Run

```bash
mvn clean package
java -jar target/mini-loan-origination.jar
```

*(Or open the project in IntelliJ IDEA / Eclipse / VS Code as a Maven project and run `com.newgen.lending.Main`.)*

---

## Default Login Credentials (RBAC)

On first startup, if the `users` table is empty, the application automatically seeds five accounts. Menus dynamically show only the options permitted for the logged-in role:

| Username | Password | Role | User Code | Access Scope |
|---|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | `ADM001` | Full access (all stages, config, utilities, user management, rollback demo) |
| `officer` | `officer123` | `OFFICER` | `OFF001` | Customer creation, `DRAFT` create/edit/submit, reports & read-only views |
| `reviewer` | `reviewer123` | `REVIEWER` | `REV001` | Underwriting Review (`UNDER_REVIEW`), reports & read-only views |
| `approver` | `approver123` | `CREDIT_APPROVER` | `CRD001` | Credit Approval + Application Form generation, reports & read-only views |
| `disburser` | `disburser123` | `DISBURSER` | `DIS001` | Simulated Disbursement (`APPROVED`), reports & read-only views |

---

## Loan Workflow & State Machine

```text
DRAFT ──(eligible)──► UNDER_REVIEW ──(approve)──► CREDIT_APPROVAL ──(approve + App Form)──► APPROVED
  │                        │                             │                                      │
  └──(ineligible)──► REJECTED ◄──(reject + reason)───────┴──(reject + reason)                   │
                                                                                                ▼
                                                         EXIT ◄──(CoreDataPush)── CORE_BANKING_PUSH ◄── DISBURSED
```

- **Editing:** Permitted only in `DRAFT`.
- **Active Application Rule:** Only one active application (`DRAFT`, `UNDER_REVIEW`, `CREDIT_APPROVAL`, `APPROVED`) per customer per product.
- **Terminal States:** `REJECTED` and `EXIT`.
- **Transactions:** Submission, Underwriting Review, Credit Approval, Disbursement, and Core Banking Push each execute inside an explicit JDBC transaction (`setAutoCommit(false)` / `commit()` / `rollback()`) and record every transition in `application_history`.

---

## Lending Rules & Financial Calculations

All product limits and thresholds are configurable in `config/application.properties` (and adjustable at runtime by `ADMIN`):

| Rule | `PERSONAL` | `EDUCATION` |
|---|---|---|
| Requested Amount (INR) | `50,000` – `5,00,000` | `1,00,000` – `10,00,000` |
| Tenure (Months) | `12` – `60` | `12` – `84` |
| Minimum Monthly Net Income | `20,000` | `15,000` |
| Annual Interest Rate | `12%` | `10%` |
| Co-Borrower Allowed | Yes | **No** |
| Applicant Age (on submission) | `21` – `60` completed years | `21` – `60` completed years |
| Maximum FOIR | `50.00%` | `50.00%` |

- **EMI Formula (`BigDecimal`):** $EMI = \frac{P \times r \times (1 + r)^n}{(1 + r)^n - 1}$, where $r = \frac{\text{annualRate}}{12 \times 100}$
- **FOIR Formula:** $FOIR = \frac{\text{existingMonthlyObligations} + \text{roundedEMI}}{\text{monthlyNetIncome}} \times 100$
- **Currency Formatting:** Indian numbering format (`##,##,###,###.##`)

---

## Six Parameterised SQL Reports (`sql/reports.sql`)

1. **Application Register** — Filterable by product and status.
2. **Product & Branch Pipeline** — Application counts and total requested amounts grouped by `(product, status)` and `(branch, product)`.
3. **Disbursement Report** — Daily, Monthly, Quarterly, and Branch-wise totals for a supplied date range.
4. **Overdue Reviews** — `UNDER_REVIEW` applications waiting more than 2 calendar days.
5. **Customers Without Disbursement** — Customers with at least one application and zero disbursements (`NOT EXISTS`).
6. **Repeat Applicants** — Customers with more than one application (`GROUP BY` + `HAVING`).

---

## Background Utilities (`ScheduledExecutorService`)

1. **Overdue Review Utility (`OverdueReviewUtilityService`)**
   - Runs daily at `utility.overdue.daily.time` (default `23:00`) and on-demand via `UtilitiesMenu`.
   - Creates idempotent `REVIEW_OVERDUE` alerts in `system_alerts` (`UNIQUE(application_id, alert_type)`) for `UNDER_REVIEW` cases older than 2 calendar days and exports `output/reports/pending_reviews_YYYYMMDD.csv` with `OverdueFlag`.
2. **CoreDataPush Utility (`CoreDataPushUtilityService`)**
   - Polls continuously every `utility.coredatapush.interval.seconds` (default `30s`) and on-demand.
   - Inserts `CORE_BANKING_PUSH` cases into `NG_CORE_BANKING` (`UNIQUE(application_id)`) and transitions them atomically to `EXIT`.

---

## Built-in Verification & Rollback Demo

Log in as `admin` (`admin` / `admin123`) and open **Admin, Config, Business Date & Verification Suite**:
- **Run Built-in Verification Suite:** Validates the worked EMI example (`INR 8,884.88`), FOIR pass/fail (`46.28%` / `52.95%` / `50.00%`), age boundaries (`20, 21, 60, 61`), product min/max limits, `EDUCATION` co-borrower rejection, Indian currency formatting, and invalid state transitions.
- **Demonstrate Controlled Transaction Failure & Rollback:** Executes a controlled failure inside a JDBC transaction and confirms full rollback.
