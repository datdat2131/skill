package com.astrax.skillweapon.vfx;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.skill.SkillDefinition;
import com.astrax.skillweapon.weapon.SkillBinding;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * He thong Combat VFX: bat su kien vung kiem / danh trung, tao duong chem, va cham, chi mang va combo
 * bang Display Entity (khong dung particle mac dinh).
 */
public final class CombatVfx implements Listener {

    private static final double[] ROLLS = {-30, 30, -55, 55};

    private static final class State {
        int combo;
        long lastSwing = -1000;
        long lastSlash = -1000;
        double lastRoll;
        final Deque<Long> active = new ArrayDeque<>();
    }

    private final AstraxSkillWeapon plugin;
    private final VfxConfig config;
    private final VfxPrefs prefs;
    private final Map<UUID, State> states = new HashMap<>();

    public CombatVfx(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        this.config = new VfxConfig(plugin);
        this.prefs = new VfxPrefs(plugin);
    }

    public VfxConfig config() {
        return config;
    }

    public VfxPrefs prefs() {
        return prefs;
    }

    public void reload() {
        config.reload();
        prefs.load();
    }

    public void shutdown() {
        prefs.saveIfDirty();
    }

    // ------------------------------------------------------------------ tien ich

    private static long now() {
        return Bukkit.getCurrentTick();
    }

    private State state(Player p) {
        return states.computeIfAbsent(p.getUniqueId(), k -> new State());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        states.remove(e.getPlayer().getUniqueId());
        prefs.saveIfDirty();
    }

    /** Chat luong thuc te cho nguoi choi: gioi han theo may chu, ha 1 bac khi TPS thap. */
    public VfxQuality quality(VfxPrefs.Settings st) {
        VfxQuality q = config.serverQuality();
        if (st.quality != null) {
            q = VfxQuality.min(q, st.quality);
        }
        if (config.flag("auto-quality.enabled", true)) {
            try {
                if (Bukkit.getTPS()[0] < config.num("auto-quality.tps-below", 18.0)) {
                    q = q.lower();
                }
            } catch (Throwable ignored) {
                // may chu khong ho tro getTPS
            }
        }
        return q;
    }

    /** He so so luong Display cua mot hieu ung theo chat luong: nguoi choi theo cai dat rieng, boss theo vfx.yml. */
    public double effectFactor(org.bukkit.entity.Entity owner) {
        VfxQuality q;
        if (owner instanceof Player p) {
            q = quality(prefs.get(p.getUniqueId()));
        } else {
            q = VfxQuality.parse(config.str("boss-effect-quality", "SERVER"), config.serverQuality());
            q = VfxQuality.min(q, config.serverQuality());
        }
        return Math.max(0.1, config.num("effect-quality-factors." + q.name(), switch (q) {
            case LOW -> 0.35;
            case MEDIUM -> 0.65;
            default -> 1.0;
        }));
    }

    private boolean isWeapon(ItemStack it) {
        if (it == null || it.getType().isAir()) {
            return false;
        }
        String n = it.getType().name();
        for (String suffix : config.yaml().getStringList("slash-trail.weapons")) {
            if (n.endsWith(suffix.toUpperCase(Locale.ROOT))) {
                return true;
            }
        }
        return config.flag("slash-trail.include-bound-weapons", true) && it.hasItemMeta() && plugin.weapons().isWeapon(it);
    }

    /** Nguyen to hien tai: theo lua chon; AUTO = theo ky nang tren vu khi roi toi chat lieu vu khi. */
    public VfxElement element(Player p, ItemStack hand, VfxPrefs.Settings st) {
        if (!config.flag("elemental.enabled", true) || !st.elemental) {
            return config.neutral();
        }
        String pick = st.element == null ? "AUTO" : st.element;
        if (pick.equalsIgnoreCase("AUTO")) {
            pick = config.str("elemental.default", "AUTO");
        }
        if (!pick.equalsIgnoreCase("AUTO")) {
            return config.element(pick);
        }
        return auto(hand);
    }

