package com.advancedclaims.persistence;

import com.advancedclaims.domain.ClaimData;
import com.advancedclaims.domain.ClaimFlag;
import com.advancedclaims.domain.MemberPermission;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.*;
import java.util.*;

public class DatabaseManager {
    private Connection connection;
    private final JavaPlugin plugin;

    public DatabaseManager(JavaPlugin plugin, FileConfiguration config) {
        this.plugin = plugin;
        initConnection(config);
        createTables();
    }

    private void initConnection(FileConfiguration config) {
        String type = config.getString("database.type");
        try {
            if (type != null && type.equalsIgnoreCase("sqlite")) {
                File file = new File(plugin.getDataFolder(), "database.db");
                connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            } else {
                String host = config.getString("database.mysql.host");
                String port = config.getString("database.mysql.port");
                String db = config.getString("database.mysql.database");
                String user = config.getString("database.mysql.username");
                String pass = config.getString("database.mysql.password");
                connection = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + db + "?user=" + user + "&password=" + pass);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("DATABASE ERROR: " + e.getMessage());
        }
    }

    private void createTables() {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS players (uuid VARCHAR(36) PRIMARY KEY, balance DOUBLE)");
            stmt.execute("CREATE TABLE IF NOT EXISTS claims (id VARCHAR(36) PRIMARY KEY, owner VARCHAR(36), minX INT, minY INT, minZ INT, maxX INT, maxY INT, maxZ INT, expires_at BIGINT DEFAULT 0)");
            stmt.execute("CREATE TABLE IF NOT EXISTS claim_coops (claim_id VARCHAR(36), player_uuid VARCHAR(36), PRIMARY KEY (claim_id, player_uuid))");
            stmt.execute("CREATE TABLE IF NOT EXISTS admins (player_uuid VARCHAR(36) PRIMARY KEY)");
            stmt.execute("CREATE TABLE IF NOT EXISTS claim_flags (claim_id VARCHAR(36), flag VARCHAR(32), enabled BOOLEAN, PRIMARY KEY (claim_id, flag))");
            stmt.execute("CREATE TABLE IF NOT EXISTS member_permissions (claim_id VARCHAR(36), player_uuid VARCHAR(36), permission VARCHAR(32), PRIMARY KEY (claim_id, player_uuid, permission))");
            stmt.execute("CREATE TABLE IF NOT EXISTS teleport_usage (player_uuid VARCHAR(36), usage_date VARCHAR(10), count INT, PRIMARY KEY (player_uuid, usage_date))");
        } catch (SQLException e) { e.printStackTrace(); }
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("ALTER TABLE claims ADD COLUMN expires_at BIGINT DEFAULT 0");
        } catch (SQLException ignored) {}
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("ALTER TABLE claims ADD COLUMN spawn_x DOUBLE DEFAULT 0");
            stmt.execute("ALTER TABLE claims ADD COLUMN spawn_y DOUBLE DEFAULT 0");
            stmt.execute("ALTER TABLE claims ADD COLUMN spawn_z DOUBLE DEFAULT 0");
            stmt.execute("ALTER TABLE claims ADD COLUMN spawn_yaw FLOAT DEFAULT 0");
            stmt.execute("ALTER TABLE claims ADD COLUMN has_spawn BOOLEAN DEFAULT 0");
        } catch (SQLException ignored) {}
    }

    // === Players ===

    public double getPlayerBalance(UUID uuid) {
        String sql = "SELECT balance FROM players WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble("balance");
        } catch (SQLException e) { e.printStackTrace(); }
        return 1000.0;
    }

    public void updatePlayerBalance(UUID uuid, double amount) {
        String sql = "INSERT OR REPLACE INTO players (uuid, balance) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setDouble(2, amount);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // === Claims ===

    public void saveClaim(ClaimData data) {
        String sql = "INSERT INTO claims (id, owner, minX, minY, minZ, maxX, maxY, maxZ, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, data.id());
            ps.setString(2, data.ownerUUID());
            ps.setInt(3, data.minX());
            ps.setInt(4, data.minY());
            ps.setInt(5, data.minZ());
            ps.setInt(6, data.maxX());
            ps.setInt(7, data.maxY());
            ps.setInt(8, data.maxZ());
            ps.setLong(9, data.expiresAt());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<ClaimData> loadAllClaims() {
        List<ClaimData> claims = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM claims")) {
            while (rs.next()) {
                String id = rs.getString("id");
                ClaimData claim = new ClaimData(id, rs.getString("owner"),
                        rs.getInt("minX"), rs.getInt("minY"), rs.getInt("minZ"),
                        rs.getInt("maxX"), rs.getInt("maxY"), rs.getInt("maxZ"),
                        rs.getLong("expires_at"));
                for (String uuid : loadCoopMembers(id)) {
                    claim.addCoopMember(uuid);
                }
                if (rs.getBoolean("has_spawn")) {
                    claim.setSpawn(rs.getDouble("spawn_x"), rs.getDouble("spawn_y"), rs.getDouble("spawn_z"), rs.getFloat("spawn_yaw"));
                }
                loadClaimFlags(claim);
                loadMemberPermissions(claim);
                claims.add(claim);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return claims;
    }

    public void updateClaimBounds(String claimId, int minX, int minZ, int maxX, int maxZ) {
        String sql = "UPDATE claims SET minX=?, minZ=?, maxX=?, maxZ=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, minX); ps.setInt(2, minZ);
            ps.setInt(3, maxX); ps.setInt(4, maxZ);
            ps.setString(5, claimId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void updateClaimExpiration(String claimId, long expiresAt) {
        String sql = "UPDATE claims SET expires_at=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, expiresAt);
            ps.setString(2, claimId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // === Coops ===

    public void addCoopMember(String claimId, String playerUUID) {
        String sql = "INSERT OR IGNORE INTO claim_coops (claim_id, player_uuid) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, claimId); ps.setString(2, playerUUID);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void removeCoopMember(String claimId, String playerUUID) {
        String sql = "DELETE FROM claim_coops WHERE claim_id=? AND player_uuid=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, claimId); ps.setString(2, playerUUID);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private List<String> loadCoopMembers(String claimId) {
        List<String> members = new ArrayList<>();
        String sql = "SELECT player_uuid FROM claim_coops WHERE claim_id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, claimId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) members.add(rs.getString("player_uuid"));
        } catch (SQLException e) { e.printStackTrace(); }
        return members;
    }

    // === Admins ===

    public void addAdmin(String playerUUID) {
        String sql = "INSERT OR IGNORE INTO admins (player_uuid) VALUES (?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUUID);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void removeAdmin(String playerUUID) {
        String sql = "DELETE FROM admins WHERE player_uuid=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUUID);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<String> loadAdmins() {
        List<String> admins = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT player_uuid FROM admins")) {
            while (rs.next()) admins.add(rs.getString("player_uuid"));
        } catch (SQLException e) { e.printStackTrace(); }
        return admins;
    }

    // === Claim Flags ===

    private void loadClaimFlags(ClaimData claim) {
        String sql = "SELECT flag, enabled FROM claim_flags WHERE claim_id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, claim.id());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                try {
                    ClaimFlag flag = ClaimFlag.valueOf(rs.getString("flag"));
                    claim.setFlag(flag, rs.getBoolean("enabled"));
                } catch (IllegalArgumentException ignored) {}
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void saveClaimFlag(String claimId, ClaimFlag flag, boolean enabled) {
        String sql = "INSERT OR REPLACE INTO claim_flags (claim_id, flag, enabled) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, claimId);
            ps.setString(2, flag.name());
            ps.setBoolean(3, enabled);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // === Member Permissions ===

    private void loadMemberPermissions(ClaimData claim) {
        String sql = "SELECT player_uuid, permission FROM member_permissions WHERE claim_id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, claim.id());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String uuid = rs.getString("player_uuid");
                try {
                    MemberPermission perm = MemberPermission.valueOf(rs.getString("permission"));
                    claim.setMemberPermission(uuid, perm, true);
                } catch (IllegalArgumentException ignored) {}
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void saveMemberPermission(String claimId, String playerUUID, MemberPermission perm, boolean granted) {
        if (granted) {
            String sql = "INSERT OR IGNORE INTO member_permissions (claim_id, player_uuid, permission) VALUES (?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, claimId); ps.setString(2, playerUUID); ps.setString(3, perm.name());
                ps.executeUpdate();
            } catch (SQLException e) { e.printStackTrace(); }
        } else {
            String sql = "DELETE FROM member_permissions WHERE claim_id=? AND player_uuid=? AND permission=?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, claimId); ps.setString(2, playerUUID); ps.setString(3, perm.name());
                ps.executeUpdate();
            } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    public void deleteAllMemberPermissions(String claimId, String playerUUID) {
        String sql = "DELETE FROM member_permissions WHERE claim_id=? AND player_uuid=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, claimId); ps.setString(2, playerUUID);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // === Claim Spawn ===

    public void saveClaimSpawn(String claimId, double x, double y, double z, float yaw) {
        String sql = "UPDATE claims SET spawn_x=?, spawn_y=?, spawn_z=?, spawn_yaw=?, has_spawn=1 WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDouble(1, x); ps.setDouble(2, y); ps.setDouble(3, z);
            ps.setFloat(4, yaw); ps.setString(5, claimId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // === Teleport Usage ===

    public int getTeleportUsage(String playerUUID, String date) {
        String sql = "SELECT count FROM teleport_usage WHERE player_uuid=? AND usage_date=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUUID); ps.setString(2, date);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("count");
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public void incrementTeleportUsage(String playerUUID, String date) {
        String sql = "INSERT OR REPLACE INTO teleport_usage (player_uuid, usage_date, count) VALUES (?, ?, COALESCE((SELECT count FROM teleport_usage WHERE player_uuid=? AND usage_date=?), 0) + 1)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUUID); ps.setString(2, date);
            ps.setString(3, playerUUID); ps.setString(4, date);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }
}
