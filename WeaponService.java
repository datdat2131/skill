package com.astrax.skillweapon.weapon;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.skill.TriggerType;
import com.astrax.skillweapon.skill.WeaponCategory;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Doc / ghi ky nang tren vu khi (PersistentDataContainer) va cap nhat lore. */
public final class WeaponService {

    public enum Result {
        SUCCESS, NOT_WEAPON, ALREADY_HAS, MISSING, MAX_LEVEL, FULL, NO_TRIGGER, INCOMPATIBLE, DISABLED
    }

    /** Ket qua thao tac: trang thai va ky nang lien quan (neu co). */
    public record Outcome(Result result, SkillBinding binding) {
        public boolean ok() {
            return result == Result.SUCCESS;
        }
    }

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final AstraxSkillWeapon plugin;
    private final NamespacedKey skillsKey;
    private final NamespacedKey loreStartKey;
    private final NamespacedKey loreCountKey;
    private final NamespacedKey bookKey;

    public WeaponService(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.skillsKey = new NamespacedKey(plugin, "skills");
        this.loreStartKey = new NamespacedKey(plugin, "lore_start");
        this.loreCountKey = new NamespacedKey(plugin, "lore_count");
        this.bookKey = new NamespacedKey(plugin, "skill_book");
    }

    // ------------------------------------------------------------------ nhan dien vu khi

