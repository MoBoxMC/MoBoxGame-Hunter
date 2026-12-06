package org.moboxmc.MoBoxGame.Hunter.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.moboxmc.MoBoxGame.Hunter.config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.model.LocationSpec;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.util.List;
import java.util.Random;

/**
 * 解析并随机选择配置出生点。
 */
public final class SpawnService {
    private final LibLogger logger;
    private final Random random;

    public SpawnService(LibLogger logger) {
        this.logger = logger;
        this.random = new Random();
    }

    public Location waitSpawn(HunterConfig config) {
        Location location = config.getWaitSpawn().toLocation(config.isSnapToGround());
        return location == null ? fallback(config) : location;
    }

    public Location spectatorSpawn(HunterConfig config) {
        Location location = config.getSpectatorSpawn().toLocation(config.isSnapToGround());
        return location == null ? fallback(config) : location;
    }

    public Location roleSpawn(PlayerRole role,HunterConfig config) {
        List<LocationSpec> specs = config.getSpawns(role);
        if (specs.isEmpty()) {
            return fallback(config);
        }
        int start = random.nextInt(specs.size());
        for (int i = 0; i < specs.size(); i++) {
            LocationSpec spec = specs.get((start + i) % specs.size());
            Location location = spec.toLocation(config.isSnapToGround());
            if (location != null) {
                return location;
            }
            logger.warn("出生点世界未加载：" + spec.getWorldName());
        }
        return fallback(config);
    }

    private Location fallback(HunterConfig config) {
        List<String> worlds = config.getAllowedWorlds();
        for (int i = 0; i < worlds.size(); i++) {
            World world = Bukkit.getWorld(worlds.get(i));
            if (world != null) {
                return world.getSpawnLocation();
            }
        }
        World first = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        return first == null ? null : first.getSpawnLocation();
    }

    public boolean hasUsableSpawn(HunterConfig config) {
        return waitSpawn(config) != null;
    }
}