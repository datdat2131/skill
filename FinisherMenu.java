package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.FinisherManager;
import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.vfx.VfxPrefs;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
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

/** Menu rieng cua hieu ung ket lieu: nguoi choi chon kieu va xem thu; admin chinh cau hinh may chu. */
public final class FinisherMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final int[] STYLE_SLOTS = {19, 20, 21, 22, 23, 24, 28, 29, 30, 31, 32, 33, 37, 38, 39, 40};
    private static final Material[] ICONS = {
            Material.IRON_SWORD, Material.DRAGON_HEAD, Material.ELYTRA, Material.AMETHYST_CLUSTER, Material.MAGMA_BLOCK,
            Material.WIND_CHARGE, Material.LIGHTNING_ROD, Material.REDSTONE_BLOCK, Material.WHITE_WOOL,
            Material.OBSIDIAN, Material.GOLD_BLOCK, Material.BLUE_ICE,
            Material.DIAMOND_SWORD, Material.BLAZE_POWDER, Material.AMETHYST_BLOCK, Material.BLACK_CONCRETE};

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private Inventory inventory;
    private boolean admin;

    public FinisherMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Mo thang che do quan tri (cau hinh may chu). */
    public void openAdmin() {
        admin = true;
        open();
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 54, LEGACY.deserialize(Text.color(admin
                ? "&4&lKết liễu &f» &7Quản trị máy chủ" : "&4&lAstrax &f» &7Hiệu ứng kết liễu")));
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

    private String styleName(String id) {
        if (id.equals("AUTO")) {
            return "Tự động";
        }
        if (id.equals("RANDOM")) {
            return "Ngẫu nhiên";
        }
        if (id.equals("SKILL")) {
            return "Theo kỹ năng";
        }
        return plugin.messages().get("finisher.styles." + id);
    }

    private boolean cfgOn(String path) {
        return plugin.getConfig().getBoolean(path, true);
    }

    private void render() {
        inventory.clear();
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45) {
                inventory.setItem(i, item(i % 2 == 0 ? Material.RED_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, " ", false));
            }
        }
        if (admin) {
            renderAdmin();
        } else {
            renderPlayer();
        }
        inventory.setItem(49, item(Material.BARRIER, "&c&lĐóng", false));
        inventory.setItem(51, item(Material.ENCHANTED_BOOK, "&b&lBộ sưu tập đầy đủ", false,
                "&7Xem toàn bộ " + FinisherManager.STYLES.length + " kiểu kết liễu", "&eBấm để mở /asw fx"));
        if (player.hasPermission("asw.admin")) {
            inventory.setItem(53, item(admin ? Material.PLAYER_HEAD : Material.COMMAND_BLOCK,
                    admin ? "&bChế độ người chơi" : "&6Chế độ quản trị", false, "&eBấm để chuyển"));
        }
    }

    private void renderPlayer() {
        VfxPrefs.Settings st = plugin.vfx().prefs().get(player.getUniqueId());
        String cur = st.killStyle == null ? "AUTO" : st.killStyle.toUpperCase(Locale.ROOT);
        inventory.setItem(4, item(Material.WITHER_SKELETON_SKULL, "&4&lHiệu ứng kết liễu", false,
                "&7Phát khi bạn hạ gục mục tiêu.", "&7Hệ thống chung: " + onOff(cfgOn("finisher.enabled"))));
        inventory.setItem(10, item(st.kill ? Material.LIME_DYE : Material.GRAY_DYE, "&cKết liễu của tôi", false,
                "&7Trạng thái: " + onOff(st.kill), "&eBấm để đổi"));
        inventory.setItem(11, item(Material.NETHER_STAR, "&bTự động", cur.equals("AUTO"),
                "&7Theo cấu hình máy chủ / kỹ năng.", cur.equals("AUTO") ? "&a✔ Đang chọn" : "&eBấm để chọn"));
        inventory.setItem(12, item(Material.ENDER_EYE, "&dNgẫu nhiên", cur.equals("RANDOM"),
                "&7Mỗi lần một kiểu khác.", cur.equals("RANDOM") ? "&a✔ Đang chọn" : "&eBấm để chọn"));
        String[] styles = FinisherManager.STYLES;
        for (int i = 0; i < styles.length && i < STYLE_SLOTS.length; i++) {
            boolean on = plugin.finisher().enabledStyles().contains(styles[i]);
            boolean sel = cur.equals(styles[i]);
            inventory.setItem(STYLE_SLOTS[i], item(on ? ICONS[i] : Material.GRAY_DYE, "&f" + styleName(styles[i]), sel,
                    on ? (sel ? "&a✔ Đang chọn" : "&eTrái: chọn") : "&cMáy chủ đã tắt kiểu này",
                    "&eShift / Phải: xem thử"));
        }
        inventory.setItem(47, item(Material.SPYGLASS, "&bXem thử", false,
                "&7Phát kiểu đang chọn trước mặt bạn."));
    }

    private void renderAdmin() {
        inventory.setItem(4, item(Material.COMMAND_BLOCK, "&6&lQuản trị kết liễu", false, "&7Lưu vào gui-overrides.yml."));
        inventory.setItem(47, item(Material.OAK_DOOR, "&7« Quay lại quản trị", false));
        inventory.setItem(10, item(cfgOn("finisher.enabled") ? Material.LIME_DYE : Material.GRAY_DYE, "&cBật hệ thống", false,
                "&7Trạng thái: " + onOff(cfgOn("finisher.enabled")), "&eBấm để đổi"));
        inventory.setItem(11, item(plugin.getConfig().getBoolean("finisher.players-only", true) ? Material.LIME_DYE : Material.GRAY_DYE,
                "&cChỉ khi nạn nhân là người chơi", false,
                "&7Trạng thái: " + onOff(plugin.getConfig().getBoolean("finisher.players-only", true)), "&eBấm để đổi"));
        inventory.setItem(12, item(plugin.getConfig().getBoolean("finisher.melee-kills", false) ? Material.LIME_DYE : Material.GRAY_DYE,
                "&cCả đòn đánh thường", false,
                "&7Trạng thái: " + onOff(plugin.getConfig().getBoolean("finisher.melee-kills", false)), "&eBấm để đổi"));
        inventory.setItem(13, item(Material.BELL, "&bBán kính thông báo: &f" + (int) plugin.getConfig().getDouble("finisher.announce-radius", 48),
                false, "&eTrái: +8   Phải: -8 &7(0 = tắt)"));
        inventory.setItem(14, item(Material.AMETHYST_SHARD, "&bKích thước: &f" + String.format(Locale.ROOT, "%.1f",
                plugin.getConfig().getDouble("finisher.scale", 1.0)), false, "&eTrái: +0.1   Phải: -0.1"));
        inventory.setItem(15, item(Material.COMPARATOR, "&bKiểu mặc định: &f" + styleName(
                plugin.getConfig().getString("finisher.style", "SKILL").toUpperCase(Locale.ROOT)), false,
                "&eBấm để đổi vòng tròn", "&7Theo kỹ năng → Ngẫu nhiên → từng kiểu"));
        String[] styles = FinisherManager.STYLES;
        for (int i = 0; i < styles.length && i < STYLE_SLOTS.length; i++) {
            boolean on = cfgOn("finisher.styles-enabled." + styles[i]);
            inventory.setItem(STYLE_SLOTS[i], item(on ? ICONS[i] : Material.GRAY_DYE, "&f" + styleName(styles[i]), on,
                    "&7Cho phép: " + onOff(on), "&eTrái: bật/tắt   Phải: xem thử"));
        }
    }

    private void setCfg(String path, Object value) {
        plugin.overrides().set("config", "finisher", path, value);
        plugin.getConfig().set("finisher." + path, value);
    }

    public void click(InventoryClickEvent e) {
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        int slot = e.getSlot();
        if (admin && slot == 47) {
            new AdminMenu(plugin, player).open();
            return;
        }
        ClickType ct = e.getClick();
        boolean right = ct.isRightClick() || ct.isShiftClick();
        if (slot == 49) {
            player.closeInventory();
            return;
        }
        if (slot == 51) {
            new FxMenu(plugin, player).open();
            return;
        }
        if (slot == 53 && player.hasPermission("asw.admin")) {
            admin = !admin;
            open();
            return;
        }
        int styleIdx = -1;
        for (int i = 0; i < STYLE_SLOTS.length && i < FinisherManager.STYLES.length; i++) {
            if (STYLE_SLOTS[i] == slot) {
                styleIdx = i;
            }
        }
        if (admin) {
            if (!player.hasPermission("asw.admin")) {
                return;
            }
            clickAdmin(slot, ct, styleIdx);
        } else {
            clickPlayer(slot, right, styleIdx);
        }
        render();
    }

    private void clickPlayer(int slot, boolean right, int styleIdx) {
        VfxPrefs.Settings st = plugin.vfx().prefs().get(player.getUniqueId());
        if (slot == 10) {
            st.kill = !st.kill;
        } else if (slot == 11) {
            st.killStyle = "AUTO";
        } else if (slot == 12) {
            st.killStyle = "RANDOM";
        } else if (slot == 47) {
            preview(st.killStyle);
            return;
        } else if (styleIdx >= 0) {
            String id = FinisherManager.STYLES[styleIdx];
            if (right) {
                preview(id);
                return;
            }
            if (!plugin.finisher().enabledStyles().contains(id)) {
                return;
            }
            if (!plugin.effectBooks().owns(player, com.astrax.skillweapon.weapon.EffectBooks.Kind.FINISHER, id)) {
                player.sendMessage(Text.color("&b[Astrax] &cChưa mở khóa kiểu kết liễu này. Dùng sách để mở khóa (&b/asw fx&c)."));
                return;
            }
            st.killStyle = id;
        } else {
            return;
        }
        plugin.vfx().prefs().markDirty();
    }

    private void clickAdmin(int slot, ClickType ct, int styleIdx) {
        boolean right = ct.isRightClick();
        switch (slot) {
            case 10 -> setCfg("enabled", !cfgOn("finisher.enabled"));
            case 11 -> setCfg("players-only", !plugin.getConfig().getBoolean("finisher.players-only", true));
            case 12 -> setCfg("melee-kills", !plugin.getConfig().getBoolean("finisher.melee-kills", false));
            case 13 -> setCfg("announce-radius", Math.max(0, Math.min(256,
                    (int) plugin.getConfig().getDouble("finisher.announce-radius", 48) + (right ? -8 : 8))));
            case 14 -> setCfg("scale", Math.max(0.3, Math.min(3.0, Math.round((plugin.getConfig().getDouble("finisher.scale", 1.0)
                    + (right ? -0.1 : 0.1)) * 10.0) / 10.0)));
            case 15 -> {
                List<String> cycle = new ArrayList<>(List.of("SKILL", "RANDOM"));
                cycle.addAll(List.of(FinisherManager.STYLES));
                int i = cycle.indexOf(plugin.getConfig().getString("finisher.style", "SKILL").toUpperCase(Locale.ROOT));
                setCfg("style", cycle.get((i + 1) % cycle.size()));
            }
            default -> {
                if (styleIdx >= 0) {
                    String id = FinisherManager.STYLES[styleIdx];
                    if (right) {
                        preview(id);
                    } else {
                        setCfg("styles-enabled." + id, !cfgOn("finisher.styles-enabled." + id));
                    }
                }
            }
        }
    }

    /** Phat thu hieu ung truoc mat nguoi choi, dung mot ArmorStand vô hinh lam nan nhan. */
    private void preview(String style) {
        player.closeInventory();
        Location at = player.getLocation().add(player.getLocation().getDirection().setY(0).normalize().multiply(6));
        at.setY(player.getLocation().getY());
        ArmorStand dummy = player.getWorld().spawn(at, ArmorStand.class, a -> {
            a.setInvisible(true);
            a.setMarker(true);
            a.setGravity(false);
            a.setSilent(true);
        });
        String use = style == null || style.equalsIgnoreCase("AUTO") ? "RANDOM" : style;
        plugin.finisher().play(player, dummy, use, null, false);
        Bukkit.getScheduler().runTaskLater(plugin, dummy::remove, 5L);
    }
}
