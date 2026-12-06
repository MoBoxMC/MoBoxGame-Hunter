package org.moboxmc.MoBoxGame.Hunter.util;

import org.bukkit.Location;

/**
 * 生成简明中文方向提示。
 */
public final class DirectionUtil {
    private DirectionUtil() {
    }

    public static String from(Location origin, Location target) {
        if (origin == null || target == null) {
            return "未知";
        }
        double dx = target.getX() - origin.getX();
        double dz = target.getZ() - origin.getZ();
        if (Math.abs(dx) < 0.001D && Math.abs(dz) < 0.001D) {
            return "脚下";
        }
        boolean east = dx >= 0.0D;
        boolean south = dz >= 0.0D;
        if (Math.abs(dx) > Math.abs(dz) * 2.414D) {
            return east ? "东" : "西";
        }
        if (Math.abs(dz) > Math.abs(dx) * 2.414D) {
            return south ? "南" : "北";
        }
        if (east && south) {
            return "东南";
        }
        if (east) {
            return "东北";
        }
        if (south) {
            return "西南";
        }
        return "西北";
    }
}