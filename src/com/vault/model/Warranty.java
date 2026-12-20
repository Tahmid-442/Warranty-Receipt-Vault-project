package com.vault.model;

import java.time.LocalDate;

public class Warranty extends Purchase {
    private final int months;

    public Warranty(String item, double price, LocalDate date, int months) {
        super(item, price, date);
        this.months = months;
    }

    @Override
    public LocalDate getExpiryDate() {
        return getDate().plusMonths(months);
    }
}