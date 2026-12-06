package org.moboxmc.MoBoxGame.Hunter.integration;

import java.util.UUID;

/**
 * VIP 未安装时的空实现。
 */
public final class NoopVipBonusHook implements VipBonusHook {
    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public double multiplier(UUID playerId) {
        return 1.0D;
    }
}