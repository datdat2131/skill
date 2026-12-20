package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Menu quan tri: lay sach ky nang (trai: cap 1, phai: cap toi da, Shift+trai: cap 3). */
public final class BookMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final int PREV = 45;
    private static final int CLOSE = 49;
    private static final int NEXT = 53;

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private final Map<Integer, String> bySlot = new HashMap<>();
    private Inventory inventory;
    private int page;
    private int tab; // 0 = ky nang, 1 = ket lieu, 2 = duong kiem
    private static final int[] TAB_SLOTS = {1, 2, 3};
    private static final int UNBIND_SLOT = 7;

    public BookMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 54, LEGACY.deserialize(plugin.messages().get("book.menu-title")));
        render();
        player.openInventory(inventory);
    }

    private void render() {
        inventory.clear();
        bySlot.clear();
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, simple((i % 2 == 0) ? Material.LIGHT_BLUE_STAINED_GLASS_PANE
                        : Material.WHITE_STAINED_GLASS_PANE, " "));
            }
        }
        inventory.setItem(4, simple(Material.ENCHANTED_BOOK, plugin.messages().get("book.menu-header")));
        String[] tabNames = {"&b&lSách Kỹ Năng", "&c&lSách Kết Liễu", "&d&lSách Đường Kiếm"};
        Material[] tabIcons = {Material.ENCHANTED_BOOK, Material.WITHER_ROSE, Material.DIAMOND_SWORD};
        for (int i = 0; i < 3; i++) {
            ItemStack t = simple(tabIcons[i], tabNames[i] + (tab == i ? " &a✔" : ""));
            if (tab == i) {
                ItemMeta tm = t.getItemMeta();
                tm.setEnchantmentGlintOverride(true);
                t.setItemMeta(tm);
            }
            inventory.setItem(TAB_SLOTS[i], t);
        }
        inventory.setItem(UNBIND_SLOT, plugin.effectBooks().createUnbindBook(1));
        if (tab != 0) {
            renderEffects();
            return;
        }
        List<SkillDefinition> all = new ArrayList<>();
        for (SkillDefinition d : plugin.registry().definitions()) {
            if (d.enabled() && !d.bossOnly() && !d.secret()) {
                all.add(d);
            }
        }
        int pages = Math.max(1, (all.size() + SLOTS.length - 1) / SLOTS.length);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int k = 0; k < SLOTS.length; k++) {
            int idx = page * SLOTS.length + k;
            if (idx >= all.size()) {
                break;
            }
            SkillDefinition d = all.get(idx);
            ItemStack book = plugin.weapons().createBook(d, 1, 1);
            ItemMeta m = book.getItemMeta();
            List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
            lore.add(Component.empty());
            for (String l : plugin.messages().list("book.menu-hint", "max", d.maxLevel())) {
                lore.add(LEGACY.deserialize(l).decoration(TextDecoration.ITALIC, false));
            }
            m.lore(lore);
            book.setItemMeta(m);
            inventory.setItem(SLOTS[k], book);
            bySlot.put(SLOTS[k], d.id());
        }
        if (page > 0) {
            inventory.setItem(PREV, simple(Material.ARROW, plugin.messages().get("gui.back")));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT, simple(Material.ARROW, plugin.messages().get("gui.next")));
        }
        inventory.setItem(CLOSE, simple(Material.BARRIER, plugin.messages().get("gui.close")));
    }

    private com.astrax.skillweapon.weapon.EffectBooks.Kind kind() {
        return tab == 1 ? com.astrax.skillweapon.weapon.EffectBooks.Kind.FINISHER
                : com.astrax.skillweapon.weapon.EffectBooks.Kind.SLASH;
    }

    private void renderEffects() {
        List<String> all = com.astrax.skillweapon.weapon.EffectBooks.styles(kind());
        int pages = Math.max(1, (all.size() + SLOTS.length - 1) / SLOTS.length);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int k = 0; k < SLOTS.length; k++) {
            int idx = page * SLOTS.length + k;
            if (idx >= all.size()) {
                break;
            }
            ItemStack book = plugin.effectBooks().createFxBook(kind(), all.get(idx), 1);
            ItemMeta m = book.getItemMeta();
            List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
            lore.add(Component.empty());
            lore.add(LEGACY.deserialize(com.astrax.skillweapon.util.Text.color("&eBấm để lấy sách")).decoration(TextDecoration.ITALIC, false));
            m.lore(lore);
            book.setItemMeta(m);
            inventory.setItem(SLOTS[k], book);
            bySlot.put(SLOTS[k], all.get(idx));
        }
        if (page > 0) {
            inventory.setItem(PREV, simple(Material.ARROW, plugin.messages().get("gui.back")));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT, simple(Material.ARROW, plugin.messages().get("gui.next")));
        }
        inventory.setItem(CLOSE, simple(Material.BARRIER, plugin.messages().get("gui.close")));
    }

    public void handleClick(int slot, ClickType click) {
        for (int i = 0; i < 3; i++) {
            if (slot == TAB_SLOTS[i]) {
                tab = i;
                page = 0;
                render();
                return;
            }
        }
        if (slot == UNBIND_SLOT || (tab != 0 && bySlot.containsKey(slot))) {
            if (!player.hasPermission("asw.givebook") && !player.hasPermission("asw.admin")) {
                plugin.messages().send(player, "general.no-permission");
                return;
            }
            ItemStack give = slot == UNBIND_SLOT ? plugin.effectBooks().createUnbindBook(1)
                    : plugin.effectBooks().createFxBook(kind(), bySlot.get(slot), 1);
            for (ItemStack left : player.getInventory().addItem(give).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.4f);
            return;
        }
        if (slot == CLOSE) {
            player.closeInventory();
            return;
        }
        if (slot == PREV && page > 0) {
            page--;
            render();
            return;
        }
        if (slot == NEXT) {
            page++;
            render();
            return;
        }
        String id = bySlot.get(slot);
        SkillDefinition d = id == null ? null : plugin.registry().definition(id);
        if (d == null) {
            return;
        }
        if (!player.hasPermission("asw.givebook") && !player.hasPermission("asw.admin")) {
            plugin.messages().send(player, "general.no-permission");
            return;
        }
        int level;
        if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
            level = d.maxLevel();
        } else if (click == ClickType.SHIFT_LEFT) {
            level = Math.min(3, d.maxLevel());
        } else {
            level = 1;
        }
        ItemStack book = plugin.weapons().createBook(d, level, 1);
        for (ItemStack left : player.getInventory().addItem(book).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
        plugin.messages().send(player, "book.received", "name", d.displayName(), "level", level);
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.4f);
    }

    private ItemStack simple(Material mat, String name) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.displayName(LEGACY.deserialize(name).decoration(TextDecoration.ITALIC, false));
        m.addItemFlags(ItemFlag.values());
        it.setItemMeta(m);
        return it;
    }
}
