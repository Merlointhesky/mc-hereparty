package com.hereparty.hereparty.listeners;

import com.hereparty.hereparty.HerePartyPlugin;
import com.hereparty.hereparty.database.DatabaseManager;
import com.hereparty.hereparty.models.Party;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class RivalryListener implements Listener {

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        if (killer != null) {
            DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
            Party victimParty = db.getPartyByPlayer(victim.getUniqueId().toString());
            Party killerParty = db.getPartyByPlayer(killer.getUniqueId().toString());

            if (victimParty != null && killerParty != null && victimParty.getId() != killerParty.getId()) {
                if (db.isRival(victimParty.getId(), killerParty.getId())) {
                    killer.sendMessage(ChatColor.GOLD + "You slayed a rival party member! Rewarded 500 Kroins.");
                    // Fallback using server dispatch command if HereShoppy API isn't statically imported
                    Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), "kroins add " + killer.getName() + " 500");

                    // Spawn physical Bounty Tag drop
                    org.bukkit.inventory.ItemStack bountyTag = new org.bukkit.inventory.ItemStack(org.bukkit.Material.NAME_TAG);
                    org.bukkit.inventory.meta.ItemMeta meta = bountyTag.getItemMeta();
                    if (meta != null) {
                        meta.setDisplayName(ChatColor.RED + "Bounty Tag: " + victim.getName());
                        meta.setLore(java.util.List.of(
                            ChatColor.GRAY + "Proof of slaying a rival party member.",
                            ChatColor.GRAY + "Victim: " + victim.getName(),
                            ChatColor.GRAY + "Killer: " + killer.getName(),
                            ChatColor.GRAY + "Party: " + victimParty.getName()
                        ));
                        bountyTag.setItemMeta(meta);
                    }
                    event.getDrops().add(bountyTag);
                }
            }
        }
    }
}
