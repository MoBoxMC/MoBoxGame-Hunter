package org.moboxmc.MoBoxGame.Hunter.Service;

import org.bukkit.Bukkit;
import org.bukkit.event.server.ServerListPingEvent;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.HunterState;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Model.GameState;
import org.moboxmc.MoBoxGame.Lib.Model.MotdStatus;
import org.moboxmc.MoBoxGame.Lib.Model.ServerType;
import org.moboxmc.MoBoxGame.Lib.Motd.MotdCodec;

import java.util.Locale;

/**
 * 将房间状态写入 MOTD 第一行与 Lib 机器行。
 */
public final class MotdService {
    private final MotdCodec codec;
    private final MessageService messages;

    public MotdService(MotdCodec codec,MessageService messages) {
        this.codec = codec;
        this.messages = messages;
    }

    public void apply(ServerListPingEvent event,HunterState state,HunterConfig config,String matchId) {
        if (!config.isMotdEnabled()) {
            return;
        }
        int online = Math.min(Bukkit.getOnlinePlayers().size(),config.getMaxPlayers());
        event.setMaxPlayers(config.getMaxPlayers());
        String line1 = messages.get("motd.line1." + state.name().toLowerCase(Locale.ROOT));
        if (!config.isMotdMachineLineEnabled()) {
            event.setMotd(line1);
            return;
        }
        MotdStatus status = new MotdStatus();
        status.setServerType(ServerType.GAME);
        status.setGameId(config.getGameId());
        status.setRoomId(config.getRoomId());
        status.setState(toLibState(state));
        status.setOnline(online);
        status.setReserved(config.getMotdReservedSlots());
        status.setMax(config.getMaxPlayers());
        status.setMapId(config.getMapId());
        status.setMatchId(matchId);
        try {
            event.setMotd(line1 + "\n" + codec.encode(status));
        } catch (RuntimeException e) {
            event.setMotd(line1);
        }
    }

    public static GameState toLibState(HunterState state) {
        if (state == null) {
            return GameState.OFFLINE;
        }
        return GameState.valueOf(state.name());
    }
}