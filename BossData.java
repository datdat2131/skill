package com.astrax.skillweapon.boss;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

/** Du lieu boss luu ben vung (bosses-data.yml): nguoi ha dau tien, so lan ha, sinh vat da gap, lich hoi sinh, diem hoi sinh. */
public final class BossData {

    private final AstraxSkillWeapon plugin;
    private final File file;
    private YamlConfiguration yaml;
    private boolean dirty;

    public BossData(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "bosses-data.yml");
        load();
    }

    public void load() {
        yaml = YamlConfiguration.loadConfiguration(file);
        dirty = false;
    }

    public void save() {
        if (!dirty) {
            return;
        }
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
            dirty = false;
        } catch (IOException ex) {
            plugin.getLogger().warning("Khong luu duoc bosses-data.yml: " + ex.getMessage());
        }
    }

    private static String key(String boss) {
        return boss.toLowerCase(Locale.ROOT);
    }

    // ---- ha dau tien

    public boolean hasFirstKill(String boss) {
        return yaml.contains("first-kill." + key(boss));
    }

    public String firstKiller(String boss) {
        return yaml.getString("first-kill." + key(boss) + ".player", "?");
    }

    public void recordFirstKill(String boss, String playerName) {
        yaml.set("first-kill." + key(boss) + ".player", playerName);
        yaml.set("first-kill." + key(boss) + ".time", System.currentTimeMillis());
        dirty = true;
        save();
    }

    // ---- so sinh vat

    public boolean seen(UUID player, String boss) {
        return yaml.getBoolean("players." + player + ".seen." + key(boss), false) || kills(player, boss) > 0;
    }

    public void markSeen(UUID player, String boss) {
        String p = "players." + player + ".seen." + key(boss);
        if (!yaml.getBoolean(p, false)) {
            yaml.set(p, true);
            dirty = true;
        }
    }

    public int kills(UUID player, String boss) {
        return yaml.getInt("players." + player + ".kills." + key(boss), 0);
    }

    public void addKill(UUID player, String boss) {
        String p = "players." + player + ".kills." + key(boss);
        yaml.set(p, yaml.getInt(p, 0) + 1);
        markSeen(player, boss);
        dirty = true;
    }

    // ---- hoi sinh

    public long respawnAt(String boss) {
        return yaml.getLong("respawn." + key(boss) + ".at", 0L);
    }

    public void setRespawnAt(String boss, long millis) {
        yaml.set("respawn." + key(boss) + ".at", millis);
        dirty = true;
        save();
    }

    public void clearRespawn(String boss) {
        setRespawnAt(boss, 0L);
    }

    public Location spawnPoint(String boss) {
        ConfigurationSection s = yaml.getConfigurationSection("respawn." + key(boss) + ".point");
        if (s == null) {
            return null;
        }
        World w = Bukkit.getWorld(s.getString("world", ""));
        if (w == null) {
            return null;
        }
        return new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
    }

    public void setSpawnPoint(String boss, Location l) {
        String p = "respawn." + key(boss) + ".point.";
        yaml.set(p + "world", l.getWorld().getName());
        yaml.set(p + "x", l.getX());
        yaml.set(p + "y", l.getY());
        yaml.set(p + "z", l.getZ());
        dirty = true;
        save();
    }

    public boolean hasSpawnPoint(String boss) {
        return spawnPoint(boss) != null;
    }
}
