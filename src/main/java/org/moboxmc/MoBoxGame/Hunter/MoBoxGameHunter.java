package org.moboxmc.MoBoxGame.Hunter;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.Hunter.Command.HunterCommand;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Integration.LevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.LevelScoreHookImpl;
import org.moboxmc.MoBoxGame.Hunter.Integration.NoopLevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.NoopVipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.VipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.VipBonusHookImpl;
import org.moboxmc.MoBoxGame.Hunter.Listener.CombatListener;
import org.moboxmc.MoBoxGame.Hunter.Listener.MotdListener;
import org.moboxmc.MoBoxGame.Hunter.Listener.PlayerListener;
import org.moboxmc.MoBoxGame.Hunter.Network.GameMessageHandler;
import org.moboxmc.MoBoxGame.Hunter.Service.CompassService;
import org.moboxmc.MoBoxGame.Hunter.Service.MotdService;
import org.moboxmc.MoBoxGame.Hunter.Service.PlayerStateService;
import org.moboxmc.MoBoxGame.Hunter.Service.RadarService;
import org.moboxmc.MoBoxGame.Hunter.Service.ReturnService;
import org.moboxmc.MoBoxGame.Hunter.Service.ScoreService;
import org.moboxmc.MoBoxGame.Hunter.Service.SpawnService;
import org.moboxmc.MoBoxGame.Hunter.Service.WorldRuleService;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageHandler;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Spigot.SpigotPlatformAdapter;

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
            SpigotPlatformAdapter platform = new SpigotPlatformAdapter(this,hunterConfig.getServerId());
            lib = new MoBoxGameLib(platform,configService);
            LibLogger logger = lib.getPlatform().getLogger();
            logger.setDebug(hunterConfig.isDebug());

            LevelScoreHook levelHook = createLevelHook(logger);
            VipBonusHook vipHook = createVipHook(logger);
            SpawnService spawnService = new SpawnService(logger);
            WorldRuleService worldRuleService = new WorldRuleService(logger);
            CompassService compassService = new CompassService(this,lib.getMessages(),logger);
            RadarService radarService = new RadarService(lib.getMessages());
            ReturnService returnService = new ReturnService(this,lib,lib.getMessages());
            PlayerStateService playerStateService = new PlayerStateService();
            ScoreService scoreService = new ScoreService(levelHook,vipHook,logger);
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
            registerMessageHandlers(logger);
            lib.start();
            if (!spawnService.hasUsableSpawn(hunterConfig)) {
                throw new IllegalStateException("没有可用的等待出生点，请检查 spawns.wait 与 worlds.allowed-worlds");
            }
            gameManager.start();
            logger.info("MoBoxGame-Hunter 已启用，目标 Spigot 1.16.1。");
        } catch (Throwable throwable) {
            getLogger().log(Level.SEVERE,"MoBoxGame-Hunter 启用失败",throwable);
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }

    private void registerMessageHandlers(LibLogger logger) {
        final GameMessageHandler gameMessages = new GameMessageHandler(lib,gameManager);
        lib.getMessageBus().register(MessageType.SERVER_DRAINING,new MessageHandler() {
            @Override
            public void handle(NetworkMessage message) {
                logger.warn("收到代理排空通知：" + message.getString("reason"));
            }
        });
        lib.getMessageBus().register(MessageType.PLAYER_CONNECT,new MessageHandler() {
            @Override
            public void handle(NetworkMessage message) {
                gameMessages.handlePlayerConnect(message);
            }
        });
        lib.getMessageBus().register(MessageType.PLAYER_LEAVE_GAME,new MessageHandler() {
            @Override
            public void handle(NetworkMessage message) {
                gameMessages.handlePlayerLeaveGame(message);
            }
        });
    }

    private LevelScoreHook createLevelHook(LibLogger logger) {
        if (Bukkit.getPluginManager().isPluginEnabled("MoBoxGame-Level")) {
            try {
                LevelScoreHookImpl hook = new LevelScoreHookImpl(logger);
                if (hook.isAvailable()) {
                    logger.info("已接入 MoBoxGame-Level 积分 API。");
                    return hook;
                }
                logger.warn("MoBoxGame-Level 已启用，但 ServicesManager 中没有积分 API。");
            } catch (Throwable throwable) {
                logger.error("接入 MoBoxGame-Level 失败，本局积分只展示。",throwable);
            }
        }
        return new NoopLevelScoreHook();
    }

    private VipBonusHook createVipHook(LibLogger logger) {
        if (Bukkit.getPluginManager().isPluginEnabled("MoBoxGame-VIP")) {
            try {
                VipBonusHookImpl hook = new VipBonusHookImpl();
                if (hook.isAvailable()) {
                    logger.info("已接入 MoBoxGame-VIP 倍率 API。");
                    return hook;
                }
                logger.warn("MoBoxGame-VIP 已启用，但 ServicesManager 中没有 VIP API。");
            } catch (Throwable throwable) {
                logger.error("接入 MoBoxGame-VIP 失败，VIP 倍率按 1.0 处理。",throwable);
            }
        }
        return new NoopVipBonusHook();
    }

    public void reloadPlugin() {
        if (lib == null || gameManager == null) {
            throw new IllegalStateException("插件尚未启动");
        }
        LibLogger logger = lib.getPlatform().getLogger();
        String oldServerId = hunterConfig.getServerId();
        lib.reload();
        HunterConfig reloaded = new HunterConfig(lib.getConfig());
        if (!oldServerId.equals(reloaded.getServerId())) {
            logger.warn("server-id 已修改为 " + reloaded.getServerId() + "，重启服务器后 Lib 发送方 ID 才会生效。");
        }
        hunterConfig = reloaded;
        logger.setDebug(reloaded.isDebug());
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
            lib.getPlatform().getLogger().info("MoBoxGame-Hunter 已停用。");
        } else {
            getLogger().info("MoBoxGame-Hunter 已停用。");
        }
        Bukkit.getMessenger().unregisterOutgoingPluginChannel(this,"BungeeCord");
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
        return lib.getMessages();
    }
}