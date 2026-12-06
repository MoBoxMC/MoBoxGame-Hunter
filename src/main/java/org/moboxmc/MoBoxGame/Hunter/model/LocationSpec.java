package org.moboxmc.MoBoxGame.Hunter.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * 配置文件中的坐标快照。
 *
 * 格式：world,x,y,z[,yaw,pitch]
 */
public final class LocationSpec {
    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;

    public LocationSpec(String worldName, double x, double y, double z, float yaw, float pitch) {
        if (worldName == null || worldName.trim().isEmpty()) {
            throw new IllegalArgumentException("世界名不能为空");
        }
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("坐标必须是有限数值");
        }
        this.worldName = worldName.trim();
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static LocationSpec parse(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("出生点不能为空");
        }
        String[] fields = raw.trim().split(",",-1);
        if (fields.length != 4 && fields.length != 6) {
            throw new IllegalArgumentException("出生点格式应为 world,x,y,z 或 world,x,y,z,yaw,pitch：" + raw);
        }
        String world = fields[0].trim();
        try {
            double x = Double.parseDouble(fields[1].trim());
            double y = Double.parseDouble(fields[2].trim());
            double z = Double.parseDouble(fields[3].trim());
            float yaw = fields.length == 6 ? Float.parseFloat(fields[4].trim()) : 0.0F;
            float pitch = fields.length == 6 ? Float.parseFloat(fields[5].trim()) : 0.0F;
            return new LocationSpec(world,x,y,z,yaw,pitch);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("出生点数值无效：" + raw,e);
        }
    }

    public Location toLocation(boolean snapToGround) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        double finalY = y;
        if (snapToGround) {
            finalY = world.getHighestBlockYAt((int) Math.floor(x),(int) Math.floor(z)) + 1.0D;
        }
        return new Location(world,x,finalY,z,yaw,pitch);
    }

    public String getWorldName() {
        return worldName;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public String asConfiguredString() {
        return worldName + "," + x + "," + y + "," + z + "," + yaw + "," + pitch;
    }
}