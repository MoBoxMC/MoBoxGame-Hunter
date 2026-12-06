package org.moboxmc.MoBoxGame.Hunter.service;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.moboxmc.MoBoxGame.Hunter.model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.model.PlayerSnapshot;

/**
 * 玩家进入与退出游戏时的状态清洗/恢复。
 */
public final class PlayerStateService {
    public void clearForGame(Player player,GameMode gameMode) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[] { new ItemStack(Material.AIR), new ItemStack(Material.AIR), new ItemStack(Material.AIR), new ItemStack(Material.AIR) });
        player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
        player.setGameMode(gameMode);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(5.0F);
        player.setExp(0.0F);
        player.setLevel(0);
        player.setFireTicks(0);
        player.setFallDistance(0.0F);
        player.setAllowFlight(false);
        player.setFlying(false);
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
    }

    public void restore(GamePlayer gamePlayer) {
        if (gamePlayer == null) {
            return;
        }
        Player player = gamePlayer.getOnlinePlayer();
        if (player == null) {
            return;
        }
        PlayerSnapshot snapshot = gamePlayer.getSnapshot();
        if (snapshot == null) {
            player.setGameMode(GameMode.ADVENTURE);
            return;
        }
        snapshot.restore(player);
    }

    public void clearProtection(Player player) {
        if (player != null && player.isOnline()) {
            player.setInvulnerable(false);
        }
    }
}