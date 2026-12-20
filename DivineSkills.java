package com.astrax.skillweapon.skill.divine;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.LogoEffect;
import com.astrax.skillweapon.effect.ShatterEffect;
import com.astrax.skillweapon.skill.divine.DivineSkill.Anchor;
import com.astrax.skillweapon.skill.divine.DivineSkill.Prop;
import com.astrax.skillweapon.skill.divine.DivineSkill.Stage;
import com.astrax.skillweapon.skill.impl.PhantomDashSkill;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

import static com.astrax.skillweapon.skill.divine.DivineProps.*;
import static com.astrax.skillweapon.skill.divine.FinalProps.*;

/**
 * 6 ky nang toi thuong (Astrax Final Collection): Cuu Long Than Phat, Van Kiem Thien Khai, Nhat Thuc Vinh Hang,
 * Phuong Hoang Than Gioi, Van Co Thoi Khong, ASTRA ULTIMATE. Moi ky nang co hoat anh, mo hinh 3D, nhieu lop VFX rieng.
 */
public final class DivineSkills {

    private DivineSkills() {
    }

    public static void registerAll(AstraxSkillWeapon plugin) {
        plugin.registry().register(new CuuLong(plugin));
        plugin.registry().register(new VanKiem(plugin));
        plugin.registry().register(new NhatThuc(plugin));
        plugin.registry().register(new PhuongHoang(plugin));
        plugin.registry().register(new ThoiKhong(plugin));
        plugin.registry().register(new AstraUltimate(plugin));
        plugin.registry().register(new TinhHa(plugin));
        plugin.registry().register(new HaiThan(plugin));
    }

    private static Vector v(double x, double y, double z) {
        return new Vector(x, y, z);
    }

    private static Quaternionf flat() {
        return new Quaternionf();
    }

    private static Vector toward(Stage st) {
        Vector d = st.target.toVector().subtract(st.start.toVector()).setY(0);
        return d.lengthSquared() < 1.0E-4 ? st.dir.clone() : d.normalize();
    }

    /** Bo dem dung chung cho cac chuoi don theo thoi gian (an toan khi tick nhay buoc). */
    private static int counter(Stage st, String key) {
        Object o = st.data.get(key);
        return o instanceof Integer i ? i : 0;
    }

    // =================================================================== 1. CUU LONG THAN PHAT

    public static final class CuuLong extends DivineSkill {
        public CuuLong(AstraxSkillWeapon p) {
            super(p, "cuu_long_than_phat");
        }

        @Override
        protected int intro() {
            return 46;
        }

        @Override
        protected int strikeAt() {
            return 80;
        }

        @Override
        protected int endAt() {
            return 140;
        }

        private static Vector dragonPos(Stage s, int k, int at) {
            double conv = ease((s.age - (at - 28)) / 24.0);
            double a = k * Math.PI * 2 / 9 + s.age * 0.06 * (1 - conv * 0.6);
            double r = 12 * (1 - conv);
            double y = 17 - 6 * conv;
            return new Vector(Math.cos(a) * r, y, Math.sin(a) * r);
        }