    private VfxElement auto(ItemStack hand) {
        List<VfxElement> all = config.selectable();
        if (all.isEmpty()) {
            return config.neutral();
        }
        if (hand != null && hand.hasItemMeta()) {
            for (SkillBinding b : plugin.weapons().read(hand)) {
                SkillDefinition d = plugin.registry().definition(b.skillId());
                if (d == null) {
                    continue;
                }
                Color c = d.glowColor();
                VfxElement best = null;
                double bestD = Double.MAX_VALUE;
                for (VfxElement e : all) {
                    double dr = c.getRed() - e.glow().getRed();
                    double dg = c.getGreen() - e.glow().getGreen();
                    double db = c.getBlue() - e.glow().getBlue();
                    double dist = dr * dr + dg * dg + db * db;
                    if (dist < bestD) {
                        bestD = dist;
                        best = e;
                    }
                }
                if (best != null) {
                    return best;
                }
            }
        }
        if (hand != null) {
            ConfigurationSection map = config.yaml().getConfigurationSection("elemental.auto-by-material");
            if (map != null) {
                String n = hand.getType().name();
                for (String key : map.getKeys(false)) {
                    if (n.startsWith(key.toUpperCase(Locale.ROOT)) || n.contains(key.toUpperCase(Locale.ROOT))) {
                        return config.element(map.getString(key, "neutral"));
                    }
                }
            }
        }
        return config.neutral();
    }

    private SlashStyle pickStyle(Player p, VfxPrefs.Settings st, int combo, boolean[] finisher) {
        int every = config.integer("combo.finisher-every", 4);
        boolean comboOn = config.flag("combo.enabled", true) && st.combo;
        finisher[0] = comboOn && every > 0 && combo > 0 && combo % every == 0;
        SlashStyle chosen = SlashStyle.parse(st.style);
        if (chosen != null && (!config.styleEnabled(chosen) || !ownsSlash(p, chosen))) {
            chosen = null;
        }
        if (chosen != null) {
            return chosen;
        }
        if (finisher[0]) {
            SlashStyle f = SlashStyle.parse(config.str("combo.finisher-style", "DIVINE_IMPACT"));
            if (f != null && config.styleEnabled(f) && ownsSlash(p, f)) {
                return f;
            }
        }
        List<String> pattern = config.yaml().getStringList("combo.pattern");
        List<SlashStyle> list = new ArrayList<>();
        for (String s : pattern) {
            SlashStyle x = SlashStyle.parse(s);
            if (x != null && config.styleEnabled(x) && ownsSlash(p, x)) {
                list.add(x);
            }
        }
        if (list.isEmpty()) {
            for (SlashStyle any : SlashStyle.values()) {
                if (config.styleEnabled(any) && ownsSlash(p, any)) {
                    return any;
                }
            }
            return SlashStyle.CRESCENT;
        }
        return list.get(Math.floorMod(combo - 1, list.size()));
    }

    private boolean gated(Player p, State s) {
        long t = now();
        while (!s.active.isEmpty() && s.active.peekFirst() <= t) {
            s.active.pollFirst();
        }
        if (s.active.size() >= config.integer("limits.max-active-per-player", 3)) {
            return true;
        }
        return plugin.effects().displayCount() > config.integer("limits.skip-above-total-displays", 650);
    }

