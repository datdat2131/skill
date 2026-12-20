package com.astrax.skillweapon.util;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

/**
 * Luu cac chinh sua tu GUI quan tri (gui-overrides.yml). File goc skills.yml / bosses.yml giu nguyen (kem chu thich);
 * gia tri trong file nay duoc ghi de len cau hinh moi khi nap lai.
 * Cau truc: {@code <skills|bosses>.<id>.<duong dan>: gia tri}.
 */
public final class GuiOverrides {

    private final AstraxSkillWeapon plugin;
    private final File file;
    private YamlConfiguration yaml;

    public GuiOverrides(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "gui-overrides.yml");
        load();
    }

    public void load() {
        yaml = YamlConfiguration.loadConfiguration(file);
    }

    public void save() {
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Khong luu duoc gui-overrides.yml: " + ex.getMessage());
        }
    }

    public boolean isCustom(String id) {
        return yaml.isConfigurationSection("custom-skills." + id);
    }

    public java.util.Set<String> customIds() {
        ConfigurationSection s = yaml.getConfigurationSection("custom-skills");
        return s == null ? java.util.Set.of() : new java.util.LinkedHashSet<>(s.getKeys(false));
    }

    public ConfigurationSection custom(String id) {
        return yaml.getConfigurationSection("custom-skills." + id);
    }

    /** Tao skill tu lam (nhan ban) voi cac gia tri cau hinh cho san. */
    public void createCustom(String id, java.util.Map<String, Object> values) {
        for (java.util.Map.Entry<String, Object> e : values.entrySet()) {
            yaml.set("custom-skills." + id + "." + e.getKey(), e.getValue());
        }
        save();
    }

    public void deleteCustom(String id) {
        yaml.set("custom-skills." + id, null);
        yaml.set("skills." + id, null);
        save();
    }

    public void set(String root, String id, String path, Object value) {
        if (root.equals("skills") && isCustom(id)) {
            root = "custom-skills";
        }
        yaml.set(root + "." + id + "." + path, value);
        save();
    }

    public boolean has(String root, String id) {
        return yaml.isConfigurationSection(root + "." + id);
    }

    /** Xoa moi chinh sua cua mot muc (khoi phuc ve file cau hinh goc). */
    public void clear(String root, String id) {
        yaml.set(root + "." + id, null);
        save();
    }

    /** Ghi de cac gia tri da luu len phan cau hinh vua nap. */
    public void apply(String root, String id, ConfigurationSection target) {
        ConfigurationSection o = yaml.getConfigurationSection(root + "." + id);
        if (o == null || target == null) {
            return;
        }
        for (String key : o.getKeys(true)) {
            if (!o.isConfigurationSection(key)) {
                target.set(key, o.get(key));
            }
        }
    }
}
