package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.vfx.VfxPrefs;
import com.astrax.skillweapon.vfx.VfxQuality;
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

/**
 * Menu danh cho thanh vien: chat luong hieu ung (Thap / Trung binh / Cao / Cuc cao) ap dung cho
 * ky nang, boss, ket lieu, duong kiem; cung cac nut bat/tat hieu ung.
 */
public final class QualityMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private Inventory inventory;

    public QualityMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 54, LEGACY.deserialize(Text.color("&b&lAstrax &f» &7Chất lượng hiệu ứng")));
        render();
        player.openInventory(inventory);
    }

    private static Component c(String s) {
        return LEGACY.deserialize(Text.color(s)).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack item(Material m, String name, boolean glow, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(c(name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) {
            l.add(c(s));
        }
        meta.lore(l);
        meta.addItemFlags(ItemFlag.values());
        if (glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        it.setItemMeta(meta);
        return it;
    }

    private static String onOff(boolean b) {
        return b ? "&aBẬT" : "&cTẮT";
    }

    private static Material toggle(boolean b) {
        return b ? Material.LIME_DYE : Material.GRAY_DYE;
    }

    private void render() {
        inventory.clear();
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45) {
                inventory.setItem(i, item(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, " ", false));
            }
        }
        VfxPrefs.Settings st = plugin.vfx().prefs().get(player.getUniqueId());
        VfxQuality server = plugin.vfx().config().serverQuality();
        VfxQuality eff = st.quality == null ? server : VfxQuality.min(st.quality, server);
        int pct = (int) Math.round(plugin.vfx().effectFactor(player) * 100);

        inventory.setItem(4, item(Material.AMETHYST_SHARD, "&b&lChất lượng hiệu ứng", false,
                "&7Áp dụng cho kỹ năng, boss, kết liễu, đường kiếm.",
                "&7Thấp hơn = ít vật thể, mượt hơn trên máy yếu."));
        inventory.setItem(11, item(Material.COMPARATOR, "&bChất lượng: &f" + eff.label(), true,
                "&7Mức hiện tại: &f" + eff.label() + " &8(số vật thể tối đa ~" + pct + "%)",
                "&7Tối đa của máy chủ: &f" + server.label(),
                "&7Thấp → Trung bình → Cao → Cực cao", "&eBấm để đổi"));
        inventory.setItem(13, item(toggle(!st.hideBossFx), "&cHiệu ứng của Boss", !st.hideBossFx,
                "&7Trạng thái: " + onOff(!st.hideBossFx), "&7Tắt để không thấy hiệu ứng boss (giảm giật).", "&eBấm để đổi"));
        inventory.setItem(15, item(toggle(!st.hideOthersFx), "&dHiệu ứng của người chơi khác", !st.hideOthersFx,
                "&7Trạng thái: " + onOff(!st.hideOthersFx), "&7Tắt để chỉ thấy hiệu ứng của bạn.", "&eBấm để đổi"));
        inventory.setItem(20, item(toggle(st.slash), "&dĐường kiếm", st.slash, "&7Trạng thái: " + onOff(st.slash), "&eBấm để đổi"));
        inventory.setItem(21, item(toggle(st.impact), "&bVa chạm", st.impact, "&7Trạng thái: " + onOff(st.impact), "&eBấm để đổi"));
        inventory.setItem(22, item(toggle(st.crit), "&6Chí mạng", st.crit, "&7Trạng thái: " + onOff(st.crit), "&eBấm để đổi"));
        inventory.setItem(23, item(toggle(st.combo), "&aChuỗi đòn", st.combo, "&7Trạng thái: " + onOff(st.combo), "&eBấm để đổi"));
        inventory.setItem(24, item(toggle(st.kill), "&4Kết liễu", st.kill, "&7Trạng thái: " + onOff(st.kill), "&eBấm để đổi"));
        inventory.setItem(38, item(Material.ENCHANTED_BOOK, "&b&lBộ sưu tập", false, "&7Đường kiếm & kết liễu đã mở khóa", "&eBấm để mở /asw fx"));
        inventory.setItem(40, item(Material.DIAMOND_SWORD, "&dMenu đường kiếm", false, "&7Va chạm, nguyên tố, màu sắc", "&eBấm để mở /asw vfx"));
        inventory.setItem(42, item(Material.WITHER_ROSE, "&4Menu kết liễu", false, "&7Chọn kiểu, xem thử", "&eBấm để mở /asw finisher"));
        inventory.setItem(49, item(Material.BARRIER, "&c&lĐóng", false));
    }

    public void click(InventoryClickEvent e) {
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        VfxPrefs.Settings st = plugin.vfx().prefs().get(player.getUniqueId());
        switch (e.getSlot()) {
            case 11 -> {
                VfxQuality server = plugin.vfx().config().serverQuality();
                VfxQuality cur = st.quality == null ? server : VfxQuality.min(st.quality, server);
                VfxQuality next = cur.next();
                if (next.ordinal() > server.ordinal()) {
                    next = VfxQuality.LOW;
                }
                st.quality = next;
            }
            case 13 -> st.hideBossFx = !st.hideBossFx;
            case 15 -> st.hideOthersFx = !st.hideOthersFx;
            case 20 -> st.slash = !st.slash;
            case 21 -> st.impact = !st.impact;
            case 22 -> st.crit = !st.crit;
            case 23 -> st.combo = !st.combo;
            case 24 -> st.kill = !st.kill;
            case 38 -> {
                new FxMenu(plugin, player).open();
                return;
            }
            case 40 -> {
                new VfxMenu(plugin, player).open();
                return;
            }
            case 42 -> {
                new FinisherMenu(plugin, player).open();
                return;
            }
            case 49 -> {
                player.closeInventory();
                return;
            }
            default -> {
                return;
            }
        }
        plugin.vfx().prefs().markDirty();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.4f);
        render();
    }
}
