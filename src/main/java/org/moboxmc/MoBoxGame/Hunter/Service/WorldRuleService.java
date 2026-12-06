package org.moboxmc.MoBoxGame.Hunter.Service;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

/**
 * 应用等待阶段与运行阶段的世界规则。
 */
public final class WorldRuleService {
    private final LibLogger logger;

    public WorldRuleService(LibLogger logger) {
        this.logger = logger;
    }

    public void applyWaiting(HunterConfig config) {
        apply(config,config.getWaitingRule());
    }

    public void applyRunning(HunterConfig config) {
        apply(config,config.getRunningRule());
    }

    private void apply(HunterConfig config,HunterConfig.WorldRule rule) {
        for (String worldName : config.getAllowedWorlds()) {
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                continue;
            }
            try {
                world.setPVP(rule.isPvp());
                Difficulty difficulty = Difficulty.valueOf(rule.getDifficulty().toUpperCase(java.util.Locale.ROOT));
                world.setDifficulty(difficulty);
                set(world,GameRule.DO_DAYLIGHT_CYCLE,Boolean.valueOf(rule.isDaylightCycle()));
                set(world,GameRule.DO_MOB_SPAWNING,Boolean.valueOf(rule.isMobSpawning()));
                set(world,GameRule.DO_ENTITY_DROPS,Boolean.valueOf(rule.isEntityDrops()));
                set(world,GameRule.DO_FIRE_TICK,Boolean.valueOf(rule.isFireTick()));
                set(world,GameRule.MOB_GRIEFING,Boolean.valueOf(rule.isMobGriefing()));
                set(world,GameRule.FALL_DAMAGE,Boolean.valueOf(rule.isFallDamage()));
            } catch (RuntimeException e) {
                logger.warn("应用世界规则失败：" + worldName + " / " + e.getMessage());
            }
        }
    }

    private <T> void set(World world,GameRule<T> rule,T value) {
        world.setGameRule(rule,value);
    }
}