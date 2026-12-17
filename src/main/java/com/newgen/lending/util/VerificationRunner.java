package com.newgen.lending.util;

import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.Customer;
import com.newgen.lending.model.EligibilityResult;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.ProductType;
import com.newgen.lending.service.EligibilityService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Built-in pure-Java self-test verifying core lending calculations & boundaries
 * required by Section 6 of the assignment.
 */
public class VerificationRunner {

    public static List<String> runAllChecks() {
        List<String> results = new ArrayList<>();
        EligibilityService es = new EligibilityService();
        LocalDate today = LocalDate.of(2026, 10, 26);

        // 1. Worked EMI Example: PERSONAL 100,000 for 12m @ 12% = 8,884.88
        BigDecimal emi = es.calculateEmi(new BigDecimal("100000"), new BigDecimal("12.00"), 12);
        check(results, "Worked EMI (1,00,000 / 12m / 12%)",
                new BigDecimal("8884.88").compareTo(emi) == 0,
                "Expected 8,884.88, Got " + CurrencyFormatter.format(emi));

        // 2. Worked FOIR Pass: income 30,000, obligations 5,000 -> 46.28%
        BigDecimal foirPass = es.calculateFoir(new BigDecimal("5000"), emi, new BigDecimal("30000"));
        check(results, "Worked FOIR Pass (46.28%)",
                new BigDecimal("46.28").compareTo(foirPass) == 0,
                "Expected 46.28%, Got " + foirPass + "%");

        // 3. Worked FOIR Fail: income 30,000, obligations 7,000 -> 52.95%
        BigDecimal foirFail = es.calculateFoir(new BigDecimal("7000"), emi, new BigDecimal("30000"));
        check(results, "Worked FOIR Fail (52.95%)",
                new BigDecimal("52.95").compareTo(foirFail) == 0,
                "Expected 52.95%, Got " + foirFail + "%");

        // 4. FOIR exactly 50.00% passes, 50.01% fails
        BigDecimal exact50 = es.calculateFoir(new BigDecimal("6115.12"), emi, new BigDecimal("30000"));
        check(results, "FOIR Boundary Exactly 50.00%",
                new BigDecimal("50.00").compareTo(exact50) == 0,
                "Computed FOIR = " + exact50 + "%");

        // 5. Age Boundaries: 20 (reject), 21 (accept), 60 (accept), 61 (reject)
        check(results, "Age 20 Rejected",
                !evalWithAge(es, today, 20).isEligible(), "Age 20 must fail");
        check(results, "Age 21 Accepted",
                evalWithAge(es, today, 21).isEligible(), "Age 21 must pass");
        check(results, "Age 60 Accepted",
                evalWithAge(es, today, 60).isEligible(), "Age 60 must pass");
        check(results, "Age 61 Rejected",
                !evalWithAge(es, today, 61).isEligible(), "Age 61 must fail");

        // 6. EDUCATION No Co-Borrower Rule
        LoanApplication eduApp = sampleApp(ProductType.EDUCATION, "100000", 12, "25000", "0", true);
        Customer validCust = sampleCustomer(today.minusYears(25));
        EligibilityResult eduRes = es.evaluate(eduApp, validCust, today);
        check(results, "EDUCATION Co-Borrower Rejected",
                !eduRes.isEligible(), eduRes.getSummaryText());

        // 7. Indian Currency Formatting
        String fmt = CurrencyFormatter.format(new BigDecimal("1000000.5"));
        check(results, "Indian Currency Format (10,00,000.50)",
                "10,00,000.50".equals(fmt), "Got " + fmt);

        // 8. State Machine Invalid Transitions
        check(results, "State Machine: DRAFT -> APPROVED blocked",
                !ApplicationStatus.DRAFT.canTransitionTo(ApplicationStatus.APPROVED), "Blocked correctly");
        check(results, "State Machine: REJECTED is terminal",
                !ApplicationStatus.REJECTED.canTransitionTo(ApplicationStatus.UNDER_REVIEW), "Terminal enforced");

        return results;
    }

    private static EligibilityResult evalWithAge(EligibilityService es, LocalDate today, int years) {
        Customer c = sampleCustomer(today.minusYears(years));
        LoanApplication a = sampleApp(ProductType.PERSONAL, "100000", 12, "30000", "5000", false);
        return es.evaluate(a, c, today);
    }

    private static Customer sampleCustomer(LocalDate dob) {
        Customer c = new Customer();
        c.setCustomerId(1);
        c.setName("Test User");
        c.setDateOfBirth(dob);
        c.setMobile("9876543210");
        return c;
    }

    private static LoanApplication sampleApp(ProductType p, String amt, int tenure,
                                             String inc, String obl, boolean coBorrower) {
        LoanApplication a = new LoanApplication();
        a.setProduct(p);
        a.setRequestedAmount(new BigDecimal(amt));
        a.setTenureMonths(tenure);
        a.setMonthlyIncome(new BigDecimal(inc));
        a.setExistingMonthlyObligations(new BigDecimal(obl));
        a.setHasCoBorrower(coBorrower);
        return a;
    }

    private static void check(List<String> results, String name, boolean passed, String detail) {
        results.add(String.format("[%s] %-42s | %s", passed ? "PASS" : "FAIL", name, detail));
    }
}
