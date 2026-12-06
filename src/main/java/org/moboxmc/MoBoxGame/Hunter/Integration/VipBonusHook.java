package org.moboxmc.MoBoxGame.Hunter.Integration;

import java.util.UUID;

/**
 * 对 MoBoxGame-VIP 倍率接口的最小依赖边界。
 */
public interface VipBonusHook {
    boolean isAvailable();

    double multiplier(UUID playerId);
}