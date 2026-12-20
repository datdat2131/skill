package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Part;
import com.astrax.skillweapon.skill.CastContext;
import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Trieu Hoi De Tu: goi nhung de tu mo hinh 3D (Display Entity, khong phai mob thuong) lao toi
 * ke dich ma chu nhan vua danh de tan cong. Khong dung thuc the that nen rat nhe cho may chu.
 */
public final class DiscipleSummonSkill implements Skill, Listener {

    private record Mark(UUID target, long at) {
    }

    private final AstraxSkillWeapon plugin;
    private final Map<UUID, Mark> last = new ConcurrentHashMap<>();

    public DiscipleSummonSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public String id() {
        return "trieu_hoi_de_tu";
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        Entity d = e.getDamager();
        if (d instanceof Projectile p && p.getShooter() instanceof Entity s) {
            d = s;
        }
        if (d instanceof org.bukkit.entity.Player pl && e.getEntity() instanceof LivingEntity victim && victim != pl) {
            last.put(pl.getUniqueId(), new Mark(victim.getUniqueId(), System.currentTimeMillis()));
        }
    }

    @Override
    public boolean cast(CastContext ctx) {
        LivingEntity owner = ctx.player();
        long memory = (long) (ctx.num("target-memory", 8.0) * 1000);
        LivingEntity target = null;
        Mark m = last.get(owner.getUniqueId());
        if (m != null && System.currentTimeMillis() - m.at() <= memory) {
            Entity e = plugin.getServer().getEntity(m.target());
            if (e instanceof LivingEntity le && le.isValid() && !le.isDead() && Combat.canHit(plugin, owner, le)
                    && le.getWorld().equals(owner.getWorld()) && le.getLocation().distanceSquared(owner.getLocation()) <= ctx.range() * ctx.range()) {
                target = le;
            }
        }
        if (target == null) {
            target = nearest(owner, ctx.range());
        }
        if (target == null) {
            return false;
        }
        plugin.effects().run(new DiscipleEffect(plugin, ctx, target));
        return true;
    }

