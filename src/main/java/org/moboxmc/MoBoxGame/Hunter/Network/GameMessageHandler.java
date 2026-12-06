package org.moboxmc.MoBoxGame.Hunter.Network;

import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerLeaveGamePayload;

/**
 * Hunter 跨服消息处理器。
 *
 * PLAYER_CONNECT 只写入线程安全重连映射；PLAYER_LEAVE_GAME 会切回主线程处理 Bukkit 状态。
 */
public final class GameMessageHandler {
    private final LibApi lib;
    private final GameManager gameManager;
    private final LibLogger logger;
    private final LibScheduler scheduler;

    public GameMessageHandler(LibApi lib,GameManager gameManager,LibScheduler scheduler,LibLogger logger) {
        this.lib = lib;
        this.gameManager = gameManager;
        this.logger = logger;
        this.scheduler = scheduler;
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
            scheduler.runSync(new Runnable() {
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