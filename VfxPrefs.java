package com.astrax.skillweapon.vfx;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Cai dat VFX rieng cua tung nguoi choi (vfx-players.yml). */
public final class VfxPrefs {

    /** Cai dat mot nguoi choi. quality = null nghia la theo may chu. */
    public static final class Settings {
        public boolean slash = true;
        public boolean impact = true;
        public boolean crit = true;
        public boolean combo = true;
        public boolean elemental = true;
        public VfxQuality quality;
        public String style = "AUTO";
        public String element = "AUTO";
        public final java.util.Set<String> unlocked = new java.util.HashSet<>();
        public boolean hideBossFx;
        public boolean hideOthersFx;
        public boolean kill = true;
        public String killStyle = "AUTO";
    }

    private final AstraxSkillWeapon plugin;
    private final File file;
    private final Map<UUID, Settings> map = new HashMap<>();
    private boolean dirty;

    public VfxPrefs(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "vfx-players.yml");
        load();
    }

    public void load() {
        map.clear();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (String key : y.getKeys(false)) {
            ConfigurationSection s = y.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            try {
                Settings st = new Settings();
                st.slash = s.getBoolean("slash", true);
                st.impact = s.getBoolean("impact", true);
                st.crit = s.getBoolean("crit", true);
                st.combo = s.getBoolean("combo", true);
                st.elemental = s.getBoolean("elemental", true);
                st.quality = s.contains("quality") ? VfxQuality.parse(s.getString("quality"), null) : null;
                st.style = s.getString("style", "AUTO");
                st.element = s.getString("element", "AUTO");
                st.unlocked.addAll(s.getStringList("unlocked"));
                st.hideBossFx = s.getBoolean("hide-boss-fx", false);
                st.hideOthersFx = s.getBoolean("hide-others-fx", false);
                st.kill = s.getBoolean("kill", true);
                st.killStyle = s.getString("kill-style", "AUTO");
                map.put(UUID.fromString(key), st);
            } catch (IllegalArgumentException ignored) {
                // bo qua khoa sai
            }
        }
    }

    public Settings get(UUID id) {
        return map.computeIfAbsent(id, k -> {
            Settings st = new Settings();
            st.style = plugin.vfx().config().str("default-style", "AUTO");
            return st;
        });
    }

    public void markDirty() {
        dirty = true;
    }

    public void saveIfDirty() {
        if (!dirty) {
            return;
        }
        dirty = false;
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, Settings> e : map.entrySet()) {
            Settings st = e.getValue();
            String k = e.getKey().toString();
            y.set(k + ".slash", st.slash);
            y.set(k + ".impact", st.impact);
            y.set(k + ".crit", st.crit);
            y.set(k + ".combo", st.combo);
            y.set(k + ".elemental", st.elemental);
            if (st.quality != null) {
                y.set(k + ".quality", st.quality.name());
            }
            y.set(k + ".style", st.style);
            y.set(k + ".element", st.element);
            y.set(k + ".unlocked", new java.util.ArrayList<>(st.unlocked));
            y.set(k + ".hide-boss-fx", st.hideBossFx);
            y.set(k + ".hide-others-fx", st.hideOthersFx);
            y.set(k + ".kill", st.kill);
            y.set(k + ".kill-style", st.killStyle);
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Khong luu duoc vfx-players.yml: " + ex.getMessage());
        }
    }
}