    private LivingEntity nearest(LivingEntity owner, double range) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity le : Combat.around(plugin, owner, owner.getLocation().add(0, 1, 0), range)) {
            double d = le.getLocation().distanceSquared(owner.getLocation());
            if (d < bd) {
                bd = d;
                best = le;
            }
        }
        return best;
    }

    private static final class Disciple {
        final Model model;
        final Part head;
        final Part body;
        final Part armL;
        final Part armR;
        final Part legL;
        final Part legR;
        final Part weapon;
        final double slot;
        final double phase;
        Vector pos;
        float yaw;
        int swing = -1;
        int cooldown;

        Disciple(AstraxSkillWeapon plugin, SkillDefinition def, Location at, double slot, double phase, Material weaponMat) {
            this.slot = slot;
            this.phase = phase;
            this.pos = at.toVector();
            Color glow = def.glowColor();
            model = new Model(plugin, at);
            head = model.block(def.block(0)).glow(Color.WHITE);
            body = model.block(def.block(1)).glow(glow);
            armL = model.block(def.block(2)).glow(glow);
            armR = model.block(def.block(2)).glow(glow);
            legL = model.block(def.block(3)).glow(glow);
            legR = model.block(def.block(3)).glow(glow);
            weapon = model.item(weaponMat).glow(def.accentColor());
        }
    }

    private static final class DiscipleEffect extends ActiveEffect {

        private final SkillDefinition def;
        private final double damage;
        private final double speed;
        private final int attackEvery;
        private final int lifeTicks;
        private final double reach;
        private final float sc;
        private final List<Disciple> list = new ArrayList<>();
        private LivingEntity target;
        private final double range;

        DiscipleEffect(AstraxSkillWeapon plugin, CastContext ctx, LivingEntity target) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.target = target;
            this.damage = ctx.damage();
            this.range = ctx.range();
            this.speed = Math.max(0.2, ctx.num("speed", 0.55));
            this.attackEvery = Math.max(4, (int) Math.round(ctx.num("attack-interval", 0.7) * 20));
            this.lifeTicks = Math.max(40, (int) Math.round(ctx.duration() * 20));
            this.reach = Math.max(1.2, ctx.num("reach", 2.0));
            this.sc = (float) Math.max(0.5, def.scale());
            int count = Math.max(1, Math.min(8, ctx.intNum("count", 3)));
            Material wm = def.item() != null ? def.item() : Material.IRON_SWORD;
            Location o = owner.getLocation();
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2 * i / count;
                Location at = o.clone().add(Math.cos(a) * 1.6, 0, Math.sin(a) * 1.6);
                list.add(new Disciple(plugin, def, at, a, i * 0.9, wm));
                Flair.impact(plugin, owner, at, def, 1.2);
            }
            Combat.sound(plugin, o, def.castSound(), 1.3f, 1.2f);
            animate(1);
        }

        @Override
        protected void tick(int dt) {
            if (!owner.isValid() || owner.isDead() || age > lifeTicks) {
                finish();
                return;
            }
            if (target == null || !target.isValid() || target.isDead() || !target.getWorld().equals(world)) {
                target = null;
                LivingEntity best = null;
                double bd = Double.MAX_VALUE;
                for (LivingEntity le : Combat.around(plugin, owner, owner.getLocation().add(0, 1, 0), range)) {
                    double d = le.getLocation().distanceSquared(owner.getLocation());
                    if (d < bd) {
                        bd = d;
                        best = le;
                    }
                }
                target = best;
            }
            for (Disciple d : list) {
                step(d, dt);
            }
            animate(dt);
        }

        private void step(Disciple d, int dt) {
            Vector goal;
            if (target != null) {
                Location t = target.getLocation();
                goal = new Vector(t.getX() + Math.cos(d.slot + age * 0.02) * reach * 0.7, t.getY(), t.getZ() + Math.sin(d.slot + age * 0.02) * reach * 0.7);
            } else {
                Location o = owner.getLocation();
                goal = new Vector(o.getX() + Math.cos(d.slot) * 2.2, o.getY(), o.getZ() + Math.sin(d.slot) * 2.2);
            }
            Vector to = goal.clone().subtract(d.pos);
            double dy = to.getY();
            to.setY(0);
            double dist = to.length();
            double move = speed * dt;
            if (dist > 0.15) {
                Vector step = to.clone().normalize().multiply(Math.min(dist, move));
                d.pos.add(step);
                d.yaw = (float) Math.atan2(to.getX(), to.getZ());
            }
            double ty = d.pos.getY() + Math.max(-0.6, Math.min(0.6, dy)) * Math.min(1.0, 0.3 * dt);
            Location g = Combat.ground(new Location(world, d.pos.getX(), ty + 2, d.pos.getZ()), 6);
            d.pos.setY(g != null ? g.getY() : ty);
            if (d.pos.distanceSquared(owner.getLocation().toVector()) > (range + 24) * (range + 24)) {
                d.pos = owner.getLocation().toVector();
            }
            if (d.cooldown > 0) {
                d.cooldown -= dt;
            }
            if (d.swing >= 0) {
                d.swing += dt;
                if (d.swing > 7) {
                    d.swing = -1;
                }
            }
            if (target != null && d.cooldown <= 0) {
                Location tl = target.getLocation();
                double h = Math.hypot(tl.getX() - d.pos.getX(), tl.getZ() - d.pos.getZ());
                if (h <= reach + 0.6) {
                    d.cooldown = attackEvery;
                    d.swing = 0;
                    d.yaw = (float) Math.atan2(tl.getX() - d.pos.getX(), tl.getZ() - d.pos.getZ());
                    Vector kb = new Vector(tl.getX() - d.pos.getX(), 0.15, tl.getZ() - d.pos.getZ()).normalize().multiply(0.35);
                    Combat.hit(plugin, owner, target, damage, kb);
                    Combat.sound(plugin, tl, def.impactSound(), 0.8f, 1.5f);
                    Flair.impact(plugin, owner, tl.clone().add(0, 1, 0), def, 0.9);
                }
            }
        }

        private void animate(int dt) {
            for (Disciple d : list) {
                boolean moving = target != null && d.cooldown <= 0;
                float w = moving ? (float) Math.sin((age + d.phase * 3) * 0.7) * 0.7f : 0f;
                float arm = d.swing >= 0 ? -1.9f + d.swing * 0.35f : -w;
                float bob = moving ? (float) Math.abs(Math.sin((age + d.phase * 3) * 0.7)) * 0.05f : 0f;
                d.head.at(0, 1.72f + bob, 0).size(0.45f);
                d.body.at(0, 1.1f + bob, 0).size(0.5f, 0.75f, 0.28f);
                d.armL.at(-0.37f, 1.1f + bob, 0).size(0.18f, 0.7f, 0.18f).rot(new Quaternionf().rotationX(w));
                d.armR.at(0.37f, 1.1f + bob, 0.1f).size(0.18f, 0.7f, 0.18f).rot(new Quaternionf().rotationX(arm));
                d.legL.at(-0.14f, 0.38f, 0).size(0.22f, 0.76f, 0.22f).rot(new Quaternionf().rotationX(-w));
                d.legR.at(0.14f, 0.38f, 0).size(0.22f, 0.76f, 0.22f).rot(new Quaternionf().rotationX(w));
                d.weapon.at(0.4f, 0.95f + bob, 0.45f).size(0.7f).rot(new Quaternionf().rotationX(arm * 0.5f));
                d.model.moveTo(d.pos);
                d.model.scale(sc);
                d.model.rotation(new Quaternionf().rotationY(d.yaw));
                d.model.flush(Math.max(2, dt));
            }
        }

        @Override
        protected void onStop() {
            for (Disciple d : list) {
                Flair.impact(plugin, owner, new Location(world, d.pos.getX(), d.pos.getY() + 1, d.pos.getZ()), def, 1.2);
                d.model.remove();
            }
        }
    }
}
