package com.creditcardtracker;

import java.math.BigDecimal;

/** A single credit card (replaces CreditCard.cs). */
public class CreditCard {
    private String name;
    private BigDecimal amountOwed;
    private double interestRate;

    public CreditCard(String name, BigDecimal amountOwed, double interestRate) {
        this.name = name;
        this.amountOwed = amountOwed;
        this.interestRate = interestRate;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getAmountOwed() { return amountOwed; }
    public void setAmountOwed(BigDecimal amountOwed) { this.amountOwed = amountOwed; }

    public double getInterestRate() { return interestRate; }
    public void setInterestRate(double interestRate) { this.interestRate = interestRate; }

    /** Dollar interest owed = amount owed x (rate / 100). */
    public double getInterestOwed() {
        return amountOwed.doubleValue() * (interestRate / 100);
    }

    @Override
    public String toString() {
        return name;
    }
}
