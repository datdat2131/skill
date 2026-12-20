package com.astrax.skillweapon.gui;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.vfx.SlashStyle;
import com.astrax.skillweapon.vfx.VfxPrefs;
import com.astrax.skillweapon.weapon.EffectBooks;
import com.astrax.skillweapon.weapon.EffectBooks.Kind;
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
import java.util.Locale;

/** Bo suu tap hieu ung: hien duong kiem / ket lieu da so huu (mo khoa bang sach) va chon kieu dang dung. */
public final class FxMenu implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};

    private final AstraxSkillWeapon plugin;
    private final Player player;
    private Inventory inventory;
    private Kind tab = Kind.SLASH;
    private int page;
    private boolean previewMode;

    public FxMenu(AstraxSkillWeapon plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    public FxMenu(AstraxSkillWeapon plugin, Player player, Kind startTab) {
        this(plugin, player);
        this.tab = startTab;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        inventory = Bukkit.createInventory(this, 54, LEGACY.deserialize(Text.color("&b&lAstrax &f» &7Bộ sưu tập hiệu ứng")));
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

    private Material icon(Kind k, String id, int idx) {
        if (k == Kind.SLASH) {
            SlashStyle s = SlashStyle.parse(id);
            return s == null ? Material.IRON_SWORD : s.icon();
        }
        Material[] icons = {Material.IRON_SWORD, Material.DRAGON_HEAD, Material.ELYTRA, Material.AMETHYST_CLUSTER, Material.MAGMA_BLOCK,
                Material.WIND_CHARGE, Material.LIGHTNING_ROD, Material.REDSTONE_BLOCK, Material.WHITE_WOOL, Material.OBSIDIAN,
                Material.GOLD_BLOCK, Material.BLUE_ICE, Material.DIAMOND_SWORD, Material.BLAZE_POWDER, Material.AMETHYST_BLOCK,
                Material.BLACK_CONCRETE};
        return icons[Math.floorMod(idx, icons.length)];
    }

    private String current(VfxPrefs.Settings st) {
        String v = tab == Kind.SLASH ? st.style : st.killStyle;
        return v == null ? "AUTO" : v.toUpperCase(Locale.ROOT);
    }

    private void render() {
        inventory.clear();
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45) {
                inventory.setItem(i, item(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, " ", false));
            }
        }
        VfxPrefs.Settings st = plugin.vfx().prefs().get(player.getUniqueId());
        EffectBooks eb = plugin.effectBooks();
        inventory.setItem(2, item(Material.DIAMOND_SWORD, "&d&lĐường kiếm" + (tab == Kind.SLASH ? " &a✔" : ""), tab == Kind.SLASH,
                "&7Sở hữu: &f" + eb.owned(player, Kind.SLASH).size() + "&7/&f" + EffectBooks.styles(Kind.SLASH).size()));
        inventory.setItem(6, item(Material.WITHER_ROSE, "&c&lKết liễu" + (tab == Kind.FINISHER ? " &a✔" : ""), tab == Kind.FINISHER,
                "&7Sở hữu: &f" + eb.owned(player, Kind.FINISHER).size() + "&7/&f" + EffectBooks.styles(Kind.FINISHER).size()));
        inventory.setItem(4, item(Material.ENCHANTED_BOOK, "&b&lBộ sưu tập", false,
                "&7Dùng &fSách " + (tab == Kind.SLASH ? "Đường Kiếm" : "Kết Liễu") + " &7(chuột phải) để mở khóa.",
                "&7Mở khóa là vĩnh viễn cho tài khoản của bạn."));
        String cur = current(st);
        inventory.setItem(18, item(Material.NETHER_STAR, "&bTự động", cur.equals("AUTO"),
                "&7Xoay vòng các kiểu bạn đã mở khóa.", cur.equals("AUTO") ? "&a✔ Đang dùng" : "&eBấm để chọn"));
        List<String> all = EffectBooks.styles(tab);
        for (int k = 0; k < SLOTS.length && k < all.size(); k++) {
            int idx = page * SLOTS.length + k;
            if (idx >= all.size()) {
                break;
            }
            String id = all.get(idx);
            boolean own = eb.owns(player, tab, id);
            boolean sel = cur.equals(id);
            boolean mythic = tab == Kind.SLASH ? (SlashStyle.parse(id) != null && !SlashStyle.parse(id).tier().isEmpty())
                    : com.astrax.skillweapon.effect.FinisherManager.isMythic(id);
            String name = (mythic ? "&6&l✦ " : "") + eb.styleName(tab, id) + (mythic ? " &6&l[MYTHIC]" : "");
            if (own) {
                inventory.setItem(SLOTS[k], item(icon(tab, id, idx), "&a" + name, sel,
                        sel ? "&a✔ Đang dùng" : "&eBấm để chọn dùng"));
            } else {
                inventory.setItem(SLOTS[k], item(Material.GRAY_DYE, "&8" + name + " &c🔒", false,
                        "&cChưa mở khóa", "&7Dùng sách để mở khóa.", "&7Bật chế độ xem thử để xem trước."));
            }
        }
        int pages = Math.max(1, (all.size() + SLOTS.length - 1) / SLOTS.length);
        if (page > 0) {
            inventory.setItem(45, item(Material.ARROW, "&fTrang trước", false));
        }
        if (page < pages - 1) {
            inventory.setItem(53, item(Material.ARROW, "&fTrang sau", false));
        }
        inventory.setItem(47, item(Material.OAK_DOOR, "&7« Menu chính", false));
        inventory.setItem(51, item(previewMode ? Material.LIME_DYE : Material.ENDER_EYE,
                previewMode ? "&a&lXem thử: BẬT" : "&b&lXem thử: TẮT", previewMode,
                previewMode ? "&7Bấm vào kiểu bất kỳ để xem ngay." : "&7Bật rồi bấm vào kiểu để xem trước.",
                "&7Kể cả kiểu chưa mở khóa."));
        inventory.setItem(49, item(Material.BARRIER, "&c&lĐóng", false));
    }

    public void click(InventoryClickEvent e) {
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }
        int slot = e.getSlot();
        boolean right = previewMode;
        VfxPrefs.Settings st = plugin.vfx().prefs().get(player.getUniqueId());
        if (slot == 49) {
            player.closeInventory();
            return;
        }
        if (slot == 47) {
            new HubMenu(plugin, player).open();
            return;
        }
        if (slot == 51) {
            previewMode = !previewMode;
            render();
            return;
        }
        if (slot == 2 || slot == 6) {
            tab = slot == 2 ? Kind.SLASH : Kind.FINISHER;
            page = 0;
        } else if (slot == 45) {
            page = Math.max(0, page - 1);
        } else if (slot == 53) {
            page++;
        } else if (slot == 18) {
            set(st, "AUTO");
        } else {
            for (int k = 0; k < SLOTS.length; k++) {
                int idx = page * SLOTS.length + k;
                List<String> all = EffectBooks.styles(tab);
                if (SLOTS[k] != slot || idx >= all.size()) {
                    continue;
                }
                String id = all.get(idx);
                if (right) {
                    preview(id);
                    return;
                }
                if (!plugin.effectBooks().owns(player, tab, id)) {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                    return;
                }
                set(st, id);
            }
        }
        render();
    }

    private void set(VfxPrefs.Settings st, String id) {
        if (tab == Kind.SLASH) {
            st.style = id;
        } else {
            st.killStyle = id;
        }
        plugin.vfx().prefs().markDirty();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.4f);
    }

    private void preview(String id) {
        player.closeInventory();
        if (tab == Kind.SLASH) {
            SlashStyle s = SlashStyle.parse(id);
            if (s != null) {
                plugin.vfx().preview(player, s, "AUTO");
            }
        } else {
            org.bukkit.Location at = player.getLocation().add(player.getLocation().getDirection().setY(0).normalize().multiply(6));
            org.bukkit.entity.ArmorStand dummy = player.getWorld().spawn(at, org.bukkit.entity.ArmorStand.class, a -> {
                a.setInvisible(true);
                a.setMarker(true);
                a.setGravity(false);
                a.setSilent(true);
            });
            plugin.finisher().play(player, dummy, id, null, false);
            Bukkit.getScheduler().runTaskLater(plugin, dummy::remove, 5L);
        }
    }
}
