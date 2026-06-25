package com.hereparty.hereparty.listeners;

import com.hereparty.hereparty.HerePartyPlugin;
import com.hereparty.hereparty.database.DatabaseManager;
import com.hereparty.hereparty.models.Party;
import com.hereparty.hereparty.utils.InventoryUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.block.Sign;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PartyBoxListener implements Listener {

    public static final Map<UUID, Integer> openBoxes = new HashMap<>();

    @EventHandler
    public void onSignChange(SignChangeEvent event) {
        if ("[Here Party!]".equalsIgnoreCase(event.getLine(0))) {
            DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
            Party party = db.getPartyByPlayer(event.getPlayer().getUniqueId().toString());
            
            if (party == null) {
                event.getPlayer().sendMessage(ChatColor.RED + "You must be in a party to create a Party Box.");
                event.setLine(0, ChatColor.RED + "[Error]");
                return;
            }
            
            event.setLine(0, ChatColor.DARK_PURPLE + "[Here Party!]");
            event.setLine(1, ChatColor.GOLD + party.getName());
            event.getPlayer().sendMessage(ChatColor.GREEN + "Party Box created!");
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) return;

        // Check if clicked block is a sign attached to a chest, or a chest with a sign on it.
        // For simplicity, we just check if they click the sign directly.
        if (clickedBlock.getState() instanceof Sign) {
            Sign sign = (Sign) clickedBlock.getState();
            if (ChatColor.stripColor(sign.getLine(0)).equalsIgnoreCase("[Here Party!]")) {
                event.setCancelled(true);
                
                DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
                Party party = db.getPartyByPlayer(event.getPlayer().getUniqueId().toString());
                
                if (party == null) {
                    event.getPlayer().sendMessage(ChatColor.RED + "You are not in a party!");
                    return;
                }
                
                String partyNameOnSign = ChatColor.stripColor(sign.getLine(1));
                if (!party.getName().equalsIgnoreCase(partyNameOnSign)) {
                    event.getPlayer().sendMessage(ChatColor.RED + "This box belongs to another party!");
                    return;
                }

                openPartyBox(event.getPlayer(), party);
            }
        }
    }

    public static void openPartyBox(org.bukkit.entity.Player player, Party party) {
        DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
        String base64 = db.getPartyBox(party.getId());
        
        Inventory inv;
        if (base64 != null && !base64.isEmpty()) {
            inv = InventoryUtils.inventoryFromBase64(base64, ChatColor.DARK_PURPLE + "Party Box - " + party.getName());
        } else {
            // Default to 54 slots (double chest size)
            inv = Bukkit.createInventory(null, 54, ChatColor.DARK_PURPLE + "Party Box - " + party.getName());
        }
        
        openBoxes.put(player.getUniqueId(), party.getId());
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        if (openBoxes.containsKey(playerId)) {
            int partyId = openBoxes.get(playerId);
            openBoxes.remove(playerId);
            
            Inventory inv = event.getInventory();
            String base64 = InventoryUtils.inventoryToBase64(inv);
            
            DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
            db.savePartyBox(partyId, base64);
        }
    }
}
