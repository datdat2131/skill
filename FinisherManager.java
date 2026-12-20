package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Nho don sat thuong cuoi cung tu ky nang va phat hieu ung ket lieu khi nan nhan chet. */
public final class FinisherManager implements Listener {

    private record Mark(UUID killer, int tick, String skill) {
    }

    private final AstraxSkillWeapon plugin;
    private final Map<UUID, Mark> marks = new HashMap<>();
    private final Map<UUID, String> lastSkill = new HashMap<>();

    public static final String[] STYLES = {"BLADE_RING", "DRAGON", "ASCENSION", "SPIRES", "METEOR", "VORTEX",
            "THIEN_LOI", "HUYET_NGUYET", "BACH_HO", "HU_KHONG", "LONG_HON", "BANG_PHONG",
            "KIEM_VU", "PHUONG_HOANG", "TINH_VAN", "AM_DAO",
            "THAN_PHAN", "VINH_HANG_BANG_TANG", "HU_VO_THON_PHE", "PHUONG_HOANG_TAI_SINH", "LOI_DE_CHUNG_CUC",
            "NHAT_THUC_HUY_DIET", "ASTRA_PHAN_QUYET"};

    /** Hieu ung cap Mythic / Divine. */
    public static boolean isMythic(String style) {
        return "ASTRA_PHAN_QUYET".equals(style);
    }

