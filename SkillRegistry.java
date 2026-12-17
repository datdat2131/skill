package com.astrax.skillweapon.skill;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Quan ly danh sach ky nang (ma thuc thi + cau hinh) va do hiem. */
public final class SkillRegistry {

    private final AstraxSkillWeapon plugin;
    private final Map<String, Skill> skills = new LinkedHashMap<>();
    private final Map<String, SkillDefinition> definitions = new LinkedHashMap<>();
    private final Map<String, SkillDefinition> externalDefinitions = new LinkedHashMap<>();
    private final Map<String, Rarity> rarities = new LinkedHashMap<>();

    public SkillRegistry(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    /** Dang ky ma thuc thi. Cau hinh duoc nap o {@link #reload()}. */
    public void register(Skill skill) {
        skills.put(skill.id().toLowerCase(Locale.ROOT), skill);
    }

    /** Dang ky ky nang tu plugin ngoai kem cau hinh rieng (khong can nam trong skills.yml). */
    public void registerExternal(Skill skill, ConfigurationSection section) {
        String id = skill.id().toLowerCase(Locale.ROOT);
        skills.put(id, skill);
        externalDefinitions.put(id, new SkillDefinition(id, section, rarity(section.getString("rarity", "COMMON")),
                plugin.getConfig().getInt("weapons.max-level-cap", 10)));
        definitions.putIfAbsent(id, externalDefinitions.get(id));
    }

    public boolean unregister(String id) {
        String key = id.toLowerCase(Locale.ROOT);
        externalDefinitions.remove(key);
        definitions.remove(key);
        return skills.remove(key) != null;
    }

    /** Nap lai rarities va skills.yml. */
    public void reload() {
        rarities.clear();
        ConfigurationSection rs = plugin.getConfig().getConfigurationSection("rarities");
        if (rs != null) {
            for (String key : rs.getKeys(false)) {
                ConfigurationSection r = rs.getConfigurationSection(key);
                if (r == null) {
                    continue;
                }
                String id = key.toUpperCase(Locale.ROOT);
                rarities.put(id, new Rarity(id, r.getString("display-name", "&f" + id), r.getString("color", "&f"),
                        r.getDouble("damage-multiplier", 1.0), r.getDouble("cooldown-multiplier", 1.0),
                        r.getDouble("cost-multiplier", 1.0)));
            }
        }
        definitions.clear();
        File file = new File(plugin.getDataFolder(), "skills.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        int cap = plugin.getConfig().getInt("weapons.max-level-cap", 10);
        java.util.Set<String> yamlAliases = new java.util.HashSet<>();
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection a = yaml.getConfigurationSection(key);
            String aid = key.toLowerCase(Locale.ROOT);
            if (a == null || a.getString("based-on") == null) {
                continue;
            }
            Skill target = skills.get(a.getString("based-on", "").toLowerCase(Locale.ROOT));
            if (target != null && !(target instanceof AliasSkill) && (!skills.containsKey(aid) || skills.get(aid) instanceof AliasSkill)) {
                skills.put(aid, new AliasSkill(aid, target));
                yamlAliases.add(aid);
            }
        }
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection s = yaml.getConfigurationSection(key);
            String id = key.toLowerCase(Locale.ROOT);
            if (s == null) {
                continue;
            }
            if (!skills.containsKey(id)) {
                plugin.getLogger().warning("skills.yml: '" + key + "' khong co ma thuc thi, bo qua.");
                continue;
            }
            plugin.overrides().apply("skills", id, s);
            definitions.put(id, new SkillDefinition(id, s, rarity(s.getString("rarity", "COMMON")), cap));
        }
        skills.entrySet().removeIf(en -> en.getValue() instanceof AliasSkill && !plugin.overrides().customIds().contains(en.getKey()) && !yamlAliases.contains(en.getKey()));
        for (String id : plugin.overrides().customIds()) {
            ConfigurationSection c = plugin.overrides().custom(id);
            Skill base = c == null ? null : skills.get(c.getString("based-on", "").toLowerCase(Locale.ROOT));
            if (base == null || base instanceof AliasSkill || (skills.containsKey(id) && !(skills.get(id) instanceof AliasSkill))) {
                continue;
            }
            skills.put(id, new AliasSkill(id, base));
            YamlConfiguration tmp = new YamlConfiguration();
            for (String key : c.getKeys(true)) {
                if (!c.isConfigurationSection(key)) {
                    tmp.set(key, c.get(key));
                }
            }
            definitions.put(id, new SkillDefinition(id, tmp, rarity(tmp.getString("rarity", "COMMON")), cap));
        }
        for (Map.Entry<String, SkillDefinition> e : externalDefinitions.entrySet()) {
            definitions.putIfAbsent(e.getKey(), e.getValue());
        }
    }

    public Rarity rarity(String id) {
        String key = id == null ? "COMMON" : id.toUpperCase(Locale.ROOT);
        Rarity r = rarities.get(key);
        return r != null ? r : Rarity.fallback(key);
    }

    public Skill skill(String id) {
        return id == null ? null : skills.get(id.toLowerCase(Locale.ROOT));
    }

    public SkillDefinition definition(String id) {
        return id == null ? null : definitions.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<SkillDefinition> definitions() {
        return Collections.unmodifiableCollection(definitions.values());
    }

    public List<String> ids() {
        return new ArrayList<>(definitions.keySet());
    }

    public int count() {
        return definitions.size();
    }
}
