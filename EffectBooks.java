package com.astrax.skillweapon.weapon;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.FinisherManager;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.vfx.SlashStyle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sach hieu ung: ep kieu ket lieu hoac duong chem len vu khi; Sach Huy Ep: tach vu khi ra lai
 * thanh vu khi tran + cac sach ban dau (ky nang va hieu ung).
 */
public final class EffectBooks implements Listener {

    public enum Kind { FINISHER, SLASH }

    public record FxBook(Kind kind, String style) {
    }

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final String SENTINEL = "​​";

    private final AstraxSkillWeapon plugin;
    private final NamespacedKey fxBookKey;
    private final NamespacedKey unbindKey;
    private final NamespacedKey finisherKey;
    private final NamespacedKey slashKey;

    public EffectBooks(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.fxBookKey = new NamespacedKey(plugin, "fx_book");
        this.unbindKey = new NamespacedKey(plugin, "unbind_book");
        this.finisherKey = new NamespacedKey(plugin, "fx_finisher");
        this.slashKey = new NamespacedKey(plugin, "fx_slash");
    }

    private static Component c(String s) {
        return LEGACY.deserialize(Text.color(s)).decoration(TextDecoration.ITALIC, false);
    }

    // ------------------------------------------------------------------ ten kieu

    public String styleName(Kind kind, String style) {
        if (kind == Kind.FINISHER) {
            return plugin.messages().get("finisher.styles." + style);
        }
        SlashStyle s = SlashStyle.parse(style);
        return s == null ? style : s.title();
    }

    public static List<String> styles(Kind kind) {
        List<String> out = new ArrayList<>();
        if (kind == Kind.FINISHER) {
            out.addAll(List.of(FinisherManager.STYLES));
        } else {
            for (SlashStyle s : SlashStyle.values()) {
                out.add(s.name());
            }
        }
        return out;
    }

