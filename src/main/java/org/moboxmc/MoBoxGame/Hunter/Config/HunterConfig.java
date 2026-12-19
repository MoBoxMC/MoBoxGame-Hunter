package org.moboxmc.MoBoxGame.Hunter.Config;

import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Model.LocationSpec;
import org.moboxmc.MoBoxGame.Lib.Config.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 主配置快照。
 *
 * 重载时创建新实例，正在运行的对局继续持有旧快照，避免中途改变规则。
 */
public final class HunterConfig {
    private final int configVersion;
    private final boolean debug;
    private final String serverId;
    private final String roomId;
    private final String gameId;
    private final String mapId;
    private final String displayName;

    private final int minPlayers;
    private final int maxPlayers;
    private final int waitingSeconds;
    private final int fullWaitSeconds;
    private final int countdownSeconds;
    private final int countdownShortenPercent;
    private final int countdownShortSeconds;
    private final int startProtectionSeconds;
    private final int endingSeconds;
    private final int resettingSeconds;
    private final boolean allowJoinCountdown;
    private final boolean hideVanillaJoinQuit;

    private final int waitingTitleIntervalSeconds;
    private final int runnerParts;
    private final int hunterParts;
    private final String vipPriorityPermission;

    private final LocationSpec waitSpawn;
    private final LocationSpec spectatorSpawn;
    private final List<LocationSpec> hunterSpawns;
    private final List<LocationSpec> runnerSpawns;
    private final boolean snapToGround;

    private final List<String> allowedWorlds;
    private final boolean runnerNether;
    private final boolean runnerEnd;
    private final boolean hunterNether;
    private final boolean hunterEnd;
    private final boolean preventOtherWorlds;

    private final WorldRule waitingRule;
    private final WorldRule runningRule;

    private final boolean compassEnabled;
    private final boolean compassGiveOnStart;
    private final int compassRefreshSeconds;
    private final int compassCooldownSeconds;
    private final boolean compassSameWorldOnly;
    private final boolean compassShowDistance;

    private final boolean radarEnabled;
    private final double radarDistance;
    private final int radarCooldownSeconds;
    private final int radarIntervalSeconds;

    private final boolean teamDamage;
    private final boolean cancelDamageOutsideRunning;
    private final boolean cancelDamageDuringProtection;

    private final RespawnSettings hunterRespawn;
    private final RespawnSettings runnerRespawn;
    private final boolean keepInventory;
    private final int reconnectProtectionSeconds;
    private final int disconnectGraceSeconds;
    private final boolean requireProxyMatchId;
    private final boolean runnersWinWhenNoHunters;

    private final boolean requireRunnerDragonKiller;
    private final boolean allowHunterDragonKill;

    private final boolean scoringEnabled;
    private final long scoreParticipation;
    private final long scoreHunterKillRunner;
    private final long scoreRunnerKillHunter;
    private final long scoreHunterWin;
    private final long scoreRunnerWin;
    private final long scoreDragonKillerBonus;
    private final boolean scoreVipMultiplier;

    private final boolean returnEnabled;
    private final boolean returnLibMessage;
    private final boolean returnBungeeConnect;
    private final String lobbyServer;

    private final boolean motdEnabled;
    private final boolean motdMachineLineEnabled;
    private final int motdReservedSlots;

    private final boolean allowRoleChangeRunning;
    private final boolean logStateTransitions;
    private final boolean preferenceMenuEnabled;
    private final boolean menusEnabled;
    private final String preferenceMenuItem;
    private final int preferenceMenuSlot;
    private final int preferenceMenuHunterSlot;
    private final int preferenceMenuRunnerSlot;
    private final int preferenceMenuNoneSlot;
    private final String preferenceMenuHunterItem;
    private final String preferenceMenuRunnerItem;
    private final boolean sidebarEnabled;
    private final int sidebarRefreshSeconds;

