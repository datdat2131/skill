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
}
