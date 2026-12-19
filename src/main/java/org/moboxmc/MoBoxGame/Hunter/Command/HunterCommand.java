package org.moboxmc.MoBoxGame.Hunter.Command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.WinResult;
import org.moboxmc.MoBoxGame.Hunter.Util.HunterText;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /hunter 命令与 Tab 补全。
 */
public final class HunterCommand implements CommandExecutor, TabCompleter {
    private static final String ADMIN_PERMISSION = "moboxgame.hunter.admin";
    private final MoBoxGameHunter plugin;

    public HunterCommand(MoBoxGameHunter plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        MessageService messages = plugin.getMessages();
        if (!sender.hasPermission("moboxgame.hunter.play") && !sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage(messages.getWithPrefix("general.no-permission"));
            return true;
        }
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if ("status".equals(sub)) {
            GameManager game = plugin.getGameManager();
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("state",game.getState().name());
            placeholders.put("match",game.getMatchId() == null ? "-" : game.getMatchId());
            placeholders.put("online",String.valueOf(game.getPlayers().size()));
            placeholders.put("max",String.valueOf(plugin.getHunterConfig().getMaxPlayers()));
            placeholders.put("timer",String.valueOf(game.getTimerSeconds()));
            sender.sendMessage(HunterText.prefixed(messages,"command.status",placeholders));
            return true;
        }
        if ("list".equals(sub)) {
            sendList(sender);
            return true;
        }
        if ("menu".equals(sub)) {
            return openMenu(sender,MenuTarget.MAIN);
        }
        if ("preferences".equals(sub)) {
            return openMenu(sender,MenuTarget.PREFERENCES);
        }
        if ("team".equals(sub)) {
            return openMenu(sender,MenuTarget.TEAM);
        }
        if ("spectator".equals(sub)) {
            return openMenu(sender,MenuTarget.SPECTATOR);
        }
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage(messages.getWithPrefix("general.no-permission"));
            return true;
        }
        if ("admin".equals(sub)) {
            return openMenu(sender,MenuTarget.ADMIN);
        }
        if ("start".equals(sub)) {
            plugin.getGameManager().forceStart();
            sender.sendMessage(messages.getWithPrefix("command.start-requested"));
            return true;
        }
        if ("stop".equals(sub)) {
            plugin.getGameManager().forceStop();
            sender.sendMessage(messages.getWithPrefix("command.stop-requested"));
            return true;
        }
        if ("skip".equals(sub)) {
            plugin.getGameManager().skipCountdown();
            sender.sendMessage(messages.getWithPrefix("command.skip-done"));
            return true;
        }
        if ("reload".equals(sub)) {
            try {
                plugin.reloadPlugin();
                sender.sendMessage(messages.getWithPrefix("general.reload-success"));
            } catch (Exception e) {
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("reason",e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                sender.sendMessage(HunterText.prefixed(messages,"general.reload-failed",placeholders));
            }
            return true;
        }
        if ("role".equals(sub)) {
            if (args.length < 3) {
                sender.sendMessage(messages.getWithPrefix("general.unknown-command"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("player",args[1]);
                sender.sendMessage(HunterText.prefixed(messages,"general.player-not-found",placeholders));
                return true;
            }
            PlayerRole role = PlayerRole.parse(args[2]);
            if (role == null) {
                sender.sendMessage(messages.getWithPrefix("command.role-invalid"));
                return true;
            }
            if (!plugin.getGameManager().setRole(target,role)) {
                sender.sendMessage(messages.getWithPrefix("command.role-change-closed"));
                return true;
            }
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",target.getName());
            placeholders.put("role",role.name());
            sender.sendMessage(HunterText.prefixed(messages,"command.role-set",placeholders));
            return true;
        }
        if ("debug".equals(sub)) {
            debug(sender,args);
            return true;
        }
        sender.sendMessage(messages.getWithPrefix("general.unknown-command"));
        return true;
    }

    private void sendHelp(CommandSender sender) {
        MessageService messages = plugin.getMessages();
        sender.sendMessage(messages.getWithPrefix("command.help-header"));
        sender.sendMessage(messages.getWithPrefix("command.help-player"));
        sender.sendMessage(messages.getWithPrefix("command.help-list"));
        sender.sendMessage(messages.getWithPrefix("command.help-menu"));
        if (sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage(messages.getWithPrefix("command.help-admin"));
            sender.sendMessage(messages.getWithPrefix("command.help-admin-menu"));
        }
    }

    private void sendList(CommandSender sender) {
        MessageService messages = plugin.getMessages();
        sender.sendMessage(messages.getWithPrefix("command.list-header"));
        for (GamePlayer gamePlayer : plugin.getGameManager().getPlayers()) {
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",gamePlayer.getName());
            placeholders.put("role",gamePlayer.getRole().name());
            placeholders.put("status",gamePlayer.getStatus().name());
            sender.sendMessage(HunterText.prefixed(messages,"command.list-player",placeholders));
        }
    }

    private void debug(CommandSender sender,String[] args) {
        MessageService messages = plugin.getMessages();
        GameManager game = plugin.getGameManager();
        sender.sendMessage(messages.getWithPrefix("command.debug-header"));
        if (args.length < 2 || "status".equalsIgnoreCase(args[1])) {
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("state",game.getState().name());
            placeholders.put("players",String.valueOf(game.getPlayers().size()));
            placeholders.put("match",game.getMatchId() == null ? "-" : game.getMatchId());
            sender.sendMessage(HunterText.prefixed(messages,"command.debug-state",placeholders));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if ("compass".equals(action)) {
            Player target = sender instanceof Player ? (Player) sender : null;
            if (args.length >= 3) {
                target = Bukkit.getPlayerExact(args[2]);
            }
            if (target == null) {
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("player",args.length >= 3 ? args[2] : "-");
                sender.sendMessage(HunterText.prefixed(messages,"general.player-not-found",placeholders));
                return;
            }
            game.resetCompassCooldown(target.getUniqueId());
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("player",target.getName());
            sender.sendMessage(HunterText.prefixed(messages,"command.debug-compass-reset",placeholders));
            return;
        }
        if ("win".equals(action) && args.length >= 3) {
            String value = args[2].toLowerCase(Locale.ROOT);
            WinResult result = "runners".equals(value) ? WinResult.RUNNERS : "hunters".equals(value) ? WinResult.HUNTERS : null;
            if (result == null) {
                sender.sendMessage(messages.getWithPrefix("command.role-invalid"));
                return;
            }
            game.debugWin(result);
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("winner",result.name());
            sender.sendMessage(HunterText.prefixed(messages,"command.debug-win-requested",placeholders));
            return;
        }
        if ("return".equals(action)) {
            game.debugReturnAll();
            sender.sendMessage(messages.getWithPrefix("command.debug-return-requested"));
            return;
        }
        if ("spawn".equals(action) && args.length >= 3) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(messages.getWithPrefix("general.player-only"));
                return;
            }
            PlayerRole role = PlayerRole.parse(args[2]);
            if (role == null) {
                sender.sendMessage(messages.getWithPrefix("command.role-invalid"));
                return;
            }
            if (!game.debugTeleportSpawn((Player) sender,role)) {
                sender.sendMessage(messages.getWithPrefix("general.internal-error"));
                return;
            }
            Map<String,Object> placeholders = new HashMap<String,Object>();
            placeholders.put("role",role.name());
            sender.sendMessage(HunterText.prefixed(messages,"command.debug-spawn-teleported",placeholders));
            return;
        }
        sender.sendMessage(messages.getWithPrefix("general.unknown-command"));
    }

    private boolean openMenu(CommandSender sender,MenuTarget target) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getMessages().getWithPrefix("general.player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (target == MenuTarget.PREFERENCES) {
            plugin.getMenuGateway().openPreferences(player);
        } else if (target == MenuTarget.TEAM) {
            plugin.getMenuGateway().openTeam(player);
        } else if (target == MenuTarget.SPECTATOR) {
            plugin.getMenuGateway().openSpectator(player);
        } else if (target == MenuTarget.ADMIN) {
            plugin.getMenuGateway().openAdmin(player);
        } else {
            plugin.getMenuGateway().openMain(player);
        }
        return true;
    }

