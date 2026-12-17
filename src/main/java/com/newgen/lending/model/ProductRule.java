package com.newgen.lending.model;

import java.math.BigDecimal;

public class ProductRule {
    private ProductType productType;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private int minTenureMonths;
    private int maxTenureMonths;
    private BigDecimal minMonthlyIncome;
    private BigDecimal annualInterestRate;
    private boolean coBorrowerAllowed;

    public ProductRule(ProductType productType,
                       BigDecimal minAmount,
                       BigDecimal maxAmount,
                       int minTenureMonths,
                       int maxTenureMonths,
                       BigDecimal minMonthlyIncome,
                       BigDecimal annualInterestRate,
                       boolean coBorrowerAllowed) {
        this.productType = productType;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.minTenureMonths = minTenureMonths;
        this.maxTenureMonths = maxTenureMonths;
        this.minMonthlyIncome = minMonthlyIncome;
        this.annualInterestRate = annualInterestRate;
        this.coBorrowerAllowed = coBorrowerAllowed;
    }

    public ProductType getProductType() { return productType; }
    public BigDecimal getMinAmount() { return minAmount; }
    public void setMinAmount(BigDecimal minAmount) { this.minAmount = minAmount; }

    public BigDecimal getMaxAmount() { return maxAmount; }
    public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }

    public int getMinTenureMonths() { return minTenureMonths; }
    public void setMinTenureMonths(int minTenureMonths) { this.minTenureMonths = minTenureMonths; }

    public int getMaxTenureMonths() { return maxTenureMonths; }
    public void setMaxTenureMonths(int maxTenureMonths) { this.maxTenureMonths = maxTenureMonths; }

    public BigDecimal getMinMonthlyIncome() { return minMonthlyIncome; }
    public void setMinMonthlyIncome(BigDecimal minMonthlyIncome) { this.minMonthlyIncome = minMonthlyIncome; }

    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public void setAnnualInterestRate(BigDecimal annualInterestRate) { this.annualInterestRate = annualInterestRate; }

    public boolean isCoBorrowerAllowed() { return coBorrowerAllowed; }
    public void setCoBorrowerAllowed(boolean coBorrowerAllowed) { this.coBorrowerAllowed = coBorrowerAllowed; }
}
