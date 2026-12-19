package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Game.HunterState;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.WinResult;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuAction;
import org.moboxmc.MoBoxGame.Menu.API.MenuActionHandler;
import org.moboxmc.MoBoxGame.Menu.API.MenuCanvas;
import org.moboxmc.MoBoxGame.Menu.API.MenuClick;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理员状态与调试操作菜单。
 */
final class HunterAdminMenuProvider implements MenuProvider {
    static final String PERMISSION = "moboxgame.hunter.admin";
    private final GameManager gameManager;
    private final MessageService messages;

    HunterAdminMenuProvider(MoBoxGameHunter plugin,GameManager gameManager,MessageService messages) {
        this.gameManager = gameManager;
        this.messages = messages;
    }

    @Override
    public String getMenuId() {
        return HunterMenuIds.ADMIN;
    }

    @Override
    public int getSize() {
        return 45;
    }

    @Override
    public String getTitle(MenuContext context) {
        return messages.get("menus.admin.title");
    }

    @Override
    public String getPermission() {
        return PERMISSION;
    }

    @Override
    public void render(MenuContext context,MenuCanvas canvas) {
        HunterMenuSupport.putGamePlaceholders(context,gameManager,messages);
        canvas.fill(HunterMenuSupport.filler());
        canvas.set(4,IconSpec.builder("COMPARATOR").name(messages.get("menus.admin.status-name"))
                .lore(messages.getList("menus.admin.status-lore")).build());
        canvas.button(10,adminIcon("LIME_DYE","menus.admin.start-name","menus.admin.start-lore"),
                startAction());
        canvas.button(11,adminIcon("RED_DYE","menus.admin.stop-name","menus.admin.stop-lore"),
                stopAction());
        canvas.button(12,adminIcon("CLOCK","menus.admin.skip-name","menus.admin.skip-lore"),
                skipAction());
        canvas.button(14,adminIcon("IRON_SWORD","menus.admin.hunters-win-name",
                "menus.admin.hunters-win-lore"),winAction(WinResult.HUNTERS));
        canvas.button(15,adminIcon("ENDER_EYE","menus.admin.runners-win-name",
                "menus.admin.runners-win-lore"),winAction(WinResult.RUNNERS));
        canvas.button(16,adminIcon("COMPASS","menus.admin.compass-name",
                "menus.admin.compass-lore"),compassAction());
        canvas.button(19,adminIcon("DIAMOND_SWORD","menus.admin.hunter-spawn-name",
                "menus.admin.hunter-spawn-lore"),spawnAction(PlayerRole.HUNTER));
        canvas.button(20,adminIcon("GRASS_BLOCK","menus.admin.runner-spawn-name",
                "menus.admin.runner-spawn-lore"),spawnAction(PlayerRole.RUNNER));
        canvas.button(21,adminIcon("ENDER_EYE","menus.admin.spectator-spawn-name",
                "menus.admin.spectator-spawn-lore"),spawnAction(PlayerRole.SPECTATOR));
        canvas.button(23,adminIcon("OAK_DOOR","menus.admin.return-name","menus.admin.return-lore"),
                returnAllAction());
        canvas.button(36,IconSpec.builder("ARROW").name(messages.get("menus.back-name"))
                .lore(messages.getList("menus.back-lore")).build(),MenuAction.back());
        canvas.button(44,IconSpec.builder("BARRIER").name(messages.get("menus.close-name"))
                .lore(messages.getList("menus.close-lore")).build(),MenuAction.close());
    }

    private IconSpec adminIcon(String material,String nameKey,String loreKey) {
        return IconSpec.builder(material).name(messages.get(nameKey)).lore(messages.getList(loreKey)).build();
    }

    private MenuAction startAction() {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                HunterState before = gameManager.getState();
                gameManager.forceStart();
                if ((before == HunterState.WAITING || before == HunterState.COUNTDOWN)
                        && gameManager.getState() != before) {
                    context.getPlayer().sendMessage(messages.getWithPrefix("command.start-requested"));
                    context.close();
                } else {
                    context.getPlayer().sendMessage(messages.getWithPrefix("menus.admin.action-unavailable"));
                    context.refresh();
                }
            }
        });
    }

    private MenuAction stopAction() {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                HunterState before = gameManager.getState();
                gameManager.forceStop();
                if (before == HunterState.RUNNING || before == HunterState.COUNTDOWN) {
                    context.getPlayer().sendMessage(messages.getWithPrefix("command.stop-requested"));
                    context.close();
                } else {
                    context.getPlayer().sendMessage(messages.getWithPrefix("menus.admin.action-unavailable"));
                    context.refresh();
                }
            }
        });
    }

    private MenuAction skipAction() {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                HunterState before = gameManager.getState();
                gameManager.skipCountdown();
                if (before == HunterState.WAITING || before == HunterState.COUNTDOWN
                        || before == HunterState.ENDING) {
                    context.getPlayer().sendMessage(messages.getWithPrefix("command.skip-done"));
                    context.close();
                } else {
                    context.getPlayer().sendMessage(messages.getWithPrefix("menus.admin.action-unavailable"));
                    context.refresh();
                }
            }
        });
    }

    private MenuAction winAction(final WinResult result) {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                if (gameManager.getState() != HunterState.RUNNING) {
                    context.getPlayer().sendMessage(messages.getWithPrefix("menus.admin.action-unavailable"));
                    context.refresh();
                    return;
                }
                gameManager.debugWin(result);
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("winner",result.name());
                context.getPlayer().sendMessage(HunterMenuSupport.prefixed(messages,
                        "command.debug-win-requested",placeholders));
                context.close();
            }
        });
    }

    private MenuAction compassAction() {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                gameManager.resetCompassCooldown(context.getPlayer().getUniqueId());
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("player",context.getPlayer().getName());
                context.getPlayer().sendMessage(HunterMenuSupport.prefixed(messages,
                        "command.debug-compass-reset",placeholders));
                context.refresh();
            }
        });
    }

    private MenuAction spawnAction(final PlayerRole role) {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                if (!gameManager.debugTeleportSpawn(context.getPlayer(),role)) {
                    context.getPlayer().sendMessage(messages.getWithPrefix("general.internal-error"));
                    context.refresh();
                    return;
                }
                Map<String,Object> placeholders = new HashMap<String,Object>();
                placeholders.put("role",role.name());
                context.getPlayer().sendMessage(HunterMenuSupport.prefixed(messages,
                        "command.debug-spawn-teleported",placeholders));
                context.close();
            }
        });
    }

    private MenuAction returnAllAction() {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                gameManager.debugReturnAll();
                context.getPlayer().sendMessage(messages.getWithPrefix("command.debug-return-requested"));
                context.close();
            }
        });
    }

    @Override
    public void onClick(MenuContext context,MenuClick click) {
        // 所有按钮都用业务 MenuActionHandler 执行，避免无动作假按钮。
    }
}
