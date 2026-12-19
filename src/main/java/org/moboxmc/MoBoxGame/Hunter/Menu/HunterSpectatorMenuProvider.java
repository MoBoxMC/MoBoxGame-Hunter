package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuAction;
import org.moboxmc.MoBoxGame.Menu.API.MenuActionHandler;
import org.moboxmc.MoBoxGame.Menu.API.MenuCanvas;
import org.moboxmc.MoBoxGame.Menu.API.MenuClick;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;

/**
 * 观战状态与主动返回大厅入口。
 */
final class HunterSpectatorMenuProvider implements MenuProvider {
    private final MoBoxGameHunter plugin;
    private final GameManager gameManager;
    private final MessageService messages;

    HunterSpectatorMenuProvider(MoBoxGameHunter plugin,GameManager gameManager,MessageService messages) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.messages = messages;
    }

    @Override
    public String getMenuId() {
        return HunterMenuIds.SPECTATOR;
    }

    @Override
    public int getSize() {
        return 27;
    }

    @Override
    public String getTitle(MenuContext context) {
        return messages.get("menus.spectator.title");
    }

    @Override
    public void render(MenuContext context,MenuCanvas canvas) {
        HunterMenuSupport.putGamePlaceholders(context,gameManager,messages);
        canvas.fill(HunterMenuSupport.filler());
        canvas.set(13,IconSpec.builder("ENDER_EYE").name(messages.get("menus.spectator.status-name"))
                .lore(messages.getList("menus.spectator.status-lore")).build());
        canvas.button(11,IconSpec.builder("ARROW").name(messages.get("menus.back-name"))
                .lore(messages.getList("menus.back-lore")).build(),MenuAction.back());
        canvas.button(15,IconSpec.builder("OAK_DOOR").name(messages.get("menus.spectator.return-name"))
                .lore(messages.getList("menus.spectator.return-lore")).build(),returnAction());
        canvas.button(26,IconSpec.builder("BARRIER").name(messages.get("menus.close-name"))
                .lore(messages.getList("menus.close-lore")).build(),MenuAction.close());
    }

    private MenuAction returnAction() {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                Player player = context.getPlayer();
                if (!gameManager.requestReturnToLobby(player)) {
                    player.sendMessage(messages.getWithPrefix("menus.spectator.return-unavailable"));
                    context.refresh();
                    return;
                }
                context.close();
            }
        });
    }

    @Override
    public void onClick(MenuContext context,MenuClick click) {
        // 所有动作由 MenuAction 处理。
    }
}
