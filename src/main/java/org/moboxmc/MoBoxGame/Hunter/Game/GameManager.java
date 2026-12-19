package org.moboxmc.MoBoxGame.Hunter.Game;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Integration.LevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.Menu.HunterMenuGateway;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.Model.PlayerSnapshot;
import org.moboxmc.MoBoxGame.Hunter.Service.CompassService;
import org.moboxmc.MoBoxGame.Hunter.Service.PlayerStateService;
import org.moboxmc.MoBoxGame.Hunter.Service.RadarService;
import org.moboxmc.MoBoxGame.Hunter.Service.ReturnService;
import org.moboxmc.MoBoxGame.Hunter.Service.ScoreEntry;
import org.moboxmc.MoBoxGame.Hunter.Service.ScoreService;
import org.moboxmc.MoBoxGame.Hunter.Service.SidebarService;
import org.moboxmc.MoBoxGame.Hunter.Service.SpawnService;
import org.moboxmc.MoBoxGame.Hunter.Service.WorldRuleService;
import org.moboxmc.MoBoxGame.Hunter.Util.HunterText;
import org.moboxmc.MoBoxGame.Hunter.Util.MatchIdGenerator;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.GameFinishedPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerLeaveGamePayload;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 猎人游戏单房间状态机与全部玩法规则。
 *
 * 所有 Bukkit 操作均在主线程执行；积分写入通过 Level 异步 API 完成。
 */
public final class GameManager {
    private final LibApi lib;
    private final LibLogger logger;
    private final LibScheduler scheduler;
    private final MessageService messages;
    private final SpawnService spawns;
    private final WorldRuleService worldRules;
    private final CompassService compass;
    private final RadarService radar;
    private final ReturnService returnService;
    private final PlayerStateService playerState;
    private final ScoreService scoreService;
    private HunterMenuGateway preferenceMenu;
    private final SidebarService sidebar;
    private final LevelScoreHook levelHook;
    private final Random random;

    private final Map<UUID,GamePlayer> players;
    private final Map<UUID,String> pendingProxyMatchIds;
    private final Map<UUID,Long> pendingProxyReceivedAt;
    private HunterConfig config;
    private HunterState state;
    private LibTask tickTask;
    private int waitingRemaining;
    private int countdownRemaining;
    private int endingRemaining;
    private int resettingRemaining;
    private boolean openingProtectionActive;
    private long protectionUntil;
    private long lastCompassRefreshAt;
    private long startedAt;
    private long endedAt;
    private String matchId;
    private WinResult result;
    private long lastWaitingTitleAt;
    private long lastSidebarRefreshAt;
    private boolean waitingTitleDirty;

    public GameManager(LibApi lib,LibLogger logger,LibScheduler scheduler,MessageService messages,HunterConfig config,SpawnService spawns,
                       WorldRuleService worldRules,CompassService compass,RadarService radar,
                       ReturnService returnService,PlayerStateService playerState,ScoreService scoreService,
                       HunterMenuGateway preferenceMenu,SidebarService sidebar,LevelScoreHook levelHook) {
        this.lib = lib;
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.config = config;
        this.spawns = spawns;
        this.worldRules = worldRules;
        this.compass = compass;
        this.radar = radar;
        this.returnService = returnService;
        this.playerState = playerState;
        this.scoreService = scoreService;
        this.preferenceMenu = preferenceMenu;
        this.sidebar = sidebar;
        this.levelHook = levelHook;
        this.random = new Random();
        this.players = new LinkedHashMap<UUID,GamePlayer>();
        this.pendingProxyMatchIds = new ConcurrentHashMap<UUID,String>();
        this.pendingProxyReceivedAt = new ConcurrentHashMap<UUID,Long>();
        this.state = HunterState.WAITING;
    }

    public void start() {
        state = HunterState.WAITING;
        waitingRemaining = config.getWaitingSeconds();
        matchId = MatchIdGenerator.generate();
        worldRules.applyWaiting(config);
        tickTask = scheduler.runSyncTimer(new Runnable() {
            @Override
            public void run() {
                tick();
            }
        },1000L,1000L);
        logger().info("猎人游戏房间已启动：" + config.getRoomId() + " / " + config.getMapId());
    }

    public void setMenuGateway(HunterMenuGateway menuGateway) {
        if (menuGateway != null) {
            this.preferenceMenu = menuGateway;
        }
    }

