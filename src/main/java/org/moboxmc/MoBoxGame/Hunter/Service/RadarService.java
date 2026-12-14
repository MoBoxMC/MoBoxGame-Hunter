package org.moboxmc.MoBoxGame.Hunter.Service;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerStatus;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.Util.HunterText;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 向靠近猎人的逃亡者发送雷达预警。
 */
public final class RadarService {
    private final MessageService messages;
    private long lastScanAt;

    public RadarService(MessageService messages) {
        this.messages = messages;
    }

    public void tick(List<GamePlayer> players,HunterConfig config,long now) {
        if (!config.isRadarEnabled()) {
            return;
        }
        if (now - lastScanAt < config.getRadarIntervalSeconds() * 1000L) {
            return;
        }
        lastScanAt = now;
        for (int i = 0; i < players.size(); i++) {
            GamePlayer runner = players.get(i);
            if (runner.getRole() != PlayerRole.RUNNER || runner.getStatus() != PlayerStatus.ALIVE) {
                continue;
            }
            Player runnerPlayer = runner.getOnlinePlayer();
            if (runnerPlayer == null || !runnerPlayer.isOnline()) {
                continue;
            }
            int hunters = 0;
            double nearest = Double.MAX_VALUE;
            for (int j = 0; j < players.size(); j++) {
                GamePlayer hunter = players.get(j);
                if (hunter.getRole() != PlayerRole.HUNTER || hunter.getStatus() != PlayerStatus.ALIVE) {
                    continue;
                }
                Player hunterPlayer = hunter.getOnlinePlayer();
                if (hunterPlayer == null || !hunterPlayer.isOnline()) {
                    continue;
                }
                if (!hunterPlayer.getWorld().equals(runnerPlayer.getWorld())) {
                    continue;
                }
                double distance = runnerPlayer.getLocation().distance(hunterPlayer.getLocation());
                if (distance <= config.getRadarDistance()) {
                    hunters++;
                    if (distance < nearest) {
                        nearest = distance;
                    }
                }
            }
            if (hunters <= 0) {
                continue;
            }
            long cooldown = config.getRadarCooldownSeconds() * 1000L;
            if (now - runner.getLastRadarWarningAt() < cooldown) {
                continue;
            }
            runner.setLastRadarWarningAt(now);
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("count",String.valueOf(hunters));
            placeholders.put("distance",String.valueOf(Math.round(nearest)));
            runnerPlayer.sendMessage(HunterText.prefixed(messages,"radar.warning",placeholders));
            runnerPlayer.playSound(runnerPlayer.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,1.0F,0.6F);
        }
    }

    public void reset() {
        lastScanAt = 0L;
    }
}