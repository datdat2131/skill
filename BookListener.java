package com.astrax.skillweapon.listener;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.weapon.WeaponService;
import com.astrax.skillweapon.weapon.WeaponService.BookData;
import com.astrax.skillweapon.weapon.WeaponService.Outcome;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/** Keo sach ky nang (con tro) tha len vu khi trong tui do de ep ky nang. */
public final class BookListener implements Listener {

    private final AstraxSkillWeapon plugin;

    public BookListener(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }
        if (e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) {
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof com.astrax.skillweapon.gui.SkillMenu
                || e.getView().getTopInventory().getHolder() instanceof com.astrax.skillweapon.gui.BookMenu) {
            return;
        }
        if (e.getClickedInventory() == null || e.getClickedInventory().getType() == InventoryType.CREATIVE) {
            return;
        }
        ItemStack cursor = e.getCursor();
        ItemStack target = e.getCurrentItem();
        WeaponService ws = plugin.weapons();
        BookData book = ws.readBook(cursor);
        if (target != null && cursor != null && !cursor.getType().isAir()) {
            BookData tb = ws.readBook(target);
            if (book != null && tb != null) {
                e.setCancelled(true);
                mergeBooks(e, p, cursor, target, book, tb);
                return;
            }
            if (book == null && ws.isWeapon(cursor) && ws.isWeapon(target) && mergeWeapons(e, p, cursor, target)) {
                return;
            }
        }
        if (book == null || target == null || !ws.isWeapon(target)) {
            return;
        }
        e.setCancelled(true);
        if (!p.hasPermission("asw.book.use") && !p.hasPermission("asw.admin")) {
            plugin.messages().send(p, "general.no-permission");
            return;
        }
        SkillDefinition def = plugin.registry().definition(book.skillId());
        if (def == null) {
            plugin.messages().send(p, "general.skill-not-found", "skill", book.skillId());
            return;
        }
        ItemStack copy = target.clone();
        boolean had = ws.find(copy, def.id()) != null;
        Outcome o = ws.applyBook(copy, book);
        if (!o.ok()) {
            fail(p, def, o, target);
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }
        e.setCurrentItem(copy);
        if (cursor.getAmount() <= 1) {
            e.getView().setCursor(null);
        } else {
            ItemStack rest = cursor.clone();
            rest.setAmount(cursor.getAmount() - 1);
            e.getView().setCursor(rest);
        }
        plugin.messages().send(p, had ? "book.upgraded" : "book.applied", "name", def.displayName(),
                "level", o.binding().level(), "trigger", o.binding().trigger().display());
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.6f);
    }

    private void fail(Player p, SkillDefinition d, Outcome o, ItemStack weapon) {
        String name = d.displayName();
        switch (o.result()) {
            case MAX_LEVEL -> plugin.messages().send(p, "book.not-better", "name", name);
            case FULL -> plugin.messages().send(p, "weapon.full", "max",
                    plugin.getConfig().getInt("weapons.max-skills-per-weapon", 3));
            case NO_TRIGGER -> plugin.messages().send(p, "weapon.no-trigger");
            case INCOMPATIBLE -> plugin.messages().send(p, "weapon.incompatible", "name", name,
                    "category", com.astrax.skillweapon.skill.WeaponCategory.of(weapon.getType()).name());
            case DISABLED -> plugin.messages().send(p, "weapon.disabled", "name", name);
            default -> plugin.messages().send(p, "general.not-a-weapon");
        }
    }

    private void say(Player p, String msg) {
        p.sendMessage(com.astrax.skillweapon.util.Text.color("&b[Astrax] " + msg));
    }

    /** Hai sach cung ky nang, cung cap: gop thanh 1 sach cap +1. */
    private void mergeBooks(InventoryClickEvent e, Player p, ItemStack cursor, ItemStack target, BookData a, BookData b) {
        if (!plugin.getConfig().getBoolean("books.merge-enabled", true)) {
            return;
        }
        SkillDefinition def = plugin.registry().definition(a.skillId());
        if (def == null || !a.skillId().equals(b.skillId())) {
            say(p, "&cHai sách phải cùng một kỹ năng mới gộp được.");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }
        if (a.level() != b.level()) {
            say(p, "&cHai sách phải &fcùng cấp &cmới gộp được &7(" + a.level() + " ≠ " + b.level() + ").");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }
        if (a.level() >= def.maxLevel()) {
            say(p, "&cSách đã đạt cấp tối đa &7(" + def.maxLevel() + ").");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }
        ItemStack result = plugin.weapons().createBook(def, a.level() + 1, 1);
        if (cursor.getAmount() <= 1) {
            e.getView().setCursor(null);
        } else {
            ItemStack rest = cursor.clone();
            rest.setAmount(cursor.getAmount() - 1);
            e.getView().setCursor(rest);
        }
        if (target.getAmount() <= 1) {
            e.setCurrentItem(result);
        } else {
            ItemStack rest = target.clone();
            rest.setAmount(target.getAmount() - 1);
            e.setCurrentItem(rest);
            for (ItemStack left : p.getInventory().addItem(result).values()) {
                p.getWorld().dropItemNaturally(p.getLocation(), left);
            }
        }
        say(p, "&aGộp sách &f" + def.displayName() + " &acấp &f" + a.level() + " &a+ &f" + a.level() + " &a→ cấp &f" + (a.level() + 1) + "&a.");
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
    }

    /** Hai vu khi co cung ky nang, cung cap: vu khi tha vao duoc "nuot", ky nang chung o vu khi dich len +1 cap. */
    private boolean mergeWeapons(InventoryClickEvent e, Player p, ItemStack cursor, ItemStack target) {
        if (!plugin.getConfig().getBoolean("weapons.merge-enabled", true)) {
            return false;
        }
        WeaponService ws = plugin.weapons();
        ItemStack copy = target.clone();
        int upgraded = 0;
        StringBuilder names = new StringBuilder();
        for (com.astrax.skillweapon.weapon.SkillBinding cb : ws.read(cursor)) {
            com.astrax.skillweapon.weapon.SkillBinding tb = ws.find(copy, cb.skillId());
            SkillDefinition def = plugin.registry().definition(cb.skillId());
            if (tb == null || def == null || tb.level() != cb.level() || tb.level() >= def.maxLevel()) {
                continue;
            }
            if (ws.upgrade(copy, def).ok()) {
                upgraded++;
                names.append(names.length() > 0 ? ", " : "").append(def.displayName());
            }
        }
        if (upgraded == 0) {
            return false; // khong co ky nang chung cung cap: de Minecraft hoan doi vi tri binh thuong
        }
        if (!p.hasPermission("asw.book.use") && !p.hasPermission("asw.admin")) {
            plugin.messages().send(p, "general.no-permission");
            e.setCancelled(true);
            return true;
        }
        e.setCancelled(true);
        e.setCurrentItem(copy);
        e.getView().setCursor(null);
        say(p, "&aGộp vũ khí: &f" + names + " &atăng &f+1 cấp&a. Vũ khí thả vào đã được dùng hết.");
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.6f);
        return true;
    }
}
