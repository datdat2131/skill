package com.astrax.skillweapon.listener;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.TriggerType;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Bat cac phim kich hoat ky nang va quan ly du lieu nguoi choi. */
public final class SkillListener implements Listener {

    private final AstraxSkillWeapon plugin;

    public SkillListener(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() == Action.PHYSICAL) {
            return;
        }
        ItemStack item = e.getItem();
        if (item == null || !item.hasItemMeta() || !plugin.weapons().isWeapon(item)) {
            return;
        }
        Player p = e.getPlayer();
        TriggerType trigger;
        switch (e.getAction()) {
            case RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK -> {
                if (!p.isSneaking() && e.getAction() == Action.RIGHT_CLICK_BLOCK
                        && e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable()) {
                    return;
                }
                trigger = p.isSneaking() ? TriggerType.SHIFT_RIGHT_CLICK : TriggerType.RIGHT_CLICK;
            }
            case LEFT_CLICK_AIR, LEFT_CLICK_BLOCK -> {
                if (!p.isSneaking()) {
                    return;
                }
                trigger = TriggerType.SHIFT_LEFT_CLICK;
            }
            default -> {
                return;
            }
        }
        plugin.skills().handleTrigger(p, item, trigger);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        ItemStack weapon = e.getOffHandItem();
        if (weapon == null || !weapon.hasItemMeta() || !plugin.weapons().isWeapon(weapon)) {
            return;
        }
        if (plugin.skills().handleTrigger(e.getPlayer(), weapon, TriggerType.SWAP_HAND)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        if (p.getOpenInventory().getType() != InventoryType.CRAFTING) {
            return;
        }
        ItemStack weapon = e.getItemDrop().getItemStack();
        if (!weapon.hasItemMeta() || !plugin.weapons().isWeapon(weapon)) {
            return;
        }
        if (plugin.weapons().findByTrigger(weapon, TriggerType.DROP_KEY) == null
                || !plugin.getConfig().getBoolean("triggers.DROP_KEY", false)) {
            return;
        }
        if (plugin.skills().handleTrigger(p, weapon, TriggerType.DROP_KEY)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.profiles().get(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.combo().forget(e.getPlayer().getUniqueId());
        Player p = e.getPlayer();
        if (plugin.getConfig().getBoolean("effects.cleanup-on-quit", true)) {
            plugin.effects().stopOwner(p.getUniqueId());
        }
        plugin.skills().forget(p.getUniqueId());
        plugin.profiles().saveAndUnload(p.getUniqueId());
    }
}
