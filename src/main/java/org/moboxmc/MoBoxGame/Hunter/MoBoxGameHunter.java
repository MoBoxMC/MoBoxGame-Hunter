package org.moboxmc.MoBoxGame.Hunter;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.Hunter.Command.HunterCommand;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfigService;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Integration.LevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.LevelScoreHookImpl;
import org.moboxmc.MoBoxGame.Hunter.Integration.NoopLevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.NoopVipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.VipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.VipBonusHookImpl;
import org.moboxmc.MoBoxGame.Hunter.Integration.TabIntegration;
import org.moboxmc.MoBoxGame.Hunter.Listener.CombatListener;
import org.moboxmc.MoBoxGame.Hunter.Listener.MotdListener;
import org.moboxmc.MoBoxGame.Hunter.Listener.PlayerListener;
import org.moboxmc.MoBoxGame.Hunter.Menu.HunterMenuGateway;
import org.moboxmc.MoBoxGame.Hunter.Menu.HunterMenuIntegration;
import org.moboxmc.MoBoxGame.Hunter.Menu.NoopHunterMenuGateway;
import org.moboxmc.MoBoxGame.Hunter.Message.HunterMessageService;
import org.moboxmc.MoBoxGame.Hunter.Network.GameMessageHandler;
import org.moboxmc.MoBoxGame.Hunter.Service.CompassService;
import org.moboxmc.MoBoxGame.Hunter.Service.MotdService;
import org.moboxmc.MoBoxGame.Hunter.Service.PlayerStateService;
import org.moboxmc.MoBoxGame.Hunter.Service.RadarService;
import org.moboxmc.MoBoxGame.Hunter.Service.ReturnService;
import org.moboxmc.MoBoxGame.Hunter.Service.ScoreService;
import org.moboxmc.MoBoxGame.Hunter.Service.SidebarService;
import org.moboxmc.MoBoxGame.Hunter.Service.SpawnService;
import org.moboxmc.MoBoxGame.Hunter.Service.WorldRuleService;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Message.YamlMessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageHandler;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Spigot.SpigotLogger;
import org.moboxmc.MoBoxGame.Lib.Spigot.SpigotScheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

/**
 * 猎人游戏插件入口。
 */
public final class MoBoxGameHunter extends JavaPlugin {
    private HunterConfigService configService;
    private MessageService messages;
    private HunterConfig hunterConfig;
    private LibApi lib;
    private LibLogger logger;
    private LibScheduler scheduler;
    private GameManager gameManager;
    private HunterMenuGateway menuGateway;
    private MotdService motdService;
    private TabIntegration tabIntegration;
    private final List<MessageHandler> registeredHandlers = new ArrayList<MessageHandler>();

