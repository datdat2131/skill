package com.astrax.skillweapon.vfx;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Doc vfx.yml (kem chinh sua tu GUI luu o gui-overrides.yml, muc vfx.global). */
public final class VfxConfig {

    public static final String NEUTRAL = "neutral";

    private final AstraxSkillWeapon plugin;
    private YamlConfiguration y = new YamlConfiguration();
    private final Map<String, VfxElement> elements = new LinkedHashMap<>();
    private final Map<String, VfxElement> stylePalettes = new LinkedHashMap<>();

    public VfxConfig(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        File f = new File(plugin.getDataFolder(), "vfx.yml");
        if (!f.exists()) {
            plugin.saveResource("vfx.yml", false);
        }
        y = YamlConfiguration.loadConfiguration(f);
        plugin.overrides().apply("vfx", "global", y);
        elements.clear();
        stylePalettes.clear();
        ConfigurationSection es = y.getConfigurationSection("elements");
        if (es != null) {
            for (String id : es.getKeys(false)) {
                ConfigurationSection s = es.getConfigurationSection(id);
                if (s != null) {
                    elements.put(id.toLowerCase(Locale.ROOT), read(id.toLowerCase(Locale.ROOT), s));
                }
            }
        }
        if (!elements.containsKey(NEUTRAL)) {
            elements.put(NEUTRAL, new VfxElement(NEUTRAL, "&bAstrax", Material.NETHER_STAR, Color.fromRGB(0x5CAEFF), Color.WHITE,
                    List.of(Material.LIGHT_BLUE_STAINED_GLASS, Material.WHITE_CONCRETE, Material.DIAMOND_BLOCK, Material.BLUE_ICE),
                    "", null, ""));
        }
        for (SlashStyle st : SlashStyle.values()) {
            if (st.fixedPalette()) {
                ConfigurationSection s = y.getConfigurationSection("styles." + st.key());
                if (s != null) {
                    stylePalettes.put(st.key(), read(st.key(), s));
                }
            }
        }
    }

    private VfxElement read(String id, ConfigurationSection s) {
        List<Material> mats = new ArrayList<>();
        for (String b : s.getStringList("blocks")) {
            Material m = Material.matchMaterial(b);
            if (m != null && m.isBlock()) {
                mats.add(m);
            }
        }
        while (mats.size() < 4) {
            mats.add(mats.isEmpty() ? Material.WHITE_CONCRETE : mats.get(mats.size() - 1));
        }
        Material icon = Material.matchMaterial(s.getString("icon", "NETHER_STAR"));
        return new VfxElement(id, s.getString("name", id), icon == null ? Material.NETHER_STAR : icon,
                color(s.getString("glow", "#5CAEFF")), color(s.getString("accent", "#FFFFFF")), mats,
                s.getString("motif", "").toUpperCase(Locale.ROOT), SkillDefinition.parseSound(s.getString("sound", "")),
                s.getString("item-model", ""));
    }

    private static Color color(String hex) {
        try {
            return Color.fromRGB(Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16));
        } catch (Exception ex) {
            return Color.WHITE;
        }
    }

    // ------------------------------------------------------------------ truy cap

    public YamlConfiguration yaml() {
        return y;
    }

    public boolean enabled() {
        return y.getBoolean("enabled", true);
    }

    public boolean flag(String path, boolean def) {
        return y.getBoolean(path, def);
    }

    public double num(String path, double def) {
        return y.getDouble(path, def);
    }

    public int integer(String path, int def) {
        return y.getInt(path, def);
    }

    public String str(String path, String def) {
        return y.getString(path, def);
    }

    public VfxQuality serverQuality() {
        return VfxQuality.parse(y.getString("quality", "HIGH"), VfxQuality.HIGH);
    }

    public int cap(VfxQuality q) {
        return Math.max(6, y.getInt("limits.max-displays-per-slash." + q.name(), q.defaultCap()));
    }

    public VfxElement element(String id) {
        VfxElement e = id == null ? null : elements.get(id.toLowerCase(Locale.ROOT));
        return e != null ? e : elements.get(NEUTRAL);
    }

    public VfxElement neutral() {
        return elements.get(NEUTRAL);
    }

    /** Cac nguyen to chon duoc (khong gom neutral). */
    public List<VfxElement> selectable() {
        List<VfxElement> l = new ArrayList<>();
        for (VfxElement e : elements.values()) {
            if (!e.id().equals(NEUTRAL)) {
                l.add(e);
            }
        }
        return l;
    }

    public VfxElement stylePalette(SlashStyle st) {
        return stylePalettes.get(st.key());
    }

    public boolean styleEnabled(SlashStyle st) {
        return y.getBoolean("styles." + st.key() + ".enabled", true);
    }

    public List<SlashStyle> enabledStyles() {
        List<SlashStyle> l = new ArrayList<>();
        for (SlashStyle st : SlashStyle.values()) {
            if (styleEnabled(st)) {
                l.add(st);
            }
        }
        return l;
    }
}
