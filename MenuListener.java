package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Chan lay vat pham trong menu va chuyen thao tac bam cho SkillMenu. */
public final class MenuListener implements Listener {

    public MenuListener(AstraxSkillWeapon plugin) {
        // khong can trang thai rieng; giu tham so de dong nhat voi cac listener khac
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof VfxMenu vfxMenu) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player) {
                vfxMenu.click(e);
            }
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof HubMenu hub) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player) {
                hub.click(e);
            }
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof QualityMenu qm) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player) {
                qm.click(e);
            }
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof FxMenu fx) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player) {
                fx.click(e);
            }
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof FinisherMenu fm) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player) {
                fm.click(e);
            }
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof AdminMenu admin) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player && e.getClickedInventory() != null) {
                admin.click(e);
            }
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof BestiaryMenu bestiary) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player && e.getClickedInventory() != null
                    && e.getClickedInventory() == e.getView().getTopInventory()) {
                bestiary.handleClick(e.getSlot());
            }
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof BookMenu books) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player && e.getClickedInventory() != null
                    && e.getClickedInventory() == e.getView().getTopInventory()) {
                books.handleClick(e.getSlot(), e.getClick());
            }
            return;
        }
        if (!(e.getView().getTopInventory().getHolder() instanceof SkillMenu menu)) {
            return;
        }
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player) || e.getClickedInventory() == null
                || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        menu.handleClick(e.getSlot(), e.getClick());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof SkillMenu
                || e.getView().getTopInventory().getHolder() instanceof BestiaryMenu
                || e.getView().getTopInventory().getHolder() instanceof AdminMenu
                || e.getView().getTopInventory().getHolder() instanceof VfxMenu
                || e.getView().getTopInventory().getHolder() instanceof FinisherMenu
                || e.getView().getTopInventory().getHolder() instanceof FxMenu
                || e.getView().getTopInventory().getHolder() instanceof HubMenu
                || e.getView().getTopInventory().getHolder() instanceof QualityMenu
                || e.getView().getTopInventory().getHolder() instanceof BookMenu) {
            e.setCancelled(true);
        }
    }
}