    public static boolean validStyle(Kind kind, String style) {
        return styles(kind).contains(style.toUpperCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------ tao sach

    public ItemStack createFxBook(Kind kind, String style, int amount) {
        style = style.toUpperCase(Locale.ROOT);
        boolean fin = kind == Kind.FINISHER;
        ItemStack it = new ItemStack(Material.ENCHANTED_BOOK, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = it.getItemMeta();
        boolean mythic = fin ? FinisherManager.isMythic(style)
                : SlashStyle.parse(style) != null && !SlashStyle.parse(style).tier().isEmpty();
        meta.displayName(c((fin ? "&4&l❖ &fSách Kết Liễu &8» &f" : "&b&l❖ &fSách Đường Chém &8» &f")
                + (mythic ? "&6&l" : "") + styleName(kind, style) + (mythic ? " &6&l[MYTHIC]" : "")));
        List<Component> lore = new ArrayList<>();
        lore.add(c("&8&m                              "));
        if (mythic) {
            lore.add(c("&6&l✦ MYTHIC / DIVINE &7- hiệu ứng cực hiếm"));
        }
        lore.add(c(fin ? "&7Hiệu ứng khi hạ gục mục tiêu bằng vũ khí này." : "&7Đường chém 3D mỗi lần vung vũ khí này."));
        lore.add(c(""));
        lore.add(c("&#6FB7FF&l▶ &b&lChuột phải &fđể mở khóa vĩnh viễn"));
        lore.add(c("&fhiệu ứng này cho tài khoản của bạn."));
        lore.add(c("&7Sau đó chọn dùng trong &b/asw fx&7."));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.values());
        meta.getPersistentDataContainer().set(fxBookKey, PersistentDataType.STRING, kind.name() + ":" + style);
        it.setItemMeta(meta);
        return it;
    }

    public ItemStack createUnbindBook(int amount) {
        ItemStack it = new ItemStack(Material.ENCHANTED_BOOK, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = it.getItemMeta();
        meta.displayName(c("&c&l❖ &fSách Hủy Ép"));
        List<Component> lore = new ArrayList<>();
        lore.add(c("&8&m                              "));
        lore.add(c("&7Tách vũ khí ra như lúc chưa ép:"));
        lore.add(c("&8   ▪ &fVũ khí trở về trống"));
        lore.add(c("&8   ▪ &fMọi sách kỹ năng / hiệu ứng đã ép"));
        lore.add(c("&8     &fđược trả lại thành sách riêng"));
        lore.add(c(""));
        lore.add(c("&#6FB7FF&l▶ &fCầm sách bằng chuột, &b&lbấm vào vũ khí"));
        lore.add(c("&ftrong túi đồ để hủy ép."));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.values());
        meta.getPersistentDataContainer().set(unbindKey, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(meta);
        return it;
    }

    public FxBook readFxBook(ItemStack item) {
        if (item == null || item.getType() != Material.ENCHANTED_BOOK || !item.hasItemMeta()) {
            return null;
        }
        String raw = item.getItemMeta().getPersistentDataContainer().get(fxBookKey, PersistentDataType.STRING);
        if (raw == null) {
            return null;
        }
        int i = raw.indexOf(':');
        if (i <= 0) {
            return null;
        }
        try {
            return new FxBook(Kind.valueOf(raw.substring(0, i)), raw.substring(i + 1));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public boolean isUnbindBook(ItemStack item) {
        return item != null && item.getType() == Material.ENCHANTED_BOOK && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(unbindKey, PersistentDataType.BYTE);
    }

    // ------------------------------------------------------------------ so huu / mo khoa

    private static String own(Kind k, String style) {
        return k.name() + ":" + style.toUpperCase(Locale.ROOT);
    }

    /** Hieu ung cao cap co can mo khoa khong (premium.*-requires-book). */
    public boolean locked(Kind k) {
        return plugin.getConfig().getBoolean(k == Kind.FINISHER ? "premium.finisher-requires-book" : "premium.slash-requires-book", true);
    }

    public boolean owns(Player p, Kind k, String style) {
        if (!locked(k) || p.hasPermission("asw.fx.all")) {
            return true;
        }
        return plugin.vfx().prefs().get(p.getUniqueId()).unlocked.contains(own(k, style));
    }

    public List<String> owned(Player p, Kind k) {
        List<String> out = new ArrayList<>();
        for (String s : styles(k)) {
            if (owns(p, k, s)) {
                out.add(s);
            }
        }
        return out;
    }

    public void unlock(Player p, Kind k, String style, boolean on) {
        var st = plugin.vfx().prefs().get(p.getUniqueId());
        if (on) {
            st.unlocked.add(own(k, style));
        } else {
            st.unlocked.remove(own(k, style));
        }
        plugin.vfx().prefs().markDirty();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(org.bukkit.event.player.PlayerInteractEvent e) {
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND
                || (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        ItemStack it = e.getItem();
        FxBook fx = readFxBook(it);
        if (fx == null) {
            return;
        }
        e.setCancelled(true);
        Player p = e.getPlayer();
        if (!p.hasPermission("asw.book.use") && !p.hasPermission("asw.admin")) {
            plugin.messages().send(p, "general.no-permission");
            return;
        }
        if (!validStyle(fx.kind(), fx.style())) {
            return;
        }
        if (plugin.vfx().prefs().get(p.getUniqueId()).unlocked.contains(own(fx.kind(), fx.style()))) {
            p.sendMessage(Text.color("&b[Astrax] &cBạn đã mở khóa &f" + styleName(fx.kind(), fx.style()) + " &crồi."));
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }
        unlock(p, fx.kind(), fx.style(), true);
        it.setAmount(it.getAmount() - 1);
        p.sendMessage(Text.color("&b[Astrax] &a&l✔ MỞ KHÓA &f" + (fx.kind() == Kind.FINISHER ? "kết liễu " : "đường kiếm ")
                + "&b" + styleName(fx.kind(), fx.style()) + "&f! Chọn dùng trong &b/asw fx&f."));
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
    }

    // ------------------------------------------------------------------ doc hieu ung tren vu khi

    private NamespacedKey key(Kind k) {
        return k == Kind.FINISHER ? finisherKey : slashKey;
    }

    public String bound(ItemStack item, Kind kind) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(key(kind), PersistentDataType.STRING);
    }

    public SlashStyle boundSlash(ItemStack item) {
        String s = bound(item, Kind.SLASH);
        return s == null ? null : SlashStyle.parse(s);
    }

    private void setBound(ItemStack item, Kind kind, String style) {
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (style == null) {
            pdc.remove(key(kind));
        } else {
            pdc.set(key(kind), PersistentDataType.STRING, style);
        }
        rewriteLore(meta);
        item.setItemMeta(meta);
    }

    @SuppressWarnings("deprecation")
    private void rewriteLore(ItemMeta meta) {
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.removeIf(l -> LEGACY.serialize(l).endsWith(SENTINEL));
        String fin = pdc.get(finisherKey, PersistentDataType.STRING);
        String sl = pdc.get(slashKey, PersistentDataType.STRING);
        if (fin != null || sl != null) {
            if (!lore.isEmpty()) {
                lore.add(LEGACY.deserialize(SENTINEL));
            }
            if (sl != null) {
                lore.add(LEGACY.deserialize(Text.color("&8   ┃ &b⚔ &7Đường chém: &f" + styleName(Kind.SLASH, sl)) + SENTINEL)
                        .decoration(TextDecoration.ITALIC, false));
            }
            if (fin != null) {
                lore.add(LEGACY.deserialize(Text.color("&8   ┃ &c☠ &7Kết liễu: &f" + styleName(Kind.FINISHER, fin)) + SENTINEL)
                        .decoration(TextDecoration.ITALIC, false));
            }
        }
        meta.lore(lore.isEmpty() ? null : lore);
    }

    // ------------------------------------------------------------------ keo tha sach len vu khi

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }
        if (e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) {
            return;
        }
        if (e.getClickedInventory() == null || e.getClickedInventory().getType() == InventoryType.CREATIVE) {
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof com.astrax.skillweapon.gui.SkillMenu
                || e.getView().getTopInventory().getHolder() instanceof com.astrax.skillweapon.gui.BookMenu) {
            return;
        }
        ItemStack cursor = e.getCursor();
        ItemStack target = e.getCurrentItem();
        if (cursor == null || target == null || !plugin.weapons().isWeapon(target)) {
            return;
        }
        FxBook fx = null;
        boolean unbind = isUnbindBook(cursor);
        if (!unbind) {
            return;
        }
        e.setCancelled(true);
        if (!p.hasPermission("asw.book.use") && !p.hasPermission("asw.admin")) {
            plugin.messages().send(p, "general.no-permission");
            return;
        }
        ItemStack copy = target.clone();
        List<ItemStack> returned = new ArrayList<>();
        if (fx != null) {
            String old = bound(copy, fx.kind());
            if (fx.style().equals(old)) {
                p.sendMessage(Text.color("&b[Astrax] &cVũ khí đã có hiệu ứng này rồi."));
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                return;
            }
            if (old != null) {
                returned.add(createFxBook(fx.kind(), old, 1));
            }
            setBound(copy, fx.kind(), fx.style());
            p.sendMessage(Text.color("&b[Astrax] &fĐã ép &b" + styleName(fx.kind(), fx.style())
                    + (old != null ? " &7(sách cũ đã trả lại)" : "") + "&f vào vũ khí."));
        } else {
            returned.addAll(unbindAll(copy));
            if (returned.isEmpty()) {
                p.sendMessage(Text.color("&b[Astrax] &cVũ khí này chưa ép gì để hủy."));
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                return;
            }
            p.sendMessage(Text.color("&b[Astrax] &fĐã hủy ép: vũ khí trở về trống, nhận lại &b" + returned.size() + " &fsách."));
        }
        e.setCurrentItem(copy);
        if (cursor.getAmount() <= 1) {
            e.getView().setCursor(null);
        } else {
            ItemStack rest = cursor.clone();
            rest.setAmount(cursor.getAmount() - 1);
            e.getView().setCursor(rest);
        }
        for (ItemStack back : returned) {
            for (ItemStack left : p.getInventory().addItem(back).values()) {
                p.getWorld().dropItemNaturally(p.getLocation(), left);
            }
        }
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, unbind ? 0.8f : 1.2f);
    }

    /** Go moi ky nang va hieu ung khoi vu khi, tra ve danh sach sach tuong ung. */
    private List<ItemStack> unbindAll(ItemStack weapon) {
        List<ItemStack> out = new ArrayList<>();
        WeaponService ws = plugin.weapons();
        for (SkillBinding b : ws.read(weapon)) {
            SkillDefinition def = plugin.registry().definition(b.skillId());
            if (def != null) {
                out.add(ws.createBook(def, b.level(), 1));
            }
        }
        if (!ws.read(weapon).isEmpty()) {
            ws.write(weapon, new ArrayList<>());
        }
        for (Kind k : Kind.values()) {
            String s = bound(weapon, k);
            if (s != null) {
                out.add(createFxBook(k, s, 1));
                setBound(weapon, k, null);
            }
        }
        return out;
    }
}
