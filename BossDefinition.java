package com.astrax.skillweapon.boss;

import com.astrax.skillweapon.util.Text;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Cau hinh mot boss doc tu bosses.yml. */
public final class BossDefinition {

    /** Mot ky nang boss co the dung: id, cap. */
    public record SkillUse(String skillId, int level) {
    }

    /** Mot pha danh: bat dau khi mau con <= hp% . */
    public record Phase(double hpPercent, List<SkillUse> skills, int interval, double speedBoost, String message,
                        String minions, int leap, boolean awaken, SkillUse ultimate, int ultimateTicks, double combo, int levelBonus) {
    }

    /** Phan thuong chia cho nguoi tham gia. */
    public record Drop(String skillId, int level, double chance) {
    }

    /** Vat pham tuy bien roi ra: vat lieu, so luong, ti le %, ten hien thi. */
    public record ItemDrop(Material material, int amount, double chance, String name, List<String> lore, boolean glow) {
    }

    private final List<SkillUse> minionSkills = new ArrayList<>();
    private final int minionCastTicks;
    private final String tier;
    private final String shape;
    private final String lore;
    private final String musicSound;
    private final int musicLength;
    private final float musicVolume;
    private final List<String> requires = new ArrayList<>();
    private final List<ItemDrop> itemDrops = new ArrayList<>();
    private final List<ItemDrop> firstKillItems = new ArrayList<>();
    private final List<String> firstKillCommands;
    private final boolean auto;
    private final int respawnMinutes;
    private final List<Material> awakenBlocks = new ArrayList<>();
    private final Color awakenGlow;
    private final double awakenScale;
    private final Color accent;
    private final String id;
    private final String displayName;
    private final EntityType entity;
    private final double health;
    private final double scale;
    private final double damage;
    private final double speed;
    private final double armor;
    private final double knockbackResist;
    private final double followRange;
    private final Material weapon;
    private final List<Material> armorItems = new ArrayList<>();
    private final BarColor barColor;
    private final BarStyle barStyle;
    private final double skillDamage;
    private final double skillSize;
    private final double castRange;
    private final boolean modelEnabled;
    private final boolean modelFullBody;
    private final List<Material> modelBlocks = new ArrayList<>();
    private final Color glow;
    private final List<Phase> phases = new ArrayList<>();
    private final int exp;
    private final List<String> commands;
    private final List<Drop> drops = new ArrayList<>();
    private final double minDamageShare;
    private final String deathStyle;
    private final int weight;
    private final boolean secret;
    private final int enrageSeconds;
    private final String summonName;
    private final Material summonItem;
    private final List<String> summonLore;
    private final boolean summonGlow;

