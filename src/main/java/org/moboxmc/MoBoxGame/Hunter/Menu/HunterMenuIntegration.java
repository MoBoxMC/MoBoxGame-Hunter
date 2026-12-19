package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Game.HunterState;
import org.moboxmc.MoBoxGame.Hunter.Game.RolePreference;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Menu.API.MenuApi;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MoBoxGame-Menu 接入层。
 *
 * 该类是 Hunter 中唯一直接依赖 Menu API 的实现类；由入口捕获 LinkageError，
 * 使 Menu 缺失或 API 不兼容时仍能启动游戏主流程。
 */
public final class HunterMenuIntegration implements HunterMenuGateway {
    private final MoBoxGameHunter plugin;
    private final GameManager gameManager;
    private final MessageService messages;
    private final LibLogger logger;
    private final NamespacedKey tokenKey;
    private final List<MenuProvider> providers = new ArrayList<MenuProvider>();
    private MenuApi menuApi;
    private boolean available;

    public HunterMenuIntegration(MoBoxGameHunter plugin,GameManager gameManager,
                                 MessageService messages,LibLogger logger) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.messages = messages;
        this.logger = logger;
        this.tokenKey = new NamespacedKey(plugin,"role_preference_token");
    }

    @Override
    public void initialize() {
        if (available) {
            return;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("MoBoxGame-Menu")) {
            throw new IllegalStateException("MoBoxGame-Menu 未启用");
        }
        menuApi = Bukkit.getServicesManager().load(MenuApi.class);
        if (menuApi == null) {
            throw new IllegalStateException("ServicesManager 中没有 MenuApi");
        }
        providers.clear();
        providers.add(new HunterMainMenuProvider(plugin,gameManager,messages));
        providers.add(new HunterPreferenceMenuProvider(plugin,gameManager,messages));
        providers.add(new HunterTeamMenuProvider(plugin,gameManager,messages));
        providers.add(new HunterSpectatorMenuProvider(plugin,gameManager,messages));
        providers.add(new HunterAdminMenuProvider(plugin,gameManager,messages));
        boolean registered = true;
        for (MenuProvider provider : providers) {
            if (!menuApi.register(plugin,provider)) {
                registered = false;
                logger.warn("Hunter 菜单注册失败：" + provider.getMenuId());
                break;
            }
        }
        if (!registered) {
            menuApi.unregisterAll(plugin);
            providers.clear();
            menuApi = null;
            available = false;
            throw new IllegalStateException("Hunter 菜单 Provider 注册不完整");
        }
        available = true;
        logger.info("已接入 MoBoxGame-Menu，共注册 " + providers.size() + " 个菜单。");
    }

    @Override
    public void reload() {
        if (menuApi == null) {
            try {
                initialize();
            } catch (Exception | LinkageError throwable) {
                unavailable("Hunter 菜单重载时仍不可用",throwable);
            }
            return;
        }
        try {
            menuApi.unregisterAll(plugin);
            providers.clear();
            available = false;
            initialize();
        } catch (Exception | LinkageError throwable) {
            unavailable("Hunter 菜单重载失败，GUI 已禁用",throwable);
        }
    }

    @Override
    public void shutdown() {
        if (menuApi != null) {
            try {
                menuApi.unregisterAll(plugin);
            } catch (Exception | LinkageError throwable) {
                logger.warn("注销 Hunter 菜单失败：" + throwable.getMessage());
            }
        }
        providers.clear();
        menuApi = null;
        available = false;
    }

    @Override
    public boolean isAvailable() {
        return available && menuApi != null;
    }

    @Override
    public boolean openMain(Player player) {
        return open(player,HunterMenuIds.MAIN);
    }

    @Override
    public boolean openPreferences(Player player) {
        if (!isAvailable()) {
            unavailable(player,"打开角色偏好菜单失败");
            return false;
        }
        GamePlayer gamePlayer = player == null ? null : gameManager.getPlayer(player.getUniqueId());
        if (gamePlayer == null || !gameManager.getState().acceptsPlayers()) {
            if (player != null) {
                player.sendMessage(messages.getWithPrefix("menus.preference-closed"));
            }
            return false;
        }
        return open(player,HunterMenuIds.PREFERENCE);
    }

    @Override
    public boolean openTeam(Player player) {
        return open(player,HunterMenuIds.TEAM);
    }

    @Override
    public boolean openSpectator(Player player) {
        return open(player,HunterMenuIds.SPECTATOR);
    }

    @Override
    public boolean openAdmin(Player player) {
        if (player != null && !player.hasPermission(HunterAdminMenuProvider.PERMISSION)) {
            player.sendMessage(messages.getWithPrefix("general.no-permission"));
            return false;
        }
        return open(player,HunterMenuIds.ADMIN);
    }

    @Override
    public void giveWaitingItem(Player player,HunterConfig config,GamePlayer gamePlayer) {
        if (!isAvailable() || player == null || !player.isOnline()
                || config == null || !config.isMenusEnabled() || !config.isPreferenceMenuEnabled()) {
            return;
        }
        removeWaitingItem(player);
        int slot = config.getPreferenceMenuSlot();
        ItemStack current = player.getInventory().getItem(slot);
        if (current != null && !isWaitingItem(current)) {
            player.sendMessage(messages.getWithPrefix("menus.waiting-slot-occupied"));
            logger.warn("等待菜单物品槽位被占用：" + player.getName() + " / slot " + slot);
            return;
        }
        player.getInventory().setItem(slot,buildToken(config,gamePlayer.getPreferredRole()));
    }

    @Override
    public void removeWaitingItem(Player player) {
        if (player == null) {
            return;
        }
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isWaitingItem(contents[i])) {
                player.getInventory().setItem(i,null);
            }
        }
    }

    @Override
    public boolean isWaitingItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(tokenKey,PersistentDataType.BYTE);
    }

    @Override
    public void playSelected(Player player) {
        if (player != null) {
            player.playSound(player.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,1.0F,1.4F);
        }
    }

    private boolean open(Player player,String menuId) {
        if (!gameManager.getConfig().isMenusEnabled()) {
            if (player != null && player.isOnline()) {
                player.sendMessage(messages.getWithPrefix("menus.disabled"));
            }
            return false;
        }
        if (!isAvailable()) {
            unavailable(player,"打开 Hunter 菜单失败");
            return false;
        }
        try {
            return menuApi.open(player,menuId,Collections.<String,Object>emptyMap());
        } catch (Exception | LinkageError throwable) {
            unavailable("Hunter 菜单 API 调用失败，GUI 已禁用",throwable);
            return false;
        }
    }

    private void unavailable(String message,Throwable throwable) {
        logger.warn(message + "：" + (throwable == null ? "unknown" : throwable.getMessage()));
        available = false;
    }

    private void unavailable(Player player,String logMessage) {
        if (player != null && player.isOnline()) {
            player.sendMessage(messages.getWithPrefix("menus.unavailable"));
        }
        logger.warn(logMessage + "：MoBoxGame-Menu 未安装或 API 不兼容。");
    }

    private ItemStack buildToken(HunterConfig config,RolePreference preference) {
        ItemStack item = new ItemStack(HunterMenuSupport.material(config.getPreferenceMenuItem(),
                org.bukkit.Material.NETHER_STAR),1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(messages.get("waiting-menu.item-name"));
            List<String> lore = new ArrayList<String>();
            List<String> template = messages.getList("waiting-menu.item-lore");
            String current = HunterMenuSupport.preferenceLabel(messages,preference);
            for (String line : template) {
                lore.add(line.replace("{current}",current));
            }
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(tokenKey,PersistentDataType.BYTE,Byte.valueOf((byte) 1));
            item.setItemMeta(meta);
        }
        return item;
    }
}
