package com.newgen.lending.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public class EligibilityResult {
    private final boolean eligible;
    private final BigDecimal annualInterestRate;
    private final BigDecimal proposedEmi;
    private final BigDecimal foirPercentage;
    private final List<String> failedRules;

    public EligibilityResult(boolean eligible,
                             BigDecimal annualInterestRate,
                             BigDecimal proposedEmi,
                             BigDecimal foirPercentage,
                             List<String> failedRules) {
        this.eligible = eligible;
        this.annualInterestRate = annualInterestRate;
        this.proposedEmi = proposedEmi;
        this.foirPercentage = foirPercentage;
        this.failedRules = Collections.unmodifiableList(failedRules);
    }

    public boolean isEligible() { return eligible; }
    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public BigDecimal getProposedEmi() { return proposedEmi; }
    public BigDecimal getFoirPercentage() { return foirPercentage; }
    public List<String> getFailedRules() { return failedRules; }

    public String getSummaryText() {
        return eligible ? "All eligibility rules passed." : String.join(" | ", failedRules);
    }
}
