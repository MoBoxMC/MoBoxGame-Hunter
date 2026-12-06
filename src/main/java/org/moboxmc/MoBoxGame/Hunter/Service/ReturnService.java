package org.moboxmc.MoBoxGame.Hunter.Service;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.ReturnToLobbyPayload;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.Map;

/**
 * 通过 Lib 消息和 BungeeCord 标准通道返回大厅。
 */
public final class ReturnService {
    private final Plugin plugin;
    private final LibApi lib;
    private final LibLogger logger;
    private final String serverId;
    private final MessageService messages;

    public ReturnService(Plugin plugin,LibApi lib,MessageService messages,LibLogger logger,String serverId) {
        this.plugin = plugin;
        this.lib = lib;
        this.messages = messages;
        this.logger = logger;
        this.serverId = serverId;
    }

    public void returnPlayers(Collection<GamePlayer> players,HunterConfig config,String reason) {
        if (!config.isReturnEnabled()) {
            return;
        }
        for (GamePlayer gamePlayer : players) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null && player.isOnline()) {
                returnPlayer(player,config,reason);
            }
        }
    }

    public void returnPlayer(Player player,HunterConfig config,String reason) {
        if (player == null || !player.isOnline()) {
            return;
        }
        player.sendMessage(messages.getWithPrefix("end.returned"));
        if (!config.isReturnEnabled()) {
            return;
        }
        if (config.isReturnLibMessage()) {
            sendLibMessage(player,reason);
        } else if (config.isReturnBungeeConnect()) {
            sendBungeeConnect(player,config.getLobbyServer());
        }
    }

    private void sendLibMessage(Player player,String reason) {
        try {
            ReturnToLobbyPayload payload = new ReturnToLobbyPayload();
            payload.setPlayerUuid(player.getUniqueId());
            payload.setReason(reason);
            Map<String,Object> encoded = lib.getPayloadCodec().encode(payload);
            NetworkMessage message = NetworkMessage.create(MessageType.RETURN_TO_LOBBY,serverId,"proxy");
            message.setPayload(encoded);
            if (!lib.getMessageBus().sendToProxy(player.getUniqueId(),message)) {
                logger.warn("返回大厅 Lib 消息发送失败：" + player.getName());
            }
        } catch (Exception e) {
            logger.warn("返回大厅 Lib 消息构造失败：" + player.getName() + " / " + e.getMessage());
        }
    }

    private void sendBungeeConnect(Player player,String lobbyServer) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeUTF("Connect");
            output.writeUTF(lobbyServer);
            output.flush();
            player.sendPluginMessage(plugin,"BungeeCord",bytes.toByteArray());
        } catch (IOException e) {
            logger.warn("返回大厅 BungeeCord 消息失败：" + player.getName() + " / " + e.getMessage());
        } catch (RuntimeException e) {
            logger.warn("返回大厅 BungeeCord 通道不可用：" + player.getName() + " / " + e.getMessage());
        }
    }
}