    // ------------------------------------------------------------------ vung kiem

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent e) {
        if (e.getAnimationType() != PlayerAnimationType.ARM_SWING || !config.enabled()
                || !config.flag("slash-trail.enabled", true)) {
            return;
        }
        Player p = e.getPlayer();
        VfxPrefs.Settings st = prefs.get(p.getUniqueId());
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (!st.slash || !isWeapon(hand) || !p.hasPermission("asw.vfx")) {
            return;
        }
        State s = state(p);
        long t = now();
        if (slashLocked(p)) {
            return;
        }
        boolean swingMode = trigger().equals("SWING");
        if (swingMode && t - s.lastSlash < config.integer("slash-trail.min-ticks-between", 4)) {
            return;
        }
        if (swingMode && config.flag("slash-trail.ignore-block-swing", true) && miningBlock(p)) {
            return;
        }
        // combo: dem lien tiep trong cua so thoi gian
        int window = config.integer("combo.window-ticks", 28);
        s.combo = t - s.lastSwing <= window ? s.combo + 1 : 1;
        s.lastSwing = t;
        if (!swingMode) {
            return; // duong kiem se ve luc danh trung (onHit)
        }
        s.lastSlash = t;
        if (gated(p, s)) {
            return;
        }
        spawnSlash(p, s, st, hand, null, null);
    }

    /** Khi nao ve duong kiem: HIT_PLAYER (chi khi chem trung nguoi choi), HIT_ENTITY (trung sinh vat), SWING (moi lan vung). */
    /** Duong kiem la "cao cap": phai ep Sach Duong Kiem vao vu khi moi hien (premium.slash-requires-book). */
    private boolean slashLocked(Player p) {
        return plugin.effectBooks().owned(p, com.astrax.skillweapon.weapon.EffectBooks.Kind.SLASH).isEmpty();
    }

    private boolean ownsSlash(Player p, SlashStyle x) {
        return plugin.effectBooks().owns(p, com.astrax.skillweapon.weapon.EffectBooks.Kind.SLASH, x.name());
    }

    private String trigger() {
        return config.str("slash-trail.trigger", "HIT_PLAYER").toUpperCase(Locale.ROOT);
    }

    private boolean miningBlock(Player p) {
        if (p.getTargetBlockExact(5) == null) {
            return false;
        }
        Location eye = p.getEyeLocation();
        RayTraceResult hit = p.getWorld().rayTraceEntities(eye, eye.getDirection(), 4.5, 0.35, en -> en != p && en instanceof LivingEntity);
        return hit == null;
    }

    /** Tao mot vet chem. styleOverride / paletteOverride dung cho xem thu. */
    private void spawnSlash(Player p, State s, VfxPrefs.Settings st, ItemStack hand, SlashStyle styleOverride, VfxElement elementOverride) {
        boolean[] finisher = new boolean[1];
        SlashStyle style = styleOverride != null ? styleOverride : pickStyle(p, st, s.combo, finisher);
        VfxElement element = elementOverride != null ? elementOverride : element(p, hand, st);
        VfxElement palette = style.fixedPalette() && config.stylePalette(style) != null ? config.stylePalette(style) : element;
        VfxQuality q = quality(st);
        boolean comboOn = config.flag("combo.enabled", true) && st.combo && styleOverride == null;
        int combo = comboOn ? s.combo : 0;

        double bonus = 0;
        if (comboOn) {
            bonus = Math.min(config.num("combo.max-size-bonus", 0.5), config.num("combo.size-per-combo", 0.06) * Math.max(0, combo - 1));
            if (finisher[0]) {
                bonus += 0.25;
            }
        }
        double scale = config.num("slash-trail.size-multiplier", 1.0) * (1 + bonus);
        int idx = Math.floorMod(Math.max(0, s.combo - 1), ROLLS.length);
        double jitter = ThreadLocalRandom.current().nextDouble(-6, 6);
        double roll = Math.toRadians(ROLLS[idx] + jitter);
        boolean reverse = idx % 2 == 1;
        Vector fwd = p.getEyeLocation().getDirection();
        double radius = config.num("slash-trail.length", 2.7);
        double dist = config.num("slash-trail.distance", 2.4);
        double tilt = config.num("slash-trail.plane-tilt-degrees", 40);
        int cap = config.cap(q);
        String motif = palette.motif();
        long life = 26;
        String styleSound = config.str("styles." + style.key() + ".sound", "");
        if (!styleSound.isBlank() && config.flag("slash-trail.style-sounds", true)) {
            Sound ss = com.astrax.skillweapon.skill.SkillDefinition.parseSound(styleSound);
            if (ss != null) {
                Combat.sound(plugin, p.getEyeLocation(), ss, style.tier().isEmpty() ? 0.5f : 1.0f, style.tier().isEmpty() ? 1.3f : 1.0f);
            }
        }

        if (style == SlashStyle.CROSS) {
            plugin.effects().run(new SlashEffect(plugin, p, new SlashEffect.Spec(fwd, Math.toRadians(42), false, style, palette, motif,
                    q, cap / 2, radius, dist, tilt, scale, 0.65, 0, combo)));
            plugin.effects().run(new SlashEffect(plugin, p, new SlashEffect.Spec(fwd, Math.toRadians(-42), true, style, palette, motif,
                    q, cap / 2, radius, dist, tilt, scale, 0.65, 2, combo)));
            s.lastRoll = Math.toRadians(42);
        } else {
            if (style == SlashStyle.DIVINE_IMPACT) {
                roll = Math.toRadians(90 + jitter * 0.5);
                reverse = true;
            }
            plugin.effects().run(new SlashEffect(plugin, p, new SlashEffect.Spec(fwd, roll, reverse, style, palette, motif,
                    q, cap, radius, dist, tilt, scale, 1.0, 0, combo)));
            s.lastRoll = roll;
        }
        s.active.addLast(now() + life);

        Sound snd = palette.sound() != null ? palette.sound() : Sound.ENTITY_PLAYER_ATTACK_SWEEP;
        float pitch = 1.0f + 0.05f * Math.min(Math.max(combo - 1, 0), 8);
        Combat.sound(plugin, p.getLocation(), snd, finisher[0] ? 1.0f : 0.65f, finisher[0] ? 0.7f : pitch);
        if (finisher[0]) {
            Combat.sound(plugin, p.getLocation(), Sound.ITEM_TRIDENT_THUNDER, 0.5f, 1.4f);
        }
        if (comboOn && config.flag("combo.text", true) && combo >= config.integer("combo.text-from", 3) && q.ordinal() >= 1) {
            Location at = p.getEyeLocation().add(fwd.clone().multiply(1.7)).add(0, 0.45, 0);
            plugin.effects().run(new FloatText(plugin, p, at, config.str("combo.text-format", "&b&l✦ COMBO &f×{combo}")
                    .replace("{combo}", String.valueOf(combo)), palette.glow(), 0.8f + Math.min(0.5f, combo * 0.04f), 18, 0.5));
        }
    }

    // ------------------------------------------------------------------ danh trung

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity victim)
                || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK || Combat.skillDamage || !config.enabled()) {
            return;
        }
        VfxPrefs.Settings st = prefs.get(p.getUniqueId());
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (!isWeapon(hand) || !p.hasPermission("asw.vfx")) {
            return;
        }
        String trig = trigger();
        if (st.slash && config.flag("slash-trail.enabled", true) && !trig.equals("SWING") && !slashLocked(p)
                && (trig.equals("HIT_ENTITY") || victim instanceof Player)) {
            State hs = state(p);
            long ht = now();
            if (ht - hs.lastSlash >= config.integer("slash-trail.min-ticks-between", 4) && !gated(p, hs)) {
                hs.lastSlash = ht;
                if (hs.combo < 1) {
                    hs.combo = 1;
                }
                spawnSlash(p, hs, st, hand, null, null);
            }
        }
        boolean impactOn = config.flag("hit-impact.enabled", true) && st.impact;
        boolean crit = config.flag("critical.enabled", true) && st.crit && isCrit(p);
        if (!impactOn && !crit) {
            return;
        }
        State s = state(p);
        if (gated(p, s)) {
            return;
        }
        VfxQuality q = quality(st);
        VfxElement element = element(p, hand, st);
        SlashStyle style = SlashStyle.parse(st.style);
        VfxElement palette = style != null && style.fixedPalette() && config.stylePalette(style) != null
                ? config.stylePalette(style) : element;
        Location at = victim.getLocation().add(0, victim.getHeight() * 0.6, 0);
        Vector toward = p.getLocation().toVector().subtract(victim.getLocation().toVector()).setY(0);
        if (toward.lengthSquared() > 1.0E-4) {
            at.add(toward.normalize().multiply(Math.min(0.4, victim.getWidth() * 0.4)));
        }
        Vector dir = victim.getLocation().toVector().subtract(p.getLocation().toVector());
        double scale = config.num("hit-impact.size-multiplier", 1.0)
                * (1 + Math.min(0.4, 0.04 * Math.max(0, s.combo - 1)));
        plugin.effects().run(new HitImpactEffect(plugin, p, at, dir, palette, q, scale, crit, s.lastRoll));
        s.active.addLast(now() + 16);

        if (impactOn && config.flag("hit-impact.sound", true) && !crit) {
            Combat.sound(plugin, at, Sound.ENTITY_PLAYER_ATTACK_STRONG, 0.5f, 1.2f);
        }
        if (crit) {
            Sound main = com.astrax.skillweapon.skill.SkillDefinition.parseSound(config.str("critical.sound", "ENTITY_PLAYER_ATTACK_CRIT"));
            Sound extra = com.astrax.skillweapon.skill.SkillDefinition.parseSound(config.str("critical.sound-extra", ""));
            Combat.sound(plugin, at, main != null ? main : Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.1f, 1.0f);
            if (extra != null) {
                Combat.sound(plugin, at, extra, (float) config.num("critical.sound-extra-volume", 0.35), 1.6f);
            }
            if (config.flag("critical.text", true) && q.ordinal() >= 1) {
                String txt = config.str("critical.text-format", "&c&l✦ CRIT &f{damage}")
                        .replace("{damage}", String.format(Locale.ROOT, "%.1f", e.getFinalDamage()));
                plugin.effects().run(new FloatText(plugin, p, at.clone().add(0, 0.6, 0), txt, palette.glow(), 1.1f, 22, 0.9));
            }
        }
    }

    private boolean isCrit(Player p) {
        boolean vanilla = p.getFallDistance() > 0.0f && !p.isOnGround() && !p.isClimbing() && !p.isInWater()
                && !p.isSprinting() && !p.isInsideVehicle() && !p.hasPotionEffect(PotionEffectType.BLINDNESS)
                && p.getAttackCooldown() >= 0.9f;
        if (vanilla) {
            return true;
        }
        double extra = config.num("critical.extra-chance-percent", 0);
        return extra > 0 && ThreadLocalRandom.current().nextDouble() * 100.0 < extra;
    }

    // ------------------------------------------------------------------ xem thu

    /** Xem thu mot kieu chem truoc mat nguoi choi (dung trong menu). */
    public void preview(Player p, SlashStyle style, String elementId) {
        VfxPrefs.Settings st = prefs.get(p.getUniqueId());
        State s = state(p);
        s.combo = Math.max(1, s.combo);
        VfxElement el = elementId == null || elementId.equalsIgnoreCase("AUTO") ? element(p, p.getInventory().getItemInMainHand(), st)
                : config.element(elementId);
        spawnSlash(p, s, st, p.getInventory().getItemInMainHand(), style, el);
        // va cham mau o diem giua truoc mat
        VfxElement palette = style.fixedPalette() && config.stylePalette(style) != null ? config.stylePalette(style) : el;
        Location at = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(3.2)).add(0, -0.4, 0);
        plugin.effects().run(new HitImpactEffect(plugin, p, at, p.getEyeLocation().getDirection(), palette, quality(st), 1.0, false, s.lastRoll));
    }
}
