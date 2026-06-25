package com.hereparty.hereparty.listeners;

import com.hereparty.hereparty.HerePartyPlugin;
import com.hereparty.hereparty.database.DatabaseManager;
import com.hereparty.hereparty.models.Party;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionType;
import org.bukkit.inventory.meta.PotionMeta;

public class QuestListener implements Listener {

    public static String getActiveQuestType(String date) {
        int index = Math.abs(date.hashCode()) % 3;
        if (index == 0) return "SLAY_BOSSES";
        if (index == 1) return "CLEAR_BASTION";
        return "BREW_POTIONS";
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer != null) {
            String today = java.time.LocalDate.now().toString();
            if (!"SLAY_BOSSES".equals(getActiveQuestType(today))) return;

            if (event.getEntity().getType() == org.bukkit.entity.EntityType.PHANTOM && event.getEntity().getCustomName() != null && event.getEntity().getCustomName().contains("Boss")) {
                DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
                Party party = db.getPartyByPlayer(killer.getUniqueId().toString());
                if (party != null) {
                    int progress = db.getQuestProgress(party.getId(), "SLAY_BOSSES", today);
                    if (progress >= 5) return; // Already completed

                    db.incrementQuest(party.getId(), "SLAY_BOSSES", 1, today, 5);
                    progress = db.getQuestProgress(party.getId(), "SLAY_BOSSES", today);
                    
                    if (progress == 5) {
                        killer.sendMessage(ChatColor.GREEN + "Party Quest Complete! Your party defeated 5 Boss Phantoms.");
                        db.addPartyXp(party.getId(), 500);
                        Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), "kroins add " + killer.getName() + " 100");
                    } else if (progress < 5) {
                        killer.sendMessage(ChatColor.YELLOW + "Party Quest Progress: " + progress + "/5 Boss Phantoms defeated.");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onBrew(BrewEvent event) {
        if (!Bukkit.getPluginManager().isPluginEnabled("HereAlky")) return;

        String today = java.time.LocalDate.now().toString();
        if (!"BREW_POTIONS".equals(getActiveQuestType(today))) return;

        var alky = com.herealky.herealky.HereAlkyPlugin.getInstance();
        var standLoc = event.getBlock().getLocation();
        Player activePlayer = null;
        for (Player p : Bukkit.getOnlinePlayers()) {
            var c = alky.getBrewConfigManager().getPlayerConfig(p.getUniqueId());
            if (c != null && c.getRegisteredStands().contains(standLoc)) {
                activePlayer = p;
                break;
            }
        }
        if (activePlayer == null) return;

        final Player player = activePlayer;
        Bukkit.getScheduler().runTask(HerePartyPlugin.getInstance(), () -> {
            if (event.getBlock().getType() != Material.BREWING_STAND) return;
            org.bukkit.block.BrewingStand stand = (org.bukkit.block.BrewingStand) event.getBlock().getState();
            org.bukkit.inventory.BrewerInventory inv = stand.getInventory();

            int brewedCount = 0;
            for (int s = 0; s < 3; s++) {
                ItemStack item = inv.getItem(s);
                if (item != null && item.getType() == Material.POTION) {
                    PotionMeta meta = (PotionMeta) item.getItemMeta();
                    if (meta != null) {
                        PotionType type = meta.getBasePotionType();
                        if (type != null && type.name().contains("STRONG")) {
                            brewedCount++;
                        }
                    }
                }
            }

            if (brewedCount > 0) {
                DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
                Party party = db.getPartyByPlayer(player.getUniqueId().toString());
                if (party != null) {
                    int progress = db.getQuestProgress(party.getId(), "BREW_POTIONS", today);
                    if (progress >= 50) return; // Already completed

                    db.incrementQuest(party.getId(), "BREW_POTIONS", brewedCount, today, 50);
                    progress = db.getQuestProgress(party.getId(), "BREW_POTIONS", today);
                    
                    if (progress >= 50) {
                        player.sendMessage(ChatColor.GREEN + "Party Quest Complete! Your party brewed 50 Tier-2 potions.");
                        db.addPartyXp(party.getId(), 800);
                        Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), "kroins add " + player.getName() + " 150");
                    } else {
                        player.sendMessage(ChatColor.YELLOW + "Party Quest Progress: " + progress + "/50 Tier-2 potions brewed.");
                    }
                }
            }
        });
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getFrom().getChunk().equals(event.getTo().getChunk())) {
            return;
        }

        String today = java.time.LocalDate.now().toString();
        if (!"CLEAR_BASTION".equals(getActiveQuestType(today))) return;

        Player player = event.getPlayer();
        org.bukkit.Chunk chunk = event.getTo().getChunk();
        
        boolean insideBastion = false;
        try {
            for (org.bukkit.generator.structure.GeneratedStructure genStruct : player.getWorld().getStructures(chunk.getX(), chunk.getZ())) {
                org.bukkit.NamespacedKey key = org.bukkit.Registry.STRUCTURE.getKey(genStruct.getStructure());
                if (key != null && key.toString().contains("bastion_remnant")) {
                    insideBastion = true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        if (insideBastion) {
            DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
            Party party = db.getPartyByPlayer(player.getUniqueId().toString());
            if (party != null) {
                int progress = db.getQuestProgress(party.getId(), "CLEAR_BASTION", today);
                if (progress < 1) {
                    db.incrementQuest(party.getId(), "CLEAR_BASTION", 1, today, 1);
                    player.sendMessage(ChatColor.GREEN + "Party Quest Complete! Your party entered and cleared a Nether Bastion.");
                    db.addPartyXp(party.getId(), 1000);
                    Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), "kroins add " + player.getName() + " 200");
                }
            }
        }
    }
}
