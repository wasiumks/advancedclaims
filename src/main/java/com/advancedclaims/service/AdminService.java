package com.advancedclaims.service;

import com.advancedclaims.persistence.DatabaseManager;

import java.util.ArrayList;
import java.util.List;

public class AdminService {
    private final List<String> admins;
    private final DatabaseManager db;
    private final String superAdminUUID;

    public AdminService(DatabaseManager db, String superAdminUUID) {
        this.db = db;
        this.superAdminUUID = superAdminUUID != null ? superAdminUUID : "";
        this.admins = new ArrayList<>(db.loadAdmins());
    }

    public boolean isAdmin(String uuid) {
        return uuid.equals(superAdminUUID) || admins.contains(uuid);
    }

    public List<String> getAdmins() { return admins; }

    public void addAdmin(String uuid) {
        if (!admins.contains(uuid)) {
            admins.add(uuid);
            db.addAdmin(uuid);
        }
    }

    public void removeAdmin(String uuid) {
        admins.remove(uuid);
        db.removeAdmin(uuid);
    }
}
