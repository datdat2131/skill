package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.vfx.CombatVfx;
import com.astrax.skillweapon.vfx.SlashStyle;
import com.astrax.skillweapon.vfx.VfxConfig;
import com.astrax.skillweapon.vfx.VfxElement;
import com.astrax.skillweapon.vfx.VfxPrefs;
import com.astrax.skillweapon.vfx.VfxQuality;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Menu rieng cua Combat VFX: nguoi choi chinh hieu ung chem cua minh; admin chinh cau hinh may chu. */
public final class VfxMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final int[] STYLE_SLOTS = {18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29};
    private static final int[] ADMIN_STYLE_SLOTS = {36, 37, 38, 39, 40, 41, 42, 43, 44, 26, 34, 35};
    private static final int AUTO_STYLE_SLOT = 35;
    private static final int[] ELEMENT_SLOTS = {37, 38, 39, 40, 41, 42, 43};

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private Inventory inventory;
    private boolean admin;

    public VfxMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private CombatVfx vfx() {
        return plugin.vfx();
    }

    private VfxConfig cfg() {
        return plugin.vfx().config();
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 54, LEGACY.deserialize(Text.color(admin
                ? "&b&lVFX &f» &7Quản trị máy chủ" : "&b&lAstrax &f» &7Hiệu ứng chém")));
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

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v);
    }

    private void frame() {
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45) {
                inventory.setItem(i, item(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, " ", false));
            }
        }
    }

    private void render() {
        inventory.clear();
        frame();
        if (admin) {
            renderAdmin();
        } else {
            renderPlayer();
        }
    }

    // ------------------------------------------------------------------ nguoi choi

    private void renderPlayer() {
        VfxPrefs.Settings st = vfx().prefs().get(player.getUniqueId());
        VfxQuality server = cfg().serverQuality();
        inventory.setItem(4, item(Material.DIAMOND_SWORD, "&b&lHiệu ứng chém", false,
                "&7Đường chém 3D bằng Display Entity,", "&7bám theo hướng vung kiếm của bạn.",
                "&7Hệ thống chung: " + onOff(cfg().enabled())));
        inventory.setItem(10, item(st.slash ? Material.LIME_DYE : Material.GRAY_DYE, "&bĐường chém &7(Slash Trail)", false,
                "&7Trạng thái: " + onOff(st.slash), "&7Máy chủ: " + onOff(cfg().flag("slash-trail.enabled", true)), "&eBấm để đổi"));
        inventory.setItem(11, item(st.impact ? Material.LIME_DYE : Material.GRAY_DYE, "&bVa chạm &7(Hit Impact)", false,
                "&7Trạng thái: " + onOff(st.impact), "&7Máy chủ: " + onOff(cfg().flag("hit-impact.enabled", true)), "&eBấm để đổi"));
        inventory.setItem(12, item(st.crit ? Material.LIME_DYE : Material.GRAY_DYE, "&bChí mạng &7(Critical VFX)", false,
                "&7Trạng thái: " + onOff(st.crit), "&7Máy chủ: " + onOff(cfg().flag("critical.enabled", true)), "&eBấm để đổi"));
        inventory.setItem(13, item(st.combo ? Material.LIME_DYE : Material.GRAY_DYE, "&bChuỗi đòn &7(Combo VFX)", false,
                "&7Trạng thái: " + onOff(st.combo), "&7Máy chủ: " + onOff(cfg().flag("combo.enabled", true)), "&eBấm để đổi"));
        inventory.setItem(14, item(st.elemental ? Material.LIME_DYE : Material.GRAY_DYE, "&bNguyên tố &7(Elemental VFX)", false,
                "&7Trạng thái: " + onOff(st.elemental), "&7Máy chủ: " + onOff(cfg().flag("elemental.enabled", true)), "&eBấm để đổi"));
        VfxQuality eff = st.quality == null ? server : VfxQuality.min(st.quality, server);
        inventory.setItem(16, item(Material.COMPARATOR, "&bChất lượng: &f" + eff.label(), false,
                "&7Tối đa của máy chủ: &f" + server.label(),
                "&7Thấp hơn = ít vật thể, mượt hơn trên máy yếu.", "&eBấm để đổi (Thấp → Trung bình → Cao → Cực cao)"));

        List<SlashStyle> styles = cfg().enabledStyles();
        String cur = st.style == null ? "AUTO" : st.style;
        for (int i = 0; i < STYLE_SLOTS.length && i < SlashStyle.values().length; i++) {
            SlashStyle sty = SlashStyle.values()[i];
            if (!styles.contains(sty)) {
                continue;
            }
            boolean sel = sty.name().equalsIgnoreCase(cur);
            inventory.setItem(STYLE_SLOTS[i], item(sty.icon(), (sel ? "&a✔ " : "&f") + sty.title(), sel,
                    "&7" + sty.subtitle(), sty.fixedPalette() ? "&dBảng màu riêng" : "&7Màu theo nguyên tố",
                    "&eTrái: chọn   &ePhải: xem thử"));
        }
        inventory.setItem(AUTO_STYLE_SLOT, item(Material.NETHER_STAR, (cur.equalsIgnoreCase("AUTO") ? "&a✔ " : "&f") + "TỰ ĐỘNG", cur.equalsIgnoreCase("AUTO"),
                "&7Đổi kiểu chém theo combo:", "&7Nguyệt Trảm → Huyễn Ảnh → Thập Tự,", "&7đòn thứ " + cfg().integer("combo.finisher-every", 4) + " ra Thần Phạt Kích.",
                "&eBấm để chọn"));
        String curEl = st.element == null ? "AUTO" : st.element;
        inventory.setItem(36, item(Material.COMPASS, (curEl.equalsIgnoreCase("AUTO") ? "&a✔ " : "&f") + "NGUYÊN TỐ TỰ ĐỘNG", curEl.equalsIgnoreCase("AUTO"),
                "&7Theo kỹ năng ép trên vũ khí,", "&7nếu không có thì theo chất liệu vũ khí.", "&eBấm để chọn"));
        List<VfxElement> els = cfg().selectable();
        for (int i = 0; i < ELEMENT_SLOTS.length && i < els.size(); i++) {
            VfxElement e = els.get(i);
            boolean sel = e.id().equalsIgnoreCase(curEl);
            inventory.setItem(ELEMENT_SLOTS[i], item(e.icon(), (sel ? "&a✔ " : "") + e.name(), sel,
                    "&7Hoạt ảnh: &f" + (e.motif().isBlank() ? "—" : e.motif()), "&eBấm để chọn"));
        }
        inventory.setItem(47, item(Material.BLAZE_ROD, "&6Xem thử", false, "&7Vung thử kiểu và nguyên tố đang chọn", "&7ngay trước mặt bạn."));
        inventory.setItem(49, item(Material.BARRIER, "&cĐóng", false));
        inventory.setItem(45, item(Material.OAK_DOOR, "&7« Menu chính", false));
        if (player.hasPermission("asw.admin")) {
            inventory.setItem(51, item(Material.COMMAND_BLOCK, "&dQuản trị máy chủ", false, "&7Bật/tắt từng hệ thống, giới hạn, kiểu chém."));
        }
    }

    // ------------------------------------------------------------------ admin

    private void toggle(String path, boolean def) {
        plugin.overrides().set("vfx", "global", path, !cfg().flag(path, def));
        cfg().reload();
        render();
    }

    private void adjust(String path, double def, double delta, double min, double max, boolean whole) {
        double nv = Math.round((cfg().num(path, def) + delta) * 100.0) / 100.0;
        nv = Math.max(min, Math.min(max, nv));
        plugin.overrides().set("vfx", "global", path, whole ? (Object) (int) nv : (Object) nv);
        cfg().reload();
        render();
    }

    private ItemStack adminToggle(String path, boolean def, String name, String desc) {
        boolean v = cfg().flag(path, def);
        return item(v ? Material.LIME_DYE : Material.GRAY_DYE, name, false, "&7" + desc, "&7Hiện tại: " + onOff(v), "&eBấm để đổi");
    }

    private ItemStack adminNum(Material m, String name, String path, double def, String step) {
        return item(m, name, false, "&7Hiện tại: &f" + fmt(cfg().num(path, def)), "&eTrái +" + step + "   Phải −" + step);
    }

    private void renderAdmin() {
        inventory.setItem(4, item(Material.COMMAND_BLOCK, "&d&lQuản trị Combat VFX", false,
                "&7Lưu vào &fgui-overrides.yml &7(mục vfx.global),", "&7áp dụng ngay cho mọi người chơi."));
        inventory.setItem(9, adminToggle("enabled", true, "&bBật toàn bộ hệ thống", "Công tắc tổng"));
        inventory.setItem(10, adminToggle("slash-trail.enabled", true, "&bĐường chém", "Slash Trail"));
        inventory.setItem(11, adminToggle("hit-impact.enabled", true, "&bVa chạm", "Hit Impact"));
        inventory.setItem(12, adminToggle("critical.enabled", true, "&bChí mạng", "Critical VFX"));
        inventory.setItem(13, adminToggle("combo.enabled", true, "&bChuỗi đòn", "Combo VFX"));
        inventory.setItem(14, adminToggle("elemental.enabled", true, "&bNguyên tố", "Elemental VFX"));
        inventory.setItem(16, item(Material.COMPARATOR, "&bChất lượng tối đa: &f" + cfg().serverQuality().label(), false,
                "&7Người chơi không chọn cao hơn mức này.", "&eTrái: tăng   Phải: giảm"));
        inventory.setItem(18, adminToggle("auto-quality.enabled", true, "&bTự hạ chất lượng khi TPS thấp", "Bảo vệ máy chủ"));
        inventory.setItem(19, adminNum(Material.CLOCK, "&bNgưỡng TPS", "auto-quality.tps-below", 18.0, "1"));
        inventory.setItem(20, adminNum(Material.CHEST, "&bVết chém/va chạm đồng thời mỗi người", "limits.max-active-per-player", 3, "1"));
        inventory.setItem(21, adminNum(Material.HOPPER, "&bBỏ qua khi tổng Display vượt", "limits.skip-above-total-displays", 650, "50"));
        inventory.setItem(22, adminNum(Material.ARROW, "&bBán kính vết chém", "slash-trail.length", 2.7, "0.1"));
        inventory.setItem(23, adminNum(Material.SLIME_BLOCK, "&bNhân kích thước vết chém", "slash-trail.size-multiplier", 1.0, "0.1"));
        inventory.setItem(24, adminNum(Material.SLIME_BALL, "&bNhân kích thước va chạm", "hit-impact.size-multiplier", 1.0, "0.1"));
        inventory.setItem(25, adminToggle("slash-trail.ignore-block-swing", true, "&bBỏ qua khi đập khối", "Không vẽ khi đang đào"));
        inventory.setItem(27, adminNum(Material.REPEATER, "&bĐòn kết thúc mỗi N đòn", "combo.finisher-every", 4, "1"));
        inventory.setItem(28, adminNum(Material.CLOCK, "&bCửa sổ combo (tick)", "combo.window-ticks", 28, "4"));
        inventory.setItem(29, adminToggle("critical.text", true, "&bChữ chí mạng", "Hiện CRIT + sát thương"));
        inventory.setItem(30, adminToggle("combo.text", true, "&bChữ combo", "Hiện COMBO ×N"));
        inventory.setItem(31, adminToggle("hit-impact.sound", true, "&bÂm thanh va chạm", "Âm khi trúng"));
        inventory.setItem(32, adminNum(Material.SUGAR, "&bTỉ lệ chí mạng hình ảnh thêm (%)", "critical.extra-chance-percent", 0, "5"));
        inventory.setItem(33, adminNum(Material.EXPERIENCE_BOTTLE, "&bTăng kích thước mỗi combo", "combo.size-per-combo", 0.06, "0.01"));
        SlashStyle[] all = SlashStyle.values();
        for (int i = 0; i < all.length && i < ADMIN_STYLE_SLOTS.length; i++) {
            boolean on = cfg().styleEnabled(all[i]);
            inventory.setItem(ADMIN_STYLE_SLOTS[i], item(all[i].icon(), (on ? "&a" : "&c") + all[i].title(), on, "&7Hiện tại: " + onOff(on), "&eBấm để bật/tắt"));
        }
        inventory.setItem(45, item(Material.OAK_DOOR, "&7Quay lại", false));
        inventory.setItem(49, item(Material.BARRIER, "&cĐóng", false));
        inventory.setItem(53, item(Material.TNT, "&cKhôi phục mặc định", false, "&7Xóa mọi chỉnh sửa VFX của GUI", "&eShift+bấm để xác nhận"));
    }

    // ------------------------------------------------------------------ xu ly bam

    public void click(InventoryClickEvent e) {
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        int slot = e.getSlot();
        ClickType ct = e.getClick();
        if (admin) {
            clickAdmin(slot, ct);
        } else {
            clickPlayer(slot, ct);
        }
    }

    private void clickPlayer(int slot, ClickType ct) {
        VfxPrefs.Settings st = vfx().prefs().get(player.getUniqueId());
        boolean changed = true;
        switch (slot) {
            case 10 -> st.slash = !st.slash;
            case 11 -> st.impact = !st.impact;
            case 12 -> st.crit = !st.crit;
            case 13 -> st.combo = !st.combo;
            case 14 -> st.elemental = !st.elemental;
            case 16 -> {
                VfxQuality server = cfg().serverQuality();
                VfxQuality cur = st.quality == null ? server : VfxQuality.min(st.quality, server);
                VfxQuality next = cur.next();
                if (next.ordinal() > server.ordinal()) {
                    next = VfxQuality.LOW;
                }
                st.quality = next;
            }
            case AUTO_STYLE_SLOT -> st.style = "AUTO";
            case 36 -> st.element = "AUTO";
            case 47 -> {
                changed = false;
                preview(st.style);
                return;
            }
            case 49 -> {
                player.closeInventory();
                return;
            }
            case 45 -> {
                if (admin && player.hasPermission("asw.admin")) {
                    new AdminMenu(plugin, player).open();
                } else {
                    new HubMenu(plugin, player).open();
                }
                return;
            }
            case 51 -> {
                if (player.hasPermission("asw.admin")) {
                    admin = true;
                    open();
                }
                return;
            }
            default -> {
                changed = false;
                for (int i = 0; i < STYLE_SLOTS.length && i < SlashStyle.values().length; i++) {
                    if (STYLE_SLOTS[i] == slot && cfg().styleEnabled(SlashStyle.values()[i])) {
                        if (ct.isRightClick()) {
                            preview(SlashStyle.values()[i].name());
                            return;
                        }
                        if (!plugin.effectBooks().owns(player, com.astrax.skillweapon.weapon.EffectBooks.Kind.SLASH,
                                SlashStyle.values()[i].name())) {
                            player.sendMessage(Text.color("&b[Astrax] &cChưa mở khóa đường kiếm này. Dùng sách để mở khóa (&b/asw fx&c)."));
                            return;
                        }
                        st.style = SlashStyle.values()[i].name();
                        changed = true;
                    }
                }
                List<VfxElement> els = cfg().selectable();
                for (int i = 0; i < ELEMENT_SLOTS.length && i < els.size(); i++) {
                    if (ELEMENT_SLOTS[i] == slot) {
                        st.element = els.get(i).id();
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            vfx().prefs().markDirty();
            render();
        }
    }

    private void preview(String styleName) {
        VfxPrefs.Settings st = vfx().prefs().get(player.getUniqueId());
        SlashStyle sty = SlashStyle.parse(styleName);
        final SlashStyle use = sty == null ? SlashStyle.CRESCENT : sty;
        final String el = st.element;
        player.closeInventory();
        Bukkit.getScheduler().runTaskLater(plugin, () -> vfx().preview(player, use, el), 4L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> vfx().preview(player, use, el), 24L);
    }

    private void clickAdmin(int slot, ClickType ct) {
        boolean up = !ct.isRightClick();
        switch (slot) {
            case 9 -> toggle("enabled", true);
            case 10 -> toggle("slash-trail.enabled", true);
            case 11 -> toggle("hit-impact.enabled", true);
            case 12 -> toggle("critical.enabled", true);
            case 13 -> toggle("combo.enabled", true);
            case 14 -> toggle("elemental.enabled", true);
            case 16 -> {
                VfxQuality cur = cfg().serverQuality();
                VfxQuality[] v = VfxQuality.values();
                VfxQuality nq = v[Math.max(0, Math.min(v.length - 1, cur.ordinal() + (up ? 1 : -1)))];
                plugin.overrides().set("vfx", "global", "quality", nq.name());
                cfg().reload();
                render();
            }
            case 18 -> toggle("auto-quality.enabled", true);
            case 19 -> adjust("auto-quality.tps-below", 18.0, up ? 1 : -1, 5, 20, false);
            case 20 -> adjust("limits.max-active-per-player", 3, up ? 1 : -1, 1, 12, true);
            case 21 -> adjust("limits.skip-above-total-displays", 650, up ? 50 : -50, 100, 5000, true);
            case 22 -> adjust("slash-trail.length", 2.7, up ? 0.1 : -0.1, 1.0, 8.0, false);
            case 23 -> adjust("slash-trail.size-multiplier", 1.0, up ? 0.1 : -0.1, 0.3, 3.0, false);
            case 24 -> adjust("hit-impact.size-multiplier", 1.0, up ? 0.1 : -0.1, 0.3, 3.0, false);
            case 25 -> toggle("slash-trail.ignore-block-swing", true);
            case 27 -> adjust("combo.finisher-every", 4, up ? 1 : -1, 0, 20, true);
            case 28 -> adjust("combo.window-ticks", 28, up ? 4 : -4, 8, 200, true);
            case 29 -> toggle("critical.text", true);
            case 30 -> toggle("combo.text", true);
            case 31 -> toggle("hit-impact.sound", true);
            case 32 -> adjust("critical.extra-chance-percent", 0, up ? 5 : -5, 0, 100, false);
            case 33 -> adjust("combo.size-per-combo", 0.06, up ? 0.01 : -0.01, 0, 0.3, false);
            case 45 -> {
                admin = false;
                open();
            }
            case 49 -> player.closeInventory();
            case 53 -> {
                if (ct.isShiftClick()) {
                    plugin.overrides().clear("vfx", "global");
                    cfg().reload();
                    render();
                }
            }
            default -> {
                SlashStyle[] all = SlashStyle.values();
                for (int i = 0; i < all.length && i < ADMIN_STYLE_SLOTS.length; i++) {
                    if (ADMIN_STYLE_SLOTS[i] == slot) {
                        toggle("styles." + all[i].key() + ".enabled", true);
                        return;
                    }
                }
            }
        }
    }
}
