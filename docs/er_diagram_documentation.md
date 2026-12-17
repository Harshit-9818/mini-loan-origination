# Mini Loan Origination Application — Entity-Relationship (ER) Diagram

This document provides the complete Entity-Relationship (ER) model for the **Mini Loan Origination Application** (`loan_origination_db`, MySQL 8.0+), matching the draw.io diagram.

---

## 1. Visual ER Diagram (Mermaid)

```mermaid
erDiagram
    customer {
        BIGINT customer_id PK "AUTO_INCREMENT"
        VARCHAR(120) name "NOT NULL"
        DATE date_of_birth "NOT NULL"
        CHAR(10) mobile UK "NOT NULL, 10-digit regex"
        VARCHAR(255) address "NOT NULL"
        VARCHAR(30) kyc_type "NOT NULL"
        VARCHAR(50) kyc_number "NOT NULL"
        DATETIME created_at "NOT NULL"
    }

    loan_application {
        BIGINT application_id PK "AUTO_INCREMENT"
        VARCHAR(30) application_number UK "NOT NULL"
        BIGINT customer_id FK "NOT NULL"
        ENUM product "PERSONAL, EDUCATION"
        VARCHAR(20) branch_code "NOT NULL"
        VARCHAR(100) branch_name "NOT NULL"
        DECIMAL(15_2) requested_amount "NOT NULL, >0"
        INT tenure_months "NOT NULL, >0"
        DECIMAL(15_2) monthly_income "NOT NULL, >0"
        DECIMAL(15_2) existing_monthly_obligations "NOT NULL, >=0"
        BOOLEAN has_co_borrower "NOT NULL"
        DECIMAL(5_2) annual_interest_rate
        DECIMAL(15_2) proposed_emi
        DECIMAL(6_2) foir_percentage
        BOOLEAN eligible
        TEXT eligibility_reasons
        ENUM status "8 workflow stages"
        DATETIME created_at "NOT NULL"
        DATETIME submitted_at
        DATETIME decided_at
        VARCHAR(30) reviewer_code
        VARCHAR(500) decision_reason
        DATETIME approved_at
        VARCHAR(30) approver_code
        VARCHAR(300) application_form_path
    }

    disbursement {
        BIGINT disbursement_id PK "AUTO_INCREMENT"
        BIGINT application_id FK, UK "NOT NULL"
        VARCHAR(50) reference_number UK "NOT NULL"
        DECIMAL(15_2) amount "NOT NULL, >0"
        DATETIME disbursed_at "NOT NULL"
        VARCHAR(30) disbursed_by "NOT NULL"
    }

    application_history {
        BIGINT history_id PK "AUTO_INCREMENT"
        BIGINT application_id FK "NOT NULL"
        VARCHAR(50) action "NOT NULL"
        VARCHAR(30) old_status
        VARCHAR(30) new_status "NOT NULL"
        VARCHAR(30) performed_by "NOT NULL"
        DATETIME performed_at "NOT NULL"
        VARCHAR(500) remarks
    }

    system_alerts {
        BIGINT alert_id PK "AUTO_INCREMENT"
        BIGINT application_id FK, UK1 "NOT NULL"
        VARCHAR(40) alert_type UK1 "NOT NULL"
        DATETIME created_at "NOT NULL"
        VARCHAR(500) alert_message
    }

    utility_run {
        BIGINT run_id PK "AUTO_INCREMENT"
        VARCHAR(60) utility_name "NOT NULL"
        DATETIME started_at "NOT NULL"
        DATETIME completed_at
        VARCHAR(20) result "NOT NULL"
        INT applications_processed "NOT NULL"
        INT alerts_created "NOT NULL"
        TEXT error_message
    }

    NG_CORE_BANKING {
        BIGINT core_id PK "AUTO_INCREMENT"
        BIGINT customer_id FK "NOT NULL"
        BIGINT application_id FK, UK "NOT NULL"
        VARCHAR(120) customer_name "NOT NULL"
        VARCHAR(255) address "NOT NULL"
        DATE dob "NOT NULL"
        VARCHAR(100) kyc_details "NOT NULL"
        DECIMAL(15_2) approved_amount "NOT NULL"
        DECIMAL(15_2) disbursed_amount "NOT NULL"
        DATETIME disbursed_date "NOT NULL"
        DATETIME pushed_at "NOT NULL"
    }

    users {
        BIGINT user_id PK "AUTO_INCREMENT"
        VARCHAR(50) username UK "NOT NULL"
        VARCHAR(128) password_hash "NOT NULL"
        VARCHAR(64) salt "NOT NULL"
        VARCHAR(120) full_name "NOT NULL"
        ENUM role "5 RBAC roles"
        VARCHAR(30) user_code UK "NOT NULL"
        BOOLEAN active "NOT NULL"
        DATETIME created_at "NOT NULL"
    }

    customer ||--o{ loan_application : "1 : 0..N (applies for)"
    customer ||--o{ NG_CORE_BANKING : "1 : 0..N (core customer ref)"
    loan_application ||--o| NG_CORE_BANKING : "1 : 0..1 (pushed once -> EXIT)"
    loan_application ||--o| disbursement : "1 : 0..1 (disbursed once)"
    loan_application ||--|{ application_history : "1 : 1..N (tracks audit trail)"
    loan_application ||--o{ system_alerts : "1 : 0..N (raises unique alerts)"
    utility_run ..> system_alerts : "logs overdue runs"
```

---

## 2. Relationships Summary

