package com.astrax.skillweapon.skill.divine;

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
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Khung chung cho ky nang Than Thanh (Divine): mo man (intro) -> tich luc -> don quyet dinh -> ket thuc.
 * Moi ky nang khai bao cac "prop" 3D (rong, kiem, canh, ngai vang...), moi prop co Model rieng,
 * tu hien ra, dong theo thoi gian va tan di. Gom ca hieu ung moi truong (bau troi / mat dat) va rung man hinh.
 */
public abstract class DivineSkill implements Skill {

    protected final AstraxSkillWeapon plugin;
    private final String id;

    protected DivineSkill(AstraxSkillWeapon plugin, String id) {
        this.plugin = plugin;
        this.id = id;
    }

    @Override
    public final String id() {
        return id;
    }

    /** So tick mo man (cac prop hien dan). */
    protected int intro() {
        return 34;
    }

    /** Tick xay ra don quyet dinh. */
    protected int strikeAt() {
        return 58;
    }

    /** Tick ket thuc toan bo. */
    protected int endAt() {
        return 96;
    }

    /** Khai bao cac prop 3D, hieu ung moi truong. */
    protected abstract void build(Stage st);

    /** Don quyet dinh: sat thuong + hieu ung va cham nhieu lop. */
    protected abstract void strike(Stage st);

    /** Cap nhat moi nhip (tuy chon). */
    protected void each(Stage st) {
    }

    @Override
    public final boolean cast(CastContext ctx) {
        if (plugin.effects().serverBusy()) {
            return false;
        }
        Stage st = new Stage(plugin, ctx, this);
        Combat.sound(plugin, st.start, ctx.def().castSound(), 2.0f, 0.7f);
        build(st);
        plugin.effects().run(new DivineEffect(plugin, ctx.player(), st, this));
        return true;
    }

    // ------------------------------------------------------------------ cac kieu neo

    public enum Anchor { CASTER, TARGET, START }

    @FunctionalInterface
    public interface Placer {
        void place(Part[] ps, Stage s);
    }

    // ------------------------------------------------------------------ san khau

    public static final class Stage {
        public final AstraxSkillWeapon plugin;
        public final CastContext ctx;
        public final SkillDefinition def;
        public final LivingEntity caster;
        public final Vector dir;
        public final Quaternionf yawQ;
        public final Location start;
        public final Location target;
        public final double damage;
        public final double radius;
        public final double range;
        public final Color main;
        public final Color accent;
        public final List<Prop> props = new ArrayList<>();
        public final DivineSkill skill;
        public int age;
        public boolean struck;
        public int since;
        public Material paint;
        public final java.util.Map<String, Object> data = new java.util.HashMap<>();

        Stage(AstraxSkillWeapon plugin, CastContext ctx, DivineSkill skill) {
            this.plugin = plugin;
            this.ctx = ctx;
            this.skill = skill;
            this.def = ctx.def();
            this.caster = ctx.player();
            this.dir = ctx.flatDirection();
            this.yawQ = new Quaternionf().rotationY((float) Math.atan2(dir.getX(), dir.getZ()));
            this.start = caster.getLocation().clone();
            this.damage = ctx.damage();
            this.radius = Math.max(5.0, ctx.radius());
            this.range = Math.max(10.0, ctx.range());
            this.main = def.glowColor();
            this.accent = def.accentColor();
            Location eye = ctx.eye();
            RayTraceResult rt = eye.getWorld().rayTraceBlocks(eye, ctx.direction(), range, FluidCollisionMode.NEVER, true);
            Vector at = rt != null ? rt.getHitPosition() : eye.toVector().add(ctx.direction().multiply(Math.min(range, 22)));
            Location raw = at.toLocation(eye.getWorld());
            Location g = Combat.ground(raw.clone().add(0, 4, 0), 24);
            this.target = g != null ? g : raw;
        }

        public Material mat(int i) {
            List<Material> b = new ArrayList<>();
            for (int k = 0; k < 4; k++) {
                b.add(def.block(k));
            }
            return b.get(Math.floorMod(i, b.size()));
        }

        /** Vector cuc bo (x: ben, y: cao, z: phia truoc nguoi dung) doi sang the gioi. */
        public Vector local(double x, double y, double z) {
            Vector3f v = new Vector3f((float) x, (float) y, (float) z);
            yawQ.transform(v);
            return new Vector(v.x, v.y, v.z);
        }

        public Vector local(Vector v) {
            return local(v.getX(), v.getY(), v.getZ());
        }

        public Prop prop(Anchor a, Vector off, int n, float scale, Placer pl) {
            Prop p = new Prop(this, a, local(off), n, scale, pl);
            props.add(p);
            return p;
        }

        public Location anchorBase(Anchor a) {
            return switch (a) {
                case CASTER -> caster.isValid() ? caster.getLocation() : start;
                case TARGET -> target;
                case START -> start;
            };
        }

        /** Rung man hinh nhe cho nguoi choi gan do. */
        public void shake(double r) {
            for (Player p : start.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(target) <= r * r || p.getLocation().distanceSquared(start) <= r * r) {
                    p.playHurtAnimation(0f);
                }
            }
        }

