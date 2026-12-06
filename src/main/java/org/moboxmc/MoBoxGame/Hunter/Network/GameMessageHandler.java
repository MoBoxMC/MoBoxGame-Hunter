package org.moboxmc.MoBoxGame.Hunter.Network;

import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerLeaveGamePayload;

/**
 * Hunter 跨服消息处理器。
 *
 * PLAYER_CONNECT 只写入线程安全重连映射；PLAYER_LEAVE_GAME 会切回主线程处理 Bukkit 状态。
 */
public final class GameMessageHandler {
    private final MoBoxGameLib lib;
    private final GameManager gameManager;
    private final LibLogger logger;

    public GameMessageHandler(MoBoxGameLib lib,GameManager gameManager) {
        this.lib = lib;
        this.gameManager = gameManager;
        this.logger = lib.getPlatform().getLogger();
    }

    public void handlePlayerConnect(NetworkMessage message) {
        try {
            PlayerConnectPayload payload = lib.getPayloadCodec().decode(message.getPayload(),PlayerConnectPayload.class);
            boolean reconnectSpecified = message.get("reconnect") != null;
            gameManager.onProxyConnect(payload,reconnectSpecified);
        } catch (Exception e) {
            logger.error("解析 PLAYER_CONNECT 失败",e);
        }
    }

    public void handlePlayerLeaveGame(NetworkMessage message) {
        try {
            final PlayerLeaveGamePayload payload = lib.getPayloadCodec().decode(
                    message.getPayload(),PlayerLeaveGamePayload.class);
            lib.getPlatform().getScheduler().runSync(new Runnable() {
                @Override
                public void run() {
                    gameManager.onProxyLeaveGame(payload);
                }
            });
        } catch (Exception e) {
            logger.error("解析 PLAYER_LEAVE_GAME 失败",e);
        }
    }
}