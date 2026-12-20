package com.vault.model;

import java.time.LocalDate;

public class Purchase {
    private final String item;
    private final double price;
    private final LocalDate date;

    public Purchase(String item, double price, LocalDate date) {
        this.item = item;
        this.price = price;
        this.date = date;
    }

    public String getItem() { return item; }
    public double getPrice() { return price; }
    public LocalDate getDate() { return date; }

    public LocalDate getExpiryDate() {
        return date.plusDays(30); // default 30-day return/check window
    }
}