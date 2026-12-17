package com.newgen.lending.service;

import com.newgen.lending.config.AppConfig;
import com.newgen.lending.model.Customer;
import com.newgen.lending.model.EligibilityResult;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.ProductRule;
import com.newgen.lending.util.CurrencyFormatter;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

/**
 * Performs EMI calculation, FOIR calculation, and complete rule-based eligibility evaluation.
 */
public class EligibilityService {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");

    /**
     * EMI = P * r * (1 + r)^n / ((1 + r)^n - 1)
     * where r = annualRate / 12 / 100
     */
    public BigDecimal calculateEmi(BigDecimal principal, BigDecimal annualRatePercent, int tenureMonths) {
        if (principal == null || principal.compareTo(BigDecimal.ZERO) <= 0 || tenureMonths <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (annualRatePercent == null || annualRatePercent.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(tenureMonths), 2, RoundingMode.HALF_UP);
        }

        MathContext mc = MathContext.DECIMAL128;
        BigDecimal monthlyRate = annualRatePercent
                .divide(TWELVE, mc)
                .divide(HUNDRED, mc);

        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate, mc);
        BigDecimal factor = onePlusR.pow(tenureMonths, mc);

        BigDecimal numerator = principal.multiply(monthlyRate, mc).multiply(factor, mc);
        BigDecimal denominator = factor.subtract(BigDecimal.ONE, mc);

        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }

    /**
     * FOIR = (existingMonthlyObligations + roundedEmi) / monthlyNetIncome * 100
     */
    public BigDecimal calculateFoir(BigDecimal existingObligations, BigDecimal roundedEmi, BigDecimal monthlyIncome) {
        if (monthlyIncome == null || monthlyIncome.compareTo(BigDecimal.ZERO) <= 0) {
            return new BigDecimal("100.00");
        }
        BigDecimal totalObligations = existingObligations.add(roundedEmi);
        return totalObligations
                .multiply(HUNDRED)
                .divide(monthlyIncome, 2, RoundingMode.HALF_UP);
    }

    /**
     * Evaluates ALL rules and returns every failure (never short-circuits).
     */
    public EligibilityResult evaluate(LoanApplication app, Customer customer, LocalDate submissionDate) {
        AppConfig config = AppConfig.getInstance();
        ProductRule rule = config.getProductRule(app.getProduct());
        List<String> failedRules = new ArrayList<>();

        // 1. Age check (21 to 60 completed years on submission date)
        if (customer.getDateOfBirth() == null) {
            failedRules.add("Customer date of birth is missing.");
        } else if (customer.getDateOfBirth().isAfter(submissionDate)) {
            failedRules.add("Customer date of birth cannot be in the future.");
        } else {
            int completedYears = Period.between(customer.getDateOfBirth(), submissionDate).getYears();
            if (completedYears < config.getMinAge() || completedYears > config.getMaxAge()) {
                failedRules.add(String.format(
                        "Age %d is outside allowed range (%d to %d completed years).",
                        completedYears, config.getMinAge(), config.getMaxAge()));
            }
        }

        // 2. Basic numeric validations
        if (app.getMonthlyIncome() == null || app.getMonthlyIncome().compareTo(BigDecimal.ZERO) <= 0) {
            failedRules.add("Monthly net income must be positive.");
        }
        if (app.getExistingMonthlyObligations() == null
                || app.getExistingMonthlyObligations().compareTo(BigDecimal.ZERO) < 0) {
            failedRules.add("Existing monthly obligations must be non-negative.");
        }

        // 3. Product amount range (inclusive)
        if (app.getRequestedAmount() == null
                || app.getRequestedAmount().compareTo(rule.getMinAmount()) < 0
                || app.getRequestedAmount().compareTo(rule.getMaxAmount()) > 0) {
            failedRules.add(String.format(
                    "%s requested amount must be between %s and %s (inclusive).",
                    app.getProduct(),
                    CurrencyFormatter.formatInr(rule.getMinAmount()),
                    CurrencyFormatter.formatInr(rule.getMaxAmount())));
        }

        // 4. Product tenure range (inclusive)
        if (app.getTenureMonths() < rule.getMinTenureMonths()
                || app.getTenureMonths() > rule.getMaxTenureMonths()) {
            failedRules.add(String.format(
                    "%s tenure must be between %d and %d months (inclusive).",
                    app.getProduct(), rule.getMinTenureMonths(), rule.getMaxTenureMonths()));
        }

        // 5. Minimum monthly net income (inclusive)
        if (app.getMonthlyIncome() != null
                && app.getMonthlyIncome().compareTo(rule.getMinMonthlyIncome()) < 0) {
            failedRules.add(String.format(
                    "%s minimum monthly net income is %s.",
                    app.getProduct(), CurrencyFormatter.formatInr(rule.getMinMonthlyIncome())));
        }

        // 6. Co-borrower rule (EDUCATION does not allow co-borrower)
        if (app.isHasCoBorrower() && !rule.isCoBorrowerAllowed()) {
            failedRules.add(String.format("Co-borrower is not allowed for %s product.", app.getProduct()));
        }

        // 7. EMI & FOIR calculation
        BigDecimal rate = rule.getAnnualInterestRate();
        BigDecimal emi = calculateEmi(app.getRequestedAmount(), rate, app.getTenureMonths());
        BigDecimal foir = calculateFoir(
                app.getExistingMonthlyObligations() != null ? app.getExistingMonthlyObligations() : BigDecimal.ZERO,
                emi,
                app.getMonthlyIncome()
        );

        if (foir.compareTo(config.getMaxFoirPercentage()) > 0) {
            failedRules.add(String.format(
                    "FOIR %.2f%% exceeds maximum allowed limit of %.2f%%.",
                    foir, config.getMaxFoirPercentage()));
        }

        boolean eligible = failedRules.isEmpty();
        return new EligibilityResult(eligible, rate, emi, foir, failedRules);
    }
}
