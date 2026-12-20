package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.boss.BossData;
import com.astrax.skillweapon.boss.BossDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Sach sinh vat: liet ke boss theo cap; boss chua gap hien "???". Chi de xem. */
public final class BestiaryMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private Inventory inventory;

    public BestiaryMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 54, LEGACY.deserialize(plugin.messages().get("bestiary.title")));
        render();
        player.openInventory(inventory);
    }

    private ItemStack simple(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(LEGACY.deserialize(name).decoration(TextDecoration.ITALIC, false));
        List<Component> l = new ArrayList<>();
        for (String s : lore) {
            l.add(LEGACY.deserialize(s).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(l);
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    private void render() {
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, simple(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS_PANE
                        : Material.WHITE_STAINED_GLASS_PANE, " ", List.of()));
            }
        }
        BossData data = plugin.bosses().data();
        int total = 0;
        int found = 0;
        int k = 0;
        for (BossDefinition d : plugin.bosses().definitions().values()) {
            total++;
            boolean seen = data.seen(player.getUniqueId(), d.id());
            if (seen) {
                found++;
            }
            if (k >= SLOTS.length) {
                continue;
            }
            List<String> lore = new ArrayList<>();
            Material icon;
            String name;
            if (seen) {
                icon = d.summonItem();
                name = d.displayName();
                lore.add(plugin.messages().get("bestiary.tier", "tier", tierName(d.tier())));
                lore.add(plugin.messages().get("bestiary.hp", "hp", (int) d.health()));
                if (!d.lore().isBlank()) {
                    lore.add("");
                    lore.add("&7" + d.lore());
                }
                lore.add("");
                lore.add(plugin.messages().get("bestiary.kills", "kills", data.kills(player.getUniqueId(), d.id())));
                if (data.hasFirstKill(d.id())) {
                    lore.add(plugin.messages().get("bestiary.first", "player", data.firstKiller(d.id())));
                }
            } else {
                icon = Material.GRAY_DYE;
                name = plugin.messages().get("bestiary.unknown");
                lore.add(plugin.messages().get("bestiary.tier", "tier", tierName(d.tier())));
                lore.add(plugin.messages().get("bestiary.undiscovered"));
            }
            List<String> colored = new ArrayList<>();
            for (String l : lore) {
                colored.add(com.astrax.skillweapon.util.Text.color(l));
            }
            inventory.setItem(SLOTS[k++], simple(icon, name, colored));
        }
        inventory.setItem(4, simple(Material.WRITTEN_BOOK, plugin.messages().get("bestiary.header", "found", found, "total", total),
                List.of()));
        inventory.setItem(49, simple(Material.BARRIER, plugin.messages().get("gui.close"), List.of()));
        inventory.setItem(45, simple(Material.OAK_DOOR, "§7« Menu chính", List.of()));
    }

    public void handleClick(int slot) {
        if (slot == 49) {
            player.closeInventory();
        } else if (slot == 45) {
            new HubMenu(plugin, player).open();
        }
    }

    private String tierName(String tier) {
        return plugin.messages().get("bestiary.tier-" + tier.toLowerCase(java.util.Locale.ROOT));
    }
}