    public HunterConfig(Config config) {
        if (config == null) {
            throw new IllegalArgumentException("配置不能为空");
        }
        this.configVersion = config.getInt("config-version",1);
        this.debug = config.getBoolean("debug",false);
        this.serverId = requireText(config.getString("server-id","hunter-01"),"server-id");
        this.roomId = requireText(config.getString("room.id","01"),"room.id");
        this.gameId = requireText(config.getString("room.game-id","hunter"),"room.game-id");
        this.mapId = requireText(config.getString("room.map-id","map01"),"room.map-id");
        this.displayName = requireText(config.getString("room.display-name","猎人游戏"),"room.display-name");

        this.minPlayers = config.getInt("game.min-players",3);
        this.maxPlayers = config.getInt("game.max-players",16);
        this.waitingSeconds = config.getInt("game.waiting-seconds",60);
        this.fullWaitSeconds = config.getInt("game.full-wait-seconds",5);
        this.countdownSeconds = config.getInt("game.countdown-seconds",30);
        this.countdownShortenPercent = config.getInt("game.countdown-shorten-percent",75);
        this.countdownShortSeconds = config.getInt("game.countdown-short-seconds",15);
        this.startProtectionSeconds = config.getInt("game.start-protection-seconds",10);
        this.endingSeconds = config.getInt("game.ending-seconds",10);
        this.resettingSeconds = config.getInt("game.resetting-seconds",3);
        this.allowJoinCountdown = config.getBoolean("game.allow-join-countdown",true);
        this.hideVanillaJoinQuit = config.getBoolean("game.hide-vanilla-join-quit",true);
        this.waitingTitleIntervalSeconds = config.getInt("game.waiting-title-interval-seconds",2);

        this.runnerParts = config.getInt("roles.runner-parts",3);
        this.hunterParts = config.getInt("roles.hunter-parts",7);
        this.vipPriorityPermission = requireText(config.getString("roles.vip-priority-permission",
                "moboxgame.hunter.role.vip-priority"),"roles.vip-priority-permission");

        this.waitSpawn = LocationSpec.parse(requireText(config.getString("spawns.wait","world,0,100,0,0,0"),"spawns.wait"));
        this.spectatorSpawn = LocationSpec.parse(requireText(config.getString("spawns.spectator","world,0,100,0,0,0"),"spawns.spectator"));
        this.hunterSpawns = readLocationList(config,"spawns.hunter");
        this.runnerSpawns = readLocationList(config,"spawns.runner");
        this.snapToGround = config.getBoolean("spawns.snap-to-ground",false);

        this.allowedWorlds = immutableLowercaseList(config.getStringList("worlds.allowed-worlds"));
        this.runnerNether = config.getBoolean("worlds.runner.allow-nether",true);
        this.runnerEnd = config.getBoolean("worlds.runner.allow-end",true);
        this.hunterNether = config.getBoolean("worlds.hunter.allow-nether",true);
        this.hunterEnd = config.getBoolean("worlds.hunter.allow-end",true);
        this.preventOtherWorlds = config.getBoolean("worlds.prevent-other-worlds",true);

        this.waitingRule = WorldRule.read(config,"world-rules.waiting","PEACEFUL",false);
        this.runningRule = WorldRule.read(config,"world-rules.running","HARD",true);

        this.compassEnabled = config.getBoolean("compass.enabled",true);
        this.compassGiveOnStart = config.getBoolean("compass.give-on-start",true);
        this.compassRefreshSeconds = config.getInt("compass.refresh-seconds",2);
        this.compassCooldownSeconds = config.getInt("compass.cooldown-seconds",10);
        this.compassSameWorldOnly = config.getBoolean("compass.same-world-only",true);
        this.compassShowDistance = config.getBoolean("compass.show-distance",true);

        this.radarEnabled = config.getBoolean("radar.enabled",true);
        this.radarDistance = getDouble(config,"radar.warn-distance",50.0D);
        this.radarCooldownSeconds = config.getInt("radar.cooldown-seconds",15);
        this.radarIntervalSeconds = config.getInt("radar.interval-seconds",2);

        this.teamDamage = config.getBoolean("damage.team-damage",false);
        this.cancelDamageOutsideRunning = config.getBoolean("damage.cancel-outside-running",true);
        this.cancelDamageDuringProtection = config.getBoolean("damage.cancel-during-protection",true);

        this.hunterRespawn = RespawnSettings.read(config,"respawn.hunter","RESPAWN",8,true);
        this.runnerRespawn = RespawnSettings.read(config,"respawn.runner","ELIMINATE",0,false);
        this.keepInventory = config.getBoolean("respawn.keep-inventory",true);
        this.reconnectProtectionSeconds = config.getInt("reconnect.protection-seconds",8);
        this.disconnectGraceSeconds = config.getInt("reconnect.grace-seconds",120);
        this.requireProxyMatchId = config.getBoolean("reconnect.require-proxy-match-id",true);
        this.runnersWinWhenNoHunters = config.getBoolean("respawn.runners-win-when-no-hunters",true);

        this.requireRunnerDragonKiller = config.getBoolean("win.require-runner-dragon-killer",true);
        this.allowHunterDragonKill = config.getBoolean("win.allow-hunter-dragon-kill",false);

        this.scoringEnabled = config.getBoolean("scoring.enabled",true);
        this.scoreParticipation = config.getLong("scoring.participation",5L);
        this.scoreHunterKillRunner = config.getLong("scoring.hunter-kill-runner",5L);
        this.scoreRunnerKillHunter = config.getLong("scoring.runner-kill-hunter",3L);
        this.scoreHunterWin = config.getLong("scoring.hunter-win",10L);
        this.scoreRunnerWin = config.getLong("scoring.runner-win",20L);
        this.scoreDragonKillerBonus = config.getLong("scoring.dragon-killer-bonus",10L);
        this.scoreVipMultiplier = config.getBoolean("scoring.vip-multiplier",true);

        this.returnEnabled = config.getBoolean("return.enabled",true);
        this.returnLibMessage = config.getBoolean("return.send-lib-message",true);
        this.returnBungeeConnect = config.getBoolean("return.send-bungee-connect",true);
        this.lobbyServer = requireText(config.getString("return.lobby-server","lobby"),"return.lobby-server");

        this.motdEnabled = config.getBoolean("motd.enabled",true);
        this.motdMachineLineEnabled = config.getBoolean("motd.machine-line-enabled",true);
        this.motdReservedSlots = config.getInt("motd.reserved-slots",0);

        this.allowRoleChangeRunning = config.getBoolean("debug-options.allow-role-change-running",true);
        this.logStateTransitions = config.getBoolean("debug-options.log-state-transitions",true);
        this.menusEnabled = config.getBoolean("menus.enabled",true);
        this.preferenceMenuEnabled = config.getBoolean("waiting-menu.enabled",true);
        this.preferenceMenuItem = config.getString("waiting-menu.item","NETHER_STAR");
        this.preferenceMenuSlot = config.getInt("waiting-menu.slot",4);
        this.preferenceMenuHunterSlot = config.getInt("waiting-menu.hunter-choice-slot",2);
        this.preferenceMenuRunnerSlot = config.getInt("waiting-menu.runner-choice-slot",6);
        this.preferenceMenuNoneSlot = config.getInt("waiting-menu.none-choice-slot",0);
        this.preferenceMenuHunterItem = config.getString("waiting-menu.hunter-item","DIAMOND_SWORD");
        this.preferenceMenuRunnerItem = config.getString("waiting-menu.runner-item","GRASS_BLOCK");
        this.sidebarEnabled = config.getBoolean("sidebar.enabled",true);
        this.sidebarRefreshSeconds = config.getInt("sidebar.refresh-seconds",1);
        validate();
    }

