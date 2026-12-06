package org.moboxmc.MoBoxGame.Hunter.Listener;

import org.bukkit.entity.EnderDragon;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;

/**
 * 战斗、死亡与末影龙事件入口。
 */
public final class CombatListener implements Listener {
    private final MoBoxGameHunter plugin;

    public CombatListener(MoBoxGameHunter plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent) {
            return;
        }
        plugin.getGameManager().onEntityDamage(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        plugin.getGameManager().onEntityDamageByEntity(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(EntityDeathEvent event) {
        if (event instanceof PlayerDeathEvent) {
            plugin.getGameManager().onPlayerDeath((PlayerDeathEvent) event);
        } else if (event.getEntity() instanceof EnderDragon) {
            plugin.getGameManager().onDragonDeath(event);
        }
    }
}