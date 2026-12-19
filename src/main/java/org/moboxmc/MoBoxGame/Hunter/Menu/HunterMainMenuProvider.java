package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuAction;
import org.moboxmc.MoBoxGame.Menu.API.MenuCanvas;
import org.moboxmc.MoBoxGame.Menu.API.MenuClick;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;

/**
 * Hunter 个人主菜单，作为身份、偏好、观战和管理员菜单的统一入口。
 */
final class HunterMainMenuProvider implements MenuProvider {
    private final MoBoxGameHunter plugin;
    private final GameManager gameManager;
    private final MessageService messages;

    HunterMainMenuProvider(MoBoxGameHunter plugin,GameManager gameManager,MessageService messages) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.messages = messages;
    }

    @Override
    public String getMenuId() {
        return HunterMenuIds.MAIN;
    }

    @Override
    public int getSize() {
        return 27;
    }

    @Override
    public String getTitle(MenuContext context) {
        return messages.get("menus.main.title");
    }

    @Override
    public void render(MenuContext context,MenuCanvas canvas) {
        HunterMenuSupport.putGamePlaceholders(context,gameManager,messages);
        context.getState().put("preference_enabled",
                Boolean.valueOf(gameManager.getConfig().isPreferenceMenuEnabled()
                        && gameManager.getState().acceptsPlayers()));
        canvas.fill(HunterMenuSupport.filler());
        Player player = context.getPlayer();
        IconSpec identity = IconSpec.builder("PLAYER_HEAD").skullOwner(player.getName())
                .name(messages.get("menus.main.identity-name"))
                .lore(messages.getList("menus.main.identity-lore")).build();
        canvas.set(4,identity);
        canvas.button(11,IconSpec.builder("PLAYER_HEAD").skullOwner(player.getName())
                        .name(messages.get("menus.main.team-name"))
                        .lore(messages.getList("menus.main.team-lore")).build(),
                MenuAction.openMenu(HunterMenuIds.TEAM));
        if (gameManager.getConfig().isPreferenceMenuEnabled() && gameManager.getState().acceptsPlayers()) {
            canvas.button(13,IconSpec.builder("NETHER_STAR")
                            .name(messages.get("menus.main.preference-name"))
                            .lore(messages.getList("menus.main.preference-lore")).build(),
                    MenuAction.openMenu(HunterMenuIds.PREFERENCE));
        }
        canvas.button(15,IconSpec.builder("ENDER_EYE")
                        .name(messages.get("menus.main.spectator-name"))
                        .lore(messages.getList("menus.main.spectator-lore")).build(),
                MenuAction.openMenu(HunterMenuIds.SPECTATOR));
        if (player.hasPermission(HunterAdminMenuProvider.PERMISSION)) {
            canvas.button(22,IconSpec.builder("COMMAND_BLOCK")
                            .name(messages.get("menus.main.admin-name"))
                            .lore(messages.getList("menus.main.admin-lore")).build(),
                    MenuAction.openMenu(HunterMenuIds.ADMIN));
        }
        canvas.button(26,IconSpec.builder("BARRIER")
                        .name(messages.get("menus.close-name"))
                        .lore(messages.getList("menus.close-lore")).build(),
                MenuAction.close());
    }

    @Override
    public void onClick(MenuContext context,MenuClick click) {
        // 主菜单按钮由 MenuAction 处理，不需要业务点击逻辑。
    }
}