    private static List<LocationSpec> readLocationList(Config config, String path) {
        List<String> raw = config.getStringList(path);
        List<LocationSpec> result = new ArrayList<LocationSpec>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            result.add(LocationSpec.parse(raw.get(i)));
        }
        return Collections.unmodifiableList(result);
    }

    private static List<String> immutableLowercaseList(List<String> source) {
        List<String> result = new ArrayList<String>();
        if (source != null) {
            for (int i = 0; i < source.size(); i++) {
                String value = source.get(i);
                if (value != null && !value.trim().isEmpty()) {
                    result.add(value.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return Collections.unmodifiableList(result);
    }

    private static double getDouble(Config config,String path,double defaultValue) {
        Object value = config.get(path);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value != null) {
            try {
                return Double.parseDouble(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private static String requireText(String value, String key) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(key + " 不能为空");
        }
        return value.trim();
    }

    private void validate() {
        if (maxPlayers < 2) {
            throw new IllegalArgumentException("game.max-players 必须大于等于 2");
        }
        if (minPlayers < 2 || minPlayers > maxPlayers) {
            throw new IllegalArgumentException("game.min-players 必须在 2 到 max-players 之间");
        }
        if (waitingSeconds < 0 || fullWaitSeconds < 0 || countdownSeconds <= 0
                || startProtectionSeconds < 0 || endingSeconds < 0) {
            throw new IllegalArgumentException("阶段时间配置无效");
        }
        if (countdownShortenPercent <= 0 || countdownShortenPercent > 100
                || countdownShortSeconds <= 0 || countdownShortSeconds > countdownSeconds) {
            throw new IllegalArgumentException("倒计时缩短阈值或缩短秒数无效");
        }
        if (waitingTitleIntervalSeconds <= 0 || sidebarRefreshSeconds <= 0) {
            throw new IllegalArgumentException("等待 Title 与侧边栏刷新间隔必须大于 0");
        }
        if (preferenceMenuSlot < 0 || preferenceMenuSlot > 8
                || preferenceMenuHunterSlot < 0 || preferenceMenuHunterSlot > 8
                || preferenceMenuRunnerSlot < 0 || preferenceMenuRunnerSlot > 8
                || preferenceMenuNoneSlot < 0 || preferenceMenuNoneSlot > 8
                || preferenceMenuHunterSlot == preferenceMenuRunnerSlot
                || preferenceMenuHunterSlot == preferenceMenuNoneSlot
                || preferenceMenuRunnerSlot == preferenceMenuNoneSlot) {
            throw new IllegalArgumentException("等待角色菜单槽位必须为 0-8，且三个选项槽位不能相同");
        }
        if (preferenceMenuItem == null || preferenceMenuItem.trim().isEmpty()
                || preferenceMenuHunterItem == null || preferenceMenuHunterItem.trim().isEmpty()
                || preferenceMenuRunnerItem == null || preferenceMenuRunnerItem.trim().isEmpty()) {
            throw new IllegalArgumentException("等待角色菜单物品不能为空");
        }
        if (runnerParts <= 0 || hunterParts <= 0) {
            throw new IllegalArgumentException("roles.runner-parts 与 roles.hunter-parts 必须大于 0");
        }
        if (hunterSpawns.isEmpty() || runnerSpawns.isEmpty()) {
            throw new IllegalArgumentException("spawns.hunter 与 spawns.runner 至少各配置一个出生点");
        }
        if (allowedWorlds.isEmpty()) {
            throw new IllegalArgumentException("worlds.allowed-worlds 至少配置一个世界");
        }
        if (compassRefreshSeconds <= 0 || compassCooldownSeconds < 0
                || radarIntervalSeconds <= 0 || radarCooldownSeconds < 0 || radarDistance <= 0.0D) {
            throw new IllegalArgumentException("指南针或雷达时间/距离配置无效");
        }
        if (disconnectGraceSeconds <= 0 || reconnectProtectionSeconds < 0) {
            throw new IllegalArgumentException("重连宽限与保护时间配置无效");
        }
        if (scoreParticipation < 0L || scoreHunterKillRunner < 0L || scoreRunnerKillHunter < 0L
                || scoreHunterWin < 0L || scoreRunnerWin < 0L || scoreDragonKillerBonus < 0L) {
            throw new IllegalArgumentException("积分不能为负数");
        }
        if (motdReservedSlots < 0) {
            throw new IllegalArgumentException("motd.reserved-slots 不能为负数");
        }
        if (!hunterRespawn.isRespawnMode() && !hunterRespawn.isEliminateMode()) {
            throw new IllegalArgumentException("respawn.hunter.mode 只能是 RESPAWN 或 ELIMINATE");
        }
        if (!runnerRespawn.isRespawnMode() && !runnerRespawn.isEliminateMode()) {
            throw new IllegalArgumentException("respawn.runner.mode 只能是 RESPAWN 或 ELIMINATE");
        }
        checkDifficulty(waitingRule.getDifficulty(),"world-rules.waiting.difficulty");
        checkDifficulty(runningRule.getDifficulty(),"world-rules.running.difficulty");
    }

    private static void checkDifficulty(String value,String key) {
        try {
            org.bukkit.Difficulty.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(key + " 不是有效难度：" + value);
        }
    }
    public int getConfigVersion() { return configVersion; }
    public boolean isDebug() { return debug; }
    public String getServerId() { return serverId; }
    public String getRoomId() { return roomId; }
    public String getGameId() { return gameId; }
    public String getMapId() { return mapId; }
    public String getDisplayName() { return displayName; }
    public int getMinPlayers() { return minPlayers; }
    public int getMaxPlayers() { return maxPlayers; }
    public int getWaitingSeconds() { return waitingSeconds; }
    public int getFullWaitSeconds() { return fullWaitSeconds; }
    public int getCountdownSeconds() { return countdownSeconds; }
    public int getCountdownShortenPercent() { return countdownShortenPercent; }
    public int getCountdownShortSeconds() { return countdownShortSeconds; }
    public int getStartProtectionSeconds() { return startProtectionSeconds; }
    public int getEndingSeconds() { return endingSeconds; }
    public int getResettingSeconds() { return resettingSeconds; }
    public boolean isAllowJoinCountdown() { return allowJoinCountdown; }
    public boolean isHideVanillaJoinQuit() { return hideVanillaJoinQuit; }
    public int getWaitingTitleIntervalSeconds() { return waitingTitleIntervalSeconds; }
    public int getRunnerParts() { return runnerParts; }
    public int getHunterParts() { return hunterParts; }
    public String getVipPriorityPermission() { return vipPriorityPermission; }
    public LocationSpec getWaitSpawn() { return waitSpawn; }
    public LocationSpec getSpectatorSpawn() { return spectatorSpawn; }
    public List<LocationSpec> getHunterSpawns() { return hunterSpawns; }
    public List<LocationSpec> getRunnerSpawns() { return runnerSpawns; }
    public boolean isSnapToGround() { return snapToGround; }
    public List<String> getAllowedWorlds() { return allowedWorlds; }
    public boolean isRunnerNether() { return runnerNether; }
    public boolean isRunnerEnd() { return runnerEnd; }
    public boolean isHunterNether() { return hunterNether; }
    public boolean isHunterEnd() { return hunterEnd; }
    public boolean isPreventOtherWorlds() { return preventOtherWorlds; }
    public WorldRule getWaitingRule() { return waitingRule; }
    public WorldRule getRunningRule() { return runningRule; }
    public boolean isCompassEnabled() { return compassEnabled; }
    public boolean isCompassGiveOnStart() { return compassGiveOnStart; }
    public int getCompassRefreshSeconds() { return compassRefreshSeconds; }
    public int getCompassCooldownSeconds() { return compassCooldownSeconds; }
    public boolean isCompassSameWorldOnly() { return compassSameWorldOnly; }
    public boolean isCompassShowDistance() { return compassShowDistance; }
    public boolean isRadarEnabled() { return radarEnabled; }
    public double getRadarDistance() { return radarDistance; }
    public int getRadarCooldownSeconds() { return radarCooldownSeconds; }
    public int getRadarIntervalSeconds() { return radarIntervalSeconds; }
    public boolean isTeamDamage() { return teamDamage; }
    public boolean isCancelDamageOutsideRunning() { return cancelDamageOutsideRunning; }
    public boolean isCancelDamageDuringProtection() { return cancelDamageDuringProtection; }
    public RespawnSettings getHunterRespawn() { return hunterRespawn; }
    public RespawnSettings getRunnerRespawn() { return runnerRespawn; }
    public boolean isKeepInventory() { return keepInventory; }
    public int getReconnectProtectionSeconds() { return reconnectProtectionSeconds; }
    public int getDisconnectGraceSeconds() { return disconnectGraceSeconds; }
    public boolean isRequireProxyMatchId() { return requireProxyMatchId; }
    public boolean isRunnersWinWhenNoHunters() { return runnersWinWhenNoHunters; }
    public boolean isRequireRunnerDragonKiller() { return requireRunnerDragonKiller; }
    public boolean isAllowHunterDragonKill() { return allowHunterDragonKill; }
    public boolean isScoringEnabled() { return scoringEnabled; }
    public long getScoreParticipation() { return scoreParticipation; }
    public long getScoreHunterKillRunner() { return scoreHunterKillRunner; }
    public long getScoreRunnerKillHunter() { return scoreRunnerKillHunter; }
    public long getScoreHunterWin() { return scoreHunterWin; }
    public long getScoreRunnerWin() { return scoreRunnerWin; }
    public long getScoreDragonKillerBonus() { return scoreDragonKillerBonus; }
    public boolean isScoreVipMultiplier() { return scoreVipMultiplier; }
    public boolean isReturnEnabled() { return returnEnabled; }
    public boolean isReturnLibMessage() { return returnLibMessage; }
    public boolean isReturnBungeeConnect() { return returnBungeeConnect; }
    public String getLobbyServer() { return lobbyServer; }
    public boolean isMotdEnabled() { return motdEnabled; }
    public boolean isMotdMachineLineEnabled() { return motdMachineLineEnabled; }
    public int getMotdReservedSlots() { return motdReservedSlots; }
    public boolean isAllowRoleChangeRunning() { return allowRoleChangeRunning; }
    public boolean isLogStateTransitions() { return logStateTransitions; }
    public boolean isMenusEnabled() { return menusEnabled; }
    public boolean isPreferenceMenuEnabled() { return preferenceMenuEnabled; }
    public String getPreferenceMenuItem() { return preferenceMenuItem; }
    public int getPreferenceMenuSlot() { return preferenceMenuSlot; }
    public int getPreferenceMenuHunterSlot() { return preferenceMenuHunterSlot; }
    public int getPreferenceMenuRunnerSlot() { return preferenceMenuRunnerSlot; }
    public int getPreferenceMenuNoneSlot() { return preferenceMenuNoneSlot; }
    public String getPreferenceMenuHunterItem() { return preferenceMenuHunterItem; }
    public String getPreferenceMenuRunnerItem() { return preferenceMenuRunnerItem; }
    public boolean isSidebarEnabled() { return sidebarEnabled; }
    public int getSidebarRefreshSeconds() { return sidebarRefreshSeconds; }

    public List<LocationSpec> getSpawns(PlayerRole role) {
        if (role == PlayerRole.HUNTER) {
            return hunterSpawns;
        }
        if (role == PlayerRole.RUNNER) {
            return runnerSpawns;
        }
        return Collections.singletonList(spectatorSpawn);
    }

    public boolean isWorldNameAllowed(String worldName) {
        return worldName != null && allowedWorlds.contains(worldName.toLowerCase(Locale.ROOT));
    }

    public boolean isDimensionAllowed(PlayerRole role, org.bukkit.World.Environment environment) {
        if (role == PlayerRole.HUNTER) {
            if (environment == org.bukkit.World.Environment.NETHER) {
                return hunterNether;
            }
            if (environment == org.bukkit.World.Environment.THE_END) {
                return hunterEnd;
            }
        } else if (role == PlayerRole.RUNNER) {
            if (environment == org.bukkit.World.Environment.NETHER) {
                return runnerNether;
            }
            if (environment == org.bukkit.World.Environment.THE_END) {
                return runnerEnd;
            }
        }
        return true;
    }

    public static final class WorldRule {
        private final boolean pvp;
        private final String difficulty;
        private final boolean daylightCycle;
        private final boolean mobSpawning;
        private final boolean entityDrops;
        private final boolean fireTick;
        private final boolean mobGriefing;
        private final boolean fallDamage;

        private WorldRule(boolean pvp,String difficulty,boolean daylightCycle,boolean mobSpawning,
                          boolean entityDrops,boolean fireTick,boolean mobGriefing,boolean fallDamage) {
            this.pvp = pvp;
            this.difficulty = difficulty;
            this.daylightCycle = daylightCycle;
            this.mobSpawning = mobSpawning;
            this.entityDrops = entityDrops;
            this.fireTick = fireTick;
            this.mobGriefing = mobGriefing;
            this.fallDamage = fallDamage;
        }

        private static WorldRule read(Config config,String path,String defaultDifficulty,boolean defaultPvp) {
            return new WorldRule(
                    config.getBoolean(path + ".pvp",defaultPvp),
                    config.getString(path + ".difficulty",defaultDifficulty),
                    config.getBoolean(path + ".daylight-cycle",defaultPvp),
                    config.getBoolean(path + ".mob-spawning",defaultPvp),
                    config.getBoolean(path + ".entity-drops",defaultPvp),
                    config.getBoolean(path + ".fire-tick",defaultPvp),
                    config.getBoolean(path + ".mob-griefing",defaultPvp),
                    config.getBoolean(path + ".fall-damage",defaultPvp));
        }

        public boolean isPvp() { return pvp; }
        public String getDifficulty() { return difficulty; }
        public boolean isDaylightCycle() { return daylightCycle; }
        public boolean isMobSpawning() { return mobSpawning; }
        public boolean isEntityDrops() { return entityDrops; }
        public boolean isFireTick() { return fireTick; }
        public boolean isMobGriefing() { return mobGriefing; }
        public boolean isFallDamage() { return fallDamage; }
    }

    public static final class RespawnSettings {
        private final String mode;
        private final int protectionSeconds;
        private final boolean atHunterSpawn;

        private RespawnSettings(String mode,int protectionSeconds,boolean atHunterSpawn) {
            this.mode = mode;
            this.protectionSeconds = protectionSeconds;
            this.atHunterSpawn = atHunterSpawn;
        }

        private static RespawnSettings read(Config config,String path,String defaultMode,int defaultProtection,
                                            boolean defaultAtHunterSpawn) {
            return new RespawnSettings(
                    config.getString(path + ".mode",defaultMode).trim().toUpperCase(Locale.ROOT),
                    config.getInt(path + ".protection-seconds",defaultProtection),
                    config.getBoolean(path + ".at-hunter-spawn",defaultAtHunterSpawn));
        }

        public boolean isRespawnMode() { return "RESPAWN".equals(mode); }
        public boolean isEliminateMode() { return "ELIMINATE".equals(mode); }
        public int getProtectionSeconds() { return protectionSeconds; }
        public boolean isAtHunterSpawn() { return atHunterSpawn; }
        public String getMode() { return mode; }
    }
}
