package com.hereparty.hereparty;

import org.bukkit.plugin.java.JavaPlugin;
import com.hereparty.hereparty.database.DatabaseManager;
import com.hereparty.hereparty.commands.PartyCommand;
import com.hereparty.hereparty.listeners.MailListener;
import com.hereparty.hereparty.listeners.PartyBoxListener;
import com.hereparty.hereparty.listeners.RivalryListener;
import com.hereparty.hereparty.listeners.QuestListener;

public class HerePartyPlugin extends JavaPlugin {

    private static HerePartyPlugin instance;
    private DatabaseManager databaseManager;

    @Override
    public void onEnable() {
        instance = this;
        getLogger().info("HereParty has been enabled!");
        
        databaseManager = new DatabaseManager();
        databaseManager.connect();
        
        getCommand("hereparty").setExecutor(new PartyCommand());
        
        getServer().getPluginManager().registerEvents(new MailListener(), this);
        getServer().getPluginManager().registerEvents(new PartyBoxListener(), this);
        getServer().getPluginManager().registerEvents(new RivalryListener(), this);
        getServer().getPluginManager().registerEvents(new QuestListener(), this);
    }

    @Override
    public void onDisable() {
        getLogger().info("HereParty has been disabled!");
        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    public static HerePartyPlugin getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
}
