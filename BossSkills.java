package com.astrax.skillweapon.skill.divine;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.skill.divine.DivineSkill.Anchor;
import com.astrax.skillweapon.skill.divine.DivineSkill.Prop;
import com.astrax.skillweapon.skill.divine.DivineSkill.Stage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.concurrent.ThreadLocalRandom;

import static com.astrax.skillweapon.skill.divine.DivineProps.*;
import static com.astrax.skillweapon.skill.divine.FinalProps.*;

/** 6 ky nang rieng cua boss (boss-only): Ma Cot Van Kiem, Dung Nham Phun Trao, Bang Long Tuyet Bao, Co Thu Cuong Re, Hu Khong Cong Trieu, Thien Su Sa Nga Vu. */
public final class BossSkills {

    private BossSkills() {
    }

    public static void registerAll(AstraxSkillWeapon plugin) {
        plugin.registry().register(new MaCot(plugin));
        plugin.registry().register(new NhamTrao(plugin));
        plugin.registry().register(new BangLong(plugin));
        plugin.registry().register(new CoThu(plugin));
        plugin.registry().register(new HuKhong(plugin));
        plugin.registry().register(new SaNga(plugin));
    }

    private static Vector v(double x, double y, double z) {
        return new Vector(x, y, z);
    }

    private static Quaternionf flat() {
        return new Quaternionf();
    }

    private static int counter(Stage st, String key) {
        Object o = st.data.get(key);
        return o instanceof Integer i ? i : 0;
    }

    /** Dat nhieu dot no ngau nhien quanh muc tieu theo thoi gian (an toan khi tick nhay buoc). */
    private static void bursts(DivineSkill sk, Stage st, int count, int gap, double mul, int fire, Sound snd) {
        int k = counter(st, "b");
        ThreadLocalRandom r = ThreadLocalRandom.current();
        while (k < count && st.since >= k * gap) {
            double a = r.nextDouble(Math.PI * 2);
            double rr = st.radius * (0.2 + r.nextDouble(0.8));
            Location p = st.target.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
            for (LivingEntity le : Combat.around(st.plugin, st.caster, p, st.radius * 0.45)) {
                if (fire > 0) {
                    le.setFireTicks(fire);
                }
            }
            sk.burst(st, p, mul);
            st.sound(p, snd, 1.5f, 0.6f + (k % 5) * 0.12f);
            k++;
        }
        st.data.put("b", k);
    }

    // =================================================================== MA COT VAN KIEM

    public static final class MaCot extends DivineSkill {
        public MaCot(AstraxSkillWeapon p) {
            super(p, "ma_cot_van_kiem");
        }

        @Override
        protected int intro() {
            return 30;
        }

        @Override
        protected int strikeAt() {
            return 56;
        }

        @Override
        protected int endAt() {
            return 96;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.BLACK_STAINED_GLASS, 34, 110);
            ground(st, Anchor.TARGET, Material.RED_STAINED_GLASS, 34);
            Material[] mats = {Material.BONE_BLOCK, Material.POLISHED_BLACKSTONE, Material.REDSTONE_BLOCK};
            for (int i = 0; i < 3; i++) {
                bladeRing(st, Anchor.TARGET, v(0, 0, 0), 30, 5f + i * 3f, 15f - i * 2f, (i % 2 == 0 ? 1 : -1) * 0.04f, 2.6f, mats[i])
                        .delay(4 + i * 4).appear(10).until(at + 30);
            }
            giant(st, Anchor.CASTER, v(0, 0, -6), 1.5f, true).delay(8).appear(14).until(at + 20);
            halo(st, Anchor.CASTER, v(0, 11, -7), 5f, 24, 0.05f, new Quaternionf().rotationX((float) Math.PI / 2), 0.4f)
                    .delay(12).appear(12).until(at + 20);
            swordArray(st, Anchor.TARGET, v(0, 0, 0), 10f, 1f).delay(at - 12).appear(12);
            cracks(st, Anchor.TARGET, v(0, 0.5, 0), 12, 12f).delay(at - 8);
            sigil(st, st.start, 5, 50, true);
            sigil(st, st.target, 11, 70, false);
        }