    @Override
    public void onEnable() {
        try {
            configService = new HunterConfigService(this);
            hunterConfig = new HunterConfig(configService.getConfig());
            messages = new HunterMessageService(new YamlMessageService(configService.getMessages()));
            logger = new SpigotLogger(getLogger());
            logger.setDebug(hunterConfig.isDebug());
            scheduler = new SpigotScheduler(this);

            lib = Bukkit.getServicesManager().load(LibApi.class);
            if (lib == null) {
                throw new IllegalStateException("MoBoxGame-Lib 未通过 ServicesManager 提供 LibApi");
            }

            LevelScoreHook levelHook = createLevelHook(logger);
            VipBonusHook vipHook = createVipHook(logger);
            SpawnService spawnService = new SpawnService(logger);
            WorldRuleService worldRuleService = new WorldRuleService(logger);
            CompassService compassService = new CompassService(this,messages,logger);
            RadarService radarService = new RadarService(messages);
            ReturnService returnService = new ReturnService(this,lib,messages,logger,hunterConfig.getServerId());
            PlayerStateService playerStateService = new PlayerStateService();
            ScoreService scoreService = new ScoreService(levelHook,vipHook,logger);
            motdService = new MotdService(lib.getMotdCodec(),messages);
            HunterMenuGateway fallbackMenuGateway = new NoopHunterMenuGateway(messages,logger);
            SidebarService sidebarService = new SidebarService(messages);
            gameManager = new GameManager(lib,logger,scheduler,messages,hunterConfig,spawnService,worldRuleService,
                    compassService,radarService,returnService,playerStateService,scoreService,
                    fallbackMenuGateway,sidebarService,levelHook);
            menuGateway = createMenuGateway();
            gameManager.setMenuGateway(menuGateway);
            if (Bukkit.getPluginManager().isPluginEnabled("MoBoxGame-Tab")) {
                try {
                    tabIntegration = new TabIntegration(this,gameManager,messages);
                    tabIntegration.register();
                    logger.info("已向 MoBoxGame-Tab 注册身份占位符。");
                } catch (Throwable throwable) {
                    tabIntegration = null;
                    logger.error("注册 MoBoxGame-Tab 身份占位符失败。",throwable);
                }
            }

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
            registerMessageHandlers();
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

    /**
     * Menu 是可选共享插件；缺失或 API 不兼容时只禁用 GUI，不阻断游戏主流程。
     */
    private HunterMenuGateway createMenuGateway() {
        if (!hunterConfig.isMenusEnabled()) {
            logger.info("Hunter 菜单已在 config.yml 中禁用。");
            return new NoopHunterMenuGateway(messages,logger);
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("MoBoxGame-Menu")) {
            logger.warn("未检测到 MoBoxGame-Menu，Hunter GUI 和等待菜单物品已禁用；游戏主流程继续运行。");
            return new NoopHunterMenuGateway(messages,logger);
        }
        try {
            HunterMenuIntegration integration = new HunterMenuIntegration(this,gameManager,messages,logger);
            integration.initialize();
            return integration;
        } catch (Exception | LinkageError throwable) {
            logger.error("接入 MoBoxGame-Menu 失败，Hunter GUI 已安全禁用。",throwable);
            return new NoopHunterMenuGateway(messages,logger);
        }
    }

    private void registerMessageHandlers() {
        final GameMessageHandler gameMessages = new GameMessageHandler(lib,gameManager,scheduler,logger);
        registerHandler(MessageType.SERVER_DRAINING,new MessageHandler() {
            @Override
            public void handle(NetworkMessage message) {
                logger.warn("收到代理排空通知：" + message.getString("reason"));
            }
        });
        registerHandler(MessageType.PLAYER_CONNECT,new MessageHandler() {
            @Override
            public void handle(NetworkMessage message) {
                gameMessages.handlePlayerConnect(message);
            }
        });
        registerHandler(MessageType.PLAYER_LEAVE_GAME,new MessageHandler() {
            @Override
            public void handle(NetworkMessage message) {
                gameMessages.handlePlayerLeaveGame(message);
            }
        });
    }

    private void registerHandler(MessageType type,MessageHandler handler) {
        lib.getMessageBus().register(type,handler);
        registeredHandlers.add(handler);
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
        if (configService == null || gameManager == null || messages == null) {
            throw new IllegalStateException("插件尚未启动");
        }
        String oldServerId = hunterConfig.getServerId();
        configService.reload();
        messages.reload();
        HunterConfig reloaded = new HunterConfig(configService.getConfig());
        if (!oldServerId.equals(reloaded.getServerId())) {
            logger.warn("server-id 已修改为 " + reloaded.getServerId() + "，重启服务器后跨服消息发送方 ID 才会完全生效。");
        }
        hunterConfig = reloaded;
        logger.setDebug(reloaded.isDebug());
        gameManager.reloadConfig(reloaded);
        menuGateway.reload();
        if (!menuGateway.isAvailable() && hunterConfig.isMenusEnabled()) {
            HunterMenuGateway replacement = createMenuGateway();
            if (replacement.isAvailable()) {
                menuGateway.shutdown();
                menuGateway = replacement;
                gameManager.setMenuGateway(replacement);
                logger.info("Hunter 菜单已在重载时恢复。");
            } else {
                replacement.shutdown();
                HunterMenuGateway fallback = new NoopHunterMenuGateway(messages,logger);
                gameManager.clearWaitingMenuItems();
                menuGateway.shutdown();
                menuGateway = fallback;
                gameManager.setMenuGateway(fallback);
                logger.warn("Hunter 菜单重载后仍不可用，等待菜单入口已清理。");
            }
        }
    }

    @Override
    public void onDisable() {
        if (tabIntegration != null) {
            tabIntegration.unregister();
            tabIntegration = null;
        }
        if (menuGateway != null) {
            menuGateway.shutdown();
        }
        if (gameManager != null) {
            gameManager.shutdown();
        }
        if (scheduler != null) {
            scheduler.cancelAll();
        }
        if (lib != null) {
            for (MessageHandler handler : registeredHandlers) {
                lib.getMessageBus().unregister(handler);
            }
            registeredHandlers.clear();
        }
        Bukkit.getMessenger().unregisterOutgoingPluginChannel(this,"BungeeCord");
        if (logger != null) {
            logger.info("MoBoxGame-Hunter 已停用。");
        } else {
            getLogger().info("MoBoxGame-Hunter 已停用。");
        }
    }

    public HunterConfig getHunterConfig() {
        return hunterConfig;
    }

    public LibApi getLib() {
        return lib;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public HunterMenuGateway getMenuGateway() {
        return menuGateway;
    }

    public MotdService getMotdService() {
        return motdService;
    }

    public MessageService getMessages() {
        return messages;
    }
}
