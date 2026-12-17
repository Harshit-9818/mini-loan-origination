-- ==============================================================================
-- Mini Loan Origination Application - Six Required Parameterised SQL Reports
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- REPORT 1: Application Register
-- Filter by product (? or NULL for all) and status (? or NULL for all)
-- ------------------------------------------------------------------------------
SELECT
    la.application_number,
    c.name AS customer_name,
    la.product,
    la.branch_code,
    la.branch_name,
    la.requested_amount,
    la.proposed_emi,
    la.status,
    la.submitted_at
FROM loan_application la
INNER JOIN customer c ON la.customer_id = c.customer_id
WHERE (? IS NULL OR la.product = ?)
  AND (? IS NULL OR la.status = ?)
ORDER BY la.application_id DESC;

-- ------------------------------------------------------------------------------
-- REPORT 2A: Product Pipeline (Grouped by Product and Status)
-- ------------------------------------------------------------------------------
SELECT
    la.product,
    la.status,
    COUNT(*) AS application_count,
    COALESCE(SUM(la.requested_amount), 0.00) AS total_requested_amount
FROM loan_application la
GROUP BY la.product, la.status
ORDER BY la.product, la.status;

-- ------------------------------------------------------------------------------
-- REPORT 2B: Branch & Product Pipeline (Grouped by Branch and Product)
-- ------------------------------------------------------------------------------
SELECT
    la.branch_code,
    la.branch_name,
    la.product,
    COUNT(*) AS application_count,
    COALESCE(SUM(la.requested_amount), 0.00) AS total_requested_amount
FROM loan_application la
GROUP BY la.branch_code, la.branch_name, la.product
ORDER BY la.branch_code, la.product;

-- ------------------------------------------------------------------------------
-- REPORT 3A: Daily Disbursement Report (Supplied Date Range)
-- ------------------------------------------------------------------------------
SELECT
    DATE(d.disbursed_at) AS period_label,
    COUNT(*) AS disbursement_count,
    COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount
FROM disbursement d
WHERE DATE(d.disbursed_at) BETWEEN ? AND ?
GROUP BY DATE(d.disbursed_at)
ORDER BY period_label;

-- ------------------------------------------------------------------------------
-- REPORT 3B: Monthly Disbursement Report (Supplied Date Range)
-- ------------------------------------------------------------------------------
SELECT
    DATE_FORMAT(d.disbursed_at, '%Y-%m') AS period_label,
    COUNT(*) AS disbursement_count,
    COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount
FROM disbursement d
WHERE DATE(d.disbursed_at) BETWEEN ? AND ?
GROUP BY DATE_FORMAT(d.disbursed_at, '%Y-%m')
ORDER BY period_label;

-- ------------------------------------------------------------------------------
-- REPORT 3C: Quarterly Disbursement Report (Supplied Date Range)
-- ------------------------------------------------------------------------------
SELECT
    CONCAT(YEAR(d.disbursed_at), '-Q', QUARTER(d.disbursed_at)) AS period_label,
    COUNT(*) AS disbursement_count,
    COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount
FROM disbursement d
WHERE DATE(d.disbursed_at) BETWEEN ? AND ?
GROUP BY YEAR(d.disbursed_at), QUARTER(d.disbursed_at)
ORDER BY YEAR(d.disbursed_at), QUARTER(d.disbursed_at);

-- ------------------------------------------------------------------------------
-- REPORT 3D: Branch-wise Disbursement Report (Supplied Date Range)
-- ------------------------------------------------------------------------------
SELECT
    la.branch_code,
    la.branch_name,
    DATE(d.disbursed_at) AS disbursement_date,
    COUNT(*) AS disbursement_count,
    COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount
FROM disbursement d
INNER JOIN loan_application la ON d.application_id = la.application_id
WHERE DATE(d.disbursed_at) BETWEEN ? AND ?
GROUP BY la.branch_code, la.branch_name, DATE(d.disbursed_at)
ORDER BY la.branch_code, disbursement_date;

-- ------------------------------------------------------------------------------
-- REPORT 4: Overdue Reviews (UNDER_REVIEW older than 2 calendar days)
-- Parameter: ? = current business date (YYYY-MM-DD)
-- ------------------------------------------------------------------------------
SELECT
    la.application_number,
    c.name AS customer_name,
    la.product,
    la.requested_amount,
    la.submitted_at,
    DATEDIFF(?, DATE(la.submitted_at)) AS days_waiting
FROM loan_application la
INNER JOIN customer c ON la.customer_id = c.customer_id
WHERE la.status = 'UNDER_REVIEW'
  AND la.submitted_at IS NOT NULL
  AND DATEDIFF(?, DATE(la.submitted_at)) > 2
ORDER BY days_waiting DESC, la.submitted_at ASC;

-- ------------------------------------------------------------------------------
-- REPORT 5: Customers Without Disbursement
-- Customers with at least one application and no disbursement across any application
-- ------------------------------------------------------------------------------
SELECT
    c.customer_id,
    c.name AS customer_name,
    c.mobile,
    COUNT(la.application_id) AS total_applications
FROM customer c
INNER JOIN loan_application la ON c.customer_id = la.customer_id
WHERE NOT EXISTS (
    SELECT 1
    FROM loan_application la2
    INNER JOIN disbursement d ON la2.application_id = d.application_id
    WHERE la2.customer_id = c.customer_id
)
GROUP BY c.customer_id, c.name, c.mobile
ORDER BY c.customer_id;

-- ------------------------------------------------------------------------------
-- REPORT 6: Repeat Applicants
-- Customers with more than one application (GROUP BY and HAVING)
-- ------------------------------------------------------------------------------
SELECT
    c.customer_id,
    c.name AS customer_name,
    c.mobile,
    COUNT(la.application_id) AS application_count,
    COALESCE(SUM(la.requested_amount), 0.00) AS total_requested_amount
FROM customer c
INNER JOIN loan_application la ON c.customer_id = la.customer_id
GROUP BY c.customer_id, c.name, c.mobile
HAVING COUNT(la.application_id) > 1
ORDER BY application_count DESC, total_requested_amount DESC;