    public void clearWaitingMenuItems() {
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null) {
                preferenceMenu.removeWaitingItem(player);
            }
        }
    }

    public void shutdown() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.getSnapshot() != null && gamePlayer.getOnlinePlayer() != null) {
                playerState.restore(gamePlayer);
            }
        }
        players.clear();
        sidebar.clearAll();
        state = HunterState.OFFLINE;
    }

    public void reloadConfig(HunterConfig newConfig) {
        this.config = newConfig;
        if (state == HunterState.WAITING && waitingRemaining > newConfig.getWaitingSeconds()) {
            waitingRemaining = newConfig.getWaitingSeconds();
        }
        worldRules.applyWaiting(newConfig);
        if (!newConfig.isSidebarEnabled()) {
            sidebar.clearAll();
        }
        if (state == HunterState.WAITING || state == HunterState.COUNTDOWN) {
            for (GamePlayer gamePlayer : players.values()) {
                Player player = gamePlayer.getOnlinePlayer();
                if (player != null && gamePlayer.isOnline() && !gamePlayer.isSpectatorOnly()) {
                    preferenceMenu.removeWaitingItem(player);
                    if (newConfig.isPreferenceMenuEnabled()) {
                        preferenceMenu.giveWaitingItem(player,newConfig,gamePlayer);
                    }
                }
            }
        }
        waitingTitleDirty = true;
        refreshWaitingTitles(System.currentTimeMillis(),true);
        refreshSidebars(System.currentTimeMillis(),true);
        logger().info("猎人游戏配置快照已更新。");
    }

    private void tick() {
        long now = System.currentTimeMillis();
        try {
            releaseExpiredProtection(now);
            if (state == HunterState.WAITING) {
                tickWaiting(now);
            } else if (state == HunterState.COUNTDOWN) {
                tickCountdown(now);
            } else if (state == HunterState.RUNNING) {
                tickRunning(now);
            } else if (state == HunterState.ENDING) {
                tickEnding();
            } else if (state == HunterState.RESETTING) {
                tickResetting();
            }
            refreshSidebars(now,false);
        } catch (Exception e) {
            logger().error("猎人游戏主循环异常",e);
        }
    }

    private void tickWaiting(long now) {
        int online = countOnlineWaitingPlayers();
        if (online < config.getMinPlayers()) {
            if (waitingRemaining != config.getWaitingSeconds()) {
                waitingRemaining = config.getWaitingSeconds();
                waitingTitleDirty = true;
                broadcast("wait.not-enough");
                refreshWaitingTitles(now,true);
            } else {
                tickWaitingTitle(now);
            }
            return;
        }
        if (online >= config.getMaxPlayers() && waitingRemaining > config.getFullWaitSeconds()) {
            waitingRemaining = config.getFullWaitSeconds();
            waitingTitleDirty = true;
            broadcast("wait.full");
            refreshWaitingTitles(now,true);
        }
        if (waitingRemaining > 0) {
            waitingRemaining--;
            if (waitingRemaining <= 10 || waitingRemaining % 10 == 0) {
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("seconds",String.valueOf(waitingRemaining));
                placeholders.put("online",String.valueOf(online));
                placeholders.put("max",String.valueOf(config.getMaxPlayers()));
                broadcast("wait.timer",placeholders);
            }
            tickWaitingTitle(now);
            return;
        }
        beginCountdown();
    }

    private void tickCountdown(long now) {
        int online = countOnlineWaitingPlayers();
        if (online < config.getMinPlayers()) {
            state = HunterState.WAITING;
            waitingRemaining = config.getWaitingSeconds();
            waitingTitleDirty = true;
            broadcast("countdown.cancelled");
            refreshWaitingTitles(now,true);
            refreshSidebars(now,true);
            logState("countdown cancelled, not enough players");
            return;
        }
        boolean shortened = applyCountdownAcceleration(online);
        if (countdownRemaining > 0) {
            countdownRemaining--;
        }
        if (countdownRemaining <= 0) {
            startGame();
            return;
        }
        if (!shortened) {
            sendCountdownTitles();
        }
        if (countdownRemaining <= 5 || countdownRemaining % 5 == 0) {
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("seconds",String.valueOf(countdownRemaining));
            broadcast("countdown.tick",placeholders);
        }
    }

    private boolean applyCountdownAcceleration(int online) {
        int threshold = CountdownPolicy.thresholdPlayers(config.getMaxPlayers(),config.getCountdownShortenPercent());
        if (!CountdownPolicy.shouldShorten(countdownRemaining,online,config.getMaxPlayers(),
                config.getCountdownShortenPercent(),config.getCountdownShortSeconds())) {
            return false;
        }
        countdownRemaining = config.getCountdownShortSeconds();
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("online",String.valueOf(online));
        placeholders.put("max",String.valueOf(config.getMaxPlayers()));
        placeholders.put("threshold",String.valueOf(threshold));
        placeholders.put("seconds",String.valueOf(countdownRemaining));
        broadcast("countdown.shortened",placeholders);
        sendCountdownTitles();
        refreshSidebars(System.currentTimeMillis(),true);
        return true;
    }
    private void tickRunning(long now) {
        checkDisconnectTimeouts(now);
        if (state != HunterState.RUNNING) {
            return;
        }
        if (config.isCompassEnabled() && now - lastCompassRefreshAt >= config.getCompassRefreshSeconds() * 1000L) {
            lastCompassRefreshAt = now;
            List<GamePlayer> snapshot = snapshotPlayers();
            for (GamePlayer gamePlayer : snapshot) {
                if (gamePlayer.getRole() == PlayerRole.HUNTER && gamePlayer.getStatus() == PlayerStatus.ALIVE) {
                    Player player = gamePlayer.getOnlinePlayer();
                    if (player != null) {
                        compass.refreshTarget(player,gamePlayer,snapshot,config);
                    }
                }
            }
        }
        radar.tick(snapshotPlayers(),config,now);
    }

    private void tickEnding() {
        if (endingRemaining > 0) {
            endingRemaining--;
        }
        if (endingRemaining <= 0) {
            beginReturnToLobby();
        }
    }

    private void tickResetting() {
        if (resettingRemaining > 0) {
            resettingRemaining--;
        }
        if (resettingRemaining <= 0) {
            resetToWaiting();
        }
    }

    private void beginCountdown() {
        if (state != HunterState.WAITING) {
            return;
        }
        int count = countOnlineWaitingPlayers();
        if (count < config.getMinPlayers()) {
            return;
        }
        state = HunterState.COUNTDOWN;
        countdownRemaining = config.getCountdownSeconds();
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("seconds",String.valueOf(countdownRemaining));
        broadcast("countdown.start",placeholders);
        if (!applyCountdownAcceleration(count)) {
            sendCountdownTitles();
        }
        refreshSidebars(System.currentTimeMillis(),true);
        logState("countdown started with " + count + " players");
    }
    private void startGame() {
        if (state != HunterState.COUNTDOWN && state != HunterState.WAITING) {
            return;
        }
        List<GamePlayer> onlinePlayers = new ArrayList<GamePlayer>();
        List<UUID> remove = new ArrayList<UUID>();
        for (GamePlayer gamePlayer : players.values()) {
            if (!gamePlayer.isOnline()) {
                remove.add(gamePlayer.getUuid());
            } else if (!gamePlayer.isSpectatorOnly()) {
                onlinePlayers.add(gamePlayer);
            }
        }
        for (UUID uuid : remove) {
            players.remove(uuid);
        }
        if (onlinePlayers.size() < config.getMinPlayers()) {
            state = HunterState.WAITING;
            waitingRemaining = config.getWaitingSeconds();
            waitingTitleDirty = true;
            broadcast("countdown.cancelled");
            refreshWaitingTitles(System.currentTimeMillis(),true);
            refreshSidebars(System.currentTimeMillis(),true);
            return;
        }
        List<RolePreference> preferences = new ArrayList<RolePreference>(onlinePlayers.size());
        Set<Integer> priorityIndexes = new HashSet<Integer>();
        for (int i = 0; i < onlinePlayers.size(); i++) {
            GamePlayer gamePlayer = onlinePlayers.get(i);
            preferences.add(gamePlayer.getPreferredRole());
            Player online = gamePlayer.getOnlinePlayer();
            if (online != null && online.hasPermission(config.getVipPriorityPermission())) {
                priorityIndexes.add(Integer.valueOf(i));
            }
        }
        RoleDistributor.Assignment assignment = RoleDistributor.distributeWithPreferences(
                preferences,priorityIndexes,config.getRunnerParts(),config.getHunterParts(),random);
        for (int i = 0; i < onlinePlayers.size(); i++) {
            PlayerRole role = assignment.getRunnerIndexes().contains(Integer.valueOf(i)) ? PlayerRole.RUNNER : PlayerRole.HUNTER;
            GamePlayer gamePlayer = onlinePlayers.get(i);
            gamePlayer.setName(gamePlayer.getOnlinePlayer().getName());
            gamePlayer.setRole(role);
            gamePlayer.setStatus(PlayerStatus.ALIVE);
            gamePlayer.setDisconnectedAt(0L);
            gamePlayer.setLastCompassUseAt(0L);
            gamePlayer.setLastRadarWarningAt(0L);
            gamePlayer.setProtectionUntil(0L);
            gamePlayer.setMatchId(matchId);
            gamePlayer.setVoluntaryLeave(false);
            gamePlayer.setPreferredRole(RolePreference.NONE);
        }
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.isSpectatorOnly() && gamePlayer.isOnline()) {
                gamePlayer.setRole(PlayerRole.SPECTATOR);
                gamePlayer.setStatus(PlayerStatus.ELIMINATED);
                gamePlayer.setMatchId(matchId);
                Player spectatorPlayer = gamePlayer.getOnlinePlayer();
                playerState.clearForGame(spectatorPlayer,GameMode.SPECTATOR);
                Location spectatorLocation = spawns.spectatorSpawn(config);
                if (spectatorLocation != null) {
                    spectatorPlayer.teleport(spectatorLocation);
                }
                spectatorPlayer.setInvulnerable(true);
            }
        }
        for (GamePlayer gamePlayer : onlinePlayers) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player == null) {
                continue;
            }
            preferenceMenu.removeWaitingItem(player);
            playerState.clearForGame(player,GameMode.SURVIVAL);
            Location spawn = spawns.roleSpawn(gamePlayer.getRole(),config);
            if (spawn != null) {
                player.teleport(spawn);
                gamePlayer.setLastLocation(spawn);
            }
            if (gamePlayer.getRole() == PlayerRole.HUNTER && config.isCompassGiveOnStart()) {
                compass.give(player,config);
            }
            player.sendMessage(messages.getWithPrefix(gamePlayer.getRole() == PlayerRole.HUNTER ? "game.hunter-role" : "game.runner-role"));
        }
        state = HunterState.RUNNING;
        startedAt = System.currentTimeMillis();
        endedAt = 0L;
        result = null;
        if (matchId == null) {
            matchId = MatchIdGenerator.generate();
        }
        lastCompassRefreshAt = 0L;
        openingProtectionActive = config.getStartProtectionSeconds() > 0;
        protectionUntil = openingProtectionActive ? startedAt + config.getStartProtectionSeconds() * 1000L : 0L;
        for (GamePlayer gamePlayer : onlinePlayers) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null) {
                gamePlayer.setProtectionUntil(protectionUntil);
                if (openingProtectionActive) {
                    player.setInvulnerable(true);
                }
            }
        }
        worldRules.applyRunning(config);
        radar.reset();
        if (assignment.hasUnsatisfiedPreferences()) {
            Map<String,Object> fallback = new HashMap<String,Object>();
            fallback.put("count",String.valueOf(assignment.getUnsatisfiedPreferences().size()));
            broadcast("game.preferences-fallback",fallback);
        }
        sendStartRules(onlinePlayers);
        refreshSidebars(System.currentTimeMillis(),true);
        broadcast("game.start");
        broadcast("game.roles-header");
        broadcastPlayerLists();
        broadcast("game.dragon-hint");
        titleAll(messages.get("game.start"),config.getRunnerParts() + ":" + config.getHunterParts() + " 逃亡者 : 猎人");
        if (!openingProtectionActive) {
            broadcast("game.run");
            playAll(Sound.BLOCK_NOTE_BLOCK_BELL,1.0F,1.2F);
        }
        logState("game started: " + matchId);
    }

    private void sendStartRules(List<GamePlayer> onlinePlayers) {
        int runnerPercent = runnerPercent();
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("online",String.valueOf(onlinePlayers.size()));
        placeholders.put("max",String.valueOf(config.getMaxPlayers()));
        placeholders.put("runner_percent",String.valueOf(runnerPercent));
        placeholders.put("hunter_percent",String.valueOf(100 - runnerPercent));
        for (GamePlayer gamePlayer : onlinePlayers) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player == null || !player.isOnline()) {
                continue;
            }
            player.sendMessage(HunterText.prefixed(messages,"game.rules-header",placeholders));
            player.sendMessage(HunterText.prefixed(messages,"game.rules-overview",placeholders));
            player.sendMessage(HunterText.prefixed(messages,"game.rules-win",placeholders));
            player.sendMessage(HunterText.prefixed(messages,"game.rules-basic",placeholders));
            player.sendMessage(HunterText.prefixed(messages,
                    gamePlayer.getRole() == PlayerRole.HUNTER ? "game.rules-hunter-extra" : "game.rules-runner-extra",
                    placeholders));
        }
    }
    private void releaseExpiredProtection(long now) {
        boolean wasOpening = false;
        if (protectionUntil > 0L && now >= protectionUntil) {
            protectionUntil = 0L;
            wasOpening = openingProtectionActive;
            openingProtectionActive = false;
        }
        for (GamePlayer gamePlayer : players.values()) {
            long until = gamePlayer.getProtectionUntil();
            if (until > 0L && now >= until) {
                gamePlayer.setProtectionUntil(0L);
                Player player = gamePlayer.getOnlinePlayer();
                if (player != null && gamePlayer.getRole() != PlayerRole.SPECTATOR) {
                    player.setInvulnerable(false);
                }
            }
        }
        if (wasOpening && state == HunterState.RUNNING) {
            broadcast("game.run");
            playAll(Sound.BLOCK_NOTE_BLOCK_BELL,1.0F,1.2F);
        }
    }

    private void checkDisconnectTimeouts(long now) {
        List<GamePlayer> snapshot = snapshotPlayers();
        for (GamePlayer gamePlayer : snapshot) {
            if (gamePlayer.getStatus() != PlayerStatus.RECONNECTING) {
                continue;
            }
            if (now - gamePlayer.getDisconnectedAt() >= config.getDisconnectGraceSeconds() * 1000L) {
                eliminateDisconnected(gamePlayer);
            }
        }
    }

    private void eliminateDisconnected(GamePlayer gamePlayer) {
        if (state != HunterState.RUNNING || gamePlayer.getStatus() == PlayerStatus.ELIMINATED) {
            return;
        }
        gamePlayer.setStatus(PlayerStatus.ELIMINATED);
        gamePlayer.addDeath();
        gamePlayer.setDisconnectedAt(0L);
        gamePlayer.setGameSnapshot(null);
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("player",gamePlayer.getName());
        placeholders.put("match",matchId == null ? "-" : matchId);
        broadcast("reconnect.timeout",placeholders);
        announceElimination(gamePlayer);
        checkWinCondition();
    }

    public void onProxyConnect(PlayerConnectPayload payload,boolean reconnectSpecified) {
        if (payload == null || payload.getPlayerUuid() == null) {
            logger().warn("PLAYER_CONNECT 缺少有效玩家 UUID");
            return;
        }
        UUID playerId = payload.getPlayerUuid();
        String proxyMatchId = payload.getMatchId();
        long now = System.currentTimeMillis();
        cleanupPendingProxyMatches(now);
        if (reconnectSpecified && !payload.isReconnect()) {
            pendingProxyMatchIds.put(playerId,"!NO_RECONNECT");
        } else if (proxyMatchId != null && !proxyMatchId.trim().isEmpty()) {
            pendingProxyMatchIds.put(playerId,proxyMatchId.trim().toUpperCase(java.util.Locale.ROOT));
        }
        pendingProxyReceivedAt.put(playerId,Long.valueOf(now));
    }

    public void onProxyLeaveGame(PlayerLeaveGamePayload payload) {
        if (payload == null || payload.getPlayerUuid() == null) {
            return;
        }
        if (payload.getGameId() != null && !payload.getGameId().trim().isEmpty()
                && !payload.getGameId().equalsIgnoreCase(config.getGameId())) {
            return;
        }
        if (payload.getRoomId() != null && !payload.getRoomId().trim().isEmpty()
                && !payload.getRoomId().equalsIgnoreCase(config.getRoomId())) {
            return;
        }
        UUID playerId = payload.getPlayerUuid();
        String reason = payload.getReason();
        String messageMatchId = payload.getMatchId();
        if (messageMatchId != null && !messageMatchId.trim().isEmpty()
                && (matchId == null || !messageMatchId.trim().equalsIgnoreCase(matchId))) {
            return;
        }
        pendingProxyMatchIds.remove(playerId);
        pendingProxyReceivedAt.remove(playerId);
        GamePlayer gamePlayer = players.get(playerId);
        if (gamePlayer == null || gamePlayer.isVoluntaryLeave()) {
            return;
        }
        handleActiveLeave(gamePlayer,reason);
    }

    /**
     * 从玩家菜单主动离开当前对局并请求 Proxy 返回大厅。
     *
     * 主动离开不会建立 RECONNECTING 状态；等待/倒计时阶段直接退出人数统计，
     * 运行阶段立即标记淘汰并刷新胜负判定。
     */
    public boolean requestReturnToLobby(Player player) {
        if (player == null || !player.isOnline() || !config.isReturnEnabled()) {
            return false;
        }
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null) {
            return false;
        }
        if (!gamePlayer.isVoluntaryLeave()) {
            handleActiveLeave(gamePlayer,"menu");
        }
        if (!player.isOnline()) {
            return false;
        }
        return returnService.returnPlayer(player,config,"menu");
    }

    private void handleActiveLeave(GamePlayer gamePlayer,String reason) {
        UUID playerId = gamePlayer.getUuid();
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("player",gamePlayer.getName());
        placeholders.put("reason",reason == null ? "active-leave" : reason);
        broadcast("reconnect.active-leave",placeholders);
        if (state == HunterState.WAITING || state == HunterState.COUNTDOWN) {
            preferenceMenu.removeWaitingItem(gamePlayer.getOnlinePlayer());
            sidebar.remove(gamePlayer.getOnlinePlayer());
            players.remove(playerId);
            Player online = gamePlayer.getOnlinePlayer();
            if (online != null) {
                playerState.restore(gamePlayer);
            }
            if (state == HunterState.COUNTDOWN && countOnlineWaitingPlayers() < config.getMinPlayers()) {
                state = HunterState.WAITING;
                waitingRemaining = config.getWaitingSeconds();
                broadcast("countdown.cancelled");
            }
            waitingTitleDirty = true;
            refreshWaitingTitles(System.currentTimeMillis(),true);
            refreshSidebars(System.currentTimeMillis(),true);
            return;
        }
        gamePlayer.setVoluntaryLeave(true);
        gamePlayer.setDisconnectedAt(0L);
        gamePlayer.setGameSnapshot(null);
        if (gamePlayer.isParticipant() && gamePlayer.getStatus() != PlayerStatus.ELIMINATED) {
            gamePlayer.addDeath();
            gamePlayer.setStatus(PlayerStatus.ELIMINATED);
            announceElimination(gamePlayer);
            if (state == HunterState.RUNNING) {
                checkWinCondition();
            }
        }
        Player online = gamePlayer.getOnlinePlayer();
        if (online != null) {
            playerState.restore(gamePlayer);
            online.setGameMode(GameMode.SPECTATOR);
            online.setInvulnerable(true);
        }
    }
    public String consumeProxyMatchId(UUID playerId) {
        if (playerId == null) {
            return null;
        }
        cleanupPendingProxyMatches(System.currentTimeMillis());
        return pendingProxyMatchIds.remove(playerId);
    }

    private void cleanupPendingProxyMatches(long now) {
        List<UUID> expired = new ArrayList<UUID>();
        for (Map.Entry<UUID,Long> entry : pendingProxyReceivedAt.entrySet()) {
            if (now - entry.getValue().longValue() > config.getDisconnectGraceSeconds() * 1000L) {
                expired.add(entry.getKey());
            }
        }
        for (UUID uuid : expired) {
            pendingProxyReceivedAt.remove(uuid);
            pendingProxyMatchIds.remove(uuid);
        }
    }

    public void onPlayerJoin(Player player) {
        if (player == null) {
            return;
        }
        if (!player.hasPermission("moboxgame.hunter.play")) {
            player.sendMessage(messages.getWithPrefix("general.no-permission"));
            returnService.returnPlayer(player,config,"no-permission");
            return;
        }
        String proxyMatchId = consumeProxyMatchId(player.getUniqueId());
        if (state == HunterState.ENDING) {
            addSpectator(player);
            player.sendMessage(messages.getWithPrefix("wait.already-running"));
            return;
        }
        if (state == HunterState.RUNNING) {
            GamePlayer existing = players.get(player.getUniqueId());
            if (existing != null && existing.isParticipant()) {
                reconnectPlayer(player,existing,proxyMatchId);
            } else {
                addSpectator(player);
                player.sendMessage(messages.getWithPrefix("wait.already-running"));
            }
            return;
        }
        if (state == HunterState.RESETTING || state == HunterState.DRAINING || state == HunterState.OFFLINE) {
            addSpectator(player);
            player.sendMessage(messages.getWithPrefix("wait.already-running"));
            return;
        }
        if (state == HunterState.COUNTDOWN && !config.isAllowJoinCountdown()) {
            player.sendMessage(messages.getWithPrefix("wait.already-running"));
            addSpectator(player);
            return;
        }
        if (!players.containsKey(player.getUniqueId()) && countOnlineWaitingPlayers() >= config.getMaxPlayers()) {
            player.sendMessage(messages.getWithPrefix("wait.full-reject"));
            returnService.returnPlayer(player,config,"room-full");
            return;
        }
        GamePlayer existing = players.get(player.getUniqueId());
        if (existing == null) {
            PlayerSnapshot snapshot = PlayerSnapshot.capture(player);
            existing = new GamePlayer(player.getUniqueId(),player.getName(),PlayerRole.SPECTATOR,PlayerStatus.ALIVE,player.getLocation(),snapshot);
            existing.setMatchId(matchId);
            players.put(player.getUniqueId(),existing);
            if (waitingRemaining <= 0) {
                waitingRemaining = config.getWaitingSeconds();
            }
        }
        existing.setName(player.getName());
        playerState.clearForGame(player,GameMode.ADVENTURE);
        Location wait = spawns.waitSpawn(config);
        if (wait != null) {
            player.teleport(wait);
        }
        player.setInvulnerable(true);
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("player",player.getName());
        placeholders.put("online",String.valueOf(countOnlineWaitingPlayers()));
        placeholders.put("max",String.valueOf(config.getMaxPlayers()));
        broadcast("wait.join",placeholders);
        preferenceMenu.giveWaitingItem(player,config,existing);
        long now = System.currentTimeMillis();
        if (state == HunterState.COUNTDOWN && applyCountdownAcceleration(countOnlineWaitingPlayers())) {
            waitingTitleDirty = false;
            refreshSidebars(now,true);
        } else {
            waitingTitleDirty = true;
            refreshWaitingTitles(now,true);
            refreshSidebars(now,true);
        }
    }

    public void onPlayerQuit(Player player) {
        if (player == null) {
            return;
        }
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null) {
            return;
        }
        if (state == HunterState.WAITING || state == HunterState.COUNTDOWN) {
            preferenceMenu.removeWaitingItem(player);
            sidebar.remove(player);
            players.remove(player.getUniqueId());
            if (gamePlayer.getSnapshot() != null) {
                playerState.restore(gamePlayer);
            }
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",player.getName());
            placeholders.put("online",String.valueOf(countOnlineWaitingPlayers()));
            placeholders.put("max",String.valueOf(config.getMaxPlayers()));
            broadcast("wait.quit",placeholders);
            if (state == HunterState.COUNTDOWN && countOnlineWaitingPlayers() < config.getMinPlayers()) {
                state = HunterState.WAITING;
                waitingRemaining = config.getWaitingSeconds();
                broadcast("countdown.cancelled");
            }
            waitingTitleDirty = true;
            refreshWaitingTitles(System.currentTimeMillis(),true);
            refreshSidebars(System.currentTimeMillis(),true);
            return;
        }
        if (state == HunterState.RUNNING || state == HunterState.ENDING) {
            sidebar.remove(player);
            if (gamePlayer.isVoluntaryLeave()) {
                gamePlayer.setDisconnectedAt(0L);
                gamePlayer.setGameSnapshot(null);
                playerState.restore(gamePlayer);
                return;
            }
            if (state == HunterState.RUNNING && gamePlayer.isParticipant() && gamePlayer.getStatus() == PlayerStatus.ALIVE) {
                gamePlayer.setGameSnapshot(PlayerSnapshot.capture(player));
                gamePlayer.setStatus(PlayerStatus.RECONNECTING);
                gamePlayer.setDisconnectedAt(System.currentTimeMillis());
                gamePlayer.setLastLocation(player.getLocation());
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("player",player.getName());
                placeholders.put("seconds",String.valueOf(config.getDisconnectGraceSeconds()));
                placeholders.put("match",matchId == null ? "-" : matchId);
                broadcast("reconnect.grace",placeholders);
            }
            playerState.restore(gamePlayer);
        }
    }

    private void reconnectPlayer(Player player,GamePlayer gamePlayer,String proxyMatchId) {
        if (gamePlayer.isVoluntaryLeave() || gamePlayer.getStatus() == PlayerStatus.ELIMINATED) {
            playerState.restore(gamePlayer);
            player.setGameMode(GameMode.SPECTATOR);
            teleportSpectator(player);
            player.sendMessage(messages.getWithPrefix("reconnect.eliminated"));
            return;
        }
        long now = System.currentTimeMillis();
        if (!ReconnectPolicy.canRestore(gamePlayer.getStatus(),gamePlayer.isVoluntaryLeave(),
                gamePlayer.getMatchId(),matchId,proxyMatchId,config.isRequireProxyMatchId(),gamePlayer.getDisconnectedAt(),now,
                config.getDisconnectGraceSeconds())) {
            if (gamePlayer.getStatus() != PlayerStatus.ELIMINATED) {
                gamePlayer.addDeath();
            }
            gamePlayer.setStatus(PlayerStatus.ELIMINATED);
            gamePlayer.setVoluntaryLeave(true);
            gamePlayer.setDisconnectedAt(0L);
            gamePlayer.setGameSnapshot(null);
            announceElimination(gamePlayer);
            playerState.restore(gamePlayer);
            player.setGameMode(GameMode.SPECTATOR);
            teleportSpectator(player);
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("old_match",gamePlayer.getMatchId() == null ? "-" : gamePlayer.getMatchId());
            placeholders.put("current_match",matchId == null ? "-" : matchId);
            placeholders.put("proxy_match",proxyMatchId == null ? "-" : proxyMatchId);
            player.sendMessage(HunterText.prefixed(messages,"reconnect.stale-match",placeholders));
            checkWinCondition();
            return;
        }
        gamePlayer.setName(player.getName());
        gamePlayer.setStatus(PlayerStatus.ALIVE);
        gamePlayer.setDisconnectedAt(0L);
        gamePlayer.setVoluntaryLeave(false);
        if (gamePlayer.getGameSnapshot() != null) {
            gamePlayer.getGameSnapshot().restore(player);
            gamePlayer.setGameSnapshot(null);
        } else {
            preferenceMenu.removeWaitingItem(player);
            playerState.clearForGame(player,GameMode.SURVIVAL);
        }
        Location target = gamePlayer.getLastLocation();
        if (target == null || target.getWorld() == null) {
            target = spawns.roleSpawn(gamePlayer.getRole(),config);
        }
        if (target != null) {
            player.teleport(target);
        }
        if (gamePlayer.getRole() == PlayerRole.HUNTER && config.isCompassEnabled()) {
            compass.give(player,config);
        }
        applyProtection(gamePlayer,player,config.getReconnectProtectionSeconds(),"respawn.protection");
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("match",matchId == null ? "-" : matchId);
        player.sendMessage(HunterText.prefixed(messages,"reconnect.restored",placeholders));
        refreshSidebars(System.currentTimeMillis(),true);
    }

    private void teleportSpectator(Player player) {
        Location spectator = spawns.spectatorSpawn(config);
        if (spectator != null) {
            player.teleport(spectator);
        }
    }

    private void addSpectator(Player player) {
        GamePlayer existing = players.get(player.getUniqueId());
        if (existing == null) {
            existing = new GamePlayer(player.getUniqueId(),player.getName(),PlayerRole.SPECTATOR,PlayerStatus.ALIVE,player.getLocation(),PlayerSnapshot.capture(player));
            existing.setMatchId(matchId);
            existing.setSpectatorOnly(true);
            players.put(player.getUniqueId(),existing);
        } else {
            existing.setRole(PlayerRole.SPECTATOR);
            existing.setStatus(PlayerStatus.ELIMINATED);
            existing.setSpectatorOnly(true);
        }
        playerState.clearForGame(player,GameMode.SPECTATOR);
        Location spectator = spawns.spectatorSpawn(config);
        if (spectator != null) {
            player.teleport(spectator);
        }
        player.setInvulnerable(true);
        refreshSidebars(System.currentTimeMillis(),true);
    }
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        GamePlayer victim = players.get(player.getUniqueId());
        if (victim == null || state != HunterState.RUNNING || !victim.isParticipant() || victim.getStatus() == PlayerStatus.ELIMINATED) {
            return;
        }
        event.setDeathMessage(null);
        event.setKeepInventory(config.isKeepInventory());
        event.setDroppedExp(0);
        event.getDrops().removeIf(itemStack -> compass.isTrackingCompass(itemStack));
        victim.addDeath();
        victim.setLastLocation(player.getLocation());
        Player killer = player.getKiller();
        if (killer != null && !killer.getUniqueId().equals(player.getUniqueId())) {
            GamePlayer killerGamePlayer = players.get(killer.getUniqueId());
            if (killerGamePlayer != null && killerGamePlayer.isParticipant()
                    && killerGamePlayer.getRole() != victim.getRole()) {
                killerGamePlayer.addKill();
            }
        }
        if (victim.getRole() == PlayerRole.RUNNER) {
            eliminatePlayer(victim);
        } else if (config.getHunterRespawn().isRespawnMode()) {
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",player.getName());
            broadcast("death.hunter-respawn",placeholders);
        } else {
            eliminatePlayer(victim);
        }
        refreshSidebars(System.currentTimeMillis(),true);
        checkWinCondition();
    }

    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null) {
            return;
        }
        if (state == HunterState.RUNNING || state == HunterState.ENDING) {
            if (gamePlayer.getRole() == PlayerRole.HUNTER && gamePlayer.getStatus() == PlayerStatus.ALIVE
                    && config.getHunterRespawn().isRespawnMode()) {
                Location hunterSpawn = config.getHunterRespawn().isAtHunterSpawn() ? spawns.roleSpawn(PlayerRole.HUNTER,config) : null;
                if (hunterSpawn != null) {
                    event.setRespawnLocation(hunterSpawn);
                }
                scheduleHunterRespawn(player,gamePlayer);
            } else {
                event.setRespawnLocation(spawns.spectatorSpawn(config));
                scheduleSpectator(player);
            }
        }
    }

    private void scheduleHunterRespawn(final Player player,final GamePlayer gamePlayer) {
        scheduler.runSyncLater(new Runnable() {
            @Override
            public void run() {
                if (!player.isOnline() || state != HunterState.RUNNING) {
                    return;
                }
                player.setGameMode(GameMode.SURVIVAL);
                if (config.isCompassEnabled()) {
                    compass.give(player,config);
                }
                applyProtection(gamePlayer,player,config.getHunterRespawn().getProtectionSeconds(),"respawn.protection");
            }
        },50L);
    }

    private void scheduleSpectator(final Player player) {
        scheduler.runSyncLater(new Runnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    return;
                }
                player.setGameMode(GameMode.SPECTATOR);
                player.setInvulnerable(true);
                player.sendMessage(messages.getWithPrefix("respawn.eliminated-spectator"));
            }
        },50L);
    }

    private void applyProtection(final GamePlayer gamePlayer,final Player player,final int seconds,final String messageKey) {
        if (seconds <= 0) {
            gamePlayer.setProtectionUntil(0L);
            player.setInvulnerable(false);
            return;
        }
        long until = System.currentTimeMillis() + seconds * 1000L;
        gamePlayer.setProtectionUntil(until);
        player.setInvulnerable(true);
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("seconds",String.valueOf(seconds));
        player.sendMessage(HunterText.prefixed(messages,messageKey,placeholders));
    }

    private void eliminatePlayer(GamePlayer gamePlayer) {
        if (gamePlayer.getStatus() == PlayerStatus.ELIMINATED) {
            return;
        }
        gamePlayer.setStatus(PlayerStatus.ELIMINATED);
        announceElimination(gamePlayer);
        Player player = gamePlayer.getOnlinePlayer();
        if (player != null) {
            compass.remove(player);
            player.setInvulnerable(true);
            if (!player.isDead()) {
                player.setGameMode(GameMode.SPECTATOR);
            }
        }
    }

    private void announceElimination(GamePlayer gamePlayer) {
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("player",gamePlayer.getName());
        if (gamePlayer.getRole() == PlayerRole.RUNNER) {
            placeholders.put("remaining",String.valueOf(countLiving(PlayerRole.RUNNER)));
            broadcast("death.runner-eliminated",placeholders);
        } else if (gamePlayer.getRole() == PlayerRole.HUNTER) {
            placeholders.put("remaining",String.valueOf(countLiving(PlayerRole.HUNTER)));
            broadcast("death.hunter-eliminated",placeholders);
        }
    }

    public void onDragonDeath(EntityDeathEvent event) {
        if (state != HunterState.RUNNING || !(event.getEntity() instanceof EnderDragon)) {
            return;
        }
        Player killer = event.getEntity().getKiller();
        GamePlayer killerGamePlayer = killer == null ? null : players.get(killer.getUniqueId());
        if (killerGamePlayer != null && killerGamePlayer.getRole() == PlayerRole.RUNNER) {
            killerGamePlayer.setDragonKiller(true);
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",killer.getName());
            broadcast("death.dragon-killer",placeholders);
            finish(WinResult.RUNNERS);
            return;
        }
        if (!config.isRequireRunnerDragonKiller()) {
            finish(WinResult.RUNNERS);
            return;
        }
        if (killerGamePlayer != null && killerGamePlayer.getRole() == PlayerRole.HUNTER && !config.isAllowHunterDragonKill()) {
            broadcast("win.dragon-invalid");
        }
    }

    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player target = (Player) event.getEntity();
        GamePlayer targetGamePlayer = players.get(target.getUniqueId());
        if (targetGamePlayer == null) {
            return;
        }
        if (state != HunterState.RUNNING) {
            if (config.isCancelDamageOutsideRunning()) {
                event.setCancelled(true);
            }
            return;
        }
        if (targetGamePlayer.getRole() == PlayerRole.SPECTATOR || targetGamePlayer.getStatus() == PlayerStatus.ELIMINATED) {
            event.setCancelled(true);
            return;
        }
        if (openingProtectionActive || System.currentTimeMillis() < targetGamePlayer.getProtectionUntil()) {
            if (config.isCancelDamageDuringProtection()) {
                event.setCancelled(true);
            }
        }
    }

    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        onEntityDamage(event);
        if (event.isCancelled() || !(event.getEntity() instanceof Player)) {
            return;
        }
        Player target = (Player) event.getEntity();
        Player attacker = resolveAttacker(event);
        if (attacker == null) {
            return;
        }
        GamePlayer targetGamePlayer = players.get(target.getUniqueId());
        GamePlayer attackerGamePlayer = players.get(attacker.getUniqueId());
        if (targetGamePlayer == null || attackerGamePlayer == null) {
            return;
        }
        if (attackerGamePlayer.getRole() == PlayerRole.SPECTATOR || attackerGamePlayer.getStatus() == PlayerStatus.ELIMINATED) {
            event.setCancelled(true);
            attacker.sendMessage(messages.getWithPrefix("damage.spectator"));
            return;
        }
        if (!config.isTeamDamage() && attackerGamePlayer.getRole() == targetGamePlayer.getRole()
                && attackerGamePlayer.isParticipant()) {
            event.setCancelled(true);
            attacker.sendMessage(messages.getWithPrefix("damage.team"));
        }
    }

    private Player resolveAttacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            return (Player) event.getDamager();
        }
        if (event.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile) event.getDamager();
            if (projectile.getShooter() instanceof Player) {
                return (Player) projectile.getShooter();
            }
        }
        return null;
    }

    public boolean onPlayerMove(PlayerMoveEvent event) {
        if (state != HunterState.RUNNING || protectionUntil <= 0L || System.currentTimeMillis() >= protectionUntil) {
            return false;
        }
        GamePlayer gamePlayer = players.get(event.getPlayer().getUniqueId());
        if (gamePlayer == null || !gamePlayer.isParticipant()) {
            return false;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return false;
        }
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
            event.setTo(from);
            return true;
        }
        return false;
    }

    public boolean onPlayerTeleport(PlayerTeleportEvent event) {
        if (state != HunterState.RUNNING || event.getTo() == null || event.getTo().getWorld() == null) {
            return false;
        }
        GamePlayer gamePlayer = players.get(event.getPlayer().getUniqueId());
        if (gamePlayer == null || !gamePlayer.isParticipant() || gamePlayer.getStatus() == PlayerStatus.ELIMINATED) {
            return false;
        }
        World toWorld = event.getTo().getWorld();
        if (config.isPreventOtherWorlds() && !config.isWorldNameAllowed(toWorld.getName())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(messages.getWithPrefix("world.denied"));
            return true;
        }
        if (!config.isDimensionAllowed(gamePlayer.getRole(),toWorld.getEnvironment())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(messages.getWithPrefix("world.denied"));
            return true;
        }
        return false;
    }

    public void onInteract(PlayerInteractEvent event) {
        if (preferenceMenu.isWaitingItem(event.getItem())) {
            event.setCancelled(true);
            GamePlayer gamePlayer = players.get(event.getPlayer().getUniqueId());
            if (gamePlayer != null && (state == HunterState.WAITING || state == HunterState.COUNTDOWN)
                    && event.getAction().name().contains("RIGHT_CLICK")) {
                preferenceMenu.openPreferences(event.getPlayer());
            }
            return;
        }
        GamePlayer gamePlayer = players.get(event.getPlayer().getUniqueId());
        if (gamePlayer != null && gamePlayer.isParticipant() && state == HunterState.RUNNING
                && (openingProtectionActive || System.currentTimeMillis() < gamePlayer.getProtectionUntil())) {
            event.setCancelled(true);
        }
        if (event.getItem() != null && compass.isTrackingCompass(event.getItem())) {
            handleCompassUse(event);
        }
    }

    public void onDrop(PlayerDropItemEvent event) {
        if (preferenceMenu.isWaitingItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (preferenceMenu.isWaitingItem(event.getMainHandItem())
                || preferenceMenu.isWaitingItem(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    public boolean setPreferredRole(Player player,RolePreference preference) {
        if (player == null || preference == null || (state != HunterState.WAITING && state != HunterState.COUNTDOWN)) {
            return false;
        }
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null || gamePlayer.isSpectatorOnly()) {
            return false;
        }
        gamePlayer.setPreferredRole(preference);
        preferenceMenu.removeWaitingItem(player);
        preferenceMenu.giveWaitingItem(player,config,gamePlayer);
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("role",messages.get(preference == RolePreference.HUNTER ? "waiting-menu.current-hunter"
                : preference == RolePreference.RUNNER ? "waiting-menu.current-runner" : "waiting-menu.current-none"));
        player.sendMessage(HunterText.prefixed(messages,"waiting-menu.selected-message",placeholders));
        return true;
    }

    private void handleCompassUse(PlayerInteractEvent event) {
        if (!config.isCompassEnabled() || event.getItem() == null || !compass.isTrackingCompass(event.getItem())) {
            return;
        }
        event.setCancelled(true);
        if (state != HunterState.RUNNING) {
            return;
        }
        GamePlayer protectedPlayer = players.get(event.getPlayer().getUniqueId());
        if (protectedPlayer != null && protectedPlayer.isParticipant()
                && (openingProtectionActive || System.currentTimeMillis() < protectedPlayer.getProtectionUntil())) {
            return;
        }
        GamePlayer gamePlayer = players.get(event.getPlayer().getUniqueId());
        if (gamePlayer == null || gamePlayer.getRole() != PlayerRole.HUNTER || gamePlayer.getStatus() != PlayerStatus.ALIVE) {
            return;
        }
        compass.use(event.getPlayer(),gamePlayer,snapshotPlayers(),config);
    }

    public void forceStart() {
        if (state == HunterState.WAITING || state == HunterState.COUNTDOWN) {
            if (countOnlineWaitingPlayers() < 2) {
                broadcast("wait.not-enough");
                return;
            }
            state = HunterState.COUNTDOWN;
            startGame();
        }
    }

    public void skipCountdown() {
        if (state == HunterState.COUNTDOWN) {
            startGame();
        } else if (state == HunterState.WAITING) {
            beginCountdown();
        } else if (state == HunterState.ENDING) {
            endingRemaining = 0;
            beginReturnToLobby();
        }
    }

    public void forceStop() {
        if (state == HunterState.RUNNING) {
            finish(WinResult.ABORTED);
        } else if (state == HunterState.COUNTDOWN) {
            state = HunterState.WAITING;
            waitingRemaining = config.getWaitingSeconds();
            broadcast("countdown.cancelled");
        }
    }

    public boolean setRole(Player player,PlayerRole role) {
        if (player == null || role == null) {
            return false;
        }
        if (state == HunterState.RUNNING && !config.isAllowRoleChangeRunning()) {
            return false;
        }
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null) {
            return false;
        }
        if (role == PlayerRole.SPECTATOR) {
            gamePlayer.setRole(PlayerRole.SPECTATOR);
            gamePlayer.setSpectatorOnly(true);
            gamePlayer.setStatus(PlayerStatus.ELIMINATED);
            player.setGameMode(GameMode.SPECTATOR);
            Location spectator = spawns.spectatorSpawn(config);
            if (spectator != null) {
                player.teleport(spectator);
            }
            return true;
        }
        if (state == HunterState.RUNNING) {
            gamePlayer.setRole(role);
            gamePlayer.setSpectatorOnly(false);
            gamePlayer.setStatus(PlayerStatus.ALIVE);
            preferenceMenu.removeWaitingItem(player);
            playerState.clearForGame(player,GameMode.SURVIVAL);
            Location spawn = spawns.roleSpawn(role,config);
            if (spawn != null) {
                player.teleport(spawn);
            }
            if (role == PlayerRole.HUNTER && config.isCompassEnabled()) {
                compass.give(player,config);
            }
            applyProtection(gamePlayer,player,config.getReconnectProtectionSeconds(),"respawn.protection");
        } else {
            gamePlayer.setRole(role);
            gamePlayer.setSpectatorOnly(false);
        }
        return true;
    }

    public void debugWin(WinResult winResult) {
        if (state == HunterState.RUNNING) {
            finish(winResult);
        }
    }

    public void debugReturnAll() {
        List<GamePlayer> snapshot = snapshotPlayers();
        for (GamePlayer gamePlayer : snapshot) {
            if (gamePlayer.getOnlinePlayer() != null) {
                playerState.restore(gamePlayer);
            }
        }
        returnService.returnPlayers(snapshot,config,"debug");
    }

    public boolean debugTeleportSpawn(Player player,PlayerRole role) {
        if (player == null) {
            return false;
        }
        Location location = role == PlayerRole.SPECTATOR ? spawns.spectatorSpawn(config) : spawns.roleSpawn(role,config);
        if (location == null) {
            return false;
        }
        player.teleport(location);
        return true;
    }

    public void resetCompassCooldown(UUID uuid) {
        GamePlayer gamePlayer = players.get(uuid);
        if (gamePlayer != null) {
            gamePlayer.setLastCompassUseAt(0L);
        }
    }
    private void checkWinCondition() {
        if (state != HunterState.RUNNING) {
            return;
        }
        if (config.isRunnersWinWhenNoHunters() && countLiving(PlayerRole.HUNTER) <= 0) {
            broadcast("win.runners-no-hunters");
            finish(WinResult.RUNNERS);
            return;
        }
        if (countLiving(PlayerRole.RUNNER) <= 0) {
            finish(WinResult.HUNTERS);
        }
    }

    private int countLiving(PlayerRole role) {
        int count = 0;
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.getRole() == role && gamePlayer.isAlive()) {
                count++;
            }
        }
        return count;
    }

    private void finish(WinResult winResult) {
        if (state != HunterState.RUNNING) {
            return;
        }
        state = HunterState.ENDING;
        result = winResult;
        refreshSidebars(System.currentTimeMillis(),true);
        endedAt = System.currentTimeMillis();
        endingRemaining = config.getEndingSeconds();
        openingProtectionActive = false;
        protectionUntil = 0L;
        worldRules.applyWaiting(config);
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null) {
                player.setInvulnerable(true);
                player.setGameMode(GameMode.SPECTATOR);
            }
        }
        if (winResult == WinResult.RUNNERS) {
            broadcast("win.runners");
            titleAll(messages.get("win.runners"),messages.get("end.title"));
        } else if (winResult == WinResult.HUNTERS) {
            broadcast("win.hunters");
            titleAll(messages.get("win.hunters"),messages.get("end.title"));
        } else {
            broadcast("win.aborted");
        }
        List<ScoreEntry> scores = winResult == WinResult.ABORTED
                ? Collections.<ScoreEntry>emptyList()
                : scoreService.calculate(players.values(),winResult,config);
        if (winResult != WinResult.ABORTED) {
            scoreService.award(scores,matchId,config);
        }
        showScores(scores);
        sendGameFinished(winResult,scores);
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("seconds",String.valueOf(config.getEndingSeconds()));
        broadcast("end.return",placeholders);
        logState("game finished: " + matchId + " / " + winResult.getCode());
    }

    private void showScores(List<ScoreEntry> scores) {
        broadcast("end.header");
        broadcast("end.title");
        if (scores.isEmpty()) {
            broadcast("end.no-score");
            return;
        }
        for (ScoreEntry entry : scores) {
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",entry.getPlayerName());
            placeholders.put("role",entry.getRole().name());
            placeholders.put("kills",String.valueOf(entry.getKills()));
            placeholders.put("score",String.valueOf(entry.getFinalScore()));
            broadcast("end.player-line",placeholders);
            Player player = Bukkit.getPlayer(entry.getPlayerId());
            if (player != null && player.isOnline()) {
                Map<String,Object> award = new HashMap<String,Object>();
                award.put("points",String.valueOf(entry.getFinalScore()));
                award.put("x",String.format(java.util.Locale.ROOT,"%.2f",entry.getMultiplier()));
                player.sendMessage(HunterText.prefixed(messages,entry.getMultiplier() > 1.0D ? "score.awarded-vip" : "score.awarded",award));
            }
        }
        if (!levelHook.isAvailable()) {
            broadcast("score.level-unavailable");
        }
    }

    private void sendGameFinished(WinResult winResult,List<ScoreEntry> scores) {
        try {
            GameFinishedPayload payload = scoreService.buildPayload(players.values(),scores,winResult,config,
                    matchId,config.getRoomId(),startedAt,endedAt);
            NetworkMessage message = NetworkMessage.create(MessageType.GAME_FINISHED,config.getServerId(),"proxy");
            message.setPayload(lib.getPayloadCodec().encode(payload));
            Player carrier = firstOnlinePlayer();
            if (carrier == null) {
                logger().warn("没有在线玩家，无法发送 GAME_FINISHED 消息。");
                return;
            }
            lib.getMessageBus().sendToProxy(carrier.getUniqueId(),message);
        } catch (Exception e) {
            logger().warn("发送 GAME_FINISHED 失败：" + e.getMessage());
        }
    }

    private void beginReturnToLobby() {
        if (state != HunterState.ENDING) {
            return;
        }
        state = HunterState.RESETTING;
        resettingRemaining = config.getResettingSeconds();
        refreshSidebars(System.currentTimeMillis(),true);
        List<GamePlayer> snapshot = snapshotPlayers();
        for (GamePlayer gamePlayer : snapshot) {
            if (gamePlayer.getOnlinePlayer() != null) {
                playerState.restore(gamePlayer);
            }
        }
        returnService.returnPlayers(snapshot,config,result == null ? "finished" : result.getCode());
        logState("return to lobby requested");
    }

    private void resetToWaiting() {
        String previousMatchId = matchId;
        List<GamePlayer> previousPlayers = new ArrayList<GamePlayer>(players.values());
        players.clear();
        state = HunterState.WAITING;
        waitingRemaining = config.getWaitingSeconds();
        countdownRemaining = 0;
        endingRemaining = 0;
        resettingRemaining = 0;
        protectionUntil = 0L;
        openingProtectionActive = false;
        matchId = MatchIdGenerator.generateDifferent(previousMatchId);
        result = null;
        startedAt = 0L;
        endedAt = 0L;
        worldRules.applyWaiting(config);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) {
                player.setGameMode(GameMode.ADVENTURE);
            }
            GamePlayer previous = findById(previousPlayers,player.getUniqueId());
            PlayerSnapshot snapshot = previous != null && previous.getSnapshot() != null
                    ? previous.getSnapshot() : PlayerSnapshot.capture(player);
            GamePlayer gamePlayer = new GamePlayer(player.getUniqueId(),player.getName(),PlayerRole.SPECTATOR,PlayerStatus.ALIVE,player.getLocation(),snapshot);
            gamePlayer.setMatchId(matchId);
            players.put(player.getUniqueId(),gamePlayer);
            playerState.clearForGame(player,GameMode.ADVENTURE);
            Location wait = spawns.waitSpawn(config);
            if (wait != null) {
                player.teleport(wait);
            }
            player.setInvulnerable(true);
            preferenceMenu.giveWaitingItem(player,config,gamePlayer);
        }
        waitingTitleDirty = true;
        refreshWaitingTitles(System.currentTimeMillis(),true);
        refreshSidebars(System.currentTimeMillis(),true);
        logState("room reset to waiting");
    }

    private GamePlayer findById(List<GamePlayer> source,UUID uuid) {
        for (GamePlayer gamePlayer : source) {
            if (gamePlayer.getUuid().equals(uuid)) {
                return gamePlayer;
            }
        }
        return null;
    }
    private void broadcastPlayerLists() {
        Map<String,Object> hunters = new HashMap<String,Object>();
        hunters.put("players",names(PlayerRole.HUNTER));
        broadcast("game.hunter-list",hunters);
        Map<String,Object> runners = new HashMap<String,Object>();
        runners.put("players",names(PlayerRole.RUNNER));
        broadcast("game.runner-list",runners);
    }

    private String names(PlayerRole role) {
        StringBuilder builder = new StringBuilder();
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.getRole() != role || gamePlayer.getStatus() == PlayerStatus.ELIMINATED) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append("、");
            }
            builder.append(gamePlayer.getName());
        }
        return builder.length() == 0 ? messages.get("game.none") : builder.toString();
    }

    private int countOnlineWaitingPlayers() {
        int count = 0;
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.isOnline() && !gamePlayer.isSpectatorOnly()) {
                count++;
            }
        }
        return count;
    }

    private List<GamePlayer> snapshotPlayers() {
        return new ArrayList<GamePlayer>(players.values());
    }

    private Player firstOnlinePlayer() {
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null && player.isOnline()) {
                return player;
            }
        }
        return null;
    }

    private void broadcast(String key) {
        String text = messages.getWithPrefix(key);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(text);
        }
        logger().info(messages.get(key));
    }

    private void broadcast(String key,Map<String,Object> placeholders) {
        String text = HunterText.prefixed(messages,key,placeholders);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(text);
        }
        logger().info(messages.get(key,placeholders));
    }

    private void tickWaitingTitle(long now) {
        if (state != HunterState.WAITING) {
            return;
        }
        if (!waitingTitleDirty && now - lastWaitingTitleAt < config.getWaitingTitleIntervalSeconds() * 1000L) {
            return;
        }
        refreshWaitingTitles(now,false);
    }

    private void refreshWaitingTitles(long now,boolean force) {
        if (state != HunterState.WAITING && state != HunterState.COUNTDOWN) {
            return;
        }
        if (state == HunterState.WAITING) {
            sendWaitingTitles();
        } else {
            sendCountdownTitles();
        }
        lastWaitingTitleAt = now;
        waitingTitleDirty = false;
    }

    private void sendWaitingTitles() {
        int online = countOnlineWaitingPlayers();
        Map<String,Object> placeholders = titlePlaceholders(online);
        String title = messages.get("wait.title");
        String subtitle = messages.get("wait.subtitle",placeholders);
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null && gamePlayer.isOnline() && !gamePlayer.isSpectatorOnly()) {
                player.sendTitle(title,subtitle,0,40,10);
            }
        }
    }

    private void sendCountdownTitles() {
        int online = countOnlineWaitingPlayers();
        Map<String,Object> placeholders = titlePlaceholders(online);
        placeholders.put("seconds",String.valueOf(Math.max(0,countdownRemaining)));
        String title = messages.get("countdown.title");
        String subtitle = messages.get("countdown.subtitle",placeholders);
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null && gamePlayer.isOnline() && !gamePlayer.isSpectatorOnly()) {
                player.sendTitle(title,subtitle,0,30,10);
            }
        }
    }

    private Map<String,Object> titlePlaceholders(int online) {
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("online",String.valueOf(online));
        placeholders.put("max",String.valueOf(config.getMaxPlayers()));
        placeholders.put("min",String.valueOf(config.getMinPlayers()));
        placeholders.put("percent",String.valueOf(runnerPercent()));
        placeholders.put("hunter_percent",String.valueOf(100 - runnerPercent()));
        return placeholders;
    }

    private int runnerPercent() {
        int total = config.getRunnerParts() + config.getHunterParts();
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round(config.getRunnerParts() * 100.0D / total);
    }

    private void refreshSidebars(long now,boolean force) {
        if (!config.isSidebarEnabled()) {
            return;
        }
        if (!force && now - lastSidebarRefreshAt < config.getSidebarRefreshSeconds() * 1000L) {
            return;
        }
        lastSidebarRefreshAt = now;
        int online = countOnlineWaitingPlayers();
        int hunters = state == HunterState.RUNNING || state == HunterState.ENDING
                ? countLiving(PlayerRole.HUNTER) : 0;
        int runners = state == HunterState.RUNNING || state == HunterState.ENDING
                ? countLiving(PlayerRole.RUNNER) : 0;
        int aliveRunners = state == HunterState.RUNNING || state == HunterState.ENDING
                ? countLiving(PlayerRole.RUNNER) : 0;
        int timer = getTimerSeconds();
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getOnlinePlayer();
            if (player != null && player.isOnline()) {
                sidebar.update(player,state,online,config.getMaxPlayers(),hunters,runners,timer,aliveRunners,matchId);
            }
        }
    }
    private void titleAll(String title,String subtitle) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendTitle(title,subtitle,10,40,10);
        }
    }

    private void playAll(Sound sound,float volume,float pitch) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(),sound,volume,pitch);
        }
    }

    private void logState(String message) {
        if (config.isLogStateTransitions()) {
            logger().info("[状态] " + state.name() + "：" + message);
        } else {
            logger().debug(message);
        }
    }

    private LibLogger logger() {
        return logger;
    }

    public HunterState getState() {
        return state;
    }

    public HunterConfig getConfig() {
        return config;
    }

    public Collection<GamePlayer> getPlayers() {
        return Collections.unmodifiableCollection(new ArrayList<GamePlayer>(players.values()));
    }

    public GamePlayer getPlayer(UUID uuid) {
        return players.get(uuid);
    }

    public GamePlayer findPlayer(String name) {
        if (name == null) {
            return null;
        }
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.getName().equalsIgnoreCase(name)) {
                return gamePlayer;
            }
        }
        return null;
    }

    public int getTimerSeconds() {
        if (state == HunterState.WAITING) {
            return waitingRemaining;
        }
        if (state == HunterState.COUNTDOWN) {
            return countdownRemaining;
        }
        if (state == HunterState.ENDING) {
            return endingRemaining;
        }
        if (state == HunterState.RESETTING) {
            return resettingRemaining;
        }
        return 0;
    }

    public String getMatchId() {
        return matchId;
    }

    public WinResult getResult() {
        return result;
    }

    public long getStartedAt() {
        return startedAt;
    }
}