        public void sound(Location at, Sound s, float vol, float pitch) {
            Combat.sound(plugin, at, s, vol, pitch);
        }
    }

    // ------------------------------------------------------------------ prop

    public static final class Prop {
        private final Stage st;
        private final Anchor anchor;
        private final Vector fixedOff;
        private final Model model;
        private final Part[] ps;
        private final Placer placer;
        private final float scale;
        private int delay;
        private int appear = 14;
        private int until = Integer.MAX_VALUE;
        private Function<Stage, Vector> motion;
        private Function<Stage, Quaternionf> rotFn;
        private boolean hidden;
        private boolean detached;

        Prop(Stage st, Anchor anchor, Vector off, int n, float scale, Placer placer) {
            this.st = st;
            this.anchor = anchor;
            this.fixedOff = off;
            this.scale = scale;
            this.placer = placer;
            Location base = st.anchorBase(anchor).clone().add(off);
            this.model = new Model(st.plugin, base);
            this.ps = new Part[n];
            for (int i = 0; i < n; i++) {
                ps[i] = model.block(st.paint != null ? st.paint : st.mat(i)).glow(i % 3 == 2 ? st.accent : st.main);
            }
            model.scale(0.001f);
            placer.place(ps, st);
            model.flush(st.plugin.effects().interval());
        }

        public Prop delay(int ticks) {
            this.delay = ticks;
            return this;
        }

        public Prop appear(int ticks) {
            this.appear = Math.max(1, ticks);
            return this;
        }

        public Prop until(int tick) {
            this.until = tick;
            return this;
        }

        public Prop motion(Function<Stage, Vector> f) {
            this.motion = f;
            return this;
        }

        public Prop rotation(Function<Stage, Quaternionf> f) {
            this.rotFn = f;
            return this;
        }

        public Model model() {
            return model;
        }

        /** Giao Model cho hieu ung khac (vd. ShatterEffect) va thoi quan ly. */
        public Model detach() {
            detached = true;
            return model;
        }

        void update(int dt) {
            if (detached) {
                return;
            }
            int age = st.age;
            float in = Math.max(0f, Math.min(1f, (age - delay) / (float) appear));
            float out = Math.max(0f, Math.min(1f, (Math.min(until, st.skill.endAt()) - age) / 10f));
            float v = in * out;
            boolean hide = v < 0.01f;
            if (hide != hidden) {
                hidden = hide;
                for (Part p : ps) {
                    p.show(!hide);
                }
            }
            Vector base = st.anchorBase(anchor).toVector();
            Vector off = motion != null ? motion.apply(st) : fixedOff;
            model.moveTo(base.add(off));
            model.rotation(rotFn != null ? rotFn.apply(st) : st.yawQ);
            if (!hide) {
                model.scale(scale * v * (float) st.def.scale());
                placer.place(ps, st);
            }
            model.flush(dt);
        }

        void remove() {
            if (!detached) {
                model.remove();
            }
        }
    }

    // ------------------------------------------------------------------ hieu ung chay

    private static final class DivineEffect extends ActiveEffect {

        private final Stage st;
        private final DivineSkill skill;

        DivineEffect(AstraxSkillWeapon plugin, LivingEntity owner, Stage st, DivineSkill skill) {
            super(plugin, owner);
            this.st = st;
            this.skill = skill;
        }

        @Override
        public boolean isCounted() {
            return true;
        }

        @Override
        protected void tick(int dt) {
            st.age = age;
            if (!st.struck && age >= skill.strikeAt()) {
                st.struck = true;
                skill.strike(st);
            }
            st.since = st.struck ? age - skill.strikeAt() : 0;
            skill.each(st);
            for (Prop p : st.props) {
                p.update(dt);
            }
            if (age >= skill.endAt()) {
                finish();
            }
        }

        @Override
        protected void onStop() {
            for (Prop p : st.props) {
                p.remove();
            }
        }
    }

    // ------------------------------------------------------------------ tien ich sat thuong

    /** Mot dot no nho: sat thuong vung + va cham hinh anh. Dung cho ky nang boss. */
    public void burst(Stage st, Location at, double mul) {
        aoe(st, at, st.radius * 0.5, mul, 1.0);
        Flair.impact(plugin, st.caster, at, st.def, st.radius * 0.55);
        Flair.shockwave(plugin, st.caster, at, st.def, st.radius * 0.7);
    }

    protected void sigil(Stage st, Location at, double r, int life, boolean follow) {
        plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, st.caster, at, st.def.block(1), st.def.block(3),
                st.main, st.accent, r, life, follow ? st.caster : null));
    }

    protected void aoe(Stage st, Location at, double r, double mul, double kb) {
        for (LivingEntity le : Combat.around(plugin, st.caster, at, r)) {
            Vector push = le.getLocation().toVector().subtract(at.toVector()).setY(0);
            if (push.lengthSquared() < 1.0E-4) {
                push = new Vector(0, 0, 1);
            }
            Combat.hit(plugin, st.caster, le, st.damage * mul, push.normalize().multiply(kb).setY(0.45 + kb * 0.15));
        }
    }

    protected void line(Stage st, Location from, Vector dir, double length, double width, double mul, double kb) {
        Vector d = dir.clone().normalize();
        Location mid = from.clone().add(d.clone().multiply(length / 2));
        for (LivingEntity le : Combat.around(plugin, st.caster, mid, length / 2 + width)) {
            Vector rel = le.getBoundingBox().getCenter().subtract(from.toVector());
            double along = rel.dot(d);
            if (along < -1 || along > length + 1) {
                continue;
            }
            double lateral = rel.clone().subtract(d.clone().multiply(along)).length();
            if (lateral <= width) {
                Combat.hit(plugin, st.caster, le, st.damage * mul, d.clone().multiply(kb).setY(0.4));
            }
        }
    }
}
