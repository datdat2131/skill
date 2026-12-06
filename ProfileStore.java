package com.astrax.skillweapon.data;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Luu du lieu nguoi choi dang YAML trong plugins/AstraxSkillWeapon/playerdata/. */
public final class ProfileStore {

    private final AstraxSkillWeapon plugin;
    private final File folder;
    private final Map<UUID, PlayerProfile> profiles = new ConcurrentHashMap<>();

    public ProfileStore(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "playerdata");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Khong tao duoc thu muc playerdata.");
        }
    }

    public PlayerProfile get(UUID uuid) {
        return profiles.computeIfAbsent(uuid, this::load);
    }

    private PlayerProfile load(UUID uuid) {
        PlayerProfile p = new PlayerProfile(uuid);
        File f = new File(folder, uuid + ".yml");
        if (!f.exists()) {
            return p;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        long now = System.currentTimeMillis();
        ConfigurationSection cd = y.getConfigurationSection("cooldowns");
        if (cd != null) {
            for (String id : cd.getKeys(false)) {
                long end = cd.getLong(id + ".end");
                long total = cd.getLong(id + ".total");
                if (end > now) {
                    p.cooldownEndMap().put(id, end);
                    p.cooldownTotalMap().put(id, total);
                }
            }
        }
        ConfigurationSection cs = y.getConfigurationSection("casts");
        if (cs != null) {
            for (String id : cs.getKeys(false)) {
                p.castsMap().put(id, cs.getInt(id));
            }
        }
        return p;
    }

    public void save(UUID uuid) {
        PlayerProfile p = profiles.get(uuid);
        if (p == null) {
            return;
        }
        YamlConfiguration y = new YamlConfiguration();
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Long> e : p.cooldownEndMap().entrySet()) {
            if (e.getValue() > now) {
                y.set("cooldowns." + e.getKey() + ".end", e.getValue());
                y.set("cooldowns." + e.getKey() + ".total", p.cooldownTotalMap().getOrDefault(e.getKey(), 0L));
            }
        }
        for (Map.Entry<String, Integer> e : p.castsMap().entrySet()) {
            y.set("casts." + e.getKey(), e.getValue());
        }
        try {
            y.save(new File(folder, uuid + ".yml"));
            p.clean();
        } catch (IOException ex) {
            plugin.getLogger().warning("Khong luu duoc du lieu " + uuid + ": " + ex.getMessage());
        }
    }

    public void saveAndUnload(UUID uuid) {
        save(uuid);
        profiles.remove(uuid);
    }

    public void saveDirty() {
        for (PlayerProfile p : profiles.values()) {
            if (p.dirty()) {
                save(p.uuid());
            }
        }
    }

    public void saveAll() {
        for (UUID id : profiles.keySet()) {
            save(id);
        }
    }
}
