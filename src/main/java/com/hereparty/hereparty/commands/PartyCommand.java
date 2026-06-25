package com.hereparty.hereparty.commands;

import com.hereparty.hereparty.HerePartyPlugin;
import com.hereparty.hereparty.database.DatabaseManager;
import com.hereparty.hereparty.models.Party;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.UUID;

public class PartyCommand implements CommandExecutor {

    // Target UUID -> Inviter UUID
    private final HashMap<UUID, UUID> pendingInvites = new HashMap<>();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use party commands.");
            return true;
        }

        Player player = (Player) sender;
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /party <create|invite|accept>");
            return true;
        }

        DatabaseManager db = HerePartyPlugin.getInstance().getDatabaseManager();
        String subCmd = args[0].toLowerCase();

        if (subCmd.equals("create")) {
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "Usage: /party create <name>");
                return true;
            }
            String partyName = args[1];

            Party existing = db.getPartyByPlayer(player.getUniqueId().toString());
            if (existing != null) {
                player.sendMessage(ChatColor.RED + "You are already in a party!");
                return true;
            }

            if (db.getPartyByName(partyName) != null) {
                player.sendMessage(ChatColor.RED + "A party with that name already exists!");
                return true;
            }

            int partyId = db.createParty(partyName);
            if (partyId != -1) {
                db.addMember(partyId, player.getUniqueId().toString(), "LEADER");
                player.sendMessage(ChatColor.GREEN + "Party '" + partyName + "' created successfully!");
                Bukkit.broadcastMessage(ChatColor.GOLD + player.getName() + " has founded the party: " + partyName);
            } else {
                player.sendMessage(ChatColor.RED + "Failed to create party.");
            }
            return true;
        }

        if (subCmd.equals("invite")) {
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "Usage: /party invite <player>");
                return true;
            }
            Party party = db.getPartyByPlayer(player.getUniqueId().toString());
            if (party == null) {
                player.sendMessage(ChatColor.RED + "You are not in a party!");
                return true;
            }

            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                player.sendMessage(ChatColor.RED + "Player not found or offline.");
                return true;
            }

            if (db.getPartyByPlayer(target.getUniqueId().toString()) != null) {
                player.sendMessage(ChatColor.RED + "That player is already in a party.");
                return true;
            }

            pendingInvites.put(target.getUniqueId(), player.getUniqueId());
            target.sendMessage(ChatColor.AQUA + player.getName() + " has invited you to join the party " + ChatColor.GOLD + party.getName() + ChatColor.AQUA + "!");
            target.sendMessage(ChatColor.AQUA + "Type " + ChatColor.GREEN + "/party accept" + ChatColor.AQUA + " to join.");
            player.sendMessage(ChatColor.GREEN + "Invitation sent to " + target.getName() + ".");
            return true;
        }

        if (subCmd.equals("accept")) {
            UUID inviterId = pendingInvites.get(player.getUniqueId());
            if (inviterId == null) {
                player.sendMessage(ChatColor.RED + "You have no pending party invitations.");
                return true;
            }

            Party party = db.getPartyByPlayer(inviterId.toString());
            if (party == null) {
                player.sendMessage(ChatColor.RED + "The party that invited you no longer exists.");
                pendingInvites.remove(player.getUniqueId());
                return true;
            }

            db.addMember(party.getId(), player.getUniqueId().toString(), "MEMBER");
            pendingInvites.remove(player.getUniqueId());
            player.sendMessage(ChatColor.GREEN + "You have joined the party " + ChatColor.GOLD + party.getName() + ChatColor.GREEN + "!");
            
            Player inviter = Bukkit.getPlayer(inviterId);
            if (inviter != null) {
                inviter.sendMessage(ChatColor.GREEN + player.getName() + " has joined the party!");
            }
            return true;
        }

        if (subCmd.equals("mail")) {
            if (args.length < 3) {
                player.sendMessage(ChatColor.RED + "Usage: /party mail <player> <message>");
                return true;
            }
            Player target = Bukkit.getPlayer(args[1]);
            String targetUuid = "";
            if (target != null) {
                targetUuid = target.getUniqueId().toString();
            } else {
                org.bukkit.OfflinePlayer offlineTarget = Bukkit.getOfflinePlayer(args[1]);
                if (!offlineTarget.hasPlayedBefore() && !offlineTarget.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Player not found.");
                    return true;
                }
                targetUuid = offlineTarget.getUniqueId().toString();
            }
            
            StringBuilder sb = new StringBuilder();
            for (int i = 2; i < args.length; i++) {
                sb.append(args[i]).append(" ");
            }
            db.sendMail(player.getUniqueId().toString(), targetUuid, sb.toString().trim());
            player.sendMessage(ChatColor.GREEN + "Mail sent to " + args[1] + ".");
            if (target != null && target.isOnline()) {
                target.sendMessage(ChatColor.GOLD + "[✉] " + ChatColor.YELLOW + player.getName() + " sent you Party Mail! Type " + ChatColor.AQUA + "/party inbox" + ChatColor.YELLOW + " to read it.");
            }
            return true;
        }

        if (subCmd.equals("inbox")) {
            java.util.List<String> unread = db.getUnreadMail(player.getUniqueId().toString());
            if (unread.isEmpty()) {
                player.sendMessage(ChatColor.YELLOW + "You have no unread mail.");
                return true;
            }
            player.sendMessage(ChatColor.GOLD + "--- Unread Party Mail ---");
            for (String msg : unread) {
                player.sendMessage(ChatColor.GRAY + "- " + ChatColor.WHITE + msg);
            }
            return true;
        }

        if (subCmd.equals("rival")) {
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "Usage: /party rival <party_name>");
                return true;
            }
            Party myParty = db.getPartyByPlayer(player.getUniqueId().toString());
            if (myParty == null) {
                player.sendMessage(ChatColor.RED + "You are not in a party!");
                return true;
            }

            Party targetParty = db.getPartyByName(args[1]);
            if (targetParty == null) {
                player.sendMessage(ChatColor.RED + "Party not found.");
                return true;
            }

            if (myParty.getId() == targetParty.getId()) {
                player.sendMessage(ChatColor.RED + "You cannot declare rivalry with your own party.");
                return true;
            }

            db.setRivalry(myParty.getId(), targetParty.getId());
            Bukkit.broadcastMessage(ChatColor.DARK_RED + "[Rivalry] " + ChatColor.GOLD + myParty.getName() + " and " + targetParty.getName() + " are now rivals!");
            return true;
        }

        if (subCmd.equals("box")) {
            Party party = db.getPartyByPlayer(player.getUniqueId().toString());
            if (party == null) {
                player.sendMessage(ChatColor.RED + "You are not in a party!");
                return true;
            }
            com.hereparty.hereparty.listeners.PartyBoxListener.openPartyBox(player, party);
            return true;
        }

        if (subCmd.equals("status")) {
            Party myParty = db.getPartyByPlayer(player.getUniqueId().toString());
            if (myParty == null) {
                player.sendMessage(ChatColor.RED + "You are not in a party!");
                return true;
            }
            
            String today = java.time.LocalDate.now().toString();
            String questType = com.hereparty.hereparty.listeners.QuestListener.getActiveQuestType(today);
            int progress = db.getQuestProgress(myParty.getId(), questType, today);
            
            player.sendMessage(ChatColor.GOLD + "=== " + myParty.getName() + " Status ===");
            player.sendMessage(ChatColor.YELLOW + "Level: " + ChatColor.WHITE + myParty.getLevel());
            player.sendMessage(ChatColor.YELLOW + "XP: " + ChatColor.WHITE + myParty.getXp());
            
            if ("SLAY_BOSSES".equals(questType)) {
                player.sendMessage(ChatColor.YELLOW + "Daily Quest: Slay Boss Phantoms");
                player.sendMessage(ChatColor.AQUA + "Progress: " + progress + " / 5");
            } else if ("CLEAR_BASTION".equals(questType)) {
                player.sendMessage(ChatColor.YELLOW + "Daily Quest: Clear a Nether Bastion");
                player.sendMessage(ChatColor.AQUA + "Progress: " + progress + " / 1");
            } else {
                player.sendMessage(ChatColor.YELLOW + "Daily Quest: Brew 50 Tier-2 HereAlky Potions");
                player.sendMessage(ChatColor.AQUA + "Progress: " + progress + " / 50");
            }
            return true;
        }

        player.sendMessage(ChatColor.RED + "Unknown subcommand. Usage: /party <create|invite|accept|mail|inbox|box|rival|status>");
        return true;
    }
}
