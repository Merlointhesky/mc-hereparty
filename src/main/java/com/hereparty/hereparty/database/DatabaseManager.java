package com.hereparty.hereparty.database;

import com.hereparty.hereparty.HerePartyPlugin;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private Connection connection;

    public void connect() {
        try {
            File dataFolder = HerePartyPlugin.getInstance().getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            File dbFile = new File(dataFolder, "database.db");
            String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
            connection = DriverManager.getConnection(url);
            HerePartyPlugin.getInstance().getLogger().info("Connected to SQLite database.");
            initializeTables();
        } catch (SQLException e) {
            HerePartyPlugin.getInstance().getLogger().severe("Failed to connect to database: " + e.getMessage());
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void initializeTables() {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS parties (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT UNIQUE NOT NULL," +
                    "level INTEGER DEFAULT 1," +
                    "xp INTEGER DEFAULT 0" +
                    ");");

            statement.execute("CREATE TABLE IF NOT EXISTS party_members (" +
                    "uuid TEXT PRIMARY KEY," +
                    "party_id INTEGER," +
                    "rank TEXT DEFAULT 'MEMBER'," +
                    "FOREIGN KEY(party_id) REFERENCES parties(id)" +
                    ");");

            statement.execute("CREATE TABLE IF NOT EXISTS party_mail (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "sender_uuid TEXT," +
                    "recipient_uuid TEXT," +
                    "message TEXT," +
                    "timestamp INTEGER," +
                    "read INTEGER DEFAULT 0" +
                    ");");

            statement.execute("CREATE TABLE IF NOT EXISTS party_box (" +
                    "party_id INTEGER PRIMARY KEY," +
                    "base64_inventory_data TEXT," +
                    "FOREIGN KEY(party_id) REFERENCES parties(id)" +
                    ");");

            statement.execute("CREATE TABLE IF NOT EXISTS party_rivalries (" +
                    "party_id_1 INTEGER," +
                    "party_id_2 INTEGER," +
                    "PRIMARY KEY (party_id_1, party_id_2)," +
                    "FOREIGN KEY(party_id_1) REFERENCES parties(id)," +
                    "FOREIGN KEY(party_id_2) REFERENCES parties(id)" +
                    ");");

            statement.execute("CREATE TABLE IF NOT EXISTS party_quests (" +
                    "party_id INTEGER," +
                    "quest_type TEXT," +
                    "progress INTEGER DEFAULT 0," +
                    "target INTEGER," +
                    "completed INTEGER DEFAULT 0," +
                    "date TEXT," +
                    "PRIMARY KEY (party_id, quest_type, date)," +
                    "FOREIGN KEY(party_id) REFERENCES parties(id)" +
                    ");");
            
        } catch (SQLException e) {
            HerePartyPlugin.getInstance().getLogger().severe("Failed to initialize database tables: " + e.getMessage());
        }
    }

    public int createParty(String name) {
        String sql = "INSERT INTO parties(name) VALUES(?)";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, name);
            pstmt.executeUpdate();
            try (java.sql.ResultSet rs = pstmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public void addMember(int partyId, String uuid, String rank) {
        String sql = "INSERT INTO party_members(uuid, party_id, rank) VALUES(?, ?, ?)";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid);
            pstmt.setInt(2, partyId);
            pstmt.setString(3, rank);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public com.hereparty.hereparty.models.Party getPartyByPlayer(String uuid) {
        String sql = "SELECT p.* FROM parties p JOIN party_members pm ON p.id = pm.party_id WHERE pm.uuid = ?";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid);
            try (java.sql.ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new com.hereparty.hereparty.models.Party(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("level"),
                        rs.getInt("xp")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public com.hereparty.hereparty.models.Party getPartyByName(String name) {
        String sql = "SELECT * FROM parties WHERE name = ? COLLATE NOCASE";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, name);
            try (java.sql.ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new com.hereparty.hereparty.models.Party(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("level"),
                        rs.getInt("xp")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void sendMail(String senderUuid, String recipientUuid, String message) {
        String sql = "INSERT INTO party_mail(sender_uuid, recipient_uuid, message, timestamp, read) VALUES(?, ?, ?, ?, 0)";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, senderUuid);
            pstmt.setString(2, recipientUuid);
            pstmt.setString(3, message);
            pstmt.setLong(4, System.currentTimeMillis());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean hasUnreadMail(String recipientUuid) {
        String sql = "SELECT COUNT(*) FROM party_mail WHERE recipient_uuid = ? AND read = 0";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, recipientUuid);
            try (java.sql.ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public java.util.List<String> getUnreadMail(String recipientUuid) {
        java.util.List<String> messages = new java.util.ArrayList<>();
        String sql = "SELECT * FROM party_mail WHERE recipient_uuid = ? AND read = 0 ORDER BY timestamp ASC";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, recipientUuid);
            try (java.sql.ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    messages.add(rs.getString("message"));
                }
            }
            
            String updateSql = "UPDATE party_mail SET read = 1 WHERE recipient_uuid = ?";
            try (java.sql.PreparedStatement updateStmt = connection.prepareStatement(updateSql)) {
                updateStmt.setString(1, recipientUuid);
                updateStmt.executeUpdate();
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return messages;
    }

    public void savePartyBox(int partyId, String base64) {
        String sql = "INSERT INTO party_box(party_id, base64_inventory_data) VALUES(?, ?) " +
                     "ON CONFLICT(party_id) DO UPDATE SET base64_inventory_data = ?";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, partyId);
            pstmt.setString(2, base64);
            pstmt.setString(3, base64);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public String getPartyBox(int partyId) {
        String sql = "SELECT base64_inventory_data FROM party_box WHERE party_id = ?";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, partyId);
            try (java.sql.ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("base64_inventory_data");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void setRivalry(int partyId1, int partyId2) {
        String sql = "INSERT OR IGNORE INTO party_rivalries(party_id_1, party_id_2) VALUES(?, ?)";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            // Store smaller ID first to avoid duplicate pairs
            int p1 = Math.min(partyId1, partyId2);
            int p2 = Math.max(partyId1, partyId2);
            pstmt.setInt(1, p1);
            pstmt.setInt(2, p2);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean isRival(int partyId1, int partyId2) {
        String sql = "SELECT 1 FROM party_rivalries WHERE party_id_1 = ? AND party_id_2 = ?";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            int p1 = Math.min(partyId1, partyId2);
            int p2 = Math.max(partyId1, partyId2);
            pstmt.setInt(1, p1);
            pstmt.setInt(2, p2);
            try (java.sql.ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void incrementQuest(int partyId, String questType, int amount, String date, int target) {
        String sql = "INSERT INTO party_quests(party_id, quest_type, progress, target, date) VALUES(?, ?, ?, ?, ?) " +
                     "ON CONFLICT(party_id, quest_type, date) DO UPDATE SET progress = progress + ?";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, partyId);
            pstmt.setString(2, questType);
            pstmt.setInt(3, amount);
            pstmt.setInt(4, target);
            pstmt.setString(5, date);
            pstmt.setInt(6, amount);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public int getQuestProgress(int partyId, String questType, String date) {
        String sql = "SELECT progress FROM party_quests WHERE party_id = ? AND quest_type = ? AND date = ?";
        try (java.sql.PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, partyId);
            pstmt.setString(2, questType);
            pstmt.setString(3, date);
            try (java.sql.ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("progress");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public void addPartyXp(int partyId, int amount) {
        String sqlSelect = "SELECT level, xp FROM parties WHERE id = ?";
        String sqlUpdate = "UPDATE parties SET level = ?, xp = ? WHERE id = ?";
        try {
            int currentLevel = 1;
            int currentXp = 0;
            try (java.sql.PreparedStatement pstmtSelect = connection.prepareStatement(sqlSelect)) {
                pstmtSelect.setInt(1, partyId);
                try (java.sql.ResultSet rs = pstmtSelect.executeQuery()) {
                    if (rs.next()) {
                        currentLevel = rs.getInt("level");
                        currentXp = rs.getInt("xp");
                    }
                }
            }
            
            currentXp += amount;
            int requiredXp = currentLevel * 1000;
            boolean leveledUp = false;
            while (currentXp >= requiredXp) {
                currentXp -= requiredXp;
                currentLevel++;
                requiredXp = currentLevel * 1000;
                leveledUp = true;
            }
            
            try (java.sql.PreparedStatement pstmtUpdate = connection.prepareStatement(sqlUpdate)) {
                pstmtUpdate.setInt(1, currentLevel);
                pstmtUpdate.setInt(2, currentXp);
                pstmtUpdate.setInt(3, partyId);
                pstmtUpdate.executeUpdate();
            }
            
            if (leveledUp) {
                org.bukkit.Bukkit.broadcastMessage(org.bukkit.ChatColor.GOLD + "[Party] " + org.bukkit.ChatColor.YELLOW + "Party ID " + partyId + " has leveled up to Level " + currentLevel + "!");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public Connection getConnection() {
        return connection;
    }
}
