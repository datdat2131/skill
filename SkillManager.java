package com.astrax.skillweapon.skill;

import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.api.SkillCastEvent;
import com.astrax.skillweapon.data.PlayerProfile;
import com.astrax.skillweapon.util.Text;
import com.astrax.skillweapon.weapon.SkillBinding;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Kich hoat ky nang: kiem tra quyen, hoi chieu, gioi han hieu ung, sau do thuc thi. */
public final class SkillManager {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final AstraxSkillWeapon plugin;
    private final Map<UUID, Integer> lastCastTick = new HashMap<>();

    public SkillManager(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    public void startHud() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::hud, 20L, 5L);
    }

    /**
     * Xu ly mot phim kich hoat tren vu khi.
     *
     * @return true neu vu khi co ky nang gan voi phim nay (su kien nen bi huy / coi la da xu ly)
     */
    public boolean handleTrigger(Player p, ItemStack weapon, TriggerType trigger) {
        if (!plugin.getConfig().getBoolean("triggers." + trigger.name(), true) || !p.hasPermission("asw.use")) {
            return false;
        }
        SkillBinding b = plugin.weapons().findByTrigger(weapon, trigger);
        if (b == null) {
            return false;
        }
        int now = Bukkit.getCurrentTick();
        Integer last = lastCastTick.get(p.getUniqueId());
        if (last != null && now - last < plugin.getConfig().getInt("weapons.cast-lockout-ticks", 6)) {
            return true;
        }
        lastCastTick.put(p.getUniqueId(), now);
        cast(p, b.skillId(), b.level(), trigger, true);
        return true;
    }

    /**
     * Kich hoat ky nang truc tiep (dung cho API). Ap dung hoi chieu neu useCooldown = true.
     *
     * @return true neu da thuc thi thanh cong
     */
    private final java.util.Map<java.util.UUID, Long> previewAt = new java.util.HashMap<>();

    /** Xem thu hieu ung ky nang: khong sat thuong, khong hoi chieu, khong tinh vao thong ke. */
    public boolean preview(Player p, String skillId, int level) {
        SkillDefinition def = plugin.registry().definition(skillId);
        Skill skill = plugin.registry().skill(skillId);
        if (def == null || skill == null || !def.enabled() || def.bossOnly() && !p.hasPermission("asw.admin")) {
            return false;
        }
        long now = System.currentTimeMillis();
        long wait = (long) (plugin.getConfig().getDouble("preview.cooldown-seconds", 3.0) * 1000);
        Long last = previewAt.get(p.getUniqueId());
        if (last != null && now - last < wait) {
            p.sendMessage(com.astrax.skillweapon.util.Text.color("&b[Astrax] &cHãy chờ &f"
                    + String.format(java.util.Locale.ROOT, "%.1f", (wait - (now - last)) / 1000.0) + "s &cđể xem thử tiếp."));
            return false;
        }
        if (!plugin.effects().canStart(p.getUniqueId())) {
            plugin.messages().send(p, "cast.effect-limit");
            return false;
        }
        if (plugin.effects().serverBusy()) {
            plugin.messages().send(p, "cast.server-busy");
            return false;
        }
        previewAt.put(p.getUniqueId(), now);
        int lvl = Math.max(1, Math.min(level, def.maxLevel()));
        Combat.markPreview(p.getUniqueId(), (long) (plugin.getConfig().getDouble("preview.safe-seconds", 8.0) * 1000));
        try {
            float per = (float) plugin.getConfig().getDouble("effects.level-scale", 0.07);
            plugin.effects().setBoost((float) plugin.getConfig().getDouble("effects.size-multiplier", 1.0) * (1f + per * (lvl - 1))
                    * (lvl >= def.maxLevel() ? (float) plugin.getConfig().getDouble("effects.awakened-scale", 1.25) : 1f));
            skill.cast(new CastContext(plugin, p, def, lvl, def.defaultTrigger()));
        } catch (Throwable t) {
            plugin.getLogger().warning("Xem thu ky nang " + def.id() + " gap loi: " + t);
            return false;
        } finally {
            plugin.effects().setBoost(1f);
        }
        if (plugin.getConfig().getBoolean("effects.cast-circle", true)) {
            plugin.effects().run(new com.astrax.skillweapon.effect.CastCircleEffect(plugin, p, def));
            com.astrax.skillweapon.effect.Flair.castFlair(plugin, p, def);
        }
        return true;
    }

    public boolean cast(Player p, String skillId, int level, TriggerType trigger, boolean useCooldown) {
        SkillDefinition def = plugin.registry().definition(skillId);
        Skill skill = plugin.registry().skill(skillId);
        if (def == null || skill == null || !def.enabled()) {
            return false;
        }
        if (def.permission() != null && !p.hasPermission(def.permission())) {
            plugin.messages().send(p, "cast.no-permission", "name", def.displayName());
            return false;
        }
        PlayerProfile prof = plugin.profiles().get(p.getUniqueId());
        boolean bypass = p.hasPermission("asw.bypass.cooldown");
        if (useCooldown && !bypass) {
            long left = prof.remainingMillis(def.id());
            if (left > 0) {
                showCooldown(p, def, prof, left);
                return false;
            }
        }
        if (!plugin.effects().canStart(p.getUniqueId())) {
            plugin.messages().send(p, "cast.effect-limit");
            return false;
        }
        if (plugin.effects().serverBusy()) {
            plugin.messages().send(p, "cast.server-busy");
            return false;
        }
        int lvl = Math.max(1, Math.min(level, def.maxLevel()));
        SkillCastEvent event = new SkillCastEvent(p, def, lvl, trigger);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }
        boolean ok;
        try {
            float per = (float) plugin.getConfig().getDouble("effects.level-scale", 0.07);
            plugin.effects().setBoost((float) plugin.getConfig().getDouble("effects.size-multiplier", 1.0) * (1f + per * (lvl - 1))
                    * (lvl >= def.maxLevel() ? (float) plugin.getConfig().getDouble("effects.awakened-scale", 1.25) : 1f));
            plugin.finisher().noteCast(p.getUniqueId(), def.id());
            ok = skill.cast(new CastContext(plugin, p, def, lvl, trigger));
        } catch (Throwable t) {
            plugin.getLogger().warning("Ky nang " + def.id() + " gap loi: " + t);
            return false;
        } finally {
            plugin.effects().setBoost(1f);
        }
        if (!ok) {
            return false;
        }
        if (plugin.getConfig().getBoolean("effects.cast-circle", true)) {
            plugin.effects().run(new com.astrax.skillweapon.effect.CastCircleEffect(plugin, p, def));
            com.astrax.skillweapon.effect.Flair.castFlair(plugin, p, def);
            if (lvl >= def.maxLevel()) {
                com.astrax.skillweapon.effect.Flair.awaken(plugin, p, def);
            }
        }
        prof.addCast(def.id());
        plugin.combo().onCast(p, def);
        if (useCooldown && !bypass) {
            long ms = Math.round(def.cooldown(lvl) * def.rarity().cooldownMultiplier() * 1000.0);
            prof.startCooldown(def.id(), ms);
        }
        return true;
    }

    /** Cho quai (boss) ra chieu: khong hoi chieu, khong thong bao, khong su kien. */
    public boolean castMob(org.bukkit.entity.LivingEntity caster, SkillDefinition def, int level, double damageMul,
                           double sizeMul) {
        Skill skill = plugin.registry().skill(def.id());
        if (skill == null || !def.enabled() || plugin.effects().serverBusy()) {
            return false;
        }
        int lvl = Math.max(1, Math.min(level, def.maxLevel()));
        boolean ok;
        try {
            float per = (float) plugin.getConfig().getDouble("effects.level-scale", 0.07);
            plugin.effects().setBoost((float) (plugin.getConfig().getDouble("effects.size-multiplier", 1.0)
                    * sizeMul * (1f + per * (lvl - 1))));
            ok = skill.cast(new CastContext(plugin, caster, def, lvl, TriggerType.RIGHT_CLICK).damageMultiplier(damageMul));
        } catch (Throwable t) {
            plugin.getLogger().warning("Boss ra chieu " + def.id() + " gap loi: " + t);
            return false;
        } finally {
            plugin.effects().setBoost(1f);
        }
        if (ok && plugin.getConfig().getBoolean("effects.cast-circle", true)) {
            plugin.effects().run(new com.astrax.skillweapon.effect.CastCircleEffect(plugin, caster, def));
            com.astrax.skillweapon.effect.Flair.castFlair(plugin, caster, def);
        }
        return ok;
    }

    private void showCooldown(Player p, SkillDefinition def, PlayerProfile prof, long leftMs) {
        long total = Math.max(1, prof.totalMillis(def.id()));
        double progress = 1.0 - (double) leftMs / total;
        String bar = Text.bar(progress, plugin.getConfig().getInt("ui.bar-length", 12));
        p.sendActionBar(LEGACY.deserialize(plugin.messages().get("cast.cooldown", "name", def.displayName(),
                "bar", bar, "time", Text.formatSeconds(leftMs / 1000.0))));
    }

    /** Thanh action bar hien hoi chieu cua cac ky nang tren vu khi dang cam. */
    private void hud() {
        if (!plugin.getConfig().getBoolean("ui.actionbar-cooldown", true)) {
            return;
        }
        int barLen = Math.max(4, plugin.getConfig().getInt("ui.bar-length", 12) / 2);
        for (Player p : Bukkit.getOnlinePlayers()) {
            ItemStack item = p.getInventory().getItemInMainHand();
            if (!item.hasItemMeta()) {
                continue;
            }
            List<SkillBinding> list = plugin.weapons().read(item);
            if (list.isEmpty()) {
                continue;
            }
            PlayerProfile prof = plugin.profiles().get(p.getUniqueId());
            StringBuilder sb = new StringBuilder();
            boolean anyCooling = false;
            for (SkillBinding b : list) {
                SkillDefinition def = plugin.registry().definition(b.skillId());
                if (def == null) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append("  §8|  ");
                }
                long left = prof.remainingMillis(def.id());
                sb.append(def.displayName()).append(' ');
                if (left > 0) {
                    anyCooling = true;
                    double progress = 1.0 - (double) left / Math.max(1, prof.totalMillis(def.id()));
                    sb.append(Text.bar(progress, barLen)).append(" §f").append(Text.formatSeconds(left / 1000.0)).append('s');
                } else {
                    sb.append("§b✦");
                }
            }
            if (sb.length() > 0 && anyCooling) {
                p.sendActionBar(LEGACY.deserialize(sb.toString()));
            }
        }
    }

    public void forget(UUID id) {
        lastCastTick.remove(id);
    }
}
