package com.astrax.skillweapon.boss;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.boss.BossDefinition.Drop;
import com.astrax.skillweapon.boss.BossDefinition.Phase;
import com.astrax.skillweapon.boss.BossDefinition.SkillUse;
import com.astrax.skillweapon.effect.BossModelEffect;
import com.astrax.skillweapon.effect.BossShapeEffect;
import com.astrax.skillweapon.effect.BossVisual;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.ThemedFinisherEffect;
import com.astrax.skillweapon.skill.SkillDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Quan ly boss: tao, AI ra chieu theo pha, thanh mau, phan thuong, spawn tu dong va vat pham trieu hoi. */
public final class BossManager implements Listener {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final int TICK = 5;

    private static final class Instance {
        final LivingEntity entity;
        final BossDefinition def;
        final BossBar bar;
        final Map<UUID, Double> damage = new HashMap<>();
        BossVisual model;
        boolean awakened;
        Sound musicSnd;
        boolean musicParsed;
        final Map<UUID, Long> music = new HashMap<>();
        final java.util.Set<UUID> seen = new java.util.HashSet<>();
        int phase = -1;
        long lastCast;
        long lastUlt;
        long lastMinionCast;
        String lastSkill = "";
        double baseSpeed;
        long spawnTick;
        long lastLeap;
        long lastBlink;
        int casts;
        boolean enraged;
        final List<UUID> minions = new ArrayList<>();

        Instance(LivingEntity entity, BossDefinition def, BossBar bar) {
            this.entity = entity;
            this.def = def;
            this.bar = bar;
        }
    }

    private final AstraxSkillWeapon plugin;
    private final Map<String, BossDefinition> defs = new LinkedHashMap<>();
    private final Map<UUID, Instance> alive = new HashMap<>();
    private final Map<UUID, Long> summonCooldown = new HashMap<>();
    private final NamespacedKey summonKey;
    private final NamespacedKey bossKey;
    private final NamespacedKey minionKey;
    private YamlConfiguration yaml = new YamlConfiguration();
    private BukkitTask task;
    private final BossData data;
    private long nextAuto;
    private int respawnCounter;
    private int autoCounter;

    public BossManager(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.summonKey = new NamespacedKey(plugin, "boss_summon");
        this.bossKey = new NamespacedKey(plugin, "boss_id");
        this.minionKey = new NamespacedKey(plugin, "boss_minion");
        this.data = new BossData(plugin);
    }

    /** Mau that toi da cua thuc the (boss.hp-cap); boss nhieu mau hon dung he so giam sat thuong. */
    private double hpCap() {
        return Math.max(20.0, plugin.getConfig().getDouble("boss.hp-cap", 1000.0));
    }

    private double barRange() {
        return Math.max(20.0, plugin.getConfig().getDouble("boss.bar-range", 80.0));
    }

    private double announceRange() {
        return Math.max(20.0, plugin.getConfig().getDouble("boss.announce-range", 100.0));
    }

    public BossData data() {
        return data;
    }

    /** 0 = THAP, 1 = TRUNG BINH, 2 = CAO (boss.quality). */
    private int quality() {
        String q = plugin.getConfig().getString("boss.quality", "HIGH").toUpperCase(Locale.ROOT);
        return q.equals("LOW") ? 0 : q.equals("MEDIUM") ? 1 : 2;
    }

    // ------------------------------------------------------------------ tai cau hinh / vong doi

    public void reload() {
        File f = new File(plugin.getDataFolder(), "bosses.yml");
        if (!f.exists()) {
            plugin.saveResource("bosses.yml", false);
        }
        yaml = YamlConfiguration.loadConfiguration(f);
        loadDefinitions();
        nextAuto = System.currentTimeMillis() + autoIntervalMs();
        data.load();
    }

    /** Nap lai dinh nghia boss (kem chinh sua tu GUI) ma khong dong vao du lieu nguoi choi. */
    public void reloadDefinitions() {
        File f = new File(plugin.getDataFolder(), "bosses.yml");
        yaml = YamlConfiguration.loadConfiguration(f);
        loadDefinitions();
    }

    /** Phan cau hinh (da ap chinh sua GUI) cua mot boss; dung cho GUI quan tri. */
    public org.bukkit.configuration.ConfigurationSection section(String id) {
        return yaml.getConfigurationSection("bosses." + id);
    }

