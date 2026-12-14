package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.RolePreference;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 等待阶段角色偏好菜单与快捷栏入口物品。
 */
public final class PreferenceMenuService {
    private final Plugin plugin;
    private final MessageService messages;
    private final NamespacedKey tokenKey;

    public PreferenceMenuService(Plugin plugin,MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
        this.tokenKey = new NamespacedKey(plugin,"role_preference_token");
    }

    public void give(Player player,HunterConfig config,GamePlayer gamePlayer) {
        if (!config.isPreferenceMenuEnabled()) {
            return;
        }
        int slot = config.getPreferenceMenuSlot();
        if (slot < 0 || slot > 8) {
            return;
        }
        player.getInventory().setItem(slot,buildToken(config,gamePlayer.getPreferredRole()));
        player.updateInventory();
    }

    public void refreshToken(Player player,HunterConfig config,GamePlayer gamePlayer) {
        if (!config.isPreferenceMenuEnabled() || player == null) {
            return;
        }
        int slot = config.getPreferenceMenuSlot();
        ItemStack current = player.getInventory().getItem(slot);
        if (!isMenuToken(current)) {
            give(player,config,gamePlayer);
            return;
        }
        player.getInventory().setItem(slot,buildToken(config,gamePlayer.getPreferredRole()));
        player.updateInventory();
    }

    public void remove(Player player) {
        if (player == null) {
            return;
        }
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isMenuToken(contents[i])) {
                player.getInventory().setItem(i,null);
            }
        }
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (isMenuToken(offHand)) {
            player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
        }
        player.updateInventory();
    }

    public void open(Player player,HunterConfig config,GamePlayer gamePlayer) {
        if (!config.isPreferenceMenuEnabled()) {
            return;
        }
        PreferenceHolder holder = new PreferenceHolder(config);
        Inventory inventory = Bukkit.createInventory(holder,9,messages.get("waiting-menu.title"));
        holder.setInventory(inventory);
        inventory.setItem(config.getPreferenceMenuHunterSlot(),
                buildChoice(config.getPreferenceMenuHunterItem(),"waiting-menu.hunter-name","waiting-menu.hunter-lore",
                        gamePlayer.getPreferredRole() == RolePreference.HUNTER));
        inventory.setItem(config.getPreferenceMenuRunnerSlot(),
                buildChoice(config.getPreferenceMenuRunnerItem(),"waiting-menu.runner-name","waiting-menu.runner-lore",
                        gamePlayer.getPreferredRole() == RolePreference.RUNNER));
        player.openInventory(inventory);
    }

    public RolePreference handleClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof PreferenceHolder) {
            event.setCancelled(true);
            PreferenceHolder holder = (PreferenceHolder) top.getHolder();
            return holder.preferenceAt(event.getRawSlot());
        }
        if (isMenuToken(event.getCurrentItem()) || isMenuToken(event.getCursor())) {
            event.setCancelled(true);
        }
        return null;
    }

    public boolean handleDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof PreferenceHolder || isMenuToken(event.getOldCursor())) {
            event.setCancelled(true);
            return true;
        }
        return false;
    }

    public boolean handleDrop(PlayerDropItemEvent event) {
        if (isMenuToken(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            return true;
        }
        return false;
    }

    public void playSelected(Player player) {
        player.playSound(player.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,1.0F,1.4F);
    }

    public boolean isMenuToken(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(tokenKey,PersistentDataType.BYTE);
    }

    private ItemStack buildToken(HunterConfig config,RolePreference preference) {
        ItemStack item = new ItemStack(material(config.getPreferenceMenuItem(),Material.NETHER_STAR),1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(messages.get("waiting-menu.item-name"));
            List<String> lore = new ArrayList<String>();
            List<String> template = messages.getList("waiting-menu.item-lore");
            String current = roleLabel(preference);
            for (int i = 0; i < template.size(); i++) {
                lore.add(template.get(i).replace("{current}",current));
            }
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(tokenKey,PersistentDataType.BYTE,Byte.valueOf((byte) 1));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildChoice(String materialName,String nameKey,String loreKey,boolean selected) {
        ItemStack item = new ItemStack(material(materialName,Material.STONE),1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(messages.get(nameKey));
            List<String> lore = new ArrayList<String>(messages.getList(loreKey));
            lore.add(selected ? messages.get("waiting-menu.selected") : messages.get("waiting-menu.not-selected"));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private Material material(String name,Material fallback) {
        Material material = Material.matchMaterial(name == null ? "" : name);
        return material == null ? fallback : material;
    }

    private String roleLabel(RolePreference preference) {
        if (preference == RolePreference.HUNTER) {
            return messages.get("waiting-menu.current-hunter");
        }
        if (preference == RolePreference.RUNNER) {
            return messages.get("waiting-menu.current-runner");
        }
        return messages.get("waiting-menu.current-none");
    }

    private final class PreferenceHolder implements InventoryHolder {
        private final HunterConfig config;
        private final Map<Integer,RolePreference> choices = new HashMap<Integer,RolePreference>();
        private Inventory inventory;

        private PreferenceHolder(HunterConfig config) {
            this.config = config;
            choices.put(Integer.valueOf(config.getPreferenceMenuHunterSlot()),RolePreference.HUNTER);
            choices.put(Integer.valueOf(config.getPreferenceMenuRunnerSlot()),RolePreference.RUNNER);
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        private RolePreference preferenceAt(int rawSlot) {
            return choices.get(Integer.valueOf(rawSlot));
        }
    }
}