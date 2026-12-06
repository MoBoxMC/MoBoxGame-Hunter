package org.moboxmc.MoBoxGame.Hunter.Model;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 玩家进入游戏前的状态快照。
 *
 * 第一版保存在内存中；服务器异常重启时无法恢复，部署时应在返回大厅前完成结算。
 */
public final class PlayerSnapshot {
    private final ItemStack[] contents;
    private final ItemStack[] armor;
    private final ItemStack offHand;
    private final int heldSlot;
    private final Location location;
    private final GameMode gameMode;
    private final double health;
    private final int food;
    private final float saturation;
    private final float exp;
    private final int level;
    private final boolean allowFlight;
    private final boolean flying;
    private final float walkSpeed;
    private final float flySpeed;
    private final List<PotionEffect> effects;

    private PlayerSnapshot(ItemStack[] contents,ItemStack[] armor,ItemStack offHand,int heldSlot,Location location,
                           GameMode gameMode,double health,int food,float saturation,float exp,int level,
                           boolean allowFlight,boolean flying,float walkSpeed,float flySpeed,
                           Collection<PotionEffect> effects) {
        this.contents = cloneItems(contents);
        this.armor = cloneItems(armor);
        this.offHand = offHand == null ? null : offHand.clone();
        this.heldSlot = heldSlot;
        this.location = location == null ? null : location.clone();
        this.gameMode = gameMode;
        this.health = health;
        this.food = food;
        this.saturation = saturation;
        this.exp = exp;
        this.level = level;
        this.allowFlight = allowFlight;
        this.flying = flying;
        this.walkSpeed = walkSpeed;
        this.flySpeed = flySpeed;
        this.effects = new ArrayList<PotionEffect>();
        if (effects != null) {
            this.effects.addAll(effects);
        }
    }

    public static PlayerSnapshot capture(Player player) {
        PlayerInventory inventory = player.getInventory();
        return new PlayerSnapshot(
                inventory.getContents(),
                inventory.getArmorContents(),
                inventory.getItemInOffHand(),
                inventory.getHeldItemSlot(),
                player.getLocation(),
                player.getGameMode(),
                player.getHealth(),
                player.getFoodLevel(),
                player.getSaturation(),
                player.getExp(),
                player.getLevel(),
                player.getAllowFlight(),
                player.isFlying(),
                player.getWalkSpeed(),
                player.getFlySpeed(),
                player.getActivePotionEffects());
    }

    private static ItemStack[] cloneItems(ItemStack[] source) {
        if (source == null) {
            return new ItemStack[0];
        }
        ItemStack[] result = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) {
            result[i] = source[i] == null ? null : source[i].clone();
        }
        return result;
    }

    public void restore(Player player) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setContents(cloneItems(contents));
        inventory.setArmorContents(cloneItems(armor));
        inventory.setItemInOffHand(offHand == null ? new ItemStack(Material.AIR) : offHand.clone());
        inventory.setHeldItemSlot(heldSlot);
        player.setGameMode(gameMode);
        player.setHealth(Math.min(health,player.getMaxHealth()));
        player.setFoodLevel(food);
        player.setSaturation(saturation);
        player.setExp(exp);
        player.setLevel(level);
        player.setAllowFlight(allowFlight);
        player.setFlying(flying && allowFlight);
        player.setWalkSpeed(walkSpeed);
        player.setFlySpeed(flySpeed);
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        for (PotionEffect effect : effects) {
            player.addPotionEffect(effect);
        }
        if (location != null && location.getWorld() != null) {
            player.teleport(location);
        }
    }

    public Location getLocation() {
        return location == null ? null : location.clone();
    }

    public GameMode getGameMode() {
        return gameMode;
    }
}