    private void loadDefinitions() {
        defs.clear();
        var sec = yaml.getConfigurationSection("bosses");
        if (sec != null) {
            for (String id : sec.getKeys(false)) {
                var s = sec.getConfigurationSection(id);
                if (s != null) {
                    plugin.overrides().apply("bosses", id, s);
                    defs.put(id.toLowerCase(Locale.ROOT), new BossDefinition(id, s));
                }
            }
        }
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, TICK, TICK);
    }

    private void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** Goi khi tat plugin: xoa moi boss va thanh mau. */
    public void shutdown() {
        stop();
        removeAll(false);
        data.save();
    }

    public Map<String, BossDefinition> definitions() {
        return defs;
    }

    public BossDefinition definition(String id) {
        return id == null ? null : defs.get(id.toLowerCase(Locale.ROOT));
    }

    public int aliveCount() {
        return alive.size();
    }

    public int killAll() {
        return removeAll(true);
    }

    private int removeAll(boolean schedule) {
        int n = 0;
        for (Instance in : new ArrayList<>(alive.values())) {
            stopMusic(in);
            if (in.model != null) {
                in.model.retire();
            }
            if (schedule && in.def.respawnMinutes() > 0 && data.hasSpawnPoint(in.def.id())) {
                data.setRespawnAt(in.def.id(), System.currentTimeMillis() + in.def.respawnMinutes() * 60_000L);
            }
            in.bar.removeAll();
            removeMinions(in);
            if (in.entity.isValid()) {
                in.entity.remove();
            }
            n++;
        }
        alive.clear();
        return n;
    }

    // ------------------------------------------------------------------ tao boss

    public LivingEntity spawn(Location loc, BossDefinition def) {
        World w = loc.getWorld();
        if (w == null) {
            return null;
        }
        Entity en = w.spawnEntity(loc, def.entity());
        if (!(en instanceof LivingEntity le)) {
            en.remove();
            return null;
        }
        attr(le, Attribute.MAX_HEALTH, Math.min(def.health(), hpCap()));
        le.setHealth(Math.min(Math.min(def.health(), hpCap()), le.getMaxHealth()));
        attr(le, Attribute.SCALE, def.scale());
        attr(le, Attribute.ATTACK_DAMAGE, def.damage());
        attr(le, Attribute.MOVEMENT_SPEED, def.speed());
        attr(le, Attribute.ARMOR, def.armor());
        attr(le, Attribute.KNOCKBACK_RESISTANCE, def.knockbackResist());
        attr(le, Attribute.FOLLOW_RANGE, def.followRange());
        le.customName(LEGACY.deserialize(def.displayName()));
        le.setCustomNameVisible(true);
        le.setRemoveWhenFarAway(false);
        le.setPersistent(false);
        le.setCanPickupItems(false);
        le.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, PotionEffect.INFINITE_DURATION, 0, false, false));
        le.getPersistentDataContainer().set(bossKey, PersistentDataType.STRING, def.id());
        equip(le, def);
        if (def.hiddenBody()) {
            le.setInvisible(true);
        }

        BossBar bar = Bukkit.createBossBar(def.displayName(), def.barColor(), def.barStyle());
        Instance in = new Instance(le, def, bar);
        AttributeInstance sp = le.getAttribute(Attribute.MOVEMENT_SPEED);
        in.baseSpeed = sp == null ? def.speed() : sp.getBaseValue();
        in.lastCast = Bukkit.getCurrentTick() + 40;
        in.lastUlt = Bukkit.getCurrentTick() + 400;
        in.lastMinionCast = Bukkit.getCurrentTick() + 200;
        in.spawnTick = Bukkit.getCurrentTick();
        in.lastLeap = Bukkit.getCurrentTick() + 100;
        alive.put(le.getUniqueId(), in);

        if (def.modelEnabled()) {
            in.model = createVisual(le, def, false);
        }
        if (def.modelEnabled() && !def.modelBlocks().isEmpty() && quality() >= 1) {
            List<Material> mb = def.modelBlocks();
            plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, le, loc, mb.get(0),
                    mb.get(1 % mb.size()), def.glow(), org.bukkit.Color.WHITE, Math.max(3.0, def.scale() * 1.8),
                    20 * 60 * 60, le));
        }
        SkillDefinition intro = introDef(def);
        if (intro != null) {
            Flair.impact(plugin, le, loc, intro, 8.0);
            Flair.castFlair(plugin, le, intro);
        }
        Combat.sound(plugin, loc, Sound.ENTITY_WITHER_SPAWN, 1.6f, 0.8f);
        announceArrival(def, loc);
        return le;
    }

    private BossVisual createVisual(LivingEntity le, BossDefinition def, boolean awakened) {
        List<Material> blocks = awakened && !def.awakenBlocks().isEmpty() ? def.awakenBlocks() : def.modelBlocks();
        org.bukkit.Color glow = awakened ? def.awakenGlow() : def.glow();
        double scale = def.scale() * (awakened ? def.awakenScale() : 1.0);
        if (def.shape().equals("HUMANOID")) {
            BossModelEffect m = new BossModelEffect(plugin, le, blocks, glow, def.modelFullBody(), scale,
                    def.modelFullBody() ? def.weapon() : null);
            plugin.effects().run(m);
            return m;
        }
        if (def.shape().equals("DRAGON")) {
            com.astrax.skillweapon.effect.WesternDragonEffect w = new com.astrax.skillweapon.effect.WesternDragonEffect(plugin, le,
                    blocks, glow, def.accent(), scale, awakened);
            plugin.effects().run(w);
            return w;
        }
        BossShapeEffect.Shape sh;
        try {
            sh = BossShapeEffect.Shape.valueOf(def.shape());
        } catch (IllegalArgumentException ex) {
            sh = BossShapeEffect.Shape.CRYSTAL;
        }
        BossShapeEffect m = new BossShapeEffect(plugin, le, sh, blocks, glow, def.accent(), scale);
        plugin.effects().run(m);
        return m;
    }

    private String tierName(String tier) {
        return plugin.messages().get("bestiary.tier-" + tier.toLowerCase(Locale.ROOT));
    }

    /** Thong bao toan may chu khi boss cap cao xuat hien. */
    private void announceArrival(BossDefinition def, Location loc) {
        if (def.tier().equals("WORLD")) {
            return;
        }
        Bukkit.broadcast(LEGACY.deserialize(plugin.messages().get("boss.arrive", "name", def.displayName(),
                "tier", tierName(def.tier()), "world", loc.getWorld().getName())));
        if (plugin.getConfig().getBoolean("boss.announce-title", true) && (def.tier().equals("DIVINE")
                || def.tier().equals("SECRET") || def.tier().equals("FINAL"))) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.showTitle(net.kyori.adventure.title.Title.title(LEGACY.deserialize(def.displayName()),
                        LEGACY.deserialize(plugin.messages().get("boss.arrive-sub", "tier", tierName(def.tier()))),
                        net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(300),
                                java.time.Duration.ofMillis(2500), java.time.Duration.ofMillis(600))));
                p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, SoundCategory.MASTER, 0.6f, 0.7f);
            }
        }
    }

    private void attr(LivingEntity le, Attribute a, double v) {
        AttributeInstance ai = le.getAttribute(a);
        if (ai != null) {
            try {
                ai.setBaseValue(v);
            } catch (IllegalArgumentException ex) {
                // gia tri vuot gioi han cua may chu: giu nguyen
            }
        }
    }

    /** Boss nhieu mau hon hpCap(): giam sat thuong nhan vao de tong mau hieu dung dung bang cau hinh. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageScale(org.bukkit.event.entity.EntityDamageEvent ev) {
        Instance in = alive.get(ev.getEntity().getUniqueId());
        if (in != null && in.def.health() > hpCap()) {
            ev.setDamage(ev.getDamage() * (hpCap() / in.def.health()));
        }
    }

    private void equip(LivingEntity le, BossDefinition def) {
        EntityEquipment eq = le.getEquipment();
        if (eq == null) {
            return;
        }
        boolean hidden = def.hiddenBody();
        if (!hidden) {
            if (def.weapon() != null) {
                eq.setItemInMainHand(new ItemStack(def.weapon()));
            }
            for (Material m : def.armorItems()) {
                String n = m.name();
                ItemStack it = new ItemStack(m);
                if (n.endsWith("_HELMET")) {
                    eq.setHelmet(it);
                } else if (n.endsWith("_CHESTPLATE")) {
                    eq.setChestplate(it);
                } else if (n.endsWith("_LEGGINGS")) {
                    eq.setLeggings(it);
                } else if (n.endsWith("_BOOTS")) {
                    eq.setBoots(it);
                }
            }
        } else if (def.weapon() != null) {
            // giu vu khi trong tay that de AI van "nhin" nhu dang cam kiem nhung vo hinh vi boss invisible
            eq.setItemInMainHand(new ItemStack(def.weapon()));
        }
        eq.setItemInMainHandDropChance(0f);
        eq.setItemInOffHandDropChance(0f);
        eq.setHelmetDropChance(0f);
        eq.setChestplateDropChance(0f);
        eq.setLeggingsDropChance(0f);
        eq.setBootsDropChance(0f);
    }

    private SkillDefinition introDef(BossDefinition def) {
        for (Phase p : def.phases()) {
            for (SkillUse u : p.skills()) {
                SkillDefinition d = plugin.registry().definition(u.skillId());
                if (d != null) {
                    return d;
                }
            }
        }
        return plugin.registry().definitions().isEmpty() ? null : plugin.registry().definitions().iterator().next();
    }

    // ------------------------------------------------------------------ vong lap AI

    private void tick() {
        long now = Bukkit.getCurrentTick();
        for (Instance in : new ArrayList<>(alive.values())) {
            LivingEntity e = in.entity;
            if (!e.isValid() || e.isDead()) {
                stopMusic(in);
                in.bar.removeAll();
                alive.remove(e.getUniqueId());
                continue;
            }
            updateBar(in);
            updatePhase(in);
            music(in, now);
            enrage(in, now);
            Player target = acquire(in);
            maintainMinions(in, target);
            if (target != null) {
                tryLeap(in, target, now);
                tryBlink(in, target, now);
            }
            if (target != null && now - in.lastCast >= (long) (phaseOf(in).interval() * (in.enraged ? plugin.getConfig().getDouble("boss.enrage.cast-interval-multiplier", 0.6) : 1.0)) && phaseOf(in).skills().size() > 0) {
                tryCast(in, target, now);
            }
            if (target != null) {
                tryUltimate(in, target, now);
                minionCasts(in, target, now);
            }
        }
        autoSpawn();
        if (++respawnCounter % 20 == 0) {
            checkRespawns();
        }
    }

    private void enrage(Instance in, long now) {
        int sec = in.def.enrageSeconds();
        if (in.enraged || sec <= 0 || now - in.spawnTick < sec * 20L) {
            return;
        }
        in.enraged = true;
        in.bar.setColor(org.bukkit.boss.BarColor.RED);
        AttributeInstance dmg = in.entity.getAttribute(Attribute.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(dmg.getBaseValue() * plugin.getConfig().getDouble("boss.enrage.damage-multiplier", 1.5));
        }
        AttributeInstance sp = in.entity.getAttribute(Attribute.MOVEMENT_SPEED);
        if (sp != null) {
            sp.setBaseValue(sp.getBaseValue() * plugin.getConfig().getDouble("boss.enrage.speed-multiplier", 1.25));
        }
        Location at = in.entity.getLocation();
        SkillDefinition intro = introDef(in.def);
        if (intro != null) {
            Flair.impact(plugin, in.entity, at, intro, 10.0);
        }
        Combat.sound(plugin, at, Sound.ENTITY_WITHER_DEATH, 1.6f, 0.6f);
        broadcastNear(at, plugin.messages().get("boss.enrage", "name", in.def.displayName()));
    }

    private void tryLeap(Instance in, Player target, long now) {
        int every = phaseOf(in).leap();
        if (every <= 0 || now - in.lastLeap < every) {
            return;
        }
        LivingEntity e = in.entity;
        if (!e.isOnGround()) {
            return;
        }
        double dist = target.getLocation().distance(e.getLocation());
        if (dist < 6 || dist > 26) {
            return;
        }
        in.lastLeap = now;
        Location landing = target.getLocation().clone();
        Vector flat = landing.toVector().subtract(e.getLocation().toVector()).setY(0);
        double hv = Math.min(1.7, dist * 0.065);
        e.setVelocity(flat.normalize().multiply(hv).setY(0.95));
        Combat.sound(plugin, e.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.6f, 0.8f);
        double radius = 3.5 + in.def.scale();
        if (quality() >= 1) plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, e, landing,
                Material.RED_CONCRETE, Material.ORANGE_STAINED_GLASS, org.bukkit.Color.RED, org.bukkit.Color.ORANGE,
                radius, 22, null));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!e.isValid() || e.isDead()) {
                return;
            }
            Location at = e.getLocation();
            for (LivingEntity le : Combat.around(plugin, e, at, radius)) {
                Combat.hit(plugin, e, le, in.def.damage() * 1.3,
                        le.getLocation().toVector().subtract(at.toVector()).setY(0).normalize().multiply(1.2).setY(0.6));
            }
            SkillDefinition intro = introDef(in.def);
            if (intro != null) {
                Flair.impact(plugin, e, at, intro, radius + 1);
            }
            Combat.sound(plugin, at, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, 0.7f);
        }, 20L);
    }

    private void spawnMinions(Instance in, String spec) {
        if (spec == null || spec.isBlank()) {
            return;
        }
        String[] p = spec.split(":");
        org.bukkit.entity.EntityType type;
        try {
            type = org.bukkit.entity.EntityType.valueOf(p[0].trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return;
        }
        int count = 3;
        double hp = 40;
        try {
            if (p.length > 1) {
                count = Integer.parseInt(p[1].trim());
            }
            if (p.length > 2) {
                hp = Double.parseDouble(p[2].trim());
            }
        } catch (NumberFormatException ignored) {
            count = 3;
        }
        count = Math.max(1, Math.min(8, count));
        LivingEntity boss = in.entity;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            Location at = boss.getLocation().add(Math.cos(a) * 4, 0.5, Math.sin(a) * 4);
            Entity en = boss.getWorld().spawnEntity(at, type);
            if (!(en instanceof LivingEntity m)) {
                en.remove();
                continue;
            }
            attr(m, Attribute.MAX_HEALTH, hp);
            m.setHealth(Math.min(hp, m.getMaxHealth()));
            m.customName(LEGACY.deserialize(plugin.messages().get("boss.minion-name", "boss", in.def.displayName())));
            m.setCustomNameVisible(true);
            m.setRemoveWhenFarAway(false);
            m.setPersistent(false);
            m.getPersistentDataContainer().set(minionKey, PersistentDataType.BYTE, (byte) 1);
            in.minions.add(m.getUniqueId());
            SkillDefinition d = introDef(in.def);
            if (d != null) {
                Flair.shockwave(plugin, boss, at, d, 2.5);
            }
        }
        Combat.sound(plugin, boss.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 1.5f, 0.7f);
    }

    private void maintainMinions(Instance in, Player target) {
        in.minions.removeIf(id -> {
            Entity m = Bukkit.getEntity(id);
            return m == null || !m.isValid();
        });
        if (target == null) {
            return;
        }
        for (UUID id : in.minions) {
            if (Bukkit.getEntity(id) instanceof Mob m && m.getTarget() == null) {
                m.setTarget(target);
            }
        }
    }

    private void removeMinions(Instance in) {
        for (UUID id : in.minions) {
            Entity m = Bukkit.getEntity(id);
            if (m != null) {
                m.remove();
            }
        }
        in.minions.clear();
    }

    private Phase phaseOf(Instance in) {
        List<Phase> ph = in.def.phases();
        if (ph.isEmpty()) {
            return new Phase(100, List.of(), 80, 0, "", "", 0, false, null, 900, 0.0, 0);
        }
        return ph.get(Math.max(0, Math.min(in.phase, ph.size() - 1)));
    }

    private void updateBar(Instance in) {
        LivingEntity e = in.entity;
        double max = Math.max(1.0, e.getMaxHealth());
        double pct = Math.max(0.0, Math.min(1.0, e.getHealth() / max));
        in.bar.setProgress(pct);
        double shownMax = Math.max(max, in.def.health());
        in.bar.setTitle(plugin.messages().get("boss.bar", "name", in.def.displayName(),
                "hp", (int) Math.ceil(pct * shownMax), "max", (int) shownMax, "percent", (int) Math.ceil(pct * 100)));
        double r2 = barRange() * barRange();
        for (Player p : new ArrayList<>(in.bar.getPlayers())) {
            if (!p.isOnline() || p.getWorld() != e.getWorld() || p.getLocation().distanceSquared(e.getLocation()) > r2) {
                in.bar.removePlayer(p);
            }
        }
        for (Player p : e.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(e.getLocation()) <= r2) {
                in.bar.addPlayer(p);
                if (in.seen.add(p.getUniqueId())) {
                    data.markSeen(p.getUniqueId(), in.def.id());
                }
            }
        }
    }

    private void updatePhase(Instance in) {
        List<Phase> ph = in.def.phases();
        if (ph.isEmpty()) {
            return;
        }
        double pct = in.entity.getHealth() / Math.max(1.0, in.entity.getMaxHealth()) * 100.0;
        int idx = 0;
        for (int i = 0; i < ph.size(); i++) {
            if (pct <= ph.get(i).hpPercent()) {
                idx = i;
            }
        }
        if (idx <= in.phase) {
            return;
        }
        boolean first = in.phase < 0;
        in.phase = idx;
        Phase p = ph.get(idx);
        AttributeInstance sp = in.entity.getAttribute(Attribute.MOVEMENT_SPEED);
        if (sp != null) {
            sp.setBaseValue(in.baseSpeed * (1.0 + p.speedBoost()));
        }
        if (first) {
            return;
        }
        spawnMinions(in, p.minions());
        if (p.awaken()) {
            awaken(in);
        }
        Location at = in.entity.getLocation();
        SkillDefinition intro = introDef(in.def);
        if (intro != null) {
            Flair.impact(plugin, in.entity, at, intro, 9.0);
        }
        Combat.sound(plugin, at, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.6f, 0.7f);
        phaseShockwave(in, at, intro);
        if (!p.message().isEmpty()) {
            String m = plugin.messages().get("boss.phase", "name", in.def.displayName(),
                    "text", com.astrax.skillweapon.util.Text.color(p.message()));
            for (Player pl : in.entity.getWorld().getPlayers()) {
                if (pl.getLocation().distanceSquared(at) <= 80 * 80) {
                    pl.sendMessage(m);
                    pl.showTitle(net.kyori.adventure.title.Title.title(LEGACY.deserialize(in.def.displayName()),
                            LEGACY.deserialize(com.astrax.skillweapon.util.Text.color(p.message())),
                            net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(100),
                                    java.time.Duration.ofMillis(1500), java.time.Duration.ofMillis(400))));
                }
            }
        }
    }

    /** Thuc tinh: doi mo hinh 3D (khoi, mau), to hon va manh hon. */
    private void awaken(Instance in) {
        if (in.awakened) {
            return;
        }
        in.awakened = true;
        LivingEntity le = in.entity;
        attr(le, Attribute.SCALE, in.def.scale() * in.def.awakenScale());
        AttributeInstance dmg = le.getAttribute(Attribute.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(dmg.getBaseValue() * 1.25);
        }
        if (in.def.modelEnabled()) {
            if (in.model != null) {
                in.model.retire();
            }
            in.model = createVisual(le, in.def, true);
            List<Material> mb = in.def.awakenBlocks().isEmpty() ? in.def.modelBlocks() : in.def.awakenBlocks();
            if (!mb.isEmpty() && quality() >= 1) {
                plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, le, le.getLocation(),
                        mb.get(0), mb.get(1 % mb.size()), in.def.awakenGlow(), in.def.accent(),
                        Math.max(4.0, in.def.scale() * in.def.awakenScale() * 2.2), 20 * 60 * 60, le));
            }
        }
        Combat.sound(plugin, le.getLocation(), Sound.ENTITY_WITHER_BREAK_BLOCK, 1.8f, 0.6f);
        broadcastNear(le.getLocation(), plugin.messages().get("boss.awaken", "name", in.def.displayName()));
    }

    // ------------------------------------------------------------------ nhac boss

    private void music(Instance in, long now) {
        if (in.def.musicSound().isBlank() || !plugin.getConfig().getBoolean("boss.music.enabled", true)) {
            return;
        }
        if (!in.musicParsed) {
            in.musicParsed = true;
            in.musicSnd = SkillDefinition.parseSound(in.def.musicSound());
        }
        if (in.musicSnd == null) {
            return;
        }
        long len = in.def.musicLength() * 20L;
        java.util.Set<UUID> inRange = new java.util.HashSet<>();
        for (Player p : in.bar.getPlayers()) {
            inRange.add(p.getUniqueId());
            Long st = in.music.get(p.getUniqueId());
            if (st == null || now - st >= len) {
                p.playSound(p.getLocation(), in.musicSnd, SoundCategory.RECORDS,
                        (float) (in.def.musicVolume() * plugin.getConfig().getDouble("boss.music.volume-multiplier", 1.0)), 1.0f);
                in.music.put(p.getUniqueId(), now);
            }
        }
        var it = in.music.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            if (!inRange.contains(en.getKey())) {
                Player p = Bukkit.getPlayer(en.getKey());
                if (p != null) {
                    p.stopSound(in.musicSnd, SoundCategory.RECORDS);
                }
                it.remove();
            }
        }
    }

    private void stopMusic(Instance in) {
        if (in.musicSnd == null) {
            return;
        }
        for (UUID id : in.music.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.stopSound(in.musicSnd, SoundCategory.RECORDS);
            }
        }
        in.music.clear();
    }

    // ------------------------------------------------------------------ lich hoi sinh

    private boolean isAlive(String id) {
        for (Instance in : alive.values()) {
            if (in.def.id().equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** Dat diem hoi sinh co dinh cho boss (lenh /asw boss setspawn). */
    public void setSpawnPoint(BossDefinition def, Location at) {
        data.setSpawnPoint(def.id(), at);
        if (!isAlive(def.id())) {
            data.setRespawnAt(def.id(), 0L);
        }
    }

    private void checkRespawns() {
        long now = System.currentTimeMillis();
        for (BossDefinition d : defs.values()) {
            if (d.respawnMinutes() <= 0 || isAlive(d.id())) {
                continue;
            }
            Location pt = data.spawnPoint(d.id());
            if (pt == null || data.respawnAt(d.id()) > now) {
                continue;
            }
            data.clearRespawn(d.id());
            if (spawn(pt, d) != null) {
                Bukkit.broadcast(LEGACY.deserialize(plugin.messages().get("boss.respawned", "name", d.displayName(),
                        "world", pt.getWorld().getName(), "x", pt.getBlockX(), "y", pt.getBlockY(), "z", pt.getBlockZ())));
            }
        }
    }

    /** Ten cac boss yeu cau ma nguoi choi chua ha. */
    public List<String> missingRequirements(Player p, BossDefinition def) {
        List<String> miss = new ArrayList<>();
        for (String r : def.requires()) {
            if (data.kills(p.getUniqueId(), r) <= 0) {
                BossDefinition rd = definition(r);
                miss.add(rd == null ? r : rd.displayName());
            }
        }
        return miss;
    }

    private Player acquire(Instance in) {
        if (!(in.entity instanceof Mob mob)) {
            return null;
        }
        LivingEntity cur = mob.getTarget();
        double range = in.def.followRange();
        if (cur instanceof Player p && valid(p) && p.getWorld() == mob.getWorld()
                && p.getLocation().distanceSquared(mob.getLocation()) <= range * range) {
            return p;
        }
        Player best = null;
        double bd = range * range;
        for (Player p : mob.getWorld().getPlayers()) {
            if (!valid(p)) {
                continue;
            }
            double d = p.getLocation().distanceSquared(mob.getLocation());
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        mob.setTarget(best);
        return best;
    }

    private boolean valid(Player p) {
        GameMode gm = p.getGameMode();
        return p.isOnline() && !p.isDead() && (gm == GameMode.SURVIVAL || gm == GameMode.ADVENTURE);
    }

    private void tryCast(Instance in, Player target, long now) {
        LivingEntity e = in.entity;
        double dist = target.getLocation().distance(e.getLocation());
        if (dist > in.def.castRange() || !e.hasLineOfSight(target)) {
            return;
        }
        List<SkillUse> list = phaseOf(in).skills();
        SkillUse pick = list.get(ThreadLocalRandom.current().nextInt(list.size()));
        if (list.size() > 1 && pick.skillId().equals(in.lastSkill)) {
            pick = list.get(ThreadLocalRandom.current().nextInt(list.size()));
        }
        SkillDefinition d = plugin.registry().definition(pick.skillId());
        if (d == null || !d.enabled()) {
            return;
        }
        in.lastCast = now;
        in.lastSkill = pick.skillId();
        in.casts++;
        if (plugin.getConfig().getBoolean("boss.upgrade.chain.enabled", true) && list.size() >= 2
                && in.phase >= 1 && in.casts % Math.max(2, plugin.getConfig().getInt("boss.upgrade.chain.every-casts", 5)) == 0) {
            chainCast(in, target, list, now);
            return;
        }
        if (in.model != null) {
            in.model.raise(26);
        }
        Combat.sound(plugin, e.getLocation(), Sound.ENTITY_EVOKER_PREPARE_ATTACK, 1.5f, 0.8f);
        if (quality() >= 1) plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, e, target.getLocation(),
                Material.RED_STAINED_GLASS, Material.ORANGE_STAINED_GLASS, org.bukkit.Color.RED, d.accentColor(),
                3.0, 16, null));
        final SkillUse use = pick;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!e.isValid() || e.isDead() || !target.isOnline() || target.getWorld() != e.getWorld()) {
                return;
            }
            face(e, target);
            plugin.skills().castMob(e, d, boosted(d, use.level(), phaseOf(in)), in.def.skillDamage(), in.def.skillSize());
            comboFollowUp(in, target, use);
        }, 14L);
    }

    /** Chuoi chieu lien hoan: boss ra lien tiep nhieu skill khac nhau (cap cao hon), co bao truoc ro rang. */
    private void chainCast(Instance in, Player target, List<SkillUse> list, long now) {
        final LivingEntity e = in.entity;
        final int length = Math.max(2, Math.min(6, plugin.getConfig().getInt("boss.upgrade.chain.length", 3)));
        final int gap = Math.max(8, plugin.getConfig().getInt("boss.upgrade.chain.gap-ticks", 16));
        final int bonus = plugin.getConfig().getInt("boss.upgrade.chain.level-bonus", 1);
        final BossDefinition.Phase ph = phaseOf(in);
        in.lastCast = now + (long) length * gap;
        if (in.model != null) {
            in.model.raise(length * gap + 20);
        }
        e.setGlowing(true);
        Combat.sound(plugin, e.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 1.6f, 0.5f);
        Combat.sound(plugin, e.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.6f, 0.6f);
        if (quality() >= 1) {
            plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, e, e.getLocation(),
                    Material.RED_STAINED_GLASS, Material.WHITE_STAINED_GLASS, org.bukkit.Color.RED, org.bukkit.Color.WHITE,
                    Math.max(5.0, in.def.scale() * 2.0), 30, e));
        }
        List<SkillUse> pool = new ArrayList<>(list);
        java.util.Collections.shuffle(pool);
        for (int i = 0; i < length; i++) {
            final SkillUse use = pool.get(i % pool.size());
            final boolean last = i == length - 1;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (last) {
                    e.setGlowing(false);
                }
                if (!e.isValid() || e.isDead() || !target.isOnline() || target.getWorld() != e.getWorld()) {
                    e.setGlowing(false);
                    return;
                }
                SkillDefinition d = plugin.registry().definition(use.skillId());
                if (d == null || !d.enabled()) {
                    return;
                }
                face(e, target);
                Combat.sound(plugin, e.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 1.5f, 0.8f + 0.15f * pool.indexOf(use));
                plugin.skills().castMob(e, d, boosted(d, use.level() + bonus, ph), in.def.skillDamage() * 0.9, in.def.skillSize());
            }, 30L + (long) i * gap);
        }
    }

    /** Dich chuyen tuc thoi ra sau lung muc tieu khi o qua xa, roi ra chieu ngay. */
    private void tryBlink(Instance in, Player target, long now) {
        if (!plugin.getConfig().getBoolean("boss.upgrade.blink.enabled", true) || in.phase < 1) {
            return;
        }
        LivingEntity e = in.entity;
        long cd = (long) (plugin.getConfig().getDouble("boss.upgrade.blink.cooldown-seconds", 12.0) * 20);
        if (now - in.lastBlink < cd || e.getWorld() != target.getWorld()) {
            return;
        }
        double dist = target.getLocation().distance(e.getLocation());
        double min = plugin.getConfig().getDouble("boss.upgrade.blink.min-distance", 16.0);
        if (dist < min || dist > Math.max(min + 10, in.def.castRange() * 2.0)) {
            return;
        }
        org.bukkit.util.Vector dir = target.getLocation().toVector().subtract(e.getLocation().toVector()).setY(0);
        if (dir.lengthSquared() < 1.0) {
            return;
        }
        dir.normalize();
        Location dest = target.getLocation().clone().subtract(dir.multiply(Math.max(4.0, in.def.scale() * 1.6)));
        dest.setY(target.getLocation().getY());
        if (!dest.getBlock().isPassable() || !dest.clone().add(0, 1, 0).getBlock().isPassable()) {
            return;
        }
        in.lastBlink = now;
        SkillDefinition intro = introDef(in.def);
        Location from = e.getLocation();
        if (intro != null) {
            Flair.impact(plugin, e, from, intro, 5.0);
        }
        dest.setDirection(target.getLocation().toVector().subtract(dest.toVector()));
        e.teleport(dest);
        if (intro != null) {
            Flair.impact(plugin, e, dest, intro, 5.0);
        }
        Combat.sound(plugin, from, Sound.ENTITY_ENDERMAN_TELEPORT, 1.6f, 0.6f);
        Combat.sound(plugin, dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1.6f, 0.8f);
        in.lastCast = Math.min(in.lastCast, now - phaseOf(in).interval() + 12);
    }

    /** Song xung kich khi chuyen pha: hat lui va lam cham nguoi choi gan boss. */
    private void phaseShockwave(Instance in, Location at, SkillDefinition intro) {
        if (!plugin.getConfig().getBoolean("boss.upgrade.phase-shockwave.enabled", true)) {
            return;
        }
        double radius = plugin.getConfig().getDouble("boss.upgrade.phase-shockwave.radius", 14.0);
        double power = plugin.getConfig().getDouble("boss.upgrade.phase-shockwave.knockback", 1.6);
        int slow = (int) (plugin.getConfig().getDouble("boss.upgrade.phase-shockwave.slow-seconds", 3.0) * 20);
        if (intro != null) {
            Flair.shockwave(plugin, in.entity, at, intro, radius);
            Flair.starburst(plugin, in.entity, at, intro, radius * 0.8);
        }
        for (Player pl : at.getWorld().getPlayers()) {
            if (pl.getLocation().distanceSquared(at) > radius * radius || !valid(pl)) {
                continue;
            }
            org.bukkit.util.Vector push = pl.getLocation().toVector().subtract(at.toVector()).setY(0);
            if (push.lengthSquared() < 0.01) {
                push = new org.bukkit.util.Vector(1, 0, 0);
            }
            pl.setVelocity(push.normalize().multiply(power).setY(0.5));
            if (slow > 0) {
                pl.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS, slow, 1, false, false, true));
            }
        }
    }

    private int boosted(SkillDefinition d, int level, BossDefinition.Phase ph) {
        return Math.max(1, Math.min(d.maxLevel() + 2, level + ph.levelBonus()));
    }

    /** Ra don noi tiep: sau chieu dau, co ti le ra them mot chieu khac. */
    private void comboFollowUp(Instance in, Player target, SkillUse first) {
        BossDefinition.Phase ph = phaseOf(in);
        List<SkillUse> list = ph.skills();
        if (list.size() < 2 || ThreadLocalRandom.current().nextDouble() >= ph.combo()) {
            return;
        }
        SkillUse second = list.get(ThreadLocalRandom.current().nextInt(list.size()));
        if (second.skillId().equals(first.skillId())) {
            return;
        }
        SkillDefinition d2 = plugin.registry().definition(second.skillId());
        LivingEntity e = in.entity;
        if (d2 == null || !d2.enabled()) {
            return;
        }
        Combat.sound(plugin, e.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 1.4f, 1.3f);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!e.isValid() || e.isDead() || !target.isOnline() || target.getWorld() != e.getWorld()) {
                return;
            }
            face(e, target);
            plugin.skills().castMob(e, d2, boosted(d2, second.level(), ph), in.def.skillDamage() * 0.85, in.def.skillSize());
            if (in.model != null) {
                in.model.raise(20);
            }
        }, 22L);
    }

    /** Tuyet chieu: bao truoc ro rang, ra lau hon, sat thuong va pham vi lon hon. */
    private void tryUltimate(Instance in, Player target, long now) {
        BossDefinition.Phase ph = phaseOf(in);
        SkillUse u = ph.ultimate();
        LivingEntity e = in.entity;
        if (u == null || now - in.lastUlt < ph.ultimateTicks()
                || target.getLocation().distance(e.getLocation()) > in.def.castRange()) {
            return;
        }
        SkillDefinition d = plugin.registry().definition(u.skillId());
        if (d == null || !d.enabled()) {
            return;
        }
        in.lastUlt = now;
        in.lastCast = now + 70;
        if (in.model != null) {
            in.model.raise(70);
        }
        e.setGlowing(true);
        broadcastNear(e.getLocation(), plugin.messages().get("boss.ultimate-warn", "name", in.def.displayName(),
                "skill", d.displayName()));
        Combat.sound(plugin, e.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.6f, 0.5f);
        Combat.sound(plugin, e.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.8f, 0.6f);
        if (quality() >= 1) {
            plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, e, e.getLocation(),
                    Material.RED_STAINED_GLASS, Material.BLACK_STAINED_GLASS, org.bukkit.Color.RED, d.accentColor(),
                    Math.max(6.0, in.def.scale() * 2.4), 50, e));
            plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, e, target.getLocation(),
                    Material.RED_STAINED_GLASS, Material.ORANGE_STAINED_GLASS, org.bukkit.Color.RED, d.accentColor(),
                    7.0, 46, null));
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            e.setGlowing(false);
            if (!e.isValid() || e.isDead() || !target.isOnline() || target.getWorld() != e.getWorld()) {
                return;
            }
            face(e, target);
            plugin.skills().castMob(e, d, boosted(d, u.level(), ph), in.def.skillDamage() * 1.4, in.def.skillSize() * 1.15);
        }, 46L);
    }

    /** Quai nho (hau ve cua boss) cung biet ra chieu nhe. */
    private void minionCasts(Instance in, Player target, long now) {
        if (in.def.minionSkills().isEmpty() || in.minions.isEmpty() || now - in.lastMinionCast < in.def.minionCastTicks()) {
            return;
        }
        in.lastMinionCast = now;
        int casts = 0;
        for (UUID id : new ArrayList<>(in.minions)) {
            Entity en = Bukkit.getEntity(id);
            if (!(en instanceof LivingEntity m) || !m.isValid() || m.getWorld() != target.getWorld()
                    || m.getLocation().distanceSquared(target.getLocation()) > 30 * 30) {
                continue;
            }
            SkillUse use = in.def.minionSkills().get(ThreadLocalRandom.current().nextInt(in.def.minionSkills().size()));
            SkillDefinition d = plugin.registry().definition(use.skillId());
            if (d == null || !d.enabled()) {
                continue;
            }
            face(m, target);
            plugin.skills().castMob(m, d, use.level(), in.def.skillDamage() * 0.5, 0.8);
            if (++casts >= 2) {
                break;
            }
        }
    }

    private void face(LivingEntity e, LivingEntity t) {
        Location from = e.getEyeLocation();
        Vector to = t.getLocation().add(0, t.getHeight() * 0.5, 0).toVector().subtract(from.toVector());
        if (to.lengthSquared() < 1.0E-4) {
            return;
        }
        Location l = e.getLocation();
        l.setDirection(to);
        e.setRotation(l.getYaw(), l.getPitch());
    }

    // ------------------------------------------------------------------ su kien

    /** Entity co phai boss (hoac quai phu cua boss) khong. */
    public boolean isBoss(org.bukkit.entity.Entity e) {
        return e != null && (alive.containsKey(e.getUniqueId())
                || e.getPersistentDataContainer().has(bossKey, PersistentDataType.STRING)
                || e.getPersistentDataContainer().has(minionKey, PersistentDataType.BYTE));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent ev) {
        Instance in = alive.get(ev.getEntity().getUniqueId());
        if (in == null) {
            return;
        }
        Entity src = ev.getDamager();
        if (src instanceof Projectile pr && pr.getShooter() instanceof Entity shooter) {
            src = shooter;
        }
        if (src instanceof Player p) {
            in.damage.merge(p.getUniqueId(), ev.getFinalDamage(), Double::sum);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent ev) {
        if (ev.getEntity().getPersistentDataContainer().has(minionKey, PersistentDataType.BYTE)) {
            ev.getDrops().clear();
            ev.setDroppedExp(0);
            return;
        }
        Instance in = alive.remove(ev.getEntity().getUniqueId());
        if (in == null) {
            return;
        }
        stopMusic(in);
        in.bar.removeAll();
        removeMinions(in);
        ev.getDrops().clear();
        ev.setDroppedExp(in.def.exp());
        Location at = ev.getEntity().getLocation();
        deathShow(in, at);

        Player killer = ev.getEntity().getKiller();
        String killerName = killer == null ? "?" : killer.getName();
        broadcastNear(at, plugin.messages().get("boss.killed", "name", in.def.displayName(), "killer", killerName));
        rewards(in);
        if (in.def.respawnMinutes() > 0 && data.hasSpawnPoint(in.def.id())) {
            data.setRespawnAt(in.def.id(), System.currentTimeMillis() + in.def.respawnMinutes() * 60_000L);
            broadcastNear(at, plugin.messages().get("boss.respawn-info", "name", in.def.displayName(),
                    "minutes", in.def.respawnMinutes()));
        }
        data.save();
    }

    private void deathShow(Instance in, Location at) {
        SkillDefinition d = introDef(in.def);
        if (d == null) {
            return;
        }
        ThemedFinisherEffect.Theme theme;
        try {
            theme = ThemedFinisherEffect.Theme.valueOf(in.def.deathStyle());
        } catch (IllegalArgumentException ex) {
            theme = ThemedFinisherEffect.Theme.METEOR;
        }
        LivingEntity boss = in.entity;
        plugin.effects().run(new ThemedFinisherEffect(plugin, boss, boss, at, d, theme));
        Flair.impact(plugin, boss, at, d, 12.0);
        if (quality() < 1) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.effects().run(new ThemedFinisherEffect(plugin, boss, boss, at, d, ThemedFinisherEffect.Theme.VORTEX));
            Flair.impact(plugin, boss, at, d, 9.0);
        }, 16L);
        Combat.sound(plugin, at, Sound.ENTITY_ENDER_DRAGON_DEATH, 2.0f, 0.9f);
    }

    private void rewards(Instance in) {
        double total = 0;
        for (double v : in.damage.values()) {
            total += v;
        }
        if (total <= 0) {
            return;
        }
        List<Map.Entry<UUID, Double>> rank = new ArrayList<>(in.damage.entrySet());
        rank.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        int topN = Math.max(1, plugin.getConfig().getInt("boss.leaderboard.size", 5));
        String[] medals = {"&6&l🥇", "&7&l🥈", "&c&l🥉"};
        StringBuilder top = new StringBuilder();
        for (int i = 0; i < Math.min(topN, rank.size()); i++) {
            Player p = Bukkit.getPlayer(rank.get(i).getKey());
            String n = p == null ? Bukkit.getOfflinePlayer(rank.get(i).getKey()).getName() : p.getName();
            top.append(plugin.messages().get("boss.rank-line", "rank", i + 1, "player", n == null ? "?" : n,
                    "medal", i < medals.length ? medals[i] : "&b#" + (i + 1),
                    "damage", (int) Math.round(rank.get(i).getValue()),
                    "percent", (int) Math.round(rank.get(i).getValue() / total * 100))).append('\n');
        }
        String board = plugin.messages().get("boss.rank-header", "boss", in.def.displayName()) + "\n" + top.toString().trim();
        broadcastNear(in.entity.getLocation(), board);
        for (int i = topN; i < rank.size(); i++) {
            Player p = Bukkit.getPlayer(rank.get(i).getKey());
            if (p != null && p.isOnline()) {
                p.sendMessage(plugin.messages().get("boss.rank-own", "rank", i + 1,
                        "damage", (int) Math.round(rank.get(i).getValue()),
                        "percent", (int) Math.round(rank.get(i).getValue() / total * 100)));
            }
        }
        boolean first = !data.hasFirstKill(in.def.id());
        if (first) {
            Player top1 = Bukkit.getPlayer(rank.get(0).getKey());
            data.recordFirstKill(in.def.id(), top1 == null ? "?" : top1.getName());
            Bukkit.broadcast(LEGACY.deserialize(plugin.messages().get("boss.first-kill", "name", in.def.displayName(),
                    "player", top1 == null ? "?" : top1.getName())));
        }
        for (Map.Entry<UUID, Double> en : rank) {
            Player p = Bukkit.getPlayer(en.getKey());
            double share = en.getValue() / total * 100.0;
            if (p == null || !p.isOnline() || share < in.def.minDamageShare()) {
                continue;
            }
            data.addKill(p.getUniqueId(), in.def.id());
            boolean scaling = plugin.getConfig().getBoolean("boss.reward-scaling.enabled", true);
            double fullShare = Math.max(1.0, plugin.getConfig().getDouble("boss.reward-scaling.full-damage-percent", 25.0));
            double floor = Math.max(0.0, Math.min(1.0, plugin.getConfig().getDouble("boss.reward-scaling.min-factor", 0.15)));
            double topBonus = Math.max(1.0, plugin.getConfig().getDouble("boss.reward-scaling.top-bonus", 1.25));
            double factor = 1.0;
            if (scaling) {
                factor = floor + (1.0 - floor) * Math.min(1.0, share / fullShare);
                if (rank.get(0).getKey().equals(en.getKey())) {
                    factor *= topBonus;
                }
            }
            for (BossDefinition.ItemDrop id : in.def.itemDrops()) {
                if (ThreadLocalRandom.current().nextDouble(100.0) < Math.min(100.0, id.chance() * factor)) {
                    int amt = scaling ? Math.max(1, (int) Math.round(id.amount() * Math.min(1.0, factor))) : id.amount();
                    giveItem(p, new BossDefinition.ItemDrop(id.material(), amt, id.chance(), id.name(), id.lore(), id.glow()), in.def);
                }
            }
            if (first) {
                for (String c : in.def.firstKillCommands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("{player}", p.getName()));
                }
                for (BossDefinition.ItemDrop id : in.def.firstKillItems()) {
                    giveItem(p, id, in.def);
                }
                plugin.messages().send(p, "boss.first-kill-reward", "boss", in.def.displayName());
            }
            for (String c : in.def.commands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("{player}", p.getName()));
            }
            for (Drop d : in.def.drops()) {
                SkillDefinition sd = plugin.registry().definition(d.skillId());
                if (sd == null || ThreadLocalRandom.current().nextDouble(100.0) >= Math.min(100.0, d.chance() * factor)) {
                    continue;
                }
                ItemStack book = plugin.weapons().createBook(sd, d.level(), 1);
                for (ItemStack left : p.getInventory().addItem(book).values()) {
                    p.getWorld().dropItemNaturally(p.getLocation(), left);
                }
                plugin.messages().send(p, "boss.reward-book", "name", sd.displayName(), "level", d.level());
            }
            plugin.messages().send(p, "boss.reward", "boss", in.def.displayName(), "percent", (int) Math.round(share));
        }
    }

    private void giveItem(Player p, BossDefinition.ItemDrop d, BossDefinition boss) {
        ItemStack it = new ItemStack(d.material(), d.amount());
        ItemMeta m = it.getItemMeta();
        String shown = d.name().isBlank() ? d.material().name() : com.astrax.skillweapon.util.Text.color(d.name());
        if (!d.name().isBlank()) {
            m.displayName(LEGACY.deserialize(shown).decoration(TextDecoration.ITALIC, false));
        }
        List<Component> lore = new ArrayList<>();
        List<String> lines = d.lore().isEmpty() ? plugin.messages().list("boss.drop-lore", "boss", boss.displayName())
                : d.lore();
        for (String l : lines) {
            String t = com.astrax.skillweapon.util.Text.color(l.replace("{boss}", boss.displayName()));
            lore.add(LEGACY.deserialize(t).decoration(TextDecoration.ITALIC, false));
        }
        m.lore(lore);
        m.setEnchantmentGlintOverride(d.glow());
        it.setItemMeta(m);
        for (ItemStack left : p.getInventory().addItem(it).values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), left);
        }
        plugin.messages().send(p, "boss.reward-item", "item", shown, "amount", d.amount());
    }

    private void broadcastNear(Location at, String msg) {
        double r2 = announceRange() * announceRange();
        for (Player p : at.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(at) <= r2) {
                p.sendMessage(msg);
            }
        }
    }

    // ------------------------------------------------------------------ vat pham trieu hoi

    public ItemStack createSummonItem(BossDefinition def, int amount) {
        ItemStack it = new ItemStack(def.summonItem(), Math.max(1, Math.min(64, amount)));
        ItemMeta m = it.getItemMeta();
        m.displayName(LEGACY.deserialize(def.summonName()).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        List<String> lines = def.summonLore().isEmpty() ? plugin.messages().list("boss.summon-lore", "name",
                def.displayName(), "hp", (int) def.health()) : new ArrayList<>();
        for (String raw : def.summonLore()) {
            lines.add(com.astrax.skillweapon.util.Text.color(raw.replace("{name}", def.displayName())
                    .replace("{hp}", String.valueOf((int) def.health()))));
        }
        for (String l : lines) {
            lore.add(LEGACY.deserialize(l).decoration(TextDecoration.ITALIC, false));
        }
        m.lore(lore);
        m.setEnchantmentGlintOverride(def.summonGlow());
        m.addItemFlags(ItemFlag.values());
        m.getPersistentDataContainer().set(summonKey, PersistentDataType.STRING, def.id());
        it.setItemMeta(m);
        return it;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent ev) {
        if (ev.getHand() != EquipmentSlot.HAND
                || (ev.getAction() != Action.RIGHT_CLICK_BLOCK && ev.getAction() != Action.RIGHT_CLICK_AIR)) {
            return;
        }
        ItemStack item = ev.getItem();
        if (item == null || !item.hasItemMeta()) {
            return;
        }
        String id = item.getItemMeta().getPersistentDataContainer().get(summonKey, PersistentDataType.STRING);
        if (id == null) {
            return;
        }
        ev.setCancelled(true);
        Player p = ev.getPlayer();
        BossDefinition def = definition(id);
        if (def == null) {
            return;
        }
        if (!p.hasPermission("asw.boss.summon") && !p.hasPermission("asw.admin")) {
            plugin.messages().send(p, "general.no-permission");
            return;
        }
        long now = System.currentTimeMillis();
        long cdMs = plugin.getConfig().getLong("boss.summon-cooldown-seconds", 30) * 1000L;
        Long last = summonCooldown.get(p.getUniqueId());
        if (last != null && now - last < cdMs) {
            plugin.messages().send(p, "boss.summon-cooldown", "time", (cdMs - (now - last)) / 1000 + 1);
            return;
        }
        List<String> miss = missingRequirements(p, def);
        if (!miss.isEmpty() && !p.hasPermission("asw.admin")) {
            plugin.messages().send(p, "boss.requires", "boss", def.displayName(), "list", String.join("&7, ", miss));
            return;
        }
        if (alive.size() >= plugin.getConfig().getInt("boss.max-alive", 3)) {
            plugin.messages().send(p, "boss.too-many");
            return;
        }
        Location at;
        Block b = ev.getClickedBlock();
        if (b != null) {
            Block rel = b.getRelative(ev.getBlockFace() == null ? BlockFace.UP : ev.getBlockFace());
            at = rel.getLocation().add(0.5, 0, 0.5);
        } else {
            at = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(5));
        }
        summonCooldown.put(p.getUniqueId(), now);
        item.setAmount(item.getAmount() - 1);
        LivingEntity boss = spawn(at, def);
        if (boss != null) {
            Bukkit.broadcast(LEGACY.deserialize(plugin.messages().get("boss.summoned", "player", p.getName(),
                    "name", def.displayName())));
        }
    }

    // ------------------------------------------------------------------ spawn tu dong

    private long autoIntervalMs() {
        return Math.max(1L, plugin.getConfig().getLong("boss.auto-spawn.interval-minutes", 60)) * 60_000L;
    }

    private void autoSpawn() {
        if (!plugin.getConfig().getBoolean("boss.auto-spawn.enabled", false) || defs.isEmpty()) {
            return;
        }
        if (++autoCounter % 20 != 0) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextAuto) {
            return;
        }
        nextAuto = now + autoIntervalMs();
        if (alive.size() >= plugin.getConfig().getInt("boss.auto-spawn.max-alive", 1)) {
            return;
        }
        List<String> worlds = plugin.getConfig().getStringList("boss.auto-spawn.worlds");
        List<Player> pool = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (valid(p) && (worlds.isEmpty() || worlds.contains(p.getWorld().getName()))) {
                pool.add(p);
            }
        }
        if (pool.size() < plugin.getConfig().getInt("boss.auto-spawn.min-players", 1)) {
            return;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Player anchor = pool.get(r.nextInt(pool.size()));
        double min = plugin.getConfig().getDouble("boss.auto-spawn.min-distance", 40);
        double max = Math.max(min + 1, plugin.getConfig().getDouble("boss.auto-spawn.max-distance", 100));
        World w = anchor.getWorld();
        for (int attempt = 0; attempt < 12; attempt++) {
            double a = r.nextDouble(Math.PI * 2);
            double d = min + r.nextDouble(max - min);
            int x = (int) Math.floor(anchor.getLocation().getX() + Math.cos(a) * d);
            int z = (int) Math.floor(anchor.getLocation().getZ() + Math.sin(a) * d);
            if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            int y = w.getHighestBlockYAt(x, z);
            Block ground = w.getBlockAt(x, y, z);
            if (ground.isLiquid() || !ground.getType().isSolid() && ground.getType() != Material.SNOW) {
                continue;
            }
            Location at = new Location(w, x + 0.5, y + 1, z + 0.5);
            BossDefinition def = pickWeighted();
            if (def == null || spawn(at, def) == null) {
                return;
            }
            Bukkit.broadcast(LEGACY.deserialize(plugin.messages().get("boss.auto-announce", "name", def.displayName(),
                    "world", w.getName(), "x", x, "y", y + 1, "z", z, "player", anchor.getName())));
            return;
        }
    }

    private BossDefinition pickWeighted() {
        double chance = plugin.getConfig().getDouble("boss.auto-spawn.secret-chance", 0.05);
        if (ThreadLocalRandom.current().nextDouble() < chance) {
            List<BossDefinition> secrets = new ArrayList<>();
            for (BossDefinition d : defs.values()) {
                if (d.secret() && d.autoSpawn()) {
                    secrets.add(d);
                }
            }
            if (!secrets.isEmpty()) {
                return secrets.get(ThreadLocalRandom.current().nextInt(secrets.size()));
            }
        }
        int total = 0;
        for (BossDefinition d : defs.values()) {
            if (!d.secret() && d.autoSpawn()) {
                total += d.weight();
            }
        }
        if (total <= 0) {
            return null;
        }
        int roll = ThreadLocalRandom.current().nextInt(total);
        for (BossDefinition d : defs.values()) {
            if (d.secret() || !d.autoSpawn()) {
                continue;
            }
            roll -= d.weight();
            if (roll < 0) {
                return d;
            }
        }
        return null;
    }
}
