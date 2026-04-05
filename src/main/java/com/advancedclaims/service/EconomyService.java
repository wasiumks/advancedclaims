package com.advancedclaims.service;

import com.advancedclaims.persistence.DatabaseManager;

import java.util.UUID;

public class EconomyService {
    private final DatabaseManager db;

    public EconomyService(DatabaseManager db) {
        this.db = db;
    }

    public double getBalance(UUID player) {
        return db.getPlayerBalance(player);
    }

    public boolean canAfford(UUID player, double cost) {
        return getBalance(player) >= cost;
    }

    public void deduct(UUID player, double amount) {
        db.updatePlayerBalance(player, getBalance(player) - amount);
    }

    public void add(UUID player, double amount) {
        db.updatePlayerBalance(player, getBalance(player) + amount);
    }

    public void set(UUID player, double amount) {
        db.updatePlayerBalance(player, amount);
    }
}
