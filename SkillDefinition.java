package com.astrax.skillweapon.skill;

import com.astrax.skillweapon.util.Text;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Du lieu cau hinh cua mot ky nang (tu skills.yml hoac do API dang ky). */
public final class SkillDefinition {

    private final String id;
    private final ConfigurationSection section;
    private final boolean enabled;
    private final String displayName;
    private final List<String> description;
    private final String tagline;
    private final String finisherStyle;
    private final boolean bossOnly;
    private final boolean secret;
    private final Rarity rarity;
    private final int maxLevel;
    private final Material icon;
    private final Set<WeaponCategory> allowed;
    private final boolean allowAll;
    private final TriggerType defaultTrigger;
    private final String permission;
    private final Color glowColor;
    private final Color accentColor;
    private final List<Material> blocks;
    private final Material item;
    private final double scale;
    private final Sound castSound;
    private final Sound impactSound;

    public SkillDefinition(String id, ConfigurationSection s, Rarity rarity, int levelCap) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.section = s;
        this.enabled = s.getBoolean("enabled", true);
        this.displayName = s.getString("display-name", "&b" + id);
        this.description = s.getStringList("description");
        this.tagline = s.getString("tagline", "");
        this.bossOnly = s.getBoolean("boss-only", false);
        this.secret = s.getBoolean("secret", false);
        this.finisherStyle = s.getString("finisher", "").toUpperCase(Locale.ROOT);
        this.rarity = rarity;
        this.maxLevel = Math.max(1, Math.min(levelCap, s.getInt("max-level", 5)));
        Material ic = Material.matchMaterial(s.getString("icon", "NETHER_STAR"));
        this.icon = ic == null ? Material.NETHER_STAR : ic;

        Set<WeaponCategory> set = EnumSet.noneOf(WeaponCategory.class);
        boolean all = false;
        List<String> aw = s.getStringList("allowed-weapons");
        if (aw.isEmpty()) {
            all = true;
        }
        for (String a : aw) {
            if (a.equalsIgnoreCase("ALL")) {
                all = true;
            } else {
                WeaponCategory c = WeaponCategory.parse(a);
                if (c != null) {
                    set.add(c);
                }
            }
        }
        this.allowed = set;
        this.allowAll = all;

        TriggerType t = TriggerType.parse(s.getString("default-trigger", "RIGHT_CLICK"));
        this.defaultTrigger = t == null ? TriggerType.RIGHT_CLICK : t;
        String perm = s.getString("permission", "");
        this.permission = perm == null || perm.isBlank() ? null : perm;

        this.glowColor = parseColor(s.getString("visual.glow-color", "#5CAEFF"));
        this.accentColor = parseColor(s.getString("visual.accent-color", "#FFFFFF"));
        List<Material> mats = new ArrayList<>();
        for (String b : s.getStringList("visual.blocks")) {
            Material m = Material.matchMaterial(b);
            if (m != null && m.isBlock()) {
                mats.add(m);
            }
        }
        if (mats.isEmpty()) {
            mats.add(Material.LIGHT_BLUE_STAINED_GLASS);
            mats.add(Material.WHITE_CONCRETE);
        }
        this.blocks = mats;
        Material it = Material.matchMaterial(s.getString("visual.item", "DIAMOND_SWORD"));
        this.item = it == null ? Material.DIAMOND_SWORD : it;
        this.scale = Math.max(0.1, s.getDouble("visual.scale", 1.0));
        this.castSound = parseSound(s.getString("sound.cast", ""));
        this.impactSound = parseSound(s.getString("sound.impact", ""));
    }

    private static Color parseColor(String hex) {
        try {
            String h = hex.startsWith("#") ? hex.substring(1) : hex;
            return Color.fromRGB(Integer.parseInt(h, 16));
        } catch (Exception ex) {
            return Color.fromRGB(0x5CAEFF);
        }
    }

    /** Tim Sound theo ten (ENTITY_PLAYER_ATTACK_SWEEP hoac entity.player.attack.sweep) qua Registry. */
    public static Sound parseSound(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String wanted = name.trim().toUpperCase(Locale.ROOT).replace('.', '_');
        for (Sound s : Registry.SOUNDS) {
            if (s.getKey().getKey().toUpperCase(Locale.ROOT).replace('.', '_').equals(wanted)) {
                return s;
            }
        }
        return null;
    }

    public String id() {
        return id;
    }

    public boolean enabled() {
        return enabled;
    }

    public String displayName() {
        return Text.color(displayName);
    }

    public List<String> description() {
        return Text.color(description);
    }

    /** Kieu hieu ung ket lieu rieng cua ky nang (rong = dung chung theo config). */
    public String finisherStyle() {
        return finisherStyle;
    }

    /** Ky nang chi danh cho boss: khong ep vao vu khi, khong co trong menu/sach. */
    /** Ky nang bi mat: chi nhan duoc qua su kien (sach roi tu boss bi mat), khong hien trong menu / kho sach. */
    public boolean secret() {
        return secret;
    }

    public boolean bossOnly() {
        return bossOnly;
    }

    public String tagline() {
        return Text.color(tagline);
    }

    public Rarity rarity() {
        return rarity;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public Material icon() {
        return icon;
    }

    public TriggerType defaultTrigger() {
        return defaultTrigger;
    }

    public String permission() {
        return permission;
    }

    /** Mau phu (hieu ung mau me): mac dinh trang. */
    public Color accentColor() {
        return accentColor;
    }

    public Color glowColor() {
        return glowColor;
    }

    public List<Material> blocks() {
        return blocks;
    }

    public Material block(int index) {
        return blocks.get(Math.floorMod(index, blocks.size()));
    }

    public Material item() {
        return item;
    }

    public double scale() {
        return scale;
    }

    public Sound castSound() {
        return castSound;
    }

    public Sound impactSound() {
        return impactSound;
    }

    public boolean allows(WeaponCategory c) {
        return allowAll || allowed.contains(c);
    }

    public ConfigurationSection section() {
        return section;
    }

    /** Gia tri o cap level: base + (level-1) * base-per-level. */
    public double num(String key, int level, double def) {
        double base = section.getDouble(key, def);
        double per = section.getDouble(key + "-per-level", 0.0);
        return base + Math.max(0, level - 1) * per;
    }

    public boolean flag(String key, boolean def) {
        return section.getBoolean(key, def);
    }

    // Cac chi so chung (chua nhan he so do hiem).
    public double cooldown(int level) {
        return Math.max(0.5, num("cooldown", level, 10.0));
    }

    public double damage(int level) {
        return Math.max(0.0, num("damage", level, 6.0));
    }

    public double range(int level) {
        return Math.max(1.0, num("range", level, 12.0));
    }

    public double radius(int level) {
        return Math.max(0.5, num("radius", level, 2.0));
    }

    public double duration(int level) {
        return Math.max(0.1, num("duration", level, 2.0));
    }

    public double knockback(int level) {
        return Math.max(0.0, num("knockback", level, 0.5));
    }
}