        private static Quaternionf dragonRot(Stage s, int k) {
            double a = k * Math.PI * 2 / 9 + s.age * 0.06;
            return new Quaternionf().rotationY((float) Math.atan2(-Math.sin(a), Math.cos(a))).rotateX(0.2f);
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.BLACK_STAINED_GLASS, 40, 130);
            ground(st, Anchor.TARGET, Material.YELLOW_STAINED_GLASS, 44);
            for (int i = 0; i < 9; i++) {
                final int k = i;
                miniDragon(st, Anchor.TARGET, v(0, 17, 0), 1.25f, RAINBOW_MAT[i], RAINBOW[i])
                        .delay(i * 3).appear(10).until(at + 4)
                        .motion(s -> dragonPos(s, k, at)).rotation(s -> dragonRot(s, k));
            }
            // Long Than vang den hop nhat tu chin linh hon
            dragon(st, Anchor.TARGET, v(0, 14, 0), 1.7f).delay(at - 6).appear(12).until(endAt() - 10)
                    .motion(s -> {
                        double a = s.age * 0.04;
                        return new Vector(Math.cos(a) * 13, 15 - (s.struck ? Math.min(5, s.since * 0.18) : 0), Math.sin(a) * 13);
                    }).rotation(s -> {
                        double a = s.age * 0.04;
                        return new Quaternionf().rotationY((float) Math.atan2(-Math.sin(a), Math.cos(a)));
                    });
            // dai tran rong nhieu tang duoi chan
            float[] radii = {16f, 13f, 10f, 7f};
            int[] counts = {36, 30, 24, 18};
            for (int i = 0; i < 4; i++) {
                halo(st, Anchor.TARGET, v(0, 0.3, 0), radii[i], counts[i], (i % 2 == 0 ? 1 : -1) * (0.03f + i * 0.025f), flat(), 0.5f)
                        .delay(i * 5).appear(14);
            }
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 11f, true, 1f).delay(10).appear(16);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 20, 15f, 5f, 1f).delay(14);
            rain(st, Anchor.TARGET, v(0, 0, 0), 36, 14f, 22f, 0.4f, 30);
            // nguoi ra chieu
            halo(st, Anchor.CASTER, v(0, 1.0, 0), 3.2f, 14, 0.2f, new Quaternionf().rotationXYZ(0.5f, 0, 0.3f), 0.3f);
            halo(st, Anchor.CASTER, v(0, 1.0, 0), 3.8f, 16, -0.17f, new Quaternionf().rotationXYZ(-0.5f, 0, -0.3f), 0.3f);
            // chin dau rong phat sang ket thuc ky nang
            final Vector face = st.start.toVector().subtract(st.target.toVector()).setY(0);
            final float yaw = (float) Math.atan2(face.getX(), face.getZ());
            nineHeads(st, Anchor.TARGET, v(0, 26, 0), 6f, 1f).delay(at + 8).appear(12).until(endAt())
                    .rotation(s -> new Quaternionf().rotationY(yaw));
            sigil(st, st.start, 6, 70, true);
            sigil(st, st.target, 14, 90, false);
        }

        @Override
        protected void strike(Stage st) {
            st.shake(40);
            st.sound(st.target, Sound.ENTITY_ENDER_DRAGON_GROWL, 2.2f, 0.5f);
            st.sound(st.target, Sound.ENTITY_RAVAGER_ROAR, 2.0f, 0.5f);
            st.sound(st.target, Sound.BLOCK_END_PORTAL_SPAWN, 1.5f, 0.8f);
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck) {
                if (st.age % 14 == 0) {
                    st.sound(st.start, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.2f, 0.6f + (st.age / 14) * 0.07f);
                }
                return;
            }
            int k = counter(st, "k");
            while (k < 9 && st.since >= k * 3) {
                double a = k * Math.PI * 2 / 9;
                Location p = st.target.clone().add(Math.cos(a) * st.radius * 0.55, 0, Math.sin(a) * st.radius * 0.55);
                aoe(st, p, st.radius * 0.5, 0.4, 1.0);
                Flair.shockwave(plugin, st.caster, p, st.def, st.radius * 0.5);
                Flair.starburst(plugin, st.caster, p, st.def, st.radius * 0.6);
                st.sound(p, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.4f, 0.6f + k * 0.07f);
                k++;
            }
            st.data.put("k", k);
            if (counter(st, "fin") == 0 && st.since >= 32) {
                st.data.put("fin", 1);
                Location t = st.target;
                aoe(st, t, st.radius * 1.4, 1.4, 1.5);
                Flair.impact(plugin, st.caster, t, st.def, st.radius * 1.4);
                Flair.pillar(plugin, st.caster, t, st.def, 50, 3.0);
                sigil(st, t, st.radius * 1.5, 50, false);
                st.shake(60);
                st.sound(t, Sound.ENTITY_ENDER_DRAGON_DEATH, 2.0f, 0.8f);
            }
        }
    }

    // =================================================================== 2. VAN KIEM THIEN KHAI

    public static final class VanKiem extends DivineSkill {
        public VanKiem(AstraxSkillWeapon p) {
            super(p, "van_kiem_thien_khai");
        }

        @Override
        protected int intro() {
            return 40;
        }

        @Override
        protected int strikeAt() {
            return 72;
        }

        @Override
        protected int endAt() {
            return 130;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.LIGHT_BLUE_STAINED_GLASS, 42, 130);
            ground(st, Anchor.TARGET, Material.WHITE_STAINED_GLASS, 40);
            // than kiem trung tam
            sword(st, Anchor.TARGET, v(0, 17, 0), 12f, null, 1.1f).delay(8).appear(18).until(at + 30)
                    .motion(s -> new Vector(0, 17 + 0.5 * Math.sin(s.age * 0.1)
                            - (s.struck ? 5 * clamp(s.since / 6.0, 0, 1) : 0), 0));
            // hang tram kiem co xoay quanh than kiem
            float[] radii = {4.5f, 7f, 9.5f, 12f, 14.5f, 17f};
            float[] heights = {24f, 22f, 20f, 18f, 16f, 14f};
            Material[] mats = {Material.IRON_BLOCK, Material.WHITE_CONCRETE, Material.LIGHT_BLUE_CONCRETE,
                    Material.DIAMOND_BLOCK, Material.QUARTZ_BLOCK, Material.PACKED_ICE};
            for (int i = 0; i < 6; i++) {
                bladeRing(st, Anchor.TARGET, v(0, 0, 0), 36, radii[i], heights[i], (i % 2 == 0 ? 1 : -1) * (0.03f + i * 0.008f), 2.4f + i * 0.2f,
                        mats[i]).delay(10 + i * 4).appear(12).until(at + 40);
            }
            orbit(st, Anchor.TARGET, v(0, 9, 0), 16, 6f, 0.1f, 1, 1.3f).delay(12);
            // bong Kiem Than sau lung
            giant(st, Anchor.CASTER, v(0, 0, -7), 1.7f, true).delay(18).appear(16).until(at + 20);
            sword(st, Anchor.CASTER, v(3.4, 0, -7), 9f, new Quaternionf(), 1f).delay(24).appear(14).until(at + 20);
            halo(st, Anchor.CASTER, v(0, 13, -8), 5.5f, 24, 0.05f, new Quaternionf().rotationX((float) Math.PI / 2), 0.4f)
                    .delay(22).appear(14).until(at + 20);
            halo(st, Anchor.CASTER, v(0, 13, -8), 7.5f, 28, -0.04f, new Quaternionf().rotationX((float) Math.PI / 2), 0.4f)
                    .delay(26).appear(14).until(at + 20);
            // tran do kiem khong lo
            swordArray(st, Anchor.TARGET, v(0, 0, 0), 12f, 1f).delay(at - 14).appear(14);
            emblem(st, Anchor.TARGET, v(0, 0.3, 0), 12f, true, 1f).delay(at).appear(10);
            halo(st, Anchor.TARGET, v(0, 0.4, 0), 16f, 36, -0.03f, flat(), 0.5f).delay(at - 8).appear(14);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 16, 14f, 5f, 1f).delay(at - 4);
            sigil(st, st.start, 6, 60, true);
            sigil(st, st.target, 13, 80, false);
        }

        @Override
        protected void strike(Stage st) {
            st.shake(40);
            st.sound(st.target, Sound.ITEM_TRIDENT_THUNDER, 2.0f, 0.7f);
            st.sound(st.target, Sound.BLOCK_BEACON_POWER_SELECT, 2.0f, 1.2f);
            st.sound(st.target, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, 0.8f);
        }

        @Override
        protected void each(Stage st) {
            // moi thanh kiem phat sang theo nhip am thanh
            int beat = st.age / 8;
            if (beat != counter(st, "beat") && !st.struck) {
                st.data.put("beat", beat);
                float pitch = 0.6f + (beat % 8) * 0.1f;
                st.sound(st.start, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.5f, pitch);
                st.sound(st.target, Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, pitch);
            }
            if (!st.struck) {
                return;
            }
            int w = counter(st, "w");
            while (w < 4 && st.since >= w * 6) {
                double mul = 0.35 + 0.1 * w;
                aoe(st, st.target, st.radius * (0.6 + 0.25 * w), mul, 1.0);
                Flair.shockwave(plugin, st.caster, st.target, st.def, st.radius * (0.7 + 0.3 * w));
                st.sound(st.target, Sound.ITEM_TRIDENT_RETURN, 1.5f, 1.4f - w * 0.15f);
                w++;
            }
            st.data.put("w", w);
            if (counter(st, "fin") == 0 && st.since >= 16) {
                st.data.put("fin", 1);
                aoe(st, st.target, st.radius * 1.4, 1.1, 1.4);
                Flair.impact(plugin, st.caster, st.target, st.def, st.radius * 1.4);
                Flair.pillar(plugin, st.caster, st.target, st.def, 44, 2.4);
                Flair.starburst(plugin, st.caster, st.target.clone().add(0, 2, 0), st.def, st.radius * 1.6);
                sigil(st, st.target, st.radius * 1.5, 50, false);
                st.shake(55);
                st.sound(st.target, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.6f);
            }
        }
    }

    // =================================================================== 3. NHAT THUC VINH HANG

    public static final class NhatThuc extends DivineSkill {
        public NhatThuc(AstraxSkillWeapon p) {
            super(p, "nhat_thuc_vinh_hang");
        }

        @Override
        protected int strikeAt() {
            return 74;
        }

        @Override
        protected int endAt() {
            return 128;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.PURPLE_STAINED_GLASS, 40, 140);
            ground(st, Anchor.TARGET, Material.BLACK_STAINED_GLASS, 44);
            // mat troi den + vanh nhat thuc
            Prop core = eclipseCore(st, Anchor.TARGET, v(0, 25, 0), 7f, 1f);
            core.delay(6).appear(26).until(endAt() - 4)
                    .motion(s -> new Vector(0, 25 - (s.struck ? 6 * ease(s.since / 14.0) : 0), 0))
                    .rotation(s -> new Quaternionf().rotationY((float) Math.atan2(s.start.getX() - s.target.getX(), s.start.getZ() - s.target.getZ())));
            eclipseCorona(st, Anchor.TARGET, v(0, 25, 0), 7f, 1f).delay(10).appear(26).until(endAt() - 4)
                    .motion(s -> new Vector(0, 25 - (s.struck ? 6 * ease(s.since / 14.0) : 0), -0.2))
                    .rotation(s -> new Quaternionf().rotationY((float) Math.atan2(s.start.getX() - s.target.getX(), s.start.getZ() - s.target.getZ())));
            // vang sang tim bao quanh chien truong
            for (int i = 0; i < 3; i++) {
                halo(st, Anchor.TARGET, v(0, 0.4 + i * 0.1, 0), 21f - i * 4f, 36 - i * 4, (i % 2 == 0 ? 1 : -1) * 0.025f, flat(), 0.6f)
                        .delay(i * 6).appear(16);
                halo(st, Anchor.TARGET, v(0, 6 + i * 6, 0), 19f, 36, (i % 2 == 0 ? -1 : 1) * 0.02f, flat(), 0.4f)
                        .delay(14 + i * 6).appear(16);
            }
            // canh hoa bong toi troi cham
            petals(st, Anchor.TARGET, v(0, 0, 0), 40, 18f, 16f, 0.08f).delay(10);
            petals(st, Anchor.TARGET, v(0, 0, 0), 30, 12f, 14f, 0.06f).delay(24);
            // cong hu vo phia sau nguoi choi
            portal(st, Anchor.CASTER, v(0, 3.4, -6), 4.2f, 1f).delay(16).appear(20).until(at + 30);
            blackHole(st, Anchor.CASTER, v(0, 3.4, -6.4), 0.8f).delay(24).appear(16).until(at + 30);
            orbit(st, Anchor.TARGET, v(0, 6, 0), 14, 8f, -0.06f, 2, 1.2f).delay(20);
            cracks(st, Anchor.TARGET, v(0, 2, 0), 14, 14f).delay(30);
            sigil(st, st.start, 6, 70, true);
            sigil(st, st.target, 15, 90, false);
        }

        @Override
        protected void each(Stage st) {
            if (st.age % 6 == 0) {
                if (!st.struck && st.age > 24) {
                    for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.8)) {
                        Vector pull = st.target.toVector().subtract(le.getLocation().toVector()).setY(0);
                        if (pull.lengthSquared() > 1.0) {
                            le.setVelocity(le.getVelocity().add(pull.normalize().multiply(0.22).setY(0.03)));
                        }
                    }
                }
                if (!st.struck && st.age % 12 == 0) {
                    st.sound(st.target, Sound.BLOCK_BEACON_AMBIENT, 1.4f, 0.5f + st.age * 0.004f);
                }
            }
            if (!st.struck) {
                return;
            }
            int w = counter(st, "w");
            while (w < 3 && st.since >= w * 8) {
                aoe(st, st.target, st.radius * (1.0 + 0.3 * w), 0.5, 0.6);
                Flair.shockwave(plugin, st.caster, st.target, st.def, st.radius * (1.2 + 0.4 * w));
                st.sound(st.target, Sound.ENTITY_WITHER_AMBIENT, 1.6f, 0.5f);
                w++;
            }
            st.data.put("w", w);
        }

        @Override
        protected void strike(Stage st) {
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.5)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 1, false, true, true));
                le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50, 0, false, false, true));
                le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 2, false, false, true));
            }
            aoe(st, st.target, st.radius * 1.4, 1.3, 0.8);
            Flair.impact(plugin, st.caster, st.target, st.def, st.radius * 1.4);
            Flair.pillar(plugin, st.caster, st.target, st.def, 46, 2.6);
            Flair.starburst(plugin, st.caster, st.target.clone().add(0, 4, 0), st.def, st.radius * 1.7);
            st.shake(60);
            st.sound(st.target, Sound.ENTITY_WITHER_SPAWN, 2.0f, 0.5f);
            st.sound(st.target, Sound.BLOCK_END_PORTAL_SPAWN, 2.0f, 0.6f);
            st.sound(st.target, Sound.ENTITY_GENERIC_EXPLODE, 1.8f, 0.5f);
        }
    }

    // =================================================================== 4. PHUONG HOANG THAN GIOI

    public static final class PhuongHoang extends DivineSkill {
        public PhuongHoang(AstraxSkillWeapon p) {
            super(p, "phuong_hoang_than_gioi");
        }

        @Override
        protected int strikeAt() {
            return 70;
        }

        @Override
        protected int endAt() {
            return 126;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            final double dist = st.start.distance(st.target);
            sky(st, Anchor.TARGET, Material.ORANGE_STAINED_GLASS, 38, 120);
            ground(st, Anchor.TARGET, Material.YELLOW_STAINED_GLASS, 40);
            // qua cau mat troi phia sau
            sun(st, Anchor.CASTER, v(0, 10, -13), 7f, 1f).delay(4).appear(16).until(at + 14);
            halo(st, Anchor.CASTER, v(0, 10, -13), 10f, 30, 0.03f, new Quaternionf().rotationX((float) Math.PI / 2), 0.5f)
                    .delay(8).appear(16).until(at + 14);
            halo(st, Anchor.CASTER, v(0, 10, -13), 12.5f, 34, -0.025f, new Quaternionf().rotationX((float) Math.PI / 2), 0.4f)
                    .delay(12).appear(16).until(at + 14);
            java.util.function.Function<Stage, Vector> mv = s -> {
                double t = ease((s.age - 14) / (double) (at - 14));
                double fwd = -12 + (dist * 0.8 + 12) * t;
                double up = 9 + 6 * Math.sin(Math.PI * t);
                if (s.struck) {
                    double u = clamp(s.since / 10.0, 0, 1);
                    fwd += dist * 0.2 * u;
                    up = up + (1.5 - up) * u;
                }
                return s.local(0, up, fwd);
            };
            java.util.function.Function<Stage, Quaternionf> rt = s ->
                    s.struck ? new Quaternionf(s.yawQ).rotateX(0.55f) : new Quaternionf(s.yawQ);
            Prop bird = phoenix(st, Anchor.CASTER, v(0, 9, -12), 2.2f);
            bird.delay(14).appear(14).until(endAt() - 4).motion(mv).rotation(rt);
            // ba tang canh voi hang tram long vu anh sang
            float[] span = {4f, 5.5f, 7f};
            int[] feathers = {18, 18, 18};
            Material[] mats = {Material.GOLD_BLOCK, Material.WHITE_CONCRETE, Material.ORANGE_CONCRETE};
            Prop[] wingProps = new Prop[3];
            for (int i = 0; i < 3; i++) {
                st.paint = mats[i];
                wingProps[i] = wings(st, Anchor.CASTER, v(0, 9, -12), span[i], feathers[i], false, 1.4f);
                st.paint = null;
                wingProps[i].delay(16 + i * 2).appear(14).until(endAt() - 4).motion(mv).rotation(rt);
            }
            st.data.put("bird", bird);
            st.data.put("wings", wingProps);
            // vong hoa van than thanh duoi chan
            emblem(st, Anchor.CASTER, v(0, 0.2, 0), 5f, true, 1f).delay(6).appear(12).until(at + 10);
            halo(st, Anchor.CASTER, v(0, 0.3, 0), 7.5f, 24, 0.06f, flat(), 0.4f).delay(8).appear(12).until(at + 10);
            halo(st, Anchor.CASTER, v(0, 0.3, 0), 9.5f, 28, -0.05f, flat(), 0.4f).delay(12).appear(12).until(at + 10);
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 12f, true, 1f).delay(at - 6).appear(12);
            halo(st, Anchor.TARGET, v(0, 0.4, 0), 15f, 36, 0.03f, flat(), 0.5f).delay(at - 10).appear(12);
            rain(st, Anchor.TARGET, v(0, 0, 0), 40, 14f, 22f, 0.35f, 26);
            rain(st, Anchor.START, v(0, 0, 0), 24, 8f, 18f, 0.3f, 18);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 14, 13f, 4f, 1f).delay(at - 4);
            sigil(st, st.start, 7, 70, true);
            sigil(st, st.target, 13, 80, false);
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck) {
                if (st.age % 10 == 0) {
                    st.sound(st.start, Sound.ENTITY_BLAZE_SHOOT, 1.2f, 0.6f + st.age * 0.006f);
                    st.sound(st.start, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 1.2f);
                }
                return;
            }
            // duong lua phuong hoang bay qua gay sat thuong doc duong
            if (counter(st, "trail") == 0) {
                st.data.put("trail", 1);
                line(st, st.start.clone().add(0, 1, 0), toward(st), st.start.distance(st.target), 2.5, 0.45, 1.0);
            }
            int w = counter(st, "w");
            while (w < 3 && st.since >= w * 7) {
                aoe(st, st.target, st.radius * (0.9 + 0.3 * w), 0.5, 1.0);
                for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * (0.9 + 0.3 * w))) {
                    le.setFireTicks(100);
                }
                Flair.shockwave(plugin, st.caster, st.target, st.def, st.radius * (1.1 + 0.4 * w));
                st.sound(st.target, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.6f, 0.8f + w * 0.2f);
                w++;
            }
            st.data.put("w", w);
            // phuong hoang hoa thanh anh sang
            if (counter(st, "burn") == 0 && st.since >= 16) {
                st.data.put("burn", 1);
                Object b = st.data.get("bird");
                Object ws = st.data.get("wings");
                if (b instanceof Prop bird) {
                    var m = bird.detach();
                    plugin.effects().run(new ShatterEffect(plugin, st.caster, m, m.position(), 0.9, 36));
                }
                if (ws instanceof Prop[] arr) {
                    for (Prop p : arr) {
                        var m = p.detach();
                        plugin.effects().run(new ShatterEffect(plugin, st.caster, m, m.position(), 0.7, 32));
                    }
                }
                Flair.impact(plugin, st.caster, st.target, st.def, st.radius * 1.3);
                Flair.pillar(plugin, st.caster, st.target, st.def, 48, 2.6);
                Flair.starburst(plugin, st.caster, st.target.clone().add(0, 3, 0), st.def, st.radius * 1.7);
                st.caster.setHealth(Math.min(st.caster.getMaxHealth(), st.caster.getHealth() + 8));
                st.shake(50);
                st.sound(st.target, Sound.ENTITY_PLAYER_LEVELUP, 2.0f, 0.6f);
                st.sound(st.target, Sound.BLOCK_BEACON_ACTIVATE, 2.0f, 1.2f);
            }
        }

        @Override
        protected void strike(Stage st) {
            aoe(st, st.target, st.radius * 1.2, 1.0, 1.3);
            st.shake(40);
            st.sound(st.target, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.7f);
            st.sound(st.target, Sound.ENTITY_BLAZE_SHOOT, 2.0f, 0.5f);
            st.sound(st.target, Sound.ENTITY_EVOKER_PREPARE_SUMMON, 2.0f, 1.5f);
        }
    }

    // =================================================================== 5. VAN CO THOI KHONG

    public static final class ThoiKhong extends DivineSkill {
        public ThoiKhong(AstraxSkillWeapon p) {
            super(p, "van_co_thoi_khong");
        }

        @Override
        protected int strikeAt() {
            return 72;
        }

        @Override
        protected int endAt() {
            return 126;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.START, Material.CYAN_STAINED_GLASS, 40, 130);
            ground(st, Anchor.START, Material.LIGHT_BLUE_STAINED_GLASS, 40);
            // dong ho co dai khong lo
            clock(st, Anchor.START, v(0, 22, 11), 9.5f, 1f).delay(4).appear(24);
            halo(st, Anchor.START, v(0, 22, 11), 12f, 36, 0.02f, new Quaternionf().rotationX((float) Math.PI / 2), 0.45f).delay(10).appear(20);
            // banh rang 3D nhieu tang
            for (int layer = 0; layer < 3; layer++) {
                for (int g = 0; g < 3; g++) {
                    double a = Math.PI * 2 * g / 3 + layer * 0.9;
                    float rad = 6f + layer * 2.5f;
                    gear(st, Anchor.CASTER, v(Math.cos(a) * rad, 7 + layer * 3, Math.sin(a) * rad), 2.0f + layer * 0.8f,
                            (layer % 2 == 0 ? 1 : -1) * (0.08f + 0.03f * g), new Quaternionf().rotationXYZ(0.4f * layer, 0, 0.3f), 1f)
                            .delay(8 + layer * 5 + g * 2).appear(12);
                }
            }
            for (int i = 0; i < 3; i++) {
                halo(st, Anchor.CASTER, v(0, 0.4 + i * 0.9, 0), 3f + i * 1.1f, 18 + i * 4, (i % 2 == 0 ? 1 : -1) * 0.15f, flat(), 0.4f);
            }
            cracks(st, Anchor.START, v(0, 3, 0), 16, 17f).delay(18);
            cracks(st, Anchor.START, v(0, 9, 4), 12, 12f).delay(28);
            // phan than nguoi choi
            for (int i = 0; i < 6; i++) {
                final int k = i;
                giant(st, Anchor.CASTER, v(0, 0, 0), 0.26f, false).delay(30 + i * 3).appear(8).until(at + 4)
                        .motion(s -> {
                            double conv = ease((s.age - (at - 26)) / 22.0);
                            double a = k * Math.PI / 3 + s.age * 0.08;
                            double r = 5 * (1 - conv);
                            return new Vector(Math.cos(a) * r, 0, Math.sin(a) * r);
                        }).rotation(s -> {
                            double conv = ease((s.age - (at - 26)) / 22.0);
                            double a = k * Math.PI / 3 + s.age * 0.08;
                            double r = 5 * (1 - conv);
                            if (r < 0.2) {
                                return new Quaternionf(s.yawQ);
                            }
                            return new Quaternionf().rotationY((float) Math.atan2(-Math.cos(a) * r, -Math.sin(a) * r));
                        });
            }
            Map<LivingEntity, Location> snap = new HashMap<>();
            for (LivingEntity le : Combat.around(plugin, st.caster, st.start, st.radius * 2.2)) {
                snap.put(le, le.getLocation().clone());
            }
            st.data.put("snap", snap);
            sigil(st, st.start, 8, 80, true);
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck && st.age % 5 == 0 && st.age > 16) {
                double a = st.age * 0.5;
                Location at = st.caster.getLocation().clone().add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5);
                plugin.effects().run(new PhantomDashSkill.Afterimage(plugin, st.caster, st.def, at, st.dir));
            }
            if (!st.struck && st.age % 12 == 0) {
                st.sound(st.start, Sound.BLOCK_NOTE_BLOCK_BIT, 1.5f, 0.5f + (st.age / 12) * 0.12f);
                st.sound(st.start, Sound.BLOCK_PISTON_CONTRACT, 1.0f, 0.6f);
            }
            if (st.struck && counter(st, "w") == 0 && st.since >= 8) {
                st.data.put("w", 1);
                aoe(st, st.start, st.radius * 1.6, 0.6, 0.8);
                Flair.shockwave(plugin, st.caster, st.start, st.def, st.radius * 1.8);
                st.shake(40);
            }
        }

        @Override
        protected void strike(Stage st) {
            Object o = st.data.get("snap");
            if (o instanceof Map<?, ?> m) {
                for (Map.Entry<?, ?> en : m.entrySet()) {
                    if (en.getKey() instanceof LivingEntity le && en.getValue() instanceof Location loc && le.isValid()) {
                        Combat.hit(plugin, st.caster, le, st.damage, null);
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 3, false, false, true));
                        if (le.getWorld().equals(loc.getWorld())) {
                            le.teleport(loc);
                            le.setVelocity(new Vector(0, 0, 0));
                        }
                    }
                }
            }
            st.caster.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 120, 2, false, false, true));
            st.caster.setHealth(Math.min(st.caster.getMaxHealth(), st.caster.getHealth() + 8));
            Flair.impact(plugin, st.caster, st.start, st.def, st.radius * 1.4);
            Flair.starburst(plugin, st.caster, st.start.clone().add(0, 2, 0), st.def, st.radius * 1.7);
            Flair.pillar(plugin, st.caster, st.start, st.def, 40, 2.2);
            sigil(st, st.start, st.radius * 1.5, 50, false);
            st.shake(50);
            st.sound(st.start, Sound.BLOCK_BEACON_DEACTIVATE, 2.0f, 0.6f);
            st.sound(st.start, Sound.ENTITY_ENDERMAN_TELEPORT, 2.0f, 0.5f);
            st.sound(st.start, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.4f, 0.6f);
        }
    }

    // =================================================================== 6. ASTRA ULTIMATE - KHOI NGUYEN VAN GIOI

    public static final class AstraUltimate extends DivineSkill {
        private static final Material[] SPIRIT_MAT = {Material.GOLD_BLOCK, Material.ORANGE_CONCRETE, Material.WHITE_CONCRETE,
                Material.BLACK_CONCRETE, Material.LIME_CONCRETE, Material.RED_CONCRETE};
        private static final Color[] SPIRIT_COL = {Color.fromRGB(0xFFD54D), Color.fromRGB(0xFF8C1A), Color.fromRGB(0xFFFFFF),
                Color.fromRGB(0x4DB8FF), Color.fromRGB(0x5BFF7A), Color.fromRGB(0xFF4D4D)};

        public AstraUltimate(AstraxSkillWeapon p) {
            super(p, "astra_ultimate");
        }

        @Override
        protected int intro() {
            return 46;
        }

        @Override
        protected int strikeAt() {
            return 88;
        }

        @Override
        protected int endAt() {
            return 150;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.START, Material.LIGHT_BLUE_STAINED_GLASS, 44, 140);
            ground(st, Anchor.START, Material.BLACK_STAINED_GLASS, 46);
            // bieu tuong ASTRA khong lo tren troi
            emblem(st, Anchor.START, v(0, 36, 16), 14f, false, 1.4f).delay(6).appear(24).until(endAt() - 8);
            // sau vong ma phap nguyen to
            Material[] em = {Material.RED_CONCRETE, Material.BLUE_CONCRETE, Material.LIME_CONCRETE,
                    Material.YELLOW_CONCRETE, Material.WHITE_CONCRETE, Material.PURPLE_CONCRETE};
            for (int i = 0; i < 6; i++) {
                Quaternionf tilt = new Quaternionf().rotationXYZ(0.35f * (i - 2.5f), i * 0.5f, 0.3f * (i % 3 - 1));
                ring(st, Anchor.CASTER, v(0, 1.4, 0), 3.6f + i * 0.45f, 18, (i % 2 == 0 ? 1 : -1) * (0.06f + 0.015f * i), tilt, 0.32f,
                        em[i], RAINBOW[i == 0 ? 0 : i == 1 ? 5 : i == 2 ? 3 : i == 3 ? 2 : i == 4 ? 8 : 6]).delay(4 + i * 4).appear(12);
            }
            // sau linh the: rong, phuong hoang, ho, rua, ky lan, su tu
            for (int i = 0; i < 6; i++) {
                final int k = i;
                Prop sp;
                if (i == 0) {
                    sp = miniDragon(st, Anchor.START, v(0, 5, 9), 1.5f, SPIRIT_MAT[0], SPIRIT_COL[0]);
                } else if (i == 1) {
                    st.paint = SPIRIT_MAT[1];
                    sp = phoenix(st, Anchor.START, v(0, 5, 9), 1.1f);
                    st.paint = null;
                } else {
                    sp = beast(st, Anchor.START, v(0, 5, 9), 1.2f, SPIRIT_MAT[i], SPIRIT_COL[i], i - 2);
                }
                sp.delay(10 + i * 5).appear(12).until(at + 2).motion(s -> spiritPos(s, k, at))
                        .rotation(s -> new Quaternionf().rotationY((float) Math.atan2(-Math.sin(spiritAngle(s, k)), Math.cos(spiritAngle(s, k)))));
            }
            // trai tim vu tru hoi tu o giua
            final Vector heartOff = v(0, 14, 0);
            Prop heart = orb(st, Anchor.TARGET, heartOff, s -> {
                double g = s.struck ? 1 : ease(s.age / (double) at);
                return (0.6 + 6.4 * g * g) * (1 + 0.1 * Math.sin(s.age * 0.45));
            }, 1f);
            heart.delay(8).appear(16);
            st.data.put("heart", heart);
            galaxy(st, Anchor.TARGET, heartOff, 0.9f).delay(at - 20).appear(12).until(at + 24);
            planets(st, Anchor.TARGET, heartOff, 1.0f).delay(at - 16).appear(12).until(at + 24);
            halo(st, Anchor.TARGET, v(0, 0.4, 0), 14f, 36, 0.03f, flat(), 0.6f).delay(8).appear(14);
            halo(st, Anchor.TARGET, v(0, 0.4, 0), 10f, 28, -0.05f, flat(), 0.6f).delay(12).appear(14);
            emblem(st, Anchor.TARGET, v(0, 0.3, 0), 12f, true, 1f).delay(at - 8).appear(12);
            // doi canh than long den vang phia sau
            st.paint = Material.BLACK_CONCRETE;
            Prop w1 = wings(st, Anchor.CASTER, v(0, 2.4, -0.3), 12f, 16, false, 1f);
            st.paint = Material.GOLD_BLOCK;
            Prop w2 = wings(st, Anchor.CASTER, v(0, 2.2, -0.5), 8f, 12, false, 1f);
            st.paint = null;
            w1.delay(at - 22).appear(16).until(endAt() - 6);
            w2.delay(at - 20).appear(16).until(endAt() - 6);
            horns(st, 1.1f).delay(at - 22).appear(12).until(endAt() - 6);
            // tia sang tu trai tim xuong mat dat
            beam(st, Anchor.TARGET, heartOff, v(0, -1, 0), 14f, 4.0f, at, 20);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 24, 14f, 6f, 1f).delay(at - 6);
            rain(st, Anchor.TARGET, v(0, 0, 0), 40, 14f, 24f, 0.4f, at - 10);
            sigil(st, st.start, 8, 100, true);
            sigil(st, st.target, 14, 110, false);
        }

        private static double spiritAngle(Stage s, int k) {
            return k * Math.PI * 2 / 6 + s.age * 0.045;
        }

        private static Vector spiritPos(Stage s, int k, int at) {
            double conv = ease((s.age - (at - 22)) / 18.0);
            double a = spiritAngle(s, k);
            Vector circle = new Vector(Math.cos(a) * 9, 5 + 2.5 * Math.sin(s.age * 0.08 + k), Math.sin(a) * 9);
            Vector heart = s.target.toVector().subtract(s.start.toVector()).add(new Vector(0, 14, 0));
            return circle.add(heart.subtract(circle).multiply(conv));
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck) {
                if (st.age % 12 == 0) {
                    st.sound(st.start, Sound.BLOCK_BEACON_AMBIENT, 1.4f, 0.5f + st.age * 0.006f);
                }
                if (st.age == 24 || st.age == 48) {
                    st.sound(st.start, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.6f, 0.8f);
                }
                return;
            }
            int w = counter(st, "w");
            while (w < 4 && st.since >= 8 + w * 8) {
                aoe(st, st.target, st.radius * (1.2 + 0.35 * w), 0.6, 1.1);
                Flair.shockwave(plugin, st.caster, st.target, st.def, st.radius * (1.4 + 0.4 * w));
                Flair.impact(plugin, st.caster, st.target, st.def, st.radius * 1.2);
                st.shake(45);
                w++;
            }
            st.data.put("w", w);
            // logo AstraxBoxMine phat sang
            if (counter(st, "logo") == 0 && st.since >= 18) {
                st.data.put("logo", 1);
                Location at = st.target.clone().add(0, 15, 0);
                plugin.effects().run(new LogoEffect(plugin, st.caster, at, "ASTRAX", "BOXMINE", 7.0f, 56));
                Flair.starburst(plugin, st.caster, at, st.def, st.radius * 1.8);
                st.sound(st.target, Sound.UI_TOAST_CHALLENGE_COMPLETE, 2.0f, 1.0f);
                st.sound(st.target, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 2.0f, 0.8f);
            }
        }

        @Override
        protected void strike(Stage st) {
            Location t = st.target;
            Object o = st.data.get("heart");
            if (o instanceof Prop heart) {
                var m = heart.detach();
                plugin.effects().run(new ShatterEffect(plugin, st.caster, m, m.position(), 1.2, 44));
            }
            aoe(st, t, st.radius * 1.5, 1.6, 1.4);
            Flair.impact(plugin, st.caster, t, st.def, st.radius * 1.5);
            Flair.pillar(plugin, st.caster, t, st.def, 60, 3.4);
            Flair.starburst(plugin, st.caster, t.clone().add(0, 4, 0), st.def, st.radius * 2.0);
            sigil(st, t, st.radius * 1.6, 60, false);
            st.shake(70);
            st.sound(t, Sound.ENTITY_ENDER_DRAGON_DEATH, 2.0f, 0.9f);
            st.sound(t, Sound.BLOCK_END_PORTAL_SPAWN, 2.0f, 0.7f);
            st.sound(t, Sound.BLOCK_BEACON_POWER_SELECT, 2.0f, 0.6f);
            st.sound(t, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.5f);
        }
    }

    // =================================================================== 7. TINH HA SUP DO

    public static final class TinhHa extends DivineSkill {
        public TinhHa(AstraxSkillWeapon p) {
            super(p, "tinh_ha_sup_do");
        }

        @Override
        protected int intro() {
            return 44;
        }

        @Override
        protected int strikeAt() {
            return 80;
        }

        @Override
        protected int endAt() {
            return 140;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.BLUE_STAINED_GLASS, 44, 140);
            ground(st, Anchor.TARGET, Material.PURPLE_STAINED_GLASS, 44);
            // thien ha xoan oc sup xuong tam tran
            Prop gal = galaxy(st, Anchor.TARGET, v(0, 28, 0), 2.1f);
            gal.delay(4).appear(24).until(at + 4).motion(s -> {
                double f = ease((s.age - (at - 30)) / 30.0);
                return new Vector(0, 28 - 20 * f, 0);
            });
            st.data.put("gal", gal);
            planets(st, Anchor.TARGET, v(0, 28, 0), 2.1f).delay(10).appear(20).until(at + 4).motion(s -> {
                double f = ease((s.age - (at - 30)) / 30.0);
                return new Vector(0, 28 - 20 * f, 0);
            });
            // ba chom sao tren nen troi
            constellation(st, Anchor.TARGET, v(-18, 32, -8), 8f, 1f).delay(8).appear(18);
            constellation(st, Anchor.TARGET, v(16, 36, 6), 9f, 1f).delay(14).appear(18)
                    .rotation(s -> new Quaternionf().rotationY(1.2f));
            constellation(st, Anchor.TARGET, v(2, 40, -18), 7f, 1f).delay(20).appear(18)
                    .rotation(s -> new Quaternionf().rotationY(-0.8f));
            // mua sao bang truoc va sau khi sup do
            meteors(st, Anchor.TARGET, v(0, 0, 0), 24, 15f, 34f, 0.55f, 36, Material.MAGMA_BLOCK);
            meteors(st, Anchor.TARGET, v(0, 0, 0), 18, 11f, 30f, 0.7f, at - 6, Material.WHITE_CONCRETE);
            // ho den nuot chung o tam
            blackHole(st, Anchor.TARGET, v(0, 8, 0), 2.2f).delay(at).appear(8).until(endAt() - 14);
            orbit(st, Anchor.TARGET, v(0, 8, 0), 16, 7f, 0.14f, 0, 1.4f).delay(at).appear(8).until(endAt() - 14);
            halo(st, Anchor.TARGET, v(0, 8, 0), 9f, 30, 0.1f, new Quaternionf().rotationXYZ(0.5f, 0, 0.3f), 0.5f)
                    .delay(at).appear(8).until(endAt() - 14);
            // tran do thien van duoi dat
            for (int i = 0; i < 3; i++) {
                halo(st, Anchor.TARGET, v(0, 0.3, 0), 17f - i * 4f, 36 - i * 4, (i % 2 == 0 ? 1 : -1) * (0.03f + 0.02f * i), flat(), 0.5f)
                        .delay(i * 5).appear(14);
            }
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 11f, true, 1f).delay(10).appear(16);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 22, 15f, 6f, 1f).delay(16);
            sigil(st, st.start, 6, 70, true);
            sigil(st, st.target, 15, 100, false);
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck) {
                if (st.age > 20 && st.age % 6 == 0) {
                    for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.8)) {
                        Vector pull = st.target.toVector().subtract(le.getLocation().toVector()).setY(0);
                        if (pull.lengthSquared() > 1.0) {
                            le.setVelocity(le.getVelocity().add(pull.normalize().multiply(0.2).setY(0.02)));
                        }
                    }
                }
                if (st.age % 12 == 0) {
                    st.sound(st.target, Sound.BLOCK_BEACON_AMBIENT, 1.5f, 0.5f + st.age * 0.005f);
                }
                return;
            }
            int w = counter(st, "w");
            while (w < 6 && st.since >= 4 + w * 5) {
                double a = w * 2.399963;
                double rr = st.radius * (0.3 + 0.12 * w);
                Location p = st.target.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                aoe(st, p, st.radius * 0.55, 0.38, 1.0);
                Flair.impact(plugin, st.caster, p, st.def, st.radius * 0.6);
                Flair.starburst(plugin, st.caster, p.clone().add(0, 1, 0), st.def, st.radius * 0.5);
                st.sound(p, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, 0.6f + w * 0.07f);
                w++;
            }
            st.data.put("w", w);
            if (counter(st, "nova") == 0 && st.since >= 34) {
                st.data.put("nova", 1);
                Location t = st.target;
                aoe(st, t, st.radius * 1.6, 1.4, 1.6);
                Flair.impact(plugin, st.caster, t, st.def, st.radius * 1.6);
                Flair.shockwave(plugin, st.caster, t, st.def, st.radius * 2.2);
                Flair.pillar(plugin, st.caster, t, st.def, 56, 3.0);
                Flair.starburst(plugin, st.caster, t.clone().add(0, 8, 0), st.def, st.radius * 2.2);
                st.shake(70);
                st.sound(t, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.5f);
                st.sound(t, Sound.ENTITY_ENDER_DRAGON_DEATH, 2.0f, 1.2f);
            }
        }

        @Override
        protected void strike(Stage st) {
            Object o = st.data.get("gal");
            if (o instanceof Prop gal) {
                var m = gal.detach();
                plugin.effects().run(new ShatterEffect(plugin, st.caster, m, m.position(), 1.3, 46));
            }
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.5)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 70, 2, false, false, true));
            }
            aoe(st, st.target, st.radius * 1.2, 0.8, 0.8);
            st.shake(60);
            st.sound(st.target, Sound.BLOCK_END_PORTAL_SPAWN, 2.0f, 0.5f);
            st.sound(st.target, Sound.ENTITY_WARDEN_SONIC_BOOM, 2.0f, 0.7f);
        }
    }

    // =================================================================== 8. HAI THAN THON THIEN

    public static final class HaiThan extends DivineSkill {
        public HaiThan(AstraxSkillWeapon p) {
            super(p, "hai_than_thon_thien");
        }

        @Override
        protected int intro() {
            return 44;
        }

        @Override
        protected int strikeAt() {
            return 78;
        }

        @Override
        protected int endAt() {
            return 136;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            final double dist = Math.max(8, st.start.distance(st.target));
            sky(st, Anchor.TARGET, Material.CYAN_STAINED_GLASS, 42, 130);
            ground(st, Anchor.TARGET, Material.BLUE_STAINED_GLASS, 46);
            // tam xoa than bien tren troi
            trident(st, Anchor.TARGET, v(0, 30, 0), 14f, 1.2f).delay(10).appear(20).until(at + 30)
                    .motion(s -> new Vector(0, 30 + 0.5 * Math.sin(s.age * 0.1)
                            - (s.struck ? 12 * ease(s.since / 7.0) : 0), 0));
            // long vuong bien ca khong lo + hai hai xa
            dragon(st, Anchor.TARGET, v(0, 18, 0), 1.7f).delay(14).appear(14).until(at + 24).motion(s -> {
                double a = s.age * 0.045;
                return new Vector(Math.cos(a) * 15, 18 + Math.sin(s.age * 0.07) * 2, Math.sin(a) * 15);
            }).rotation(s -> {
                double a = s.age * 0.045;
                return new Quaternionf().rotationY((float) Math.atan2(-Math.sin(a), Math.cos(a)));
            });
            for (int i = 0; i < 2; i++) {
                final int k = i;
                miniDragon(st, Anchor.TARGET, v(0, 10, 0), 1.4f, i == 0 ? Material.CYAN_CONCRETE : Material.LIGHT_BLUE_CONCRETE,
                        i == 0 ? Color.fromRGB(0x2EE6D6) : Color.fromRGB(0x5AC8FA)).delay(20 + i * 6).appear(10).until(at + 20)
                        .motion(s -> {
                            double a = -s.age * 0.07 + k * Math.PI;
                            double r = 9 - ease((s.age - 40) / 30.0) * 5;
                            return new Vector(Math.cos(a) * r, 6 + 2 * Math.sin(s.age * 0.1 + k), Math.sin(a) * r);
                        }).rotation(s -> {
                            double a = -s.age * 0.07 + k * Math.PI;
                            return new Quaternionf().rotationY((float) Math.atan2(Math.sin(a), -Math.cos(a)));
                        });
            }
            // hai xoay nuoc nguoc chieu
            whirlpool(st, Anchor.TARGET, v(0, 0.3, 0), 36, 14f, 22f, 0.22f).delay(22).appear(20);
            whirlpool(st, Anchor.TARGET, v(0, 0.3, 0), 30, 9f, 18f, -0.3f).delay(30).appear(20);
            // song than quet tu nguoi dung toi muc tieu (hai dot)
            for (int i = 0; i < 2; i++) {
                final int k = i;
                waveWall(st, Anchor.CASTER, v(0, 0, 0), 15f, 7f - i, 1f).delay(18 + i * 14).appear(8).until(at + 14)
                        .motion(s -> {
                            double t = ease((s.age - (18 + k * 14)) / (double) (at - 12 - k * 6 - (18 + k * 14)));
                            return s.local(0, 0, 2 + t * (dist + 4));
                        });
            }
            orbit(st, Anchor.TARGET, v(0, 4, 0), 18, 10f, 0.08f, 0, 1.1f).delay(16);
            // tran do thuy trieu duoi chan
            halo(st, Anchor.TARGET, v(0, 0.3, 0), 16f, 36, 0.03f, flat(), 0.5f).delay(4).appear(14);
            halo(st, Anchor.TARGET, v(0, 0.3, 0), 12f, 30, -0.05f, flat(), 0.5f).delay(8).appear(14);
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 11f, true, 1f).delay(12).appear(16);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 18, 14f, 5f, 1f).delay(18);
            sigil(st, st.start, 6, 70, true);
            sigil(st, st.target, 14, 90, false);
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck) {
                if (st.age % 10 == 0) {
                    st.sound(st.start, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 1.2f, 0.6f + st.age * 0.004f);
                    st.sound(st.target, Sound.AMBIENT_UNDERWATER_ENTER, 1.4f, 0.8f);
                }
                if (st.age > 40 && st.age % 6 == 0) {
                    for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.7)) {
                        Vector pull = st.target.toVector().subtract(le.getLocation().toVector()).setY(0);
                        if (pull.lengthSquared() > 1.0) {
                            le.setVelocity(le.getVelocity().add(pull.normalize().multiply(0.16).setY(0.02)));
                        }
                    }
                }
                if (counter(st, "wave") == 0 && st.age >= strikeAt() - 22) {
                    st.data.put("wave", 1);
                    line(st, st.start.clone().add(0, 1, 0), toward(st), st.start.distance(st.target) + 4, 3.5, 0.5, 1.4);
                    st.sound(st.start, Sound.ENTITY_GENERIC_SPLASH, 2.0f, 0.5f);
                }
                return;
            }
            int w = counter(st, "w");
            while (w < 3 && st.since >= w * 7) {
                aoe(st, st.target, st.radius * (0.8 + 0.3 * w), 0.4, 0.9);
                Flair.shockwave(plugin, st.caster, st.target, st.def, st.radius * (1.0 + 0.45 * w));
                st.sound(st.target, Sound.ITEM_TRIDENT_RIPTIDE_3, 1.6f, 0.8f + w * 0.2f);
                w++;
            }
            st.data.put("w", w);
            if (counter(st, "fin") == 0 && st.since >= 14) {
                st.data.put("fin", 1);
                Location t = st.target;
                aoe(st, t, st.radius * 1.5, 1.3, 1.5);
                Flair.impact(plugin, st.caster, t, st.def, st.radius * 1.5);
                Flair.pillar(plugin, st.caster, t, st.def, 52, 3.0);
                Flair.starburst(plugin, st.caster, t.clone().add(0, 3, 0), st.def, st.radius * 1.9);
                sigil(st, t, st.radius * 1.6, 50, false);
                st.shake(60);
                st.sound(t, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.5f);
                st.sound(t, Sound.ENTITY_DROWNED_AMBIENT_WATER, 2.0f, 0.5f);
            }
        }

        @Override
        protected void strike(Stage st) {
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.5)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 70, 2, false, false, true));
                le.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 80, 0, false, false, true));
            }
            st.shake(55);
            st.sound(st.target, Sound.ITEM_TRIDENT_THUNDER, 2.4f, 0.5f);
            st.sound(st.target, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.8f, 0.7f);
            st.sound(st.target, Sound.ENTITY_GUARDIAN_ATTACK, 2.0f, 0.5f);
        }
    }
}