| Parent Entity | Child Entity | Cardinality | Connector Type | Description |
|---|---|---|---|---|
| `customer` | `loan_application` | `1 : 0..N` | Solid (SQL FK) | A customer can submit multiple loan applications. |
| `customer` | `NG_CORE_BANKING` | `1 : 0..N` | Solid (SQL FK) | Core banking records reference the customer. |
| `loan_application` | `NG_CORE_BANKING` | `1 : 0..1` | Solid (SQL FK + UK) | Each disbursed application is pushed to Core Banking at most once before moving to `EXIT`. |
| `loan_application` | `disbursement` | `1 : 0..1` | Solid (SQL FK + UK) | An approved application can be disbursed at most once. |
| `loan_application` | `application_history` | `1 : 1..N` | Solid (SQL FK) | Every stage transition and action is recorded in the audit trail. |
| `loan_application` | `system_alerts` | `1 : 0..N` | Solid (SQL FK) | An application can have unique alerts (e.g., `REVIEW_OVERDUE`). |
| `utility_run` | `system_alerts` | Logical | Dashed (System Link) | Background utility runs create and log overdue alerts. |

---

## 3. Entity & Attribute Details

### 3.1 `customer`
Stores borrower profile and KYC information.
* **Primary Key:** `customer_id` (`BIGINT AUTO_INCREMENT`)
* **Unique Key:** `mobile` (`CHAR(10) NOT NULL`)
* **Check Constraint:** `mobile REGEXP '^[0-9]{10}$'`
* **Other Columns:** `name`, `date_of_birth`, `address`, `kyc_type`, `kyc_number`, `created_at`

### 3.2 `loan_application`
Central workflow table storing financial inputs, eligibility calculations, and stage metadata.
* **Primary Key:** `application_id` (`BIGINT AUTO_INCREMENT`)
* **Unique Key:** `application_number` (`VARCHAR(30) NOT NULL`)
* **Foreign Key:** `customer_id` → `customer(customer_id)`
* **Enums:**
  * `product`: `PERSONAL`, `EDUCATION`
  * `status`: `DRAFT`, `UNDER_REVIEW`, `CREDIT_APPROVAL`, `APPROVED`, `REJECTED`, `DISBURSED`, `CORE_BANKING_PUSH`, `EXIT`
* **Check Constraints:** `requested_amount > 0`, `tenure_months > 0`, `monthly_income > 0`, `existing_monthly_obligations >= 0`
* **Indexes:**
  * `(customer_id, product, status)`
  * `(status, submitted_at)`
  * `(branch_code, product)`

### 3.3 `disbursement`
Records simulated loan disbursements.
* **Primary Key:** `disbursement_id` (`BIGINT AUTO_INCREMENT`)
* **Foreign Key & Unique Key:** `application_id` → `loan_application(application_id)` (ensures max 1 disbursement per application)
* **Unique Key:** `reference_number` (`VARCHAR(50) NOT NULL`)
* **Check Constraint:** `amount > 0`
* **Index:** `(disbursed_at)`

### 3.4 `application_history`
Immutable audit trail of all lifecycle transitions.
* **Primary Key:** `history_id` (`BIGINT AUTO_INCREMENT`)
* **Foreign Key:** `application_id` → `loan_application(application_id)`
* **Columns:** `action`, `old_status`, `new_status`, `performed_by`, `performed_at`, `remarks`
* **Index:** `(application_id, performed_at)`

### 3.5 `system_alerts`
Stores idempotent system alerts generated by background utilities.
* **Primary Key:** `alert_id` (`BIGINT AUTO_INCREMENT`)
* **Foreign Key:** `application_id` → `loan_application(application_id)`
* **Composite Unique Key (`UK1`):** `UNIQUE(application_id, alert_type)` — prevents duplicate `REVIEW_OVERDUE` alerts.

### 3.6 `utility_run`
Execution audit log for scheduled and on-demand background utilities (`OverdueReviewUtility` and `CoreDataPushUtility`).
* **Primary Key:** `run_id` (`BIGINT AUTO_INCREMENT`)
* **Columns:** `utility_name`, `started_at`, `completed_at`, `result`, `applications_processed`, `alerts_created`, `error_message`

### 3.7 `NG_CORE_BANKING`
Destination table populated by the `CoreDataPush` utility after disbursement.
* **Primary Key:** `core_id` (`BIGINT AUTO_INCREMENT`)
* **Foreign Keys:**
  * `customer_id` → `customer(customer_id)`
  * `application_id` → `loan_application(application_id)` (`UNIQUE` — prevents duplicate pushes)
* **Columns:** `customer_name`, `address`, `dob`, `kyc_details`, `approved_amount`, `disbursed_amount`, `disbursed_date`, `pushed_at`

### 3.8 `users`
Manages console authentication and Role-Based Access Control (RBAC).
* **Primary Key:** `user_id` (`BIGINT AUTO_INCREMENT`)
* **Unique Keys:** `username`, `user_code`
* **Roles (`ENUM`):** `OFFICER`, `REVIEWER`, `CREDIT_APPROVER`, `DISBURSER`, `ADMIN`
* **Columns:** `password_hash`, `salt`, `full_name`, `active`, `created_at`

---

## 4. Key Database Constraints & Design Notes

* **Disbursement Integrity:** Enforced via `UNIQUE(application_id)` and `UNIQUE(reference_number)` on `disbursement`.
* **Idempotent Alerts:** Enforced via `UNIQUE(application_id, alert_type)` on `system_alerts` so repeat utility runs never create duplicate overdue alerts.
* **Core Banking Push Safety:** Enforced via `UNIQUE(application_id)` on `NG_CORE_BANKING` to guarantee zero duplicate entries.
* **RBAC Audit Actor:** `users.user_code` is stamped into `loan_application.reviewer_code`, `loan_application.approver_code`, `disbursement.disbursed_by`, and `application_history.performed_by` (which also records `SYS_CORE_PUSH` for automated system transitions).