    public BossDefinition(String id, ConfigurationSection s) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.displayName = Text.color(s.getString("display-name", "&b" + id));
        EntityType et;
        try {
            et = EntityType.valueOf(s.getString("entity", "WITHER_SKELETON").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            et = EntityType.WITHER_SKELETON;
        }
        this.entity = et;
        this.health = Math.max(1, s.getDouble("health", 500));
        this.scale = Math.max(0.5, Math.min(8.0, s.getDouble("scale", 2.0)));
        this.damage = s.getDouble("damage", 12);
        this.speed = s.getDouble("speed", 0.28);
        this.armor = s.getDouble("armor", 8);
        this.knockbackResist = s.getDouble("knockback-resistance", 0.8);
        this.followRange = s.getDouble("follow-range", 40);
        Material w = Material.matchMaterial(s.getString("weapon", "NETHERITE_SWORD"));
        this.weapon = w;
        for (String a : s.getStringList("armor-items")) {
            Material m = Material.matchMaterial(a);
            if (m != null) {
                armorItems.add(m);
            }
        }
        BarColor bc;
        try {
            bc = BarColor.valueOf(s.getString("bossbar.color", "BLUE").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            bc = BarColor.BLUE;
        }
        BarStyle bs;
        try {
            bs = BarStyle.valueOf(s.getString("bossbar.style", "SEGMENTED_10").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            bs = BarStyle.SEGMENTED_10;
        }
        this.barColor = bc;
        this.barStyle = bs;
        this.skillDamage = s.getDouble("skill-damage-multiplier", 1.0);
        this.skillSize = s.getDouble("skill-size-multiplier", 1.2);
        this.castRange = s.getDouble("cast-range", 30);
        this.modelEnabled = s.getBoolean("model.enabled", true);
        this.modelFullBody = s.getBoolean("model.full-body", false);
        for (String b : s.getStringList("model.blocks")) {
            Material m = Material.matchMaterial(b);
            if (m != null && m.isBlock()) {
                modelBlocks.add(m);
            }
        }
        Color gc;
        try {
            String h = s.getString("model.glow-color", "#6FB7FF");
            gc = Color.fromRGB(Integer.parseInt(h.startsWith("#") ? h.substring(1) : h, 16));
        } catch (Exception ex) {
            gc = Color.fromRGB(0x6FB7FF);
        }
        this.glow = gc;
        ConfigurationSection ph = s.getConfigurationSection("phases");
        if (ph != null) {
            for (String key : ph.getKeys(false)) {
                ConfigurationSection p = ph.getConfigurationSection(key);
                if (p == null) {
                    continue;
                }
                List<SkillUse> list = new ArrayList<>();
                for (String raw : p.getStringList("skills")) {
                    String[] parts = raw.split(":");
                    int lv = 1;
                    if (parts.length > 1) {
                        try {
                            lv = Integer.parseInt(parts[1].trim());
                        } catch (NumberFormatException ignored) {
                            lv = 1;
                        }
                    }
                    list.add(new SkillUse(parts[0].trim().toLowerCase(Locale.ROOT), lv));
                }
                phases.add(new Phase(p.getDouble("hp", 100), list, Math.max(10, p.getInt("interval", 80)),
                        p.getDouble("speed-boost", 0.0), p.getString("message", ""),
                        p.getString("minions", ""), Math.max(0, p.getInt("leap", 0)), p.getBoolean("awaken", false), parseUse(p.getString("ultimate", "")),
                        Math.max(10, p.getInt("ultimate-interval", 45)) * 20, Math.max(0.0, Math.min(1.0, p.getDouble("combo-chance", 0.0))),
                        Math.max(0, p.getInt("level-bonus", 0))));
            }
        }
        phases.sort((a, b) -> Double.compare(b.hpPercent(), a.hpPercent()));
        this.exp = s.getInt("rewards.exp", 500);
        this.commands = s.getStringList("rewards.commands");
        this.minDamageShare = s.getDouble("rewards.min-damage-percent", 3.0);
        for (String raw : s.getStringList("rewards.books")) {
            String[] p = raw.split(":");
            try {
                drops.add(new Drop(p[0].trim().toLowerCase(Locale.ROOT), p.length > 1 ? Integer.parseInt(p[1].trim()) : 1,
                        p.length > 2 ? Double.parseDouble(p[2].trim()) : 100.0));
            } catch (NumberFormatException ignored) {
                // bo qua dong sai dinh dang
            }
        }
        for (String raw : s.getStringList("minion-skills")) {
            SkillUse u = parseUse(raw);
            if (u != null) {
                minionSkills.add(u);
            }
        }
        this.minionCastTicks = Math.max(3, s.getInt("minion-cast-seconds", 9)) * 20;
        this.tier = s.getString("tier", "WORLD").toUpperCase(Locale.ROOT);
        this.shape = s.getString("shape", "HUMANOID").toUpperCase(Locale.ROOT);
        this.lore = s.getString("lore", "");
        this.musicSound = s.getString("music.sound", "");
        this.musicLength = Math.max(5, s.getInt("music.length-seconds", 60));
        this.musicVolume = (float) s.getDouble("music.volume", 0.6);
        for (String r : s.getStringList("requires")) {
            requires.add(r.trim().toLowerCase(Locale.ROOT));
        }
        parseItems(s.getStringList("rewards.items"), itemDrops);
        parseItems(s.getStringList("first-kill.items"), firstKillItems);
        this.firstKillCommands = s.getStringList("first-kill.commands");
        this.auto = s.getBoolean("auto-spawn", true);
        this.respawnMinutes = s.getInt("respawn-minutes", 0);
        for (String b : s.getStringList("awaken-model.blocks")) {
            Material m = Material.matchMaterial(b);
            if (m != null && m.isBlock()) {
                awakenBlocks.add(m);
            }
        }
        this.awakenGlow = parseColor(s.getString("awaken-model.glow-color", ""), gc);
        this.awakenScale = Math.max(1.0, s.getDouble("awaken-model.scale-multiplier", 1.25));
        this.accent = parseColor(s.getString("model.accent-color", ""), Color.WHITE);
        this.deathStyle = s.getString("death-style", "METEOR").toUpperCase(Locale.ROOT);
        this.weight = Math.max(1, s.getInt("spawn-weight", 1));
        this.secret = s.getBoolean("secret", false);
        this.enrageSeconds = s.getInt("enrage-seconds", 300);
        Material si = Material.matchMaterial(s.getString("summon-item.material", "NETHER_STAR"));
        this.summonItem = si == null ? Material.NETHER_STAR : si;
        this.summonLore = s.getStringList("summon-item.lore");
        this.summonGlow = s.getBoolean("summon-item.glow", true);
        this.summonName = s.getString("summon-item.name", "&b&lTriệu Hồi " + id);
    }

    private static SkillUse parseUse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.split(":");
        int lv = 1;
        if (parts.length > 1) {
            try {
                lv = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException ignored) {
                lv = 1;
            }
        }
        return new SkillUse(parts[0].trim().toLowerCase(Locale.ROOT), lv);
    }

    public List<SkillUse> minionSkills() { return minionSkills; }
    public int minionCastTicks() { return minionCastTicks; }

    private static Color parseColor(String h, Color fallback) {
        if (h == null || h.isBlank()) {
            return fallback;
        }
        try {
            return Color.fromRGB(Integer.parseInt(h.startsWith("#") ? h.substring(1) : h, 16));
        } catch (Exception ex) {
            return fallback;
        }
    }

    private static void parseItems(List<String> raw, List<ItemDrop> out) {
        for (String line : raw) {
            String[] p = line.split("\\|");
            Material m = Material.matchMaterial(p[0].trim());
            if (m == null) {
                continue;
            }
            try {
                int amt = p.length > 1 ? Integer.parseInt(p[1].trim()) : 1;
                double ch = p.length > 2 ? Double.parseDouble(p[2].trim()) : 100.0;
                List<String> lore = new ArrayList<>();
                if (p.length > 4 && !p[4].isBlank()) {
                    for (String l : p[4].split(";;")) {
                        lore.add(l.trim());
                    }
                }
                boolean glow = p.length <= 5 || !p[5].trim().equalsIgnoreCase("false");
                out.add(new ItemDrop(m, Math.max(1, Math.min(64, amt)), ch, p.length > 3 ? p[3].trim() : "", lore, glow));
            } catch (NumberFormatException ignored) {
                // bo qua dong sai dinh dang
            }
        }
    }

    /** Than that vo hinh (chi thay mo hinh 3D) khi la toan than hoac khong phai dang nguoi. */
    public boolean hiddenBody() { return modelEnabled && (modelFullBody || !shape.equals("HUMANOID")); }
    public String tier() { return tier; }
    public String shape() { return shape; }
    public String lore() { return lore; }
    public String musicSound() { return musicSound; }
    public int musicLength() { return musicLength; }
    public float musicVolume() { return musicVolume; }
    public List<String> requires() { return requires; }
    public List<ItemDrop> itemDrops() { return itemDrops; }
    public List<ItemDrop> firstKillItems() { return firstKillItems; }
    public List<String> firstKillCommands() { return firstKillCommands; }
    public boolean autoSpawn() { return auto; }
    public int respawnMinutes() { return respawnMinutes; }
    public List<Material> awakenBlocks() { return awakenBlocks; }
    public Color awakenGlow() { return awakenGlow; }
    public double awakenScale() { return awakenScale; }
    public Color accent() { return accent; }
    public String id() { return id; }
    public String displayName() { return displayName; }
    public EntityType entity() { return entity; }
    public double health() { return health; }
    public double scale() { return scale; }
    public double damage() { return damage; }
    public double speed() { return speed; }
    public double armor() { return armor; }
    public double knockbackResist() { return knockbackResist; }
    public double followRange() { return followRange; }
    public Material weapon() { return weapon; }
    public List<Material> armorItems() { return armorItems; }
    public BarColor barColor() { return barColor; }
    public BarStyle barStyle() { return barStyle; }
    public double skillDamage() { return skillDamage; }
    public double skillSize() { return skillSize; }
    public double castRange() { return castRange; }
    public boolean modelEnabled() { return modelEnabled; }
    public boolean modelFullBody() { return modelFullBody; }
    public List<Material> modelBlocks() { return modelBlocks; }
    public Color glow() { return glow; }
    public List<Phase> phases() { return phases; }
    public int exp() { return exp; }
    public List<String> commands() { return commands; }
    public List<Drop> drops() { return drops; }
    public double minDamageShare() { return minDamageShare; }
    public String deathStyle() { return deathStyle; }
    public int weight() { return weight; }
    public boolean secret() { return secret; }
    public int enrageSeconds() { return enrageSeconds; }
    public String summonName() { return Text.color(summonName); }
    public Material summonItem() { return summonItem; }
    public List<String> summonLore() { return summonLore; }
    public boolean summonGlow() { return summonGlow; }
}
