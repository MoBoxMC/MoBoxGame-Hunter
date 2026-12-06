package org.moboxmc.MoBoxGame.Hunter.Integration;

import org.moboxmc.MoBoxGame.VIP.API.VipApi;
import org.moboxmc.MoBoxGame.VIP.API.VipApiProvider;

import java.util.UUID;

/**
 * 通过 VIP 公开 API 读取倍率。读取使用 VIP 插件内存缓存。
 */
public final class VipBonusHookImpl implements VipBonusHook {
    private final VipApi api;

    public VipBonusHookImpl() {
        this.api = VipApiProvider.get();
    }

    @Override
    public boolean isAvailable() {
        return api != null;
    }

    @Override
    public double multiplier(UUID playerId) {
        if (api == null || playerId == null) {
            return 1.0D;
        }
        try {
            return api.getMultiplier(playerId);
        } catch (RuntimeException e) {
            return 1.0D;
        }
    }
}