    /** Kieu dang duoc bat trong cau hinh (finisher.styles-enabled.KIEU, mac dinh bat). */
    public java.util.List<String> enabledStyles() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String st : STYLES) {
            if (plugin.getConfig().getBoolean("finisher.styles-enabled." + st, true)) {
                out.add(st);
            }
        }
        if (out.isEmpty()) {
            out.add(STYLES[0]);
        }
        return out;
    }

    /** Ghi nho ky nang vua ra chieu cua nguoi choi de chon hieu ung ket lieu rieng. */
    public void noteCast(UUID player, String skillId) {
        lastSkill.put(player, skillId);
    }

    public FinisherManager(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    /** Goi ngay sau khi ky nang gay sat thuong len muc tieu. */
    void mark(Player killer, LivingEntity target) {
        if (!plugin.getConfig().getBoolean("finisher.enabled", true)) {
            return;
        }
        int now = Bukkit.getCurrentTick();
        if (marks.size() > 256) {
            Iterator<Map.Entry<UUID, Mark>> it = marks.entrySet().iterator();
            while (it.hasNext()) {
                if (now - it.next().getValue().tick() > 5) {
                    it.remove();
                }
            }
        }
        marks.put(target.getUniqueId(), new Mark(killer.getUniqueId(), now, lastSkill.get(killer.getUniqueId())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent e) {
        LivingEntity victim = e.getEntity();
        Mark m = marks.remove(victim.getUniqueId());
        if (m == null && plugin.getConfig().getBoolean("finisher.melee-kills", false) && victim.getKiller() != null) {
            m = new Mark(victim.getKiller().getUniqueId(), Bukkit.getCurrentTick(), lastSkill.get(victim.getKiller().getUniqueId()));
        }
        if (m == null || !plugin.getConfig().getBoolean("finisher.enabled", true)) {
            return;
        }
        if (Bukkit.getCurrentTick() - m.tick() > 3) {
            return;
        }
        if (plugin.getConfig().getBoolean("finisher.players-only", true) && !(victim instanceof Player)) {
            return;
        }
        Player killer = Bukkit.getPlayer(m.killer());
        if (killer == null || !killer.isOnline() || !killer.hasPermission("asw.finisher")) {
            return;
        }
        if (plugin.effects().serverBusy()) {
            return;
        }
        com.astrax.skillweapon.vfx.VfxPrefs.Settings pref = plugin.vfx().prefs().get(killer.getUniqueId());
        if (!pref.kill) {
            return;
        }
        com.astrax.skillweapon.skill.SkillDefinition def = m.skill() == null ? null : plugin.registry().definition(m.skill());
        String style = plugin.getConfig().getString("finisher.style", "SKILL").toUpperCase(java.util.Locale.ROOT);
        if (style.equals("SKILL")) {
            style = def != null && !def.finisherStyle().isEmpty() ? def.finisherStyle() : "RANDOM";
        }
        String mine = pref.killStyle == null ? "AUTO" : pref.killStyle.toUpperCase(java.util.Locale.ROOT);
        if (!mine.equals("AUTO") && (mine.equals("RANDOM") || enabledStyles().contains(mine))) {
            style = mine;
        }
        java.util.List<String> mineOk = new java.util.ArrayList<>();
        for (String cand : enabledStyles()) {
            if (plugin.effectBooks().owns(killer, com.astrax.skillweapon.weapon.EffectBooks.Kind.FINISHER, cand)) {
                mineOk.add(cand);
            }
        }
        if (mineOk.isEmpty()) {
            return; // chua mo khoa kieu ket lieu nao
        }
        if (!mineOk.contains(style)) {
            style = mineOk.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(mineOk.size()));
        }
        play(killer, victim, style, def);
    }

    /** Phat hieu ung ket lieu (dung ca cho lenh thu /asw finisher). */
    public void play(Player killer, LivingEntity victim, String style, com.astrax.skillweapon.skill.SkillDefinition def) {
        play(killer, victim, style, def, true);
    }

    /** Nhu play nhung co the tat thong bao (dung cho xem truoc trong menu). */
    public void play(Player killer, LivingEntity victim, String style, com.astrax.skillweapon.skill.SkillDefinition def,
                     boolean announce) {
        org.bukkit.Location at = victim.getLocation();
        style = style.toUpperCase(java.util.Locale.ROOT);
        if (style.equals("RANDOM") || !java.util.Arrays.asList(STYLES).contains(style)) {
            java.util.List<String> pool = enabledStyles();
            style = pool.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(pool.size()));
        }
        if (def == null && !plugin.registry().definitions().isEmpty()) {
            def = plugin.registry().definitions().iterator().next();
        }
        if (announce) {
            announce(killer, victim, style);
        }
        switch (style) {
            case "DRAGON" -> plugin.effects().run(new DragonFinisherEffect(plugin, killer, victim, at));
            case "ASCENSION" -> plugin.effects().run(new AscensionFinisherEffect(plugin, killer, victim, at));
            case "SPIRES" -> plugin.effects().run(new ThemedFinisherEffect(plugin, killer, victim, at, def,
                    ThemedFinisherEffect.Theme.SPIRES));
            case "METEOR" -> plugin.effects().run(new ThemedFinisherEffect(plugin, killer, victim, at, def,
                    ThemedFinisherEffect.Theme.METEOR));
            case "VORTEX" -> plugin.effects().run(new ThemedFinisherEffect(plugin, killer, victim, at, def,
                    ThemedFinisherEffect.Theme.VORTEX));
            case "THIEN_LOI" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.THIEN_LOI));
            case "HUYET_NGUYET" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.HUYET_NGUYET));
            case "BACH_HO" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.BACH_HO));
            case "HU_KHONG" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.HU_KHONG));
            case "LONG_HON" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.LONG_HON));
            case "BANG_PHONG" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.BANG_PHONG));
            case "KIEM_VU" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.KIEM_VU));
            case "PHUONG_HOANG" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.PHUONG_HOANG));
            case "TINH_VAN" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.TINH_VAN));
            case "AM_DAO" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.AM_DAO));
            case "THAN_PHAN" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.THAN_PHAN));
            case "VINH_HANG_BANG_TANG" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.VINH_HANG_BANG_TANG));
            case "HU_VO_THON_PHE" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.HU_VO_THON_PHE));
            case "PHUONG_HOANG_TAI_SINH" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.PHUONG_HOANG_TAI_SINH));
            case "LOI_DE_CHUNG_CUC" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.LOI_DE_CHUNG_CUC));
            case "NHAT_THUC_HUY_DIET" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.NHAT_THUC_HUY_DIET));
            case "ASTRA_PHAN_QUYET" -> plugin.effects().run(new KillEffect(plugin, killer, victim, at, KillEffect.Theme.ASTRA_PHAN_QUYET));
            default -> plugin.effects().run(new FinisherEffect(plugin, killer, victim, at));
        }
    }

    private void announce(Player killer, LivingEntity victim, String style) {
        net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer legacy =
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection();
        killer.showTitle(net.kyori.adventure.title.Title.title(
                legacy.deserialize(plugin.messages().get("finisher.title")),
                legacy.deserialize(plugin.messages().get("finisher.subtitle", "victim", victim.getName())),
                net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(100),
                        java.time.Duration.ofMillis(1200), java.time.Duration.ofMillis(400))));
        double radius = plugin.getConfig().getDouble("finisher.announce-radius", 48) * (isMythic(style) ? 2 : 1);
        if (radius <= 0) {
            return;
        }
        String msg = plugin.messages().get("finisher.announce", "killer", killer.getName(),
                "victim", victim.getName(), "style", plugin.messages().get("finisher.styles." + style));
        double r2 = radius * radius;
        for (Player p : victim.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(victim.getLocation()) <= r2) {
                p.sendMessage(msg);
            }
        }
    }
}
