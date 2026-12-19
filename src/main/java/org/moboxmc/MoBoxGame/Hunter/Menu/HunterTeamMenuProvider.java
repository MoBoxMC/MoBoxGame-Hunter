package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuAction;
import org.moboxmc.MoBoxGame.Menu.API.MenuCanvas;
import org.moboxmc.MoBoxGame.Menu.API.MenuClick;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;
import org.moboxmc.MoBoxGame.Menu.API.Pagination;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 队伍/身份菜单，使用 Menu 通用分页展示当前比赛玩家。
 */
final class HunterTeamMenuProvider implements MenuProvider {
    private static final int PAGE_SIZE = 27;
    private static final int[] CONTENT_SLOTS = new int[] {
            9,10,11,12,13,14,15,16,17,
            18,19,20,21,22,23,24,25,26,
            27,28,29,30,31,32,33,34,35
    };

    private final GameManager gameManager;
    private final MessageService messages;

    HunterTeamMenuProvider(MoBoxGameHunter plugin,GameManager gameManager,MessageService messages) {
        this.gameManager = gameManager;
        this.messages = messages;
    }

    @Override
    public String getMenuId() {
        return HunterMenuIds.TEAM;
    }

    @Override
    public int getSize() {
        return 54;
    }

    @Override
    public String getTitle(MenuContext context) {
        return messages.get("menus.team.title");
    }

    @Override
    public void render(MenuContext context,MenuCanvas canvas) {
        HunterMenuSupport.putGamePlaceholders(context,gameManager,messages);
        canvas.fill(HunterMenuSupport.filler());
        List<GamePlayer> players = new ArrayList<GamePlayer>(gameManager.getPlayers());
        Collections.sort(players,new Comparator<GamePlayer>() {
            @Override
            public int compare(GamePlayer left,GamePlayer right) {
                int role = Integer.compare(left.getRole().ordinal(),right.getRole().ordinal());
                return role != 0 ? role : left.getName().compareToIgnoreCase(right.getName());
            }
        });
        if (players.isEmpty()) {
            canvas.set(22,IconSpec.builder("PAPER").name(messages.get("menus.team.empty-name"))
                    .lore(messages.getList("menus.team.empty-lore")).build());
        }
        Pagination.render(context,canvas,players,PAGE_SIZE,CONTENT_SLOTS,
                new Pagination.ItemRenderer<GamePlayer>() {
                    @Override
                    public void render(MenuContext menuContext,MenuCanvas menuCanvas,int slot,GamePlayer item,int index) {
                        menuContext.getState().put("target",item.getName());
                        menuContext.getState().put("target_role",HunterMenuSupport.roleLabel(messages,item.getRole()));
                        menuContext.getState().put("target_status",item.getStatus().name());
                        menuCanvas.set(slot,IconSpec.builder("PLAYER_HEAD").skullOwner(item.getName())
                                .name(messages.get("menus.team.player-name"))
                                .lore(messages.getList("menus.team.player-lore")).build());
                    }
                },45,IconSpec.builder("ARROW").name(messages.get("menus.previous-name")).build(),
                53,IconSpec.builder("ARROW").name(messages.get("menus.next-name")).build());
        canvas.button(48,IconSpec.builder("ARROW").name(messages.get("menus.back-name"))
                .lore(messages.getList("menus.back-lore")).build(),MenuAction.back());
        canvas.button(50,IconSpec.builder("BARRIER").name(messages.get("menus.close-name"))
                .lore(messages.getList("menus.close-lore")).build(),MenuAction.close());
    }

    @Override
    public void onClick(MenuContext context,MenuClick click) {
        // 分页动作由 Pagination 注册的 MenuAction 处理。
    }
}
