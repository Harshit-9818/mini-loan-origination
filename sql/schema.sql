-- ==============================================================================
-- Mini Loan Origination Application - MySQL Database Schema
-- Compatible with MySQL 8.0+
-- ==============================================================================

CREATE DATABASE IF NOT EXISTS loan_origination_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE loan_origination_db;

-- ------------------------------------------------------------------------------
-- 1. USERS TABLE (Login & Role-Based Access Control)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(50)  NOT NULL UNIQUE,
    password_hash  VARCHAR(128) NOT NULL,
    salt           VARCHAR(64)  NOT NULL,
    full_name      VARCHAR(120) NOT NULL,
    role           ENUM('OFFICER', 'REVIEWER', 'CREDIT_APPROVER', 'DISBURSER', 'ADMIN') NOT NULL,
    user_code      VARCHAR(30)  NOT NULL UNIQUE,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------------------------
-- 2. CUSTOMER TABLE
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customer (
    customer_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(120) NOT NULL,
    date_of_birth  DATE         NOT NULL,
    mobile         CHAR(10)     NOT NULL UNIQUE,
    address        VARCHAR(255) NOT NULL DEFAULT 'Not Provided',
    kyc_type       VARCHAR(30)  NOT NULL DEFAULT 'PAN',
    kyc_number     VARCHAR(50)  NOT NULL DEFAULT 'PENDING',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_customer_mobile CHECK (mobile REGEXP '^[0-9]{10}$')
);

-- ------------------------------------------------------------------------------
-- 3. LOAN APPLICATION TABLE
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS loan_application (
    application_id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_number           VARCHAR(30)    NOT NULL UNIQUE,
    customer_id                  BIGINT         NOT NULL,
    product                      ENUM('PERSONAL', 'EDUCATION') NOT NULL,
    branch_code                  VARCHAR(20)    NOT NULL,
    branch_name                  VARCHAR(100)   NOT NULL,
    requested_amount             DECIMAL(15, 2) NOT NULL,
    tenure_months                INT            NOT NULL,
    monthly_income               DECIMAL(15, 2) NOT NULL,
    existing_monthly_obligations DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    has_co_borrower              BOOLEAN        NOT NULL DEFAULT FALSE,
    annual_interest_rate         DECIMAL(5, 2)  NULL,
    proposed_emi                 DECIMAL(15, 2) NULL,
    foir_percentage              DECIMAL(6, 2)  NULL,
    eligible                     BOOLEAN        NULL,
    eligibility_reasons          TEXT           NULL,
    status                       ENUM(
                                    'DRAFT',
                                    'UNDER_REVIEW',
                                    'CREDIT_APPROVAL',
                                    'APPROVED',
                                    'REJECTED',
                                    'DISBURSED',
                                    'CORE_BANKING_PUSH',
                                    'EXIT'
                                 ) NOT NULL DEFAULT 'DRAFT',
    created_at                   DATETIME       NOT NULL,
    submitted_at                 DATETIME       NULL,
    decided_at                   DATETIME       NULL,
    reviewer_code                VARCHAR(30)    NULL,
    decision_reason              VARCHAR(500)   NULL,
    approved_at                  DATETIME       NULL,
    approver_code                VARCHAR(30)    NULL,
    application_form_path        VARCHAR(300)   NULL,
    CONSTRAINT fk_app_customer FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    CONSTRAINT chk_req_amount  CHECK (requested_amount > 0),
    CONSTRAINT chk_tenure      CHECK (tenure_months > 0),
    CONSTRAINT chk_income      CHECK (monthly_income > 0),
    CONSTRAINT chk_obligations CHECK (existing_monthly_obligations >= 0)
);

CREATE INDEX idx_app_customer_product_status ON loan_application (customer_id, product, status);
CREATE INDEX idx_app_status_submitted        ON loan_application (status, submitted_at);
CREATE INDEX idx_app_branch_product          ON loan_application (branch_code, product);

-- ------------------------------------------------------------------------------
-- 4. DISBURSEMENT TABLE
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS disbursement (
    disbursement_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id    BIGINT         NOT NULL UNIQUE,
    reference_number  VARCHAR(50)    NOT NULL UNIQUE,
    amount            DECIMAL(15, 2) NOT NULL,
    disbursed_at      DATETIME       NOT NULL,
    disbursed_by      VARCHAR(30)    NOT NULL,
    CONSTRAINT fk_disb_app    FOREIGN KEY (application_id) REFERENCES loan_application(application_id),
    CONSTRAINT chk_disb_amt   CHECK (amount > 0)
);

CREATE INDEX idx_disb_date ON disbursement (disbursed_at);

-- ------------------------------------------------------------------------------
-- 5. APPLICATION HISTORY TABLE (Audit Trail)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS application_history (
    history_id     BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT       NOT NULL,
    action         VARCHAR(50)  NOT NULL,
    old_status     VARCHAR(30)  NULL,
    new_status     VARCHAR(30)  NOT NULL,
    performed_by   VARCHAR(30)  NOT NULL,
    performed_at   DATETIME     NOT NULL,
    remarks        VARCHAR(500) NULL,
    CONSTRAINT fk_hist_app FOREIGN KEY (application_id) REFERENCES loan_application(application_id)
);

CREATE INDEX idx_hist_app ON application_history (application_id, performed_at);

-- ------------------------------------------------------------------------------
-- 6. SYSTEM ALERTS TABLE (Idempotent Overdue Alerts)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS system_alerts (
    alert_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT       NOT NULL,
    alert_type     VARCHAR(40)  NOT NULL,
    created_at     DATETIME     NOT NULL,
    alert_message  VARCHAR(500) NULL,
    CONSTRAINT fk_alert_app       FOREIGN KEY (application_id) REFERENCES loan_application(application_id),
    CONSTRAINT uq_alert_app_type  UNIQUE (application_id, alert_type)
);

-- ------------------------------------------------------------------------------
-- 7. UTILITY RUN TABLE (Execution Audit Log)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS utility_run (
    run_id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    utility_name           VARCHAR(60)  NOT NULL,
    started_at             DATETIME     NOT NULL,
    completed_at           DATETIME     NULL,
    result                 VARCHAR(20)  NOT NULL,
    applications_processed INT          NOT NULL DEFAULT 0,
    alerts_created         INT          NOT NULL DEFAULT 0,
    error_message          TEXT         NULL
);

-- ------------------------------------------------------------------------------
-- 8. NG_CORE_BANKING TABLE (Core Banking Push Destination)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS NG_CORE_BANKING (
    core_id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id      BIGINT         NOT NULL,
    application_id   BIGINT         NOT NULL UNIQUE,
    customer_name    VARCHAR(120)   NOT NULL,
    address          VARCHAR(255)   NOT NULL,
    dob              DATE           NOT NULL,
    kyc_details      VARCHAR(100)   NOT NULL,
    approved_amount  DECIMAL(15, 2) NOT NULL,
    disbursed_amount DECIMAL(15, 2) NOT NULL,
    disbursed_date   DATETIME       NOT NULL,
    pushed_at        DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_core_cust FOREIGN KEY (customer_id)    REFERENCES customer(customer_id),
    CONSTRAINT fk_core_app  FOREIGN KEY (application_id) REFERENCES loan_application(application_id)
);
