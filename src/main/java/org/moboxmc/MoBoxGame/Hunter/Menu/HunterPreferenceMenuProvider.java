package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Game.RolePreference;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuAction;
import org.moboxmc.MoBoxGame.Menu.API.MenuActionHandler;
import org.moboxmc.MoBoxGame.Menu.API.MenuCanvas;
import org.moboxmc.MoBoxGame.Menu.API.MenuClick;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * 等待/倒计时阶段期望角色菜单。
 */
final class HunterPreferenceMenuProvider implements MenuProvider {
    private final MoBoxGameHunter plugin;
    private final GameManager gameManager;
    private final MessageService messages;

    HunterPreferenceMenuProvider(MoBoxGameHunter plugin,GameManager gameManager,MessageService messages) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.messages = messages;
    }

    @Override
    public String getMenuId() {
        return HunterMenuIds.PREFERENCE;
    }

    @Override
    public int getSize() {
        return 9;
    }

    @Override
    public String getTitle(MenuContext context) {
        return messages.get("menus.preference.title");
    }

    @Override
    public String getPermission() {
        return "moboxgame.hunter.play";
    }

    @Override
    public void render(MenuContext context,MenuCanvas canvas) {
        HunterMenuSupport.putGamePlaceholders(context,gameManager,messages);
        canvas.fill(HunterMenuSupport.filler());
        GamePlayer gamePlayer = gameManager.getPlayer(context.getPlayer().getUniqueId());
        RolePreference preference = gamePlayer == null ? RolePreference.NONE : gamePlayer.getPreferredRole();
        context.getState().put("selected",Boolean.valueOf(preference == RolePreference.HUNTER));
        context.getState().put("selected_runner",Boolean.valueOf(preference == RolePreference.RUNNER));
        context.getState().put("selected_none",Boolean.valueOf(preference == RolePreference.NONE));
        HunterConfig config = gameManager.getConfig();
        canvas.button(config.getPreferenceMenuHunterSlot(),
                choiceIcon(config.getPreferenceMenuHunterItem(),"menus.preference.hunter-name",
                        "menus.preference.hunter-lore",preference == RolePreference.HUNTER),
                selectAction(RolePreference.HUNTER));
        canvas.button(config.getPreferenceMenuRunnerSlot(),
                choiceIcon(config.getPreferenceMenuRunnerItem(),"menus.preference.runner-name",
                        "menus.preference.runner-lore",preference == RolePreference.RUNNER),
                selectAction(RolePreference.RUNNER));
        int noneSlot = config.getPreferenceMenuNoneSlot();
        if (noneSlot != config.getPreferenceMenuHunterSlot() && noneSlot != config.getPreferenceMenuRunnerSlot()) {
            canvas.button(noneSlot,choiceIcon("BARRIER","menus.preference.none-name",
                    "menus.preference.none-lore",preference == RolePreference.NONE),
                    selectAction(RolePreference.NONE));
        }
        if (config.getPreferenceMenuHunterSlot() != 8 && config.getPreferenceMenuRunnerSlot() != 8
                && noneSlot != 8) {
            canvas.button(8,IconSpec.builder("BARRIER").name(messages.get("menus.close-name"))
                    .lore(messages.getList("menus.close-lore")).build(),MenuAction.close());
        }
    }

    private MenuAction selectAction(final RolePreference preference) {
        return MenuAction.custom(new MenuActionHandler() {
            @Override
            public void handle(MenuContext context,MenuClick click) {
                Player player = context.getPlayer();
                if (!gameManager.setPreferredRole(player,preference)) {
                    player.sendMessage(messages.getWithPrefix("menus.preference-closed"));
                    context.close();
                    return;
                }
                plugin.getMenuGateway().playSelected(player);
                if (!context.refresh() && player.isOnline()) {
                    player.sendMessage(messages.getWithPrefix("menus.refresh-failed"));
                }
            }
        });
    }

    private IconSpec choiceIcon(String material,String nameKey,String loreKey,boolean selected) {
        List<String> lore = new ArrayList<String>(messages.getList(loreKey));
        lore.add(selected ? messages.get("menus.preference.selected")
                : messages.get("menus.preference.not-selected"));
        return IconSpec.builder(material).name(messages.get(nameKey)).lore(lore).glowing(selected).build();
    }

    @Override
    public void onClick(MenuContext context,MenuClick click) {
        // 偏好选项由 MenuActionHandler 处理，避免重复业务分支。
    }
}
