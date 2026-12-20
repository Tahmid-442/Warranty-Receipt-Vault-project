package com.vault.service;

import com.vault.model.Purchase;
import java.util.ArrayList;
import java.util.List;

public class VaultService {
    private final List<Purchase> items = new ArrayList<>();

    public void add(Purchase p) {
        items.add(p);
    }

    public List<Purchase> getAll() {
        return items;
    }

    public double totalSpend() {
        double sum = 0;
        for (Purchase p : items) {
            sum += p.getPrice();
        }
        return sum;
    }
}