        @Override
        protected void strike(Stage st) {
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.3)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 1, false, true, true));
            }
            st.shake(40);
            st.sound(st.target, Sound.ENTITY_WITHER_SPAWN, 1.8f, 0.6f);
            st.sound(st.target, Sound.ITEM_TRIDENT_THUNDER, 1.8f, 0.6f);
        }

        @Override
        protected void each(Stage st) {
            if (st.struck) {
                bursts(this, st, 5, 5, 0.4, 0, Sound.ENTITY_SKELETON_HURT);
                if (counter(st, "fin") == 0 && st.since >= 26) {
                    st.data.put("fin", 1);
                    burst(st, st.target, 1.1);
                }
            } else if (st.age % 8 == 0) {
                st.sound(st.start, Sound.ENTITY_SKELETON_AMBIENT, 1.4f, 0.5f);
            }
        }
    }

    // =================================================================== DUNG NHAM PHUN TRAO

    public static final class NhamTrao extends DivineSkill {
        public NhamTrao(AstraxSkillWeapon p) {
            super(p, "dung_nham_phun_trao");
        }

        @Override
        protected int intro() {
            return 30;
        }

        @Override
        protected int strikeAt() {
            return 56;
        }

        @Override
        protected int endAt() {
            return 98;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.RED_STAINED_GLASS, 34, 110);
            ground(st, Anchor.TARGET, Material.ORANGE_STAINED_GLASS, 36);
            cracks(st, Anchor.TARGET, v(0, 0.4, 0), 18, 14f).delay(4);
            cracks(st, Anchor.TARGET, v(0, 0.4, 0), 14, 9f).delay(10);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 30, 12f, 8f, 1.1f).delay(at - 18).appear(16);
            meteors(st, Anchor.TARGET, v(0, 0, 0), 22, 13f, 30f, 0.6f, at - 10, Material.MAGMA_BLOCK);
            for (int i = 0; i < 3; i++) {
                halo(st, Anchor.TARGET, v(0, 0.3 + i * 0.1, 0), 14f - i * 4f, 30 - i * 4, (i % 2 == 0 ? 1 : -1) * 0.05f, flat(), 0.55f)
                        .delay(i * 4).appear(12);
            }
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 8f, true, 1f).delay(8).appear(12);
            orbit(st, Anchor.TARGET, v(0, 3, 0), 14, 6f, 0.08f, 0, 1.2f).delay(10);
            sigil(st, st.start, 5, 50, true);
            sigil(st, st.target, 12, 70, false);
        }

        @Override
        protected void strike(Stage st) {
            st.shake(50);
            st.sound(st.target, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.5f);
            st.sound(st.target, Sound.BLOCK_LAVA_POP, 2.0f, 0.5f);
        }

        @Override
        protected void each(Stage st) {
            if (st.struck) {
                bursts(this, st, 7, 4, 0.45, 100, Sound.ENTITY_BLAZE_SHOOT);
                if (counter(st, "fin") == 0 && st.since >= 30) {
                    st.data.put("fin", 1);
                    burst(st, st.target, 1.2);
                    Flair.pillar(plugin, st.caster, st.target, st.def, 42, 2.4);
                }
            } else if (st.age % 10 == 0) {
                st.sound(st.target, Sound.BLOCK_LAVA_AMBIENT, 1.6f, 0.6f);
            }
        }
    }

    // =================================================================== BANG LONG TUYET BAO

    public static final class BangLong extends DivineSkill {
        public BangLong(AstraxSkillWeapon p) {
            super(p, "bang_long_tuyet_bao");
        }

        @Override
        protected int intro() {
            return 30;
        }

        @Override
        protected int strikeAt() {
            return 58;
        }

        @Override
        protected int endAt() {
            return 100;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.LIGHT_BLUE_STAINED_GLASS, 34, 110);
            ground(st, Anchor.TARGET, Material.WHITE_STAINED_GLASS, 36);
            dragon(st, Anchor.TARGET, v(0, 15, 0), 1.5f).delay(6).appear(12).until(at + 22).motion(s -> {
                double a = s.age * 0.05;
                return new Vector(Math.cos(a) * 12, 15 + Math.sin(s.age * 0.08) * 2, Math.sin(a) * 12);
            }).rotation(s -> {
                double a = s.age * 0.05;
                return new Quaternionf().rotationY((float) Math.atan2(-Math.sin(a), Math.cos(a)));
            });
            st.paint = Material.WHITE_CONCRETE;
            rain(st, Anchor.TARGET, v(0, 0, 0), 50, 14f, 24f, 0.5f, 8);
            rain(st, Anchor.TARGET, v(0, 0, 0), 30, 9f, 20f, 0.4f, 14);
            st.paint = null;
            whirlpool(st, Anchor.TARGET, v(0, 0.3, 0), 36, 12f, 20f, 0.25f).delay(14).appear(14);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 24, 13f, 6f, 1f).delay(at - 16).appear(14);
            halo(st, Anchor.TARGET, v(0, 0.3, 0), 14f, 30, 0.04f, flat(), 0.5f).delay(4).appear(12);
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 8f, true, 1f).delay(8).appear(12);
            sigil(st, st.start, 5, 50, true);
            sigil(st, st.target, 12, 70, false);
        }

        @Override
        protected void strike(Stage st) {
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.4)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 90, 3, false, false, true));
                le.setFreezeTicks(240);
            }
            burst(st, st.target, 1.0);
            st.shake(45);
            st.sound(st.target, Sound.ENTITY_PLAYER_HURT_FREEZE, 2.0f, 0.6f);
            st.sound(st.target, Sound.BLOCK_GLASS_BREAK, 2.0f, 0.5f);
        }

        @Override
        protected void each(Stage st) {
            if (st.struck) {
                bursts(this, st, 4, 6, 0.4, 0, Sound.BLOCK_AMETHYST_BLOCK_BREAK);
            } else if (st.age % 10 == 0) {
                st.sound(st.target, Sound.ENTITY_PLAYER_HURT_FREEZE, 1.4f, 0.7f);
                st.sound(st.start, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.4f);
            }
        }
    }

    // =================================================================== CO THU CUONG RE

    public static final class CoThu extends DivineSkill {
        public CoThu(AstraxSkillWeapon p) {
            super(p, "co_thu_cuong_re");
        }

        @Override
        protected int intro() {
            return 28;
        }

        @Override
        protected int strikeAt() {
            return 54;
        }

        @Override
        protected int endAt() {
            return 96;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.GREEN_STAINED_GLASS, 32, 110);
            ground(st, Anchor.TARGET, Material.LIME_STAINED_GLASS, 36);
            cracks(st, Anchor.TARGET, v(0, 0.3, 0), 20, 14f).delay(4);
            crystals(st, Anchor.TARGET, v(0, 0, 0), 34, 13f, 8f, 1.1f).delay(at - 20).appear(16);
            rain(st, Anchor.TARGET, v(0, 0, 0), 44, 14f, 18f, 0.25f, 6);
            orbit(st, Anchor.TARGET, v(0, 5, 0), 18, 8f, 0.06f, 2, 1.2f).delay(8);
            for (int i = 0; i < 3; i++) {
                halo(st, Anchor.TARGET, v(0, 0.3, 0), 14f - i * 4f, 28 - i * 3, (i % 2 == 0 ? 1 : -1) * 0.04f, flat(), 0.55f)
                        .delay(i * 4).appear(12);
            }
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 8f, true, 1f).delay(8).appear(12);
            sigil(st, st.start, 5, 50, true);
            sigil(st, st.target, 12, 70, false);
        }

        @Override
        protected void strike(Stage st) {
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.4)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3, false, false, true));
                le.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 80, 1, false, true, true));
            }
            burst(st, st.target, 0.9);
            st.shake(45);
            st.sound(st.target, Sound.BLOCK_ROOTED_DIRT_BREAK, 2.0f, 0.5f);
            st.sound(st.target, Sound.ENTITY_RAVAGER_ROAR, 1.8f, 0.5f);
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck && st.age > 14 && st.age % 6 == 0) {
                for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.5)) {
                    Vector pull = st.target.toVector().subtract(le.getLocation().toVector()).setY(0);
                    if (pull.lengthSquared() > 1.0) {
                        le.setVelocity(le.getVelocity().add(pull.normalize().multiply(0.14).setY(0.02)));
                    }
                }
            }
            if (st.struck) {
                bursts(this, st, 6, 5, 0.4, 0, Sound.BLOCK_ROOTED_DIRT_PLACE);
            }
        }
    }

    // =================================================================== HU KHONG CONG TRIEU

    public static final class HuKhong extends DivineSkill {
        public HuKhong(AstraxSkillWeapon p) {
            super(p, "hu_khong_cong_trieu");
        }

        @Override
        protected int intro() {
            return 30;
        }

        @Override
        protected int strikeAt() {
            return 58;
        }

        @Override
        protected int endAt() {
            return 98;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.PURPLE_STAINED_GLASS, 34, 110);
            ground(st, Anchor.TARGET, Material.BLACK_STAINED_GLASS, 36);
            for (int i = 0; i < 4; i++) {
                final double a = Math.PI / 2 * i + 0.4;
                final float yaw = (float) Math.atan2(-Math.cos(a), -Math.sin(a));
                portal(st, Anchor.TARGET, v(Math.cos(a) * 10, 3.6, Math.sin(a) * 10), 3.4f, 1f).delay(4 + i * 4).appear(12).until(at + 24)
                        .rotation(s -> new Quaternionf().rotationY(yaw));
            }
            blackHole(st, Anchor.TARGET, v(0, 5, 0), 1.6f).delay(at - 14).appear(10).until(at + 24);
            orbit(st, Anchor.TARGET, v(0, 5, 0), 14, 5.5f, 0.15f, 0, 1.2f).delay(at - 12);
            petals(st, Anchor.TARGET, v(0, 0, 0), 30, 13f, 14f, 0.12f).delay(6);
            halo(st, Anchor.TARGET, v(0, 0.3, 0), 14f, 30, 0.04f, flat(), 0.5f).delay(4).appear(12);
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 8f, true, 1f).delay(8).appear(12);
            cracks(st, Anchor.TARGET, v(0, 2, 0), 12, 11f).delay(at - 18);
            sigil(st, st.start, 5, 50, true);
            sigil(st, st.target, 12, 70, false);
        }

        @Override
        protected void each(Stage st) {
            if (!st.struck) {
                if (st.age > 22 && st.age % 5 == 0) {
                    for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.6)) {
                        Vector pull = st.target.toVector().subtract(le.getLocation().toVector()).setY(0);
                        if (pull.lengthSquared() > 1.0) {
                            le.setVelocity(le.getVelocity().add(pull.normalize().multiply(0.2).setY(0.02)));
                        }
                    }
                }
                if (st.age % 10 == 0) {
                    st.sound(st.target, Sound.BLOCK_PORTAL_AMBIENT, 1.4f, 0.6f);
                }
            } else {
                bursts(this, st, 4, 6, 0.45, 0, Sound.ENTITY_ENDERMAN_TELEPORT);
            }
        }

        @Override
        protected void strike(Stage st) {
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.4)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50, 0, false, false, true));
            }
            burst(st, st.target, 1.1);
            st.shake(45);
            st.sound(st.target, Sound.BLOCK_END_PORTAL_SPAWN, 2.0f, 0.6f);
            st.sound(st.target, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, 0.6f);
        }
    }

    // =================================================================== THIEN SU SA NGA VU

    public static final class SaNga extends DivineSkill {
        public SaNga(AstraxSkillWeapon p) {
            super(p, "thien_su_sa_nga_vu");
        }

        @Override
        protected int intro() {
            return 30;
        }

        @Override
        protected int strikeAt() {
            return 56;
        }

        @Override
        protected int endAt() {
            return 98;
        }

        @Override
        protected void build(Stage st) {
            final int at = strikeAt();
            sky(st, Anchor.TARGET, Material.YELLOW_STAINED_GLASS, 34, 110);
            ground(st, Anchor.TARGET, Material.BLACK_STAINED_GLASS, 36);
            st.paint = Material.BLACK_CONCRETE;
            wings(st, Anchor.CASTER, v(0, 3.2, -0.4), 14f, 16, false, 1.1f).delay(4).appear(14).until(at + 20);
            st.paint = Material.GOLD_BLOCK;
            wings(st, Anchor.CASTER, v(0, 3.0, -0.6), 9f, 12, false, 1.1f).delay(8).appear(14).until(at + 20);
            st.paint = null;
            halo(st, Anchor.CASTER, v(0, 3.6, 0), 1.6f, 14, 0.12f, flat(), 0.25f).delay(10).appear(10).until(at + 20);
            st.paint = Material.BLACK_CONCRETE;
            rain(st, Anchor.TARGET, v(0, 0, 0), 56, 13f, 24f, 0.45f, 10);
            st.paint = null;
            bladeRing(st, Anchor.TARGET, v(0, 0, 0), 24, 7f, 14f, 0.05f, 2.6f, Material.GOLD_BLOCK).delay(14).appear(10).until(at + 30);
            bladeRing(st, Anchor.TARGET, v(0, 0, 0), 28, 10f, 16f, -0.04f, 2.6f, Material.WHITE_CONCRETE).delay(18).appear(10).until(at + 30);
            halo(st, Anchor.TARGET, v(0, 0.3, 0), 14f, 30, 0.04f, flat(), 0.5f).delay(4).appear(12);
            emblem(st, Anchor.TARGET, v(0, 0.25, 0), 8f, true, 1f).delay(8).appear(12);
            sigil(st, st.start, 5, 50, true);
            sigil(st, st.target, 12, 70, false);
        }

        @Override
        protected void strike(Stage st) {
            for (LivingEntity le : Combat.around(plugin, st.caster, st.target, st.radius * 1.4)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 0, false, false, true));
            }
            burst(st, st.target, 1.0);
            st.shake(45);
            st.sound(st.target, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.6f, 0.7f);
            st.sound(st.target, Sound.BLOCK_BEACON_POWER_SELECT, 1.8f, 0.7f);
        }

        @Override
        protected void each(Stage st) {
            if (st.struck) {
                bursts(this, st, 5, 5, 0.4, 0, Sound.ENTITY_PHANTOM_SWOOP);
                if (counter(st, "fin") == 0 && st.since >= 26) {
                    st.data.put("fin", 1);
                    burst(st, st.target, 1.1);
                    Flair.pillar(plugin, st.caster, st.target, st.def, 40, 2.2);
                }
            } else if (st.age % 10 == 0) {
                st.sound(st.start, Sound.ENTITY_PHANTOM_FLAP, 1.6f, 0.6f);
            }
        }
    }
}
