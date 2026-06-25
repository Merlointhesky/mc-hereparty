package com.hereparty.hereparty.listeners;

import com.hereparty.hereparty.HerePartyPlugin;
import com.hereparty.hereparty.database.DatabaseManager;
import org.bukkit.ChatColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class MailListener implements Listener {

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
        if (db.hasUnreadMail(event.getPlayer().getUniqueId().toString())) {
            event.getPlayer().sendMessage(ChatColor.GOLD + "[✉] You have unread Party Mail!");
            event.getPlayer().sendMessage(ChatColor.YELLOW + "Type " + ChatColor.AQUA + "/party inbox" + ChatColor.YELLOW + " to read it.");
        }
    }
}
