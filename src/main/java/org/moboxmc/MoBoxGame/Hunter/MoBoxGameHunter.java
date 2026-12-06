package org.moboxmc.MoBoxGame.Hunter;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.Hunter.command.HunterCommand;
import org.moboxmc.MoBoxGame.Hunter.config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.integration.LevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.integration.LevelScoreHookImpl;
import org.moboxmc.MoBoxGame.Hunter.integration.NoopLevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.integration.NoopVipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.integration.VipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.integration.VipBonusHookImpl;
import org.moboxmc.MoBoxGame.Hunter.listener.CombatListener;
import org.moboxmc.MoBoxGame.Hunter.listener.MotdListener;
import org.moboxmc.MoBoxGame.Hunter.listener.PlayerListener;
import org.moboxmc.MoBoxGame.Hunter.service.CompassService;
import org.moboxmc.MoBoxGame.Hunter.service.MotdService;
import org.moboxmc.MoBoxGame.Hunter.service.PlayerStateService;
import org.moboxmc.MoBoxGame.Hunter.service.RadarService;
import org.moboxmc.MoBoxGame.Hunter.service.ReturnService;
import org.moboxmc.MoBoxGame.Hunter.service.ScoreService;
import org.moboxmc.MoBoxGame.Hunter.service.SpawnService;
import org.moboxmc.MoBoxGame.Hunter.service.WorldRuleService;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageHandler;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Spigot.SpigotPlatformAdapter;

import java.util.UUID;
import java.util.logging.Level;

/**
 * 猎人游戏插件入口。
 */
public final class MoBoxGameHunter extends JavaPlugin {
    private HunterConfig hunterConfig;
    private MoBoxGameLib lib;
    private GameManager gameManager;
    private MotdService motdService;