    public boolean isWeapon(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        String name = item.getType().name();
        ConfigurationSection w = plugin.getConfig().getConfigurationSection("weapons");
        if (w == null) {
            return false;
        }
        for (String suffix : w.getStringList("materials")) {
            if (name.endsWith(suffix.toUpperCase(Locale.ROOT)) || name.equals(suffix.toUpperCase(Locale.ROOT))) {
                return true;
            }
        }
        for (String extra : w.getStringList("extra-materials")) {
            if (name.equalsIgnoreCase(extra)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ doc / ghi

    public List<SkillBinding> read(ItemStack item) {
        List<SkillBinding> out = new ArrayList<>();
        if (item == null || !item.hasItemMeta()) {
            return out;
        }
        String raw = item.getItemMeta().getPersistentDataContainer().get(skillsKey, PersistentDataType.STRING);
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String part : raw.split(";")) {
            String[] f = part.split(":");
            if (f.length != 3) {
                continue;
            }
            TriggerType t = TriggerType.parse(f[2]);
            if (t == null) {
                continue;
            }
            try {
                out.add(new SkillBinding(f[0].toLowerCase(Locale.ROOT), Math.max(1, Integer.parseInt(f[1])), t));
            } catch (NumberFormatException ignored) {
                // bo qua du lieu hong
            }
        }
        return out;
    }

    public SkillBinding find(ItemStack item, String skillId) {
        for (SkillBinding b : read(item)) {
            if (b.skillId().equalsIgnoreCase(skillId)) {
                return b;
            }
        }
        return null;
    }

    public SkillBinding findByTrigger(ItemStack item, TriggerType trigger) {
        for (SkillBinding b : read(item)) {
            if (b.trigger() == trigger) {
                return b;
            }
        }
        return null;
    }

    public void write(ItemStack item, List<SkillBinding> bindings) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (bindings.isEmpty()) {
            pdc.remove(skillsKey);
        } else {
            StringBuilder sb = new StringBuilder();
            for (SkillBinding b : bindings) {
                if (sb.length() > 0) {
                    sb.append(';');
                }
                sb.append(b.skillId()).append(':').append(b.level()).append(':').append(b.trigger().name());
            }
            pdc.set(skillsKey, PersistentDataType.STRING, sb.toString());
        }
        applyLore(meta, bindings);
        item.setItemMeta(meta);
    }

    // ------------------------------------------------------------------ thao tac tren ItemStack

    public Outcome imbue(ItemStack item, SkillDefinition def, int level) {
        if (!isWeapon(item)) {
            return new Outcome(Result.NOT_WEAPON, null);
        }
        if (!def.enabled() || def.bossOnly()) {
            return new Outcome(Result.DISABLED, null);
        }
        if (!def.allows(WeaponCategory.of(item.getType()))) {
            return new Outcome(Result.INCOMPATIBLE, null);
        }
        List<SkillBinding> list = read(item);
        for (SkillBinding b : list) {
            if (b.skillId().equals(def.id())) {
                return new Outcome(Result.ALREADY_HAS, b);
            }
        }
        if (list.size() >= plugin.getConfig().getInt("weapons.max-skills-per-weapon", 3)) {
            return new Outcome(Result.FULL, null);
        }
        TriggerType trigger = chooseTrigger(def.defaultTrigger(), list, null);
        if (trigger == null) {
            return new Outcome(Result.NO_TRIGGER, null);
        }
        SkillBinding nb = new SkillBinding(def.id(), clampLevel(level, def), trigger);
        list.add(nb);
        write(item, list);
        return new Outcome(Result.SUCCESS, nb);
    }

    public Outcome remove(ItemStack item, String skillId) {
        if (!isWeapon(item)) {
            return new Outcome(Result.NOT_WEAPON, null);
        }
        List<SkillBinding> list = read(item);
        SkillBinding found = null;
        for (SkillBinding b : list) {
            if (b.skillId().equalsIgnoreCase(skillId)) {
                found = b;
            }
        }
        if (found == null) {
            return new Outcome(Result.MISSING, null);
        }
        list.remove(found);
        write(item, list);
        return new Outcome(Result.SUCCESS, found);
    }

    public Outcome upgrade(ItemStack item, SkillDefinition def) {
        if (!isWeapon(item)) {
            return new Outcome(Result.NOT_WEAPON, null);
        }
        List<SkillBinding> list = read(item);
        for (int i = 0; i < list.size(); i++) {
            SkillBinding b = list.get(i);
            if (b.skillId().equals(def.id())) {
                if (b.level() >= def.maxLevel()) {
                    return new Outcome(Result.MAX_LEVEL, b);
                }
                SkillBinding nb = b.withLevel(b.level() + 1);
                list.set(i, nb);
                write(item, list);
                return new Outcome(Result.SUCCESS, nb);
            }
        }
        return new Outcome(Result.MISSING, null);
    }

    /** Thay ky nang cu bang ky nang moi, giu nguyen phim kich hoat neu hop le. */
    public Outcome replace(ItemStack item, String oldId, SkillDefinition newDef) {
        if (!isWeapon(item)) {
            return new Outcome(Result.NOT_WEAPON, null);
        }
        if (!newDef.enabled()) {
            return new Outcome(Result.DISABLED, null);
        }
        if (!newDef.allows(WeaponCategory.of(item.getType()))) {
            return new Outcome(Result.INCOMPATIBLE, null);
        }
        List<SkillBinding> list = read(item);
        int idx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).skillId().equalsIgnoreCase(oldId)) {
                idx = i;
            } else if (list.get(i).skillId().equals(newDef.id())) {
                return new Outcome(Result.ALREADY_HAS, list.get(i));
            }
        }
        if (idx < 0) {
            return new Outcome(Result.MISSING, null);
        }
        SkillBinding old = list.get(idx);
        List<SkillBinding> others = new ArrayList<>(list);
        others.remove(idx);
        TriggerType trigger = chooseTrigger(old.trigger(), others, newDef.defaultTrigger());
        if (trigger == null) {
            return new Outcome(Result.NO_TRIGGER, null);
        }
        SkillBinding nb = new SkillBinding(newDef.id(), clampLevel(old.level(), newDef), trigger);
        list.set(idx, nb);
        write(item, list);
        return new Outcome(Result.SUCCESS, nb);
    }

    // ------------------------------------------------------------------ thao tac tren nguoi choi (tay chinh)

    public Outcome imbue(Player p, SkillDefinition def, int level) {
        ItemStack item = p.getInventory().getItemInMainHand().clone();
        Outcome o = imbue(item, def, level);
        if (o.ok()) {
            p.getInventory().setItemInMainHand(item);
        }
        return o;
    }

    public Outcome remove(Player p, String skillId) {
        ItemStack item = p.getInventory().getItemInMainHand().clone();
        Outcome o = remove(item, skillId);
        if (o.ok()) {
            p.getInventory().setItemInMainHand(item);
        }
        return o;
    }

    public Outcome upgrade(Player p, SkillDefinition def) {
        ItemStack item = p.getInventory().getItemInMainHand().clone();
        Outcome o = upgrade(item, def);
        if (o.ok()) {
            p.getInventory().setItemInMainHand(item);
        }
        return o;
    }

    public Outcome replace(Player p, String oldId, SkillDefinition newDef) {
        ItemStack item = p.getInventory().getItemInMainHand().clone();
        Outcome o = replace(item, oldId, newDef);
        if (o.ok()) {
            p.getInventory().setItemInMainHand(item);
        }
        return o;
    }

    // ------------------------------------------------------------------ sach ky nang

    /** Du lieu cua mot cuon sach ky nang. */
    public record BookData(String skillId, int level) {
    }

    /** Tao sach ky nang: keo tha sach len vu khi trong tui do de ep. */
    public ItemStack createBook(SkillDefinition def, int level, int amount) {
        int lvl = clampLevel(level, def);
        ItemStack it = new ItemStack(org.bukkit.Material.ENCHANTED_BOOK, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = it.getItemMeta();
        meta.displayName(line(plugin.messages().get("book.name", "name", def.displayName(), "level", lvl)));
        List<Component> lore = new ArrayList<>();
        for (String l : plugin.messages().list("book.lore", "name", def.displayName(), "level", lvl,
                "max", def.maxLevel(), "rarity", def.rarity().colored(), "trigger", def.defaultTrigger().display(),
                "stars", stars(lvl, def.maxLevel()), "stats", statsLine(def, lvl),
                "tagline", def.tagline())) {
            if (l.contains("{description}")) {
                for (String d : def.description()) {
                    lore.add(line(d));
                }
            } else {
                lore.add(line(l));
            }
        }
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.values());
        meta.getPersistentDataContainer().set(bookKey, PersistentDataType.STRING, def.id() + ":" + lvl);
        it.setItemMeta(meta);
        return it;
    }

    /** Doc du lieu sach; null neu khong phai sach ky nang. */
    public BookData readBook(ItemStack item) {
        if (item == null || item.getType() != org.bukkit.Material.ENCHANTED_BOOK || !item.hasItemMeta()) {
            return null;
        }
        String raw = item.getItemMeta().getPersistentDataContainer().get(bookKey, PersistentDataType.STRING);
        if (raw == null) {
            return null;
        }
        int i = raw.lastIndexOf(':');
        if (i <= 0) {
            return null;
        }
        try {
            return new BookData(raw.substring(0, i), Integer.parseInt(raw.substring(i + 1)));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** Ep sach len vu khi: them ky nang moi, hoac nang cap len cap cua sach neu da co. */
    public Outcome applyBook(ItemStack weapon, BookData book) {
        SkillDefinition def = plugin.registry().definition(book.skillId());
        if (def == null) {
            return new Outcome(Result.DISABLED, null);
        }
        SkillBinding have = find(weapon, def.id());
        if (have == null) {
            return imbue(weapon, def, book.level());
        }
        // Quy tac: cung cap moi len cap (sach cap N + ky nang cap N tren vu khi -> N+1);
        // sach cao hon dua ky nang len bang cap sach; sach thap hon bi tu choi.
        Outcome last = new Outcome(Result.MAX_LEVEL, have);
        int cur = have.level();
        int bl = Math.min(book.level(), def.maxLevel());
        int target;
        if (!plugin.getConfig().getBoolean("books.equal-level-upgrade", true)) {
            target = bl;
        } else if (bl == cur) {
            target = Math.min(cur + 1, def.maxLevel());
        } else {
            target = bl > cur ? bl : cur;
        }
        int guard = 0;
        while (find(weapon, def.id()).level() < target && guard++ < 20) {
            Outcome o = upgrade(weapon, def);
            if (!o.ok()) {
                return last;
            }
            last = o;
        }
        return last.ok() ? last : new Outcome(Result.MAX_LEVEL, have);
    }

    // ------------------------------------------------------------------ tro giup

    private int clampLevel(int level, SkillDefinition def) {
        return Math.max(1, Math.min(level, def.maxLevel()));
    }

    /** Chon phim cho ky nang: uu tien phim yeu cau, sau do phim mac dinh, cuoi cung theo trigger-order. */
    private TriggerType chooseTrigger(TriggerType preferred, List<SkillBinding> existing, TriggerType alt) {
        List<TriggerType> candidates = new ArrayList<>();
        if (preferred != null) {
            candidates.add(preferred);
        }
        if (alt != null) {
            candidates.add(alt);
        }
        for (String s : plugin.getConfig().getStringList("weapons.trigger-order")) {
            TriggerType t = TriggerType.parse(s);
            if (t != null) {
                candidates.add(t);
            }
        }
        for (TriggerType t : candidates) {
            if (!plugin.getConfig().getBoolean("triggers." + t.name(), true)) {
                continue;
            }
            boolean used = false;
            for (SkillBinding b : existing) {
                if (b.trigger() == t) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return t;
            }
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    private void applyLore(ItemMeta meta, List<SkillBinding> bindings) {
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        List<Component> lore = meta.hasLore() && meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();

        Integer start = pdc.get(loreStartKey, PersistentDataType.INTEGER);
        Integer count = pdc.get(loreCountKey, PersistentDataType.INTEGER);
        if (start != null && count != null && start >= 0 && start + count <= lore.size()) {
            for (int i = 0; i < count; i++) {
                lore.remove((int) start);
            }
        }
        pdc.remove(loreStartKey);
        pdc.remove(loreCountKey);

        if (!bindings.isEmpty()) {
            List<Component> block = new ArrayList<>();
            block.add(line(""));
            block.add(line(plugin.messages().get("lore.header")));
            for (SkillBinding bd : bindings) {
                SkillDefinition def = plugin.registry().definition(bd.skillId());
                if (def == null) {
                    block.add(line("&7" + bd.skillId() + " &8(" + bd.level() + ")"));
                    continue;
                }
                block.add(line(plugin.messages().get("lore.skill", "name", def.displayName(),
                        "rarity", def.rarity().colored())));
                block.add(line(plugin.messages().get("lore.info", "trigger", bd.trigger().display(),
                        "level", bd.level(), "max", def.maxLevel(), "stars", stars(bd.level(), def.maxLevel()))));
                block.add(line(statsLine(def, bd.level())));
                String fin = def.finisherStyle();
                if (!fin.isEmpty() && plugin.getConfig().getBoolean("finisher.enabled", true)) {
                    block.add(line(plugin.messages().get("lore.finisher", "style",
                            plugin.messages().get("finisher.styles." + fin))));
                }
                String tag = def.tagline();
                if (!tag.isEmpty()) {
                    block.add(line(plugin.messages().get("lore.tagline", "tagline", tag)));
                }
            }
            block.add(line(plugin.messages().get("lore.footer")));
            pdc.set(loreStartKey, PersistentDataType.INTEGER, lore.size());
            pdc.set(loreCountKey, PersistentDataType.INTEGER, block.size());
            lore.addAll(block);
        }
        meta.lore(lore.isEmpty() ? null : lore);
    }

    /** Dong sao theo cap: sao xanh = da dat, sao xam = con thieu. */
    public String stars(int level, int max) {
        return "\u00a7b" + "\u2605".repeat(Math.max(0, level)) + "\u00a78" + "\u2606".repeat(Math.max(0, max - level));
    }

    /** Dong chi so (sat thuong, hoi chieu, tam) cua ky nang o cap level, da nhan he so do hiem. */
    public String statsLine(SkillDefinition def, int level) {
        double dmg = def.damage(level) * def.rarity().damageMultiplier();
        double cd = def.cooldown(level) * def.rarity().cooldownMultiplier();
        return plugin.messages().get("lore.stats",
                "damage", String.format(Locale.ROOT, "%.1f", dmg),
                "cooldown", String.format(Locale.ROOT, "%.1f", cd),
                "range", String.format(Locale.ROOT, "%.0f", def.range(level)));
    }

    private Component line(String legacy) {
        return LEGACY.deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }
}
