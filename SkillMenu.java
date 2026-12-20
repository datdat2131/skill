package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.weapon.SkillBinding;
import com.astrax.skillweapon.weapon.WeaponService.Outcome;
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

/** Giao dien xanh duong - trang de ep, nang cap va thao ky nang tren vu khi dang cam. */
public final class SkillMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final int[] OWNED_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] FREE_SLOTS = {28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final int PREV = 45;
    private static final int CLOSE = 49;
    private static final int PREVIEW = 47;
    private boolean previewMode;
    private static final int NEXT = 53;

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private final Map<Integer, String> ownedBySlot = new HashMap<>();
    private final Map<Integer, String> freeBySlot = new HashMap<>();
    private Inventory inventory;
    private int page;

    public SkillMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 54, LEGACY.deserialize(plugin.messages().get("gui.title")));
        render();
        player.openInventory(inventory);
    }

    // ------------------------------------------------------------------ ve giao dien

    private void render() {
        inventory.clear();
        ownedBySlot.clear();
        freeBySlot.clear();

        for (int i = 0; i < 54; i++) {
            boolean border = i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8;
            if (border) {
                inventory.setItem(i, pane((i % 2 == 0) ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE));
            }
        }
        ItemStack weapon = player.getInventory().getItemInMainHand();
        if (plugin.weapons().isWeapon(weapon)) {
            ItemStack show = weapon.clone();
            inventory.setItem(4, show);
        }
        inventory.setItem(19, label(Material.LIGHT_BLUE_DYE, plugin.messages().get("gui.section-owned")));
        inventory.setItem(27, label(Material.WHITE_DYE, plugin.messages().get("gui.section-available")));

        List<SkillBinding> owned = plugin.weapons().read(weapon);
        int i = 0;
        for (SkillBinding b : owned) {
            SkillDefinition def = plugin.registry().definition(b.skillId());
            if (def == null || i >= OWNED_SLOTS.length) {
                continue;
            }
            inventory.setItem(OWNED_SLOTS[i], ownedItem(def, b));
            ownedBySlot.put(OWNED_SLOTS[i], def.id());
            i++;
        }

        List<SkillDefinition> free = new ArrayList<>();
        for (SkillDefinition def : plugin.registry().definitions()) {
            if (def.enabled() && !def.bossOnly() && !def.secret() && plugin.weapons().find(weapon, def.id()) == null
                    && def.allows(com.astrax.skillweapon.skill.WeaponCategory.of(weapon.getType()))) {
                free.add(def);
            }
        }
        int pages = Math.max(1, (free.size() + FREE_SLOTS.length - 1) / FREE_SLOTS.length);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int k = 0; k < FREE_SLOTS.length; k++) {
            int idx = page * FREE_SLOTS.length + k;
            if (idx >= free.size()) {
                break;
            }
            SkillDefinition def = free.get(idx);
            inventory.setItem(FREE_SLOTS[k], freeItem(def));
            freeBySlot.put(FREE_SLOTS[k], def.id());
        }
        if (page > 0) {
            inventory.setItem(PREV, button(Material.ARROW, plugin.messages().get("gui.back")));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT, button(Material.ARROW, plugin.messages().get("gui.next")));
        }
        inventory.setItem(CLOSE, button(Material.BARRIER, plugin.messages().get("gui.close")));
        ItemStack pv = button(previewMode ? Material.LIME_DYE : Material.ENDER_EYE,
                previewMode ? "&a&lXem thử: BẬT &7- bấm vào kỹ năng để xem" : "&b&lXem thử hiệu ứng: TẮT &7- bấm để bật");
        ItemMeta pm = pv.getItemMeta();
        pm.lore(List.of(line("&7Bật rồi bấm vào kỹ năng bất kỳ để xem hiệu ứng."), line("&7Không gây sát thương, không tốn hồi chiêu.")));
        pv.setItemMeta(pm);
        inventory.setItem(PREVIEW, pv);
    }

    private ItemStack ownedItem(SkillDefinition def, SkillBinding b) {
        List<String> lore = new ArrayList<>();
        lore.add(def.rarity().colored());
        lore.add("");
        lore.addAll(def.description());
        if (!def.tagline().isEmpty()) {
            lore.add("");
            lore.add(def.tagline());
        }
        lore.add("");
        lore.add(plugin.messages().get("gui.trigger-line", "trigger", b.trigger().display()));
        lore.add(plugin.messages().get("gui.level-line", "level", b.level(), "max", def.maxLevel(),
                "stars", plugin.weapons().stars(b.level(), def.maxLevel())));
        lore.add(plugin.weapons().statsLine(def, b.level()));
        lore.add("");
        if (canEdit()) {
            if (b.level() < def.maxLevel()) {
                lore.add(plugin.messages().get("gui.hint-upgrade", "cost", upgradeCost(def, b.level())));
            }
            lore.add(plugin.messages().get("gui.hint-remove"));
        } else if (b.level() < def.maxLevel()) {
            lore.add(Text.color("&b▸ Ép thêm &fSách Kỹ Năng &bcùng loại để tăng cấp"));
        } else {
            lore.add(Text.color("&6▸ Đã đạt cấp tối đa"));
        }
        return icon(def, plugin.messages().get("gui.skill-slot-name", "name", def.displayName()), lore, true);
    }

    private ItemStack freeItem(SkillDefinition def) {
        List<String> lore = new ArrayList<>();
        lore.add(def.rarity().colored());
        lore.add("");
        lore.addAll(def.description());
        if (!def.tagline().isEmpty()) {
            lore.add("");
            lore.add(def.tagline());
        }
        lore.add("");
        lore.add(plugin.messages().get("gui.trigger-line", "trigger", def.defaultTrigger().display()));
        lore.add(plugin.messages().get("gui.max-line", "max", def.maxLevel()));
        lore.add(plugin.weapons().statsLine(def, 1));
        lore.add("");
        lore.add(canEdit() ? plugin.messages().get("gui.hint-imbue", "cost", imbueCost(def))
                : Text.color("&7Cần &fSách Kỹ Năng &7để ép vào vũ khí"));
        return icon(def, plugin.messages().get("gui.skill-slot-name", "name", def.displayName()), lore, false);
    }

    private ItemStack icon(SkillDefinition def, String name, List<String> lore, boolean glint) {
        ItemStack it = new ItemStack(def.icon());
        ItemMeta m = it.getItemMeta();
        m.displayName(line(name));
        List<Component> comps = new ArrayList<>();
        for (String l : lore) {
            comps.add(line(l));
        }
        m.lore(comps);
        m.addItemFlags(ItemFlag.values());
        m.setEnchantmentGlintOverride(glint);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack pane(Material mat) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.displayName(Component.empty());
        it.setItemMeta(m);
        return it;
    }

    private ItemStack label(Material mat, String name) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.displayName(line(name));
        it.setItemMeta(m);
        return it;
    }

    private ItemStack button(Material mat, String name) {
        return label(mat, name);
    }

    private Component line(String legacy) {
        return LEGACY.deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }

    // ------------------------------------------------------------------ chi phi

    private boolean free() {
        return player.hasPermission("asw.admin");
    }

    private int imbueCost(SkillDefinition def) {
        if (free()) {
            return 0;
        }
        return (int) Math.ceil(plugin.getConfig().getDouble("gui.imbue-cost-levels", 5) * def.rarity().costMultiplier());
    }

    private int upgradeCost(SkillDefinition def, int currentLevel) {
        if (free()) {
            return 0;
        }
        return (int) Math.ceil(plugin.getConfig().getDouble("gui.upgrade-cost-levels-per-level", 3)
                * currentLevel * def.rarity().costMultiplier());
    }

    private boolean pay(int cost) {
        if (player.getLevel() < cost) {
            plugin.messages().send(player, "gui.not-enough-levels", "cost", cost, "have", player.getLevel());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ xu ly bam

    /** Thanh vien chi xem; chi admin chinh qua menu. Ep / nang cap bang sach. */
    private boolean canEdit() {
        return player.hasPermission("asw.admin");
    }

    private void viewOnly() {
        player.sendMessage(com.astrax.skillweapon.util.Text.color("&b[Astrax] &7Menu này chỉ để &fxem&7. Dùng &fSách Kỹ Năng&7: kéo thả sách "
                + "lên vũ khí trong túi đồ để ép; ép thêm sách cùng kỹ năng để tăng cấp."));
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 0.8f);
    }

    private void previewSkill(String id, int level) {
        if (!player.hasPermission("asw.preview") && !player.hasPermission("asw.admin")) {
            plugin.messages().send(player, "general.no-permission");
            return;
        }
        player.closeInventory();
        plugin.skills().preview(player, id, level);
    }

    public void handleClick(int slot, ClickType click) {
        ItemStack weapon = player.getInventory().getItemInMainHand();
        if (!plugin.weapons().isWeapon(weapon)) {
            player.closeInventory();
            plugin.messages().send(player, "gui.no-weapon");
            return;
        }
        if (slot == CLOSE) {
            player.closeInventory();
            return;
        }
        if (slot == PREVIEW) {
            previewMode = !previewMode;
            render();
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
        String ownedId = ownedBySlot.get(slot);
        if (ownedId != null) {
            SkillDefinition def = plugin.registry().definition(ownedId);
            if (def == null) {
                return;
            }
            if (previewMode) {
                previewSkill(ownedId, plugin.weapons().find(weapon, ownedId) == null ? 1 : plugin.weapons().find(weapon, ownedId).level());
                return;
            }
            if (!canEdit()) {
                viewOnly();
                return;
            }
            if (click.isRightClick()) {
                Outcome o = plugin.weapons().remove(player, ownedId);
                if (o.ok()) {
                    int refund = plugin.getConfig().getInt("gui.remove-refund-levels", 0);
                    if (refund > 0 && !free()) {
                        player.giveExpLevels(refund);
                    }
                    plugin.messages().send(player, "gui.removed", "name", def.displayName());
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_BREAK, 0.8f, 1.0f);
                }
            } else {
                SkillBinding b = plugin.weapons().find(weapon, ownedId);
                if (b == null) {
                    render();
                    return;
                }
                if (b.level() >= def.maxLevel()) {
                    plugin.messages().send(player, "weapon.max-level", "name", def.displayName(), "max", def.maxLevel());
                    return;
                }
                int cost = upgradeCost(def, b.level());
                if (!pay(cost)) {
                    return;
                }
                Outcome o = plugin.weapons().upgrade(player, def);
                if (o.ok()) {
                    player.giveExpLevels(-cost);
                    plugin.messages().send(player, "gui.upgraded", "name", def.displayName(),
                            "level", o.binding().level(), "cost", cost);
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                }
            }
            render();
            return;
        }
        String freeId = freeBySlot.get(slot);
        if (freeId != null) {
            SkillDefinition def = plugin.registry().definition(freeId);
            if (def == null) {
                return;
            }
            if (previewMode) {
                previewSkill(freeId, def.maxLevel());
                return;
            }
            if (!canEdit()) {
                viewOnly();
                return;
            }
            int cost = imbueCost(def);
            if (!pay(cost)) {
                return;
            }
            Outcome o = plugin.weapons().imbue(player, def, 1);
            if (o.ok()) {
                player.giveExpLevels(-cost);
                plugin.messages().send(player, "gui.imbued", "name", def.displayName(), "cost", cost);
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
            } else if (o.result() == com.astrax.skillweapon.weapon.WeaponService.Result.FULL) {
                plugin.messages().send(player, "weapon.full", "max",
                        plugin.getConfig().getInt("weapons.max-skills-per-weapon", 3));
            } else if (o.result() == com.astrax.skillweapon.weapon.WeaponService.Result.NO_TRIGGER) {
                plugin.messages().send(player, "weapon.no-trigger");
            }
            render();
        }
    }
}