    @Override
    public void onEnable() {
        try {
            YamlConfigService configService = new YamlConfigService(
                    getDataFolder().toPath(),
                    "moboxgame/hunter/config.yml",
                    "moboxgame/hunter/messages.yml");
            hunterConfig = new HunterConfig(configService.getConfig());
            final SpigotPlatformAdapter platform = new SpigotPlatformAdapter(this,hunterConfig.getServerId());
            lib = new MoBoxGameLib(platform,configService);
            lib.getPlatform().getLogger().setDebug(hunterConfig.isDebug());

            LevelScoreHook levelHook = createLevelHook();
            VipBonusHook vipHook = createVipHook();
            SpawnService spawnService = new SpawnService(lib.getPlatform().getLogger());
            WorldRuleService worldRuleService = new WorldRuleService(lib.getPlatform().getLogger());
            CompassService compassService = new CompassService(this,lib.getMessages(),lib.getPlatform().getLogger());
            RadarService radarService = new RadarService(lib.getMessages());
            ReturnService returnService = new ReturnService(this,lib,lib.getMessages());
            PlayerStateService playerStateService = new PlayerStateService();
            ScoreService scoreService = new ScoreService(levelHook,vipHook,lib.getPlatform().getLogger());
            motdService = new MotdService(lib.getMotdCodec(),lib.getMessages());
            gameManager = new GameManager(lib,hunterConfig,spawnService,worldRuleService,compassService,
                    radarService,returnService,playerStateService,scoreService,levelHook);

            Bukkit.getPluginManager().registerEvents(new PlayerListener(this),this);
            Bukkit.getPluginManager().registerEvents(new CombatListener(this),this);
            Bukkit.getPluginManager().registerEvents(new MotdListener(this),this);
            PluginCommand command = getCommand("hunter");
            if (command != null) {
                HunterCommand executor = new HunterCommand(this);
                command.setExecutor(executor);
                command.setTabCompleter(executor);
            }
            Bukkit.getMessenger().registerOutgoingPluginChannel(this,"BungeeCord");
            lib.getMessageBus().register(MessageType.SERVER_DRAINING,new MessageHandler() {
                @Override
                public void handle(NetworkMessage message) {
                    lib.getPlatform().getLogger().warn("收到代理排空通知：" + message.getString("reason"));
                }
            });
            lib.getMessageBus().register(MessageType.PLAYER_CONNECT,new MessageHandler() {
                @Override
                public void handle(final NetworkMessage message) {
                    // 只写线程安全映射，不直接触碰 Bukkit API。
                    gameManager.onProxyConnect(message);
                }
            });
            lib.getMessageBus().register(MessageType.PLAYER_LEAVE_GAME,new MessageHandler() {
                @Override
                public void handle(final NetworkMessage message) {
                    final UUID playerId = firstUuid(message.getString("playerUuid"),message.getString("uuid"));
                    if (playerId == null) {
                        lib.getPlatform().getLogger().warn("PLAYER_LEAVE_GAME 缺少有效玩家 UUID");
                        return;
                    }
                    final String reason = message.getString("reason");
                    final String messageMatchId = message.getString("matchId");
                    lib.getPlatform().getScheduler().runSync(new Runnable() {
                        @Override
                        public void run() {
                            gameManager.onProxyLeaveGame(playerId,reason,messageMatchId);
                        }
                    });
                }
            });
            lib.start();
            if (!spawnService.hasUsableSpawn(hunterConfig)) {
                throw new IllegalStateException("没有可用的等待出生点，请检查 spawns.wait 与 worlds.allowed-worlds");
            }
            gameManager.start();
            getLogger().info("MoBoxGame-Hunter 已启用，目标 Spigot 1.16.1。");
        } catch (Throwable throwable) {
            getLogger().log(Level.SEVERE,"MoBoxGame-Hunter 启用失败",throwable);
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }

    private UUID firstUuid(String... values) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == null || values[i].trim().isEmpty()) {
                continue;
            }
            try {
                return UUID.fromString(values[i].trim());
            } catch (IllegalArgumentException ignored) {
                // 尝试下一个候选字段。
            }
        }
        return null;
    }
    private LevelScoreHook createLevelHook() {
        if (Bukkit.getPluginManager().isPluginEnabled("MoBoxGame-Level")) {
            try {
                LevelScoreHookImpl hook = new LevelScoreHookImpl(getLogger());
                if (hook.isAvailable()) {
                    getLogger().info("已接入 MoBoxGame-Level 积分 API。");
                    return hook;
                }
                getLogger().warning("MoBoxGame-Level 已启用，但 ServicesManager 中没有积分 API。");
            } catch (Throwable throwable) {
                getLogger().log(Level.WARNING,"接入 MoBoxGame-Level 失败，本局积分只展示。",throwable);
            }
        }
        return new NoopLevelScoreHook();
    }

    private VipBonusHook createVipHook() {
        if (Bukkit.getPluginManager().isPluginEnabled("MoBoxGame-VIP")) {
            try {
                VipBonusHookImpl hook = new VipBonusHookImpl();
                if (hook.isAvailable()) {
                    getLogger().info("已接入 MoBoxGame-VIP 倍率 API。");
                    return hook;
                }
                getLogger().warning("MoBoxGame-VIP 已启用，但 ServicesManager 中没有 VIP API。");
            } catch (Throwable throwable) {
                getLogger().log(Level.WARNING,"接入 MoBoxGame-VIP 失败，VIP 倍率按 1.0 处理。",throwable);
            }
        }
        return new NoopVipBonusHook();
    }

    public void reloadPlugin() {
        if (lib == null || gameManager == null) {
            throw new IllegalStateException("插件尚未启动");
        }
        String oldServerId = hunterConfig.getServerId();
        lib.reload();
        HunterConfig reloaded = new HunterConfig(lib.getConfig());
        if (!oldServerId.equals(reloaded.getServerId())) {
            getLogger().warning("server-id 已修改为 " + reloaded.getServerId() + "，重启服务器后 Lib 发送方 ID 才会生效。");
        }
        hunterConfig = reloaded;
        lib.getPlatform().getLogger().setDebug(reloaded.isDebug());
        gameManager.reloadConfig(reloaded);
    }

    @Override
    public void onDisable() {
        if (gameManager != null) {
            gameManager.shutdown();
        }
        if (lib != null) {
            lib.stop();
            lib.getPlatform().getScheduler().cancelAll();
        }
        Bukkit.getMessenger().unregisterOutgoingPluginChannel(this,"BungeeCord");
        getLogger().info("MoBoxGame-Hunter 已停用。");
    }

    public HunterConfig getHunterConfig() {
        return hunterConfig;
    }

    public MoBoxGameLib getLib() {
        return lib;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public MotdService getMotdService() {
        return motdService;
    }

    public MessageService getMessages() {
        return lib == null ? new EmptyMessageService() : lib.getMessages();
    }

    /**
     * 极早期失败时的空消息服务，保证命令不会触发空指针。
     */
    private static final class EmptyMessageService implements MessageService {
        @Override public String prefix() { return ""; }
        @Override public boolean contains(String key) { return false; }
        @Override public String raw(String key) { return key; }
        @Override public String get(String key,Object... args) { return key; }
        @Override public String get(String key,java.util.Map<String,?> placeholders) { return key; }
        @Override public String getWithPrefix(String key,Object... args) { return key; }
        @Override public java.util.List<String> getList(String key) { return java.util.Collections.emptyList(); }
        @Override public void reload() { }
    }
}
