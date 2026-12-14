package org.moboxmc.MoBoxGame.Hunter.Service;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerStatus;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.Util.DirectionUtil;
import org.moboxmc.MoBoxGame.Hunter.Util.HunterText;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 猎人指南针追踪、冷却与目标刷新。
 */
public final class CompassService {
    private final NamespacedKey compassKey;
    private final MessageService messages;
    private final LibLogger logger;

    public CompassService(org.bukkit.plugin.Plugin plugin,MessageService messages,LibLogger logger) {
        this.compassKey = new NamespacedKey(plugin,"tracking_compass");
        this.messages = messages;
        this.logger = logger;
    }

    public void give(Player player,HunterConfig config) {
        if (player == null || !config.isCompassEnabled()) {
            return;
        }
        ItemStack item = new ItemStack(Material.COMPASS,1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(messages.get("compass.item-name"));
            List<String> loreTemplate = messages.getList("compass.item-lore");
            List<String> lore = new ArrayList<String>(loreTemplate.size());
            for (int i = 0; i < loreTemplate.size(); i++) {
                lore.add(loreTemplate.get(i).replace("{cooldown}",String.valueOf(config.getCompassCooldownSeconds())));
            }
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(compassKey,PersistentDataType.BYTE,Byte.valueOf((byte) 1));
            item.setItemMeta(meta);
        }
        Map<Integer,ItemStack> leftovers = player.getInventory().addItem(item);
        if (!leftovers.isEmpty()) {
            for (ItemStack leftover : leftovers.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(),leftover);
            }
        }
        player.updateInventory();
    }

    public boolean hasTrackingCompass(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isTrackingCompass(contents[i])) {
                return true;
            }
        }
        return false;
    }
    public boolean isTrackingCompass(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(compassKey,PersistentDataType.BYTE);
    }

    public void remove(Player player) {
        if (player == null) {
            return;
        }
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isTrackingCompass(contents[i])) {
                player.getInventory().setItem(i,null);
            }
        }
        player.updateInventory();
    }

    /**
     * 自动刷新指南针目标，不发送冷却提示。
     */
    public void refreshTarget(Player player,GamePlayer hunter,List<GamePlayer> players,HunterConfig config) {
        if (player == null || hunter == null || !config.isCompassEnabled()) {
            return;
        }
        if (hunter.getRole() != PlayerRole.HUNTER || !hunter.isAlive() || player.getGameMode() == org.bukkit.GameMode.SPECTATOR) {
            return;
        }
        GamePlayer target = nearest(player,hunter,players,config,true);
        if (target != null) {
            Location location = target.getOnlinePlayer() == null ? target.getLastLocation() : target.getOnlinePlayer().getLocation();
            if (location != null) {
                player.setCompassTarget(location);
            }
        }
    }

    /**
     * 玩家主动使用指南针，应用冷却并显示距离/方向。
     */
    public void use(Player player,GamePlayer hunter,List<GamePlayer> players,HunterConfig config) {
        long now = System.currentTimeMillis();
        long cooldownMillis = config.getCompassCooldownSeconds() * 1000L;
        long usedAt = hunter.getLastCompassUseAt();
        if (cooldownMillis > 0L && now - usedAt < cooldownMillis) {
            long remain = (cooldownMillis - (now - usedAt) + 999L) / 1000L;
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("seconds",String.valueOf(remain));
            player.sendMessage(HunterText.prefixed(messages,"compass.cooldown",placeholders));
            return;
        }
        GamePlayer target = nearest(player,hunter,players,config,false);
        if (target == null) {
            if (config.isCompassSameWorldOnly()) {
                showOtherWorld(player,hunter,players);
            } else {
                player.sendMessage(messages.getWithPrefix("compass.no-target"));
            }
            return;
        }
        Player targetPlayer = target.getOnlinePlayer();
        Location targetLocation = targetPlayer == null ? target.getLastLocation() : targetPlayer.getLocation();
        if (targetLocation == null) {
            player.sendMessage(messages.getWithPrefix("compass.no-target"));
            return;
        }
        hunter.setLastCompassUseAt(now);
        player.setCompassTarget(targetLocation);
        player.playSound(player.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,1.0F,1.4F);
        if (config.isCompassShowDistance()) {
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",target.getName());
            placeholders.put("distance",String.valueOf(Math.round(distance(player.getLocation(),targetLocation))));
            placeholders.put("direction",DirectionUtil.from(player.getLocation(),targetLocation));
            player.sendMessage(HunterText.prefixed(messages,"compass.target",placeholders));
        }
        logger.debug("玩家 " + player.getName() + " 追踪 " + target.getName());
    }

    public void showOtherWorld(Player player,GamePlayer hunter,List<GamePlayer> players) {
        GamePlayer target = nearest(player,hunter,players,null,false);
        if (target == null) {
            player.sendMessage(messages.getWithPrefix("compass.no-target"));
            return;
        }
        Player targetPlayer = target.getOnlinePlayer();
        Location location = targetPlayer == null ? target.getLastLocation() : targetPlayer.getLocation();
        if (location == null) {
            player.sendMessage(messages.getWithPrefix("compass.no-target"));
            return;
        }
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("world",location.getWorld() == null ? "未知" : location.getWorld().getName());
        placeholders.put("distance",String.valueOf(Math.round(distance(player.getLocation(),location))));
        player.sendMessage(HunterText.prefixed(messages,"compass.other-world",placeholders));
    }

    private GamePlayer nearest(Player player,GamePlayer hunter,List<GamePlayer> players,HunterConfig config,boolean sameWorldOnlyDefault) {
        GamePlayer nearest = null;
        double best = Double.MAX_VALUE;
        boolean sameWorldOnly = config == null ? sameWorldOnlyDefault : config.isCompassSameWorldOnly();
        for (int i = 0; i < players.size(); i++) {
            GamePlayer candidate = players.get(i);
            if (candidate.getRole() != PlayerRole.RUNNER || candidate.getStatus() != PlayerStatus.ALIVE || candidate.getUuid().equals(hunter.getUuid())) {
                continue;
            }
            Player online = candidate.getOnlinePlayer();
            Location location = online == null ? candidate.getLastLocation() : online.getLocation();
            if (location == null || location.getWorld() == null) {
                continue;
            }
            if (sameWorldOnly && !location.getWorld().equals(player.getWorld())) {
                continue;
            }
            double distance = distanceSquared(player.getLocation(),location);
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }

    private double distanceSquared(Location first,Location second) {
        if (first == null || second == null) {
            return Double.MAX_VALUE;
        }
        double dx = first.getX() - second.getX();
        double dy = first.getY() - second.getY();
        double dz = first.getZ() - second.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    private double distance(Location first,Location second) {
        double squared = distanceSquared(first,second);
        return squared == Double.MAX_VALUE ? Double.MAX_VALUE : Math.sqrt(squared);
    }
    public UUID getTrackedUuid(Player player,List<GamePlayer> players) {
        GamePlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < players.size(); i++) {
            GamePlayer candidate = players.get(i);
            if (candidate.getRole() != PlayerRole.RUNNER || candidate.getStatus() != PlayerStatus.ALIVE) {
                continue;
            }
            Player online = candidate.getOnlinePlayer();
            if (online == null || online.getWorld() == null || !online.getWorld().equals(player.getWorld())) {
                continue;
            }
            double distance = distanceSquared(player.getLocation(),online.getLocation());
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        return nearest == null ? null : nearest.getUuid();
    }
}