    private enum MenuTarget {
        MAIN,
        PREFERENCES,
        TEAM,
        SPECTATOR,
        ADMIN
    }

    @Override
    public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args) {
        List<String> result = new ArrayList<String>();
        if (args.length == 1) {
            result.add("help");
            result.add("status");
            result.add("list");
            result.addAll(Arrays.asList("menu","preferences","team","spectator"));
            if (sender.hasPermission(ADMIN_PERMISSION)) {
                result.addAll(Arrays.asList("start","stop","skip","role","reload","debug","admin"));
            }
        } else if ("role".equalsIgnoreCase(args[0]) && sender.hasPermission(ADMIN_PERMISSION)) {
            if (args.length == 2) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    result.add(player.getName());
                }
            } else if (args.length == 3) {
                result.addAll(Arrays.asList("hunter","runner","spectator"));
            }
        } else if ("debug".equalsIgnoreCase(args[0]) && sender.hasPermission(ADMIN_PERMISSION)) {
            if (args.length == 2) {
                result.addAll(Arrays.asList("status","compass","win","return","spawn"));
            } else if (args.length == 3 && "compass".equalsIgnoreCase(args[1])) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    result.add(player.getName());
                }
            } else if (args.length == 3 && "win".equalsIgnoreCase(args[1])) {
                result.addAll(Arrays.asList("hunters","runners"));
            } else if (args.length == 3 && "spawn".equalsIgnoreCase(args[1])) {
                result.addAll(Arrays.asList("hunter","runner","spectator"));
            }
        }
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> filtered = new ArrayList<String>();
        for (String value : result) {
            if (prefix.isEmpty() || value.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                filtered.add(value);
            }
        }
        return filtered;
    }
}
