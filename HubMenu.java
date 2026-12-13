package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.weapon.EffectBooks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Menu chinh: mot cho duy nhat de vao moi chuc nang danh cho thanh vien (/asw). */
public final class HubMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private Inventory inventory;

    public HubMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 27, LEGACY.deserialize(Text.color("&b&lAstrax &f» &7Menu chính")));
        render();
        player.openInventory(inventory);
    }

    private static Component c(String s) {
        return LEGACY.deserialize(Text.color(s)).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack item(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(c(name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) {
            l.add(c(s));
        }
        meta.lore(l);
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    private void render() {
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, item(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, " "));
        }
        EffectBooks eb = plugin.effectBooks();
        int slash = eb.owned(player, EffectBooks.Kind.SLASH).size();
        int fin = eb.owned(player, EffectBooks.Kind.FINISHER).size();
        inventory.setItem(10, item(Material.DIAMOND_SWORD, "&b&lKỹ năng vũ khí",
                "&7Ép, nâng cấp, tháo kỹ năng trên", "&7vũ khí đang cầm.", "", "&8Lệnh: /asw menu"));
        inventory.setItem(12, item(Material.ENCHANTED_BOOK, "&d&lBộ sưu tập hiệu ứng",
                "&7Đường kiếm: &f" + slash + " &7đã mở  ·  Kết liễu: &f" + fin + " &7đã mở",
                "&7Chọn kiểu đang dùng, xem thử.", "", "&8Lệnh: /asw fx"));
        inventory.setItem(14, item(Material.COMPARATOR, "&e&lCài đặt hiệu ứng",
                "&7Chất lượng Thấp → Cực cao, bật/tắt", "&7hiệu ứng boss và người khác.", "", "&8Lệnh: /asw quality"));
        inventory.setItem(16, item(Material.WITHER_SKELETON_SKULL, "&c&lSổ tay boss",
                "&7Boss đã gặp và phần thưởng.", "", "&8Lệnh: /asw bestiary"));
        inventory.setItem(20, item(Material.BOOK, "&a&lHướng dẫn", "&7Xem danh sách lệnh trong chat.", "", "&8Lệnh: /asw help"));
        inventory.setItem(22, item(Material.BARRIER, "&c&lĐóng"));
        if (player.hasPermission("asw.admin")) {
            inventory.setItem(24, item(Material.COMMAND_BLOCK, "&6&lQuản trị", "&7Skill, boss, đồ rơi, sách, hiệu ứng.", "", "&8Lệnh: /asw admin"));
        }
    }

    public void click(InventoryClickEvent e) {
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        switch (e.getSlot()) {
            case 10 -> {
                if (plugin.weapons().isWeapon(player.getInventory().getItemInMainHand())) {
                    new SkillMenu(plugin, player).open();
                } else {
                    player.closeInventory();
                    plugin.messages().send(player, "gui.no-weapon");
                }
            }
            case 12 -> new FxMenu(plugin, player).open();
            case 14 -> new QualityMenu(plugin, player).open();
            case 16 -> new BestiaryMenu(plugin, player).open();
            case 20 -> {
                player.closeInventory();
                player.performCommand("asw help");
            }
            case 22 -> player.closeInventory();
            case 24 -> {
                if (player.hasPermission("asw.admin")) {
                    new AdminMenu(plugin, player).open();
                }
            }
            default -> {
                return;
            }
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.4f);
    }
}
