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

    public static final String[] STYLES = {"BLADE_RING", "DRAGON", "ASCENSION", "SPIRES", "METEOR", "VORTEX"};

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
        com.astrax.skillweapon.skill.SkillDefinition def = m.skill() == null ? null : plugin.registry().definition(m.skill());
        String style = plugin.getConfig().getString("finisher.style", "SKILL").toUpperCase(java.util.Locale.ROOT);
        if (style.equals("SKILL")) {
            style = def != null && !def.finisherStyle().isEmpty() ? def.finisherStyle() : "RANDOM";
        }
        play(killer, victim, style, def);
    }

    /** Phat hieu ung ket lieu (dung ca cho lenh thu /asw finisher). */
    public void play(Player killer, LivingEntity victim, String style, com.astrax.skillweapon.skill.SkillDefinition def) {
        org.bukkit.Location at = victim.getLocation();
        style = style.toUpperCase(java.util.Locale.ROOT);
        if (style.equals("RANDOM") || !java.util.Arrays.asList(STYLES).contains(style)) {
            style = STYLES[java.util.concurrent.ThreadLocalRandom.current().nextInt(STYLES.length)];
        }
        if (def == null && !plugin.registry().definitions().isEmpty()) {
            def = plugin.registry().definitions().iterator().next();
        }
        announce(killer, victim, style);
        switch (style) {
            case "DRAGON" -> plugin.effects().run(new DragonFinisherEffect(plugin, killer, victim, at));
            case "ASCENSION" -> plugin.effects().run(new AscensionFinisherEffect(plugin, killer, victim, at));
            case "SPIRES" -> plugin.effects().run(new ThemedFinisherEffect(plugin, killer, victim, at, def,
                    ThemedFinisherEffect.Theme.SPIRES));
            case "METEOR" -> plugin.effects().run(new ThemedFinisherEffect(plugin, killer, victim, at, def,
                    ThemedFinisherEffect.Theme.METEOR));
            case "VORTEX" -> plugin.effects().run(new ThemedFinisherEffect(plugin, killer, victim, at, def,
                    ThemedFinisherEffect.Theme.VORTEX));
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
        double radius = plugin.getConfig().getDouble("finisher.announce-radius", 48);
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
