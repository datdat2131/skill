package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 6 hieu ung ket lieu moi (Display Entity, khong particle): Thien Loi Phan Quyet, Huyet Nguyet Giang The,
 * Bach Ho Vo Moi, Hu Khong Nuot Chung, Long Hon Thang Thien, Bang Phong Vinh Cuu.
 */
public final class KillEffect extends ActiveEffect {

    public enum Theme {
        THIEN_LOI(0x3DB8FF, 0xE8FBFF, 36),
        HUYET_NGUYET(0xB3122B, 0xFF4D5E, 44),
        BACH_HO(0xD9E2EC, 0xFFFFFF, 40),
        HU_KHONG(0x7A1FA2, 0xFF2D4A, 46),
        LONG_HON(0xFFC21A, 0xFFF2B0, 46),
        BANG_PHONG(0x9FE8FF, 0xFFFFFF, 40),
        KIEM_VU(0x6FB7FF, 0xFFFFFF, 44),
        PHUONG_HOANG(0xFF7A1A, 0xFFD36B, 44),
        TINH_VAN(0x8A5CFF, 0xBFE9FF, 48),
        AM_DAO(0x240A3A, 0xB06CFF, 36);

        final int glow;
        final int accent;
        final int life;

        Theme(int glow, int accent, int life) {
            this.glow = glow;
            this.accent = accent;
            this.life = life;
        }
    }

    private final Theme theme;
    private final Model model;
    private final Color glow;
    private final Color accent;
    private final Vector3f n = new Vector3f(0, 0, 1);
    private final Vector3f r = new Vector3f(1, 0, 0);
    private final double scale;
    private final int life;
    private final double h;
    private final List<Part> a = new ArrayList<>();
    private final List<Part> b = new ArrayList<>();
    private final List<Part> c = new ArrayList<>();
    private final List<Part> d = new ArrayList<>();
    private final List<Vector3f> v = new ArrayList<>();
    private final List<Double> ph = new ArrayList<>();
    private Part flash;
    private Part core;

    public KillEffect(AstraxSkillWeapon plugin, LivingEntity owner, LivingEntity victim, Location at, Theme theme) {
        super(plugin, owner);
        this.theme = theme;
        this.scale = Math.max(0.3, plugin.getConfig().getDouble("finisher.scale", 1.0));
        this.life = theme.life;
        this.h = Math.max(1.2, victim.getHeight());
        this.glow = color(plugin, theme, "glow", theme.glow);
        this.accent = color(plugin, theme, "accent", theme.accent);
        Vector toKiller = owner.getLocation().toVector().subtract(at.toVector()).setY(0);
        if (toKiller.lengthSquared() > 1.0E-4) {
            toKiller.normalize();
            n.set((float) toKiller.getX(), 0f, (float) toKiller.getZ());
        }
        r.set(n).cross(new Vector3f(0, 1, 0)).normalize();
        this.model = new Model(plugin, at.clone());
        build();
        place();
        model.flush(plugin.effects().interval());
    }

    private static Color color(AstraxSkillWeapon plugin, Theme t, String key, int def) {
        String s = plugin.getConfig().getString("finisher.colors." + t.name() + "." + key, "");
        try {
            if (!s.isBlank()) {
                return Color.fromRGB(Integer.parseInt(s.startsWith("#") ? s.substring(1) : s, 16));
            }
        } catch (NumberFormatException ignored) {
            // dung mau mac dinh
        }
        return Color.fromRGB(def);
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    // ------------------------------------------------------------------ tien ich

    private Part blk(Material m, boolean accentGlow) {
        Part p = model.block(m).glow(accentGlow ? accent : glow);
        p.size(0.001f);
        return p;
    }

    private static Quaternionf along(Vector3f dir) {
        return new Quaternionf().rotationTo(new Vector3f(0, 0, 1), new Vector3f(dir).normalize());
    }

    private static void line(Part p, Vector3f from, Vector3f to, float th) {
        Vector3f dir = new Vector3f(to).sub(from);
        float len = dir.length();
        if (len < 1.0E-4f) {
            p.size(0.001f);
            return;
        }
        p.at(new Vector3f(from).add(to).mul(0.5f)).size(th, th, len).rot(along(dir));
    }

    private static double clamp01(double x) {
        return x < 0 ? 0 : Math.min(x, 1);
    }

    private static double ease(double x) {
        return 1 - Math.pow(1 - clamp01(x), 3);
    }

    private Vector3f center() {
        return new Vector3f(0f, (float) (h * 0.55), 0f);
    }

    // ------------------------------------------------------------------ dung hinh

    private void build() {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        switch (theme) {
            case THIEN_LOI -> {
                for (int i = 0; i < 7; i++) {
                    a.add(blk(Material.LIGHT_BLUE_STAINED_GLASS, false));
                    b.add(blk(Material.WHITE_CONCRETE, true));
                    ph.add(rnd.nextDouble(-1, 1));
                }
                for (int i = 0; i < 4; i++) {
                    c.add(blk(Material.LIGHT_BLUE_STAINED_GLASS, false));
                }
                for (int i = 0; i < 10; i++) {
                    d.add(blk(i % 2 == 0 ? Material.YELLOW_STAINED_GLASS : Material.WHITE_CONCRETE, i % 2 == 0));
                }
                for (int i = 0; i < 8; i++) {
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), 0f, (float) rnd.nextDouble(-1, 1)).normalize());
                    c.add(blk(Material.WHITE_CONCRETE, true));
                }
                flash = blk(Material.WHITE_CONCRETE, true);
            }
            case HUYET_NGUYET -> {
                for (int i = 0; i < 3; i++) {
                    a.add(blk(i == 0 ? Material.NETHER_WART_BLOCK : Material.RED_STAINED_GLASS, false));
                }
                for (int i = 0; i < 16; i++) {
                    b.add(blk(Material.RED_STAINED_GLASS, false));
                }
                for (int i = 0; i < 2; i++) {
                    c.add(blk(i == 0 ? Material.RED_CONCRETE : Material.WHITE_CONCRETE, i == 1));
                }
                for (int i = 0; i < 10; i++) {
                    d.add(blk(i % 2 == 0 ? Material.REDSTONE_BLOCK : Material.RED_CONCRETE, i % 2 == 0));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(0, 1), (float) rnd.nextDouble(-1, 1)).normalize());
                }
                flash = blk(Material.RED_CONCRETE, true);
            }
            case BACH_HO -> {
                Material[] tm = {Material.WHITE_CONCRETE, Material.WHITE_CONCRETE, Material.WHITE_CONCRETE, Material.LIGHT_GRAY_CONCRETE,
                        Material.WHITE_STAINED_GLASS, Material.WHITE_STAINED_GLASS, Material.WHITE_STAINED_GLASS, Material.WHITE_STAINED_GLASS,
                        Material.WHITE_CONCRETE, Material.BLACK_CONCRETE, Material.BLACK_CONCRETE};
                for (Material m : tm) {
                    a.add(blk(m, m == Material.WHITE_CONCRETE));
                }
                for (int i = 0; i < 3; i++) {
                    b.add(blk(i == 1 ? Material.WHITE_CONCRETE : Material.WHITE_STAINED_GLASS, i == 1));
                }
                for (int i = 0; i < 10; i++) {
                    d.add(blk(i % 2 == 0 ? Material.WHITE_CONCRETE : Material.LIGHT_GRAY_CONCRETE, i % 2 == 0));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(0, 1), (float) rnd.nextDouble(-1, 1)).normalize());
                }
                for (int i = 0; i < 8; i++) {
                    c.add(blk(Material.WHITE_STAINED_GLASS, false));
                }
                flash = blk(Material.WHITE_CONCRETE, true);
            }
            case HU_KHONG -> {
                core = blk(Material.BLACK_CONCRETE, false);
                for (int i = 0; i < 3; i++) {
                    a.add(blk(i == 0 ? Material.BLACK_CONCRETE : Material.PURPLE_STAINED_GLASS, i > 0));
                }
                for (int i = 0; i < 14; i++) {
                    b.add(blk(i % 3 == 0 ? Material.MAGENTA_STAINED_GLASS : i % 3 == 1 ? Material.PURPLE_STAINED_GLASS : Material.OBSIDIAN, i % 3 == 0));
                    ph.add(rnd.nextDouble(Math.PI * 2));
                    v.add(new Vector3f((float) rnd.nextDouble(0.6, 1.0), (float) rnd.nextDouble(-0.6, 0.9), (float) rnd.nextDouble(0.7, 1.4)));
                }
                for (int i = 0; i < 8; i++) {
                    c.add(blk(Material.PURPLE_STAINED_GLASS, false));
                    d.add(blk(Material.RED_STAINED_GLASS, true));
                }
                flash = blk(Material.WHITE_CONCRETE, true);
            }
            case LONG_HON -> {
                for (int i = 0; i < 16; i++) {
                    a.add(blk(i < 4 ? (i == 0 ? Material.GOLD_BLOCK : Material.ORANGE_STAINED_GLASS) : i % 2 == 0 ? Material.GOLD_BLOCK : Material.YELLOW_STAINED_GLASS, i % 2 == 0));
                }
                for (int i = 0; i < 8; i++) {
                    c.add(blk(Material.YELLOW_STAINED_GLASS, false));
                }
                for (int i = 0; i < 8; i++) {
                    d.add(blk(i % 2 == 0 ? Material.GOLD_BLOCK : Material.YELLOW_CONCRETE, true));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(0.2, 1), (float) rnd.nextDouble(-1, 1)).normalize());
                }
                flash = blk(Material.YELLOW_CONCRETE, true);
            }
            case BANG_PHONG -> {
                for (int i = 0; i < 8; i++) {
                    a.add(blk(i % 2 == 0 ? Material.BLUE_ICE : Material.PACKED_ICE, i % 2 == 0));
                    ph.add(Math.PI * 2 * i / 8 + rnd.nextDouble(-0.15, 0.15));
                }
                for (int i = 0; i < 2; i++) {
                    b.add(blk(i == 0 ? Material.LIGHT_BLUE_STAINED_GLASS : Material.WHITE_STAINED_GLASS, false));
                }
                for (int i = 0; i < 12; i++) {
                    d.add(blk(i % 2 == 0 ? Material.ICE : Material.WHITE_CONCRETE, i % 2 == 0));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(0, 1), (float) rnd.nextDouble(-1, 1)).normalize());
                }
                for (int i = 0; i < 8; i++) {
                    c.add(blk(Material.LIGHT_BLUE_STAINED_GLASS, false));
                }
                flash = blk(Material.WHITE_CONCRETE, true);
            }
            case KIEM_VU -> {
                for (int i = 0; i < 14; i++) {
                    a.add(blk(i % 3 == 0 ? Material.DIAMOND_BLOCK : Material.IRON_BLOCK, i % 3 == 0));
                    ph.add(rnd.nextDouble(0, 0.35));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), 0f, (float) rnd.nextDouble(-1, 1)));
                }
                for (int i = 0; i < 10; i++) {
                    d.add(blk(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS : Material.WHITE_CONCRETE, i % 2 == 0));
                    c.add(blk(Material.WHITE_STAINED_GLASS, false));
                }
                flash = blk(Material.WHITE_CONCRETE, true);
            }
            case PHUONG_HOANG -> {
                for (int i = 0; i < 12; i++) {
                    a.add(blk(i % 3 == 0 ? Material.ORANGE_CONCRETE : i % 3 == 1 ? Material.RED_STAINED_GLASS : Material.YELLOW_STAINED_GLASS, i % 3 != 1));
                }
                for (int i = 0; i < 5; i++) {
                    b.add(blk(i < 2 ? Material.MAGMA_BLOCK : Material.ORANGE_STAINED_GLASS, true));
                }
                for (int i = 0; i < 10; i++) {
                    d.add(blk(i % 2 == 0 ? Material.GLOWSTONE : Material.ORANGE_CONCRETE, true));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(0.2, 1), (float) rnd.nextDouble(-1, 1)).normalize());
                }
                for (int i = 0; i < 8; i++) {
                    c.add(blk(Material.ORANGE_STAINED_GLASS, false));
                }
                flash = blk(Material.YELLOW_CONCRETE, true);
            }
            case TINH_VAN -> {
                for (int i = 0; i < 16; i++) {
                    b.add(blk(i % 2 == 0 ? Material.AMETHYST_BLOCK : Material.LIGHT_BLUE_CONCRETE, true));
                    ph.add(Math.PI * 2 * (i % 8) / 8);
                }
                for (int i = 0; i < 3; i++) {
                    a.add(blk(i == 0 ? Material.WHITE_CONCRETE : Material.PURPLE_STAINED_GLASS, i == 0));
                }
                for (int i = 0; i < 8; i++) {
                    c.add(blk(Material.PURPLE_STAINED_GLASS, false));
                }
                for (int i = 0; i < 10; i++) {
                    d.add(blk(i % 2 == 0 ? Material.AMETHYST_BLOCK : Material.WHITE_CONCRETE, true));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(-0.3, 1), (float) rnd.nextDouble(-1, 1)).normalize());
                }
                flash = blk(Material.WHITE_CONCRETE, true);
            }
            case AM_DAO -> {
                for (int i = 0; i < 6; i++) {
                    a.add(blk(Material.BLACK_CONCRETE, false));
                    b.add(blk(Material.PURPLE_STAINED_GLASS, true));
                }
                for (int i = 0; i < 10; i++) {
                    d.add(blk(i % 2 == 0 ? Material.OBSIDIAN : Material.MAGENTA_STAINED_GLASS, i % 2 == 1));
                    v.add(new Vector3f((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(0, 1), (float) rnd.nextDouble(-1, 1)).normalize());
                }
                for (int i = 0; i < 8; i++) {
                    c.add(blk(Material.BLACK_STAINED_GLASS, false));
                }
                flash = blk(Material.BLACK_CONCRETE, true);
            }
        }
    }

    // ------------------------------------------------------------------ hoat anh

    private void place() {
        double p = clamp01((double) age / life);
        switch (theme) {
            case THIEN_LOI -> placeLightning(p);
            case HUYET_NGUYET -> placeMoon(p);
            case BACH_HO -> placeTiger(p);
            case HU_KHONG -> placeVoid(p);
            case LONG_HON -> placeDragon(p);
            case BANG_PHONG -> placeIce(p);
            case KIEM_VU -> placeSwordRain(p);
            case PHUONG_HOANG -> placePhoenix(p);
            case TINH_VAN -> placeGalaxy(p);
            case AM_DAO -> placeShadow(p);
        }
    }

    private void burstShards(double p, double start, double reach, double grav, double size) {
        double q = clamp01((p - start) / (1 - start));
        double e = ease(q);
        for (int i = 0; i < d.size(); i++) {
            if (p < start) {
                d.get(i).size(0.001f);
                continue;
            }
            Vector3f dir = v.get(i % v.size());
            Vector3f c0 = center().add(new Vector3f(dir).mul((float) (reach * e)));
            c0.y -= (float) (grav * q * q);
            float s = (float) (size * (1 - q * 0.8)) * (float) scale;
            d.get(i).at(c0).size(s + 0.001f).rot(new Quaternionf().rotationXYZ(i + (float) (q * 6), i * 1.7f, 0f));
        }
    }

    private void flashAt(double p, double t0, double dur, double size) {
        double q = (p - t0) / dur;
        float s = q < 0 || q > 1 ? 0f : (float) (size * scale * Math.sin(q * Math.PI));
        flash.at(center()).size(s + 0.001f).rot(new Quaternionf().rotationXYZ((float) (p * 7), (float) (p * 5), 0f));
    }

    private void groundRing(List<Part> parts, double q, double radius, float w, boolean gap) {
        int cnt = parts.size();
        double e = ease(q);
        for (int i = 0; i < cnt; i++) {
            if (q <= 0) {
                parts.get(i).size(0.001f);
                continue;
            }
            double ang = Math.PI * 2 * i / cnt;
            Vector3f pos = new Vector3f((float) (Math.cos(ang) * radius * e), 0.12f, (float) (Math.sin(ang) * radius * e));
            float k = (float) ((1 - q) * w * scale) + 0.001f;
            parts.get(i).at(pos).size(k * 1.8f, k * 0.5f, k * 0.6f).rot(new Quaternionf().rotationY((float) -(ang + Math.PI / 2)));
        }
    }

    private void placeLightning(double p) {
        double on = p > 0.08 && p < 0.55 ? 1 : 0;
        boolean flick = ((age / Math.max(1, fx().interval())) % 3) != 0;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        int n1 = a.size();
        float top = (float) (h + 14);
        Vector3f prev = new Vector3f(0f, top, 0f);
        for (int i = 0; i < n1; i++) {
            float y = top * (1 - (i + 1f) / n1);
            float jx = i == n1 - 1 ? 0f : (float) (rnd.nextDouble(-1, 1) * 1.1);
            float jz = i == n1 - 1 ? 0f : (float) (rnd.nextDouble(-1, 1) * 1.1);
            Vector3f next = new Vector3f(jx, y, jz);
            if (on > 0 && flick) {
                line(a.get(i), prev, next, (float) (0.5 * scale));
                line(b.get(i), prev, next, (float) (0.16 * scale));
            } else {
                a.get(i).size(0.001f);
                b.get(i).size(0.001f);
            }
            prev = next;
        }
        for (int i = 0; i < 4; i++) {
            Part br = c.get(i);
            if (on > 0 && flick) {
                float y0 = top * (0.15f + 0.2f * i);
                Vector3f s0 = new Vector3f(0f, y0, 0f);
                Vector3f e0 = new Vector3f((float) (Math.cos(i * 1.9) * 3), y0 - 3f, (float) (Math.sin(i * 1.9) * 3));
                line(br, s0, e0, (float) (0.22 * scale));
            } else {
                br.size(0.001f);
            }
        }
        double q = clamp01((p - 0.12) / 0.6);
        List<Part> ringParts = new ArrayList<>(d.subList(0, Math.min(10, d.size())));
        groundRing(ringParts, q, 4.5 * scale, 0.5f, true);
        for (int i = 0; i < 8 && 4 + i < c.size(); i++) {
            Part cr = c.get(4 + i);
            if (q <= 0 || !flick) {
                cr.size(0.001f);
                continue;
            }
            Vector3f dir = v.get(i);
            Vector3f from = new Vector3f(0f, 0.1f, 0f);
            Vector3f to = new Vector3f(dir).mul((float) (ease(q * 1.6) * 4.0 * scale)).add(0f, 0.1f, 0f);
            line(cr, from, to, 0.07f);
        }
        flashAt(p, 0.12, 0.3, 2.2);
    }

    private void placeMoon(double p) {
        double fall = ease(p / 0.5);
        double fade = clamp01(1 - (p - 0.7) / 0.3);
        double rm = 3.2 * scale;
        Vector3f backDir = new Vector3f(n).negate();
        Vector3f cen = new Vector3f(backDir).mul((float) (3.5 * scale)).add(0f, (float) (h + 7 - 4.5 * fall), 0f);
        float side = (float) (rm * 1.86 * fade * ease(p / 0.25)) + 0.001f;
        Vector3f up = new Vector3f(0, 1, 0);
        for (int i = 0; i < a.size(); i++) {
            double ang = Math.PI / 6 * i + p * 0.3;
            Quaternionf q = Rot.basis(new Vector3f(r).mul((float) Math.cos(ang)).add(new Vector3f(up).mul((float) Math.sin(ang))), new Vector3f(n),
                    new Vector3f(up).mul((float) Math.cos(ang)).sub(new Vector3f(r).mul((float) Math.sin(ang))));
            a.get(i).at(cen).size(side, 0.03f, side).rot(q);
        }
        int cnt = b.size();
        for (int i = 0; i < cnt; i++) {
            double ang = Math.PI * 2 * i / cnt;
            Vector3f pos = new Vector3f(cen).add(new Vector3f(r).mul((float) (Math.cos(ang) * rm * fade)))
                    .add(new Vector3f(up).mul((float) (Math.sin(ang) * rm * fade)));
            float len = (float) (rm * 2 * Math.PI / cnt * 1.2 * fade) + 0.001f;
            Vector3f tang = new Vector3f(r).mul((float) -Math.sin(ang)).add(new Vector3f(up).mul((float) Math.cos(ang)));
            b.get(i).at(pos).size(len, 0.05f, 0.1f).rot(Rot.basis(tang, new Vector3f(n), new Vector3f(tang).cross(n)));
        }
        double q2 = clamp01((p - 0.45) / 0.2);
        double out = clamp01(1 - (p - 0.65) / 0.3);
        for (int i = 0; i < 2; i++) {
            float sgn = i == 0 ? 1f : -1f;
            Vector3f c0 = center();
            Vector3f d0 = new Vector3f(r).mul(sgn * 1.7f * (float) scale).add(new Vector3f(0f, 1.5f * (float) scale, 0f));
            Vector3f from = new Vector3f(c0).sub(d0);
            Vector3f to = new Vector3f(c0).add(d0);
            Vector3f cur = new Vector3f(from).lerp(to, (float) ease(q2));
            if (q2 <= 0 || out <= 0) {
                c.get(i).size(0.001f);
            } else {
                line(c.get(i), from, cur, (float) (0.12 * out * scale) + 0.001f);
            }
        }
        burstShards(p, 0.55, 3.2 * scale, 1.2, 0.2);
        flashAt(p, 0.45, 0.2, 1.8);
    }

    private void placeTiger(double p) {
        double run = clamp01(p / 0.4);
        double end = clamp01(1 - (p - 0.55) / 0.2);
        Vector3f start = new Vector3f(n).mul((float) (9 * scale)).add(0f, 3.2f, 0f);
        Vector3f target = new Vector3f(n).mul(0.9f).add(0f, (float) (h * 0.5), 0f);
        double e = ease(run);
        Vector3f pos = new Vector3f(start).lerp(target, (float) e);
        pos.y += (float) (Math.sin(run * Math.PI) * 2.0);
        Vector3f fwd = new Vector3f(target).sub(start);
        fwd.y -= (float) (Math.cos(run * Math.PI) * 1.4);
        fwd.normalize();
        Vector3f upv = new Vector3f(0, 1, 0);
        Vector3f side = new Vector3f(fwd).cross(upv).normalize();
        Vector3f up2 = new Vector3f(side).cross(fwd).normalize();
        Quaternionf q = Rot.basis(fwd, up2, new Vector3f(fwd).cross(up2));
        float sc = (float) (0.8 * scale * end) + 0.001f;
        float[][] off = {{0f, 0f, 0f}, {0.5f, 0.06f, 0f}, {0.95f, 0.22f, 0f}, {1.3f, 0.12f, 0f},
                {0.45f, -0.4f, -0.2f}, {0.45f, -0.4f, 0.2f}, {-0.4f, -0.4f, -0.2f}, {-0.4f, -0.4f, 0.2f}, {-0.75f, 0.08f, 0f},
                {0.0f, 0.3f, 0f}, {0.25f, 0.3f, 0f}};
        float[][] sz = {{1.2f, 0.55f, 0.5f}, {0.7f, 0.62f, 0.55f}, {0.5f, 0.45f, 0.45f}, {0.35f, 0.22f, 0.28f},
                {0.18f, 0.6f, 0.16f}, {0.18f, 0.6f, 0.16f}, {0.18f, 0.6f, 0.16f}, {0.18f, 0.6f, 0.16f}, {0.7f, 0.16f, 0.16f},
                {0.05f, 0.58f, 0.52f}, {0.05f, 0.62f, 0.56f}};
        Vector3f cside = new Vector3f(fwd).cross(up2);
        for (int i = 0; i < a.size() && i < off.length; i++) {
            float ox = off[i][0] * sc;
            float oy = off[i][1] * sc;
            float oz = off[i][2] * sc;
            if (i >= 4 && i <= 7) {
                ox += (float) (Math.sin(age * 1.2 + (i % 2) * Math.PI) * 0.3 * sc);
            }
            Vector3f cc = new Vector3f(pos).add(new Vector3f(fwd).mul(ox)).add(new Vector3f(up2).mul(oy)).add(new Vector3f(cside).mul(oz));
            a.get(i).at(cc).size(sz[i][0] * sc, sz[i][1] * sc, sz[i][2] * sc).rot(q);
        }
        double q3 = clamp01((p - 0.38) / 0.18);
        double out = clamp01(1 - (p - 0.6) / 0.35);
        for (int i = 0; i < 3; i++) {
            float off2 = (i - 1) * 0.55f * (float) scale;
            Vector3f c0 = center();
            Vector3f from = new Vector3f(c0).add(new Vector3f(r).mul(off2 - 0.9f * (float) scale)).add(0f, 1.6f * (float) scale, 0f);
            Vector3f to = new Vector3f(c0).add(new Vector3f(r).mul(off2 + 0.9f * (float) scale)).add(0f, -1.6f * (float) scale, 0f);
            Vector3f cur = new Vector3f(from).lerp(to, (float) ease(q3));
            if (q3 <= 0 || out <= 0) {
                b.get(i).size(0.001f);
            } else {
                line(b.get(i), from, cur, (float) (0.14 * out * scale) + 0.001f);
            }
        }
        burstShards(p, 0.4, 3.0 * scale, 0.8, 0.2);
        groundRing(c, clamp01((p - 0.4) / 0.5), 3.4 * scale, 0.35f, false);
        flashAt(p, 0.4, 0.2, 1.6);
    }

    private void placeVoid(double p) {
        double grow = ease(p / 0.3);
        double implode = clamp01((p - 0.62) / 0.12);
        double sz = (1.5 * grow * (1 - implode) + 0.02) * scale;
        Vector3f cen = new Vector3f(0f, (float) (h * 0.6), 0f);
        core.at(cen).size((float) (sz * 1.1)).rot(new Quaternionf().rotationXYZ((float) (age * 0.3), (float) (age * 0.4), 0f));
        for (int i = 0; i < a.size(); i++) {
            double s2 = sz * (1.0 + 0.5 * i);
            a.get(i).at(cen).size((float) (i == 0 ? sz * 0.9 : s2)).rot(new Quaternionf().rotationXYZ((float) (age * (0.2 + i * 0.15)), (float) (age * 0.3), (float) (i)));
        }
        double pull = clamp01(p / 0.65);
        for (int i = 0; i < b.size(); i++) {
            Vector3f sp = v.get(i);
            double rad = (1 - ease(pull)) * 4.5 * sp.x * scale + 0.15;
            double ang = ph.get(i) + p * 20 * sp.z;
            Vector3f pos = new Vector3f(cen).add((float) (Math.cos(ang) * rad), (float) (sp.y * rad * 0.8), (float) (Math.sin(ang) * rad));
            float s3 = (float) (0.16 * scale * (p < 0.68 ? 1 : clamp01(1 - (p - 0.68) / 0.06)));
            b.get(i).at(pos).size(s3 + 0.001f).rot(new Quaternionf().rotationXYZ((float) ang, (float) (ang * 0.5), 0f));
        }
        double q = clamp01((p - 0.68) / 0.32);
        groundRing(c, q, 6.0 * scale, 0.45f, false);
        groundRing(d, clamp01((p - 0.72) / 0.28), 9.0 * scale, 0.35f, false);
        flashAt(p, 0.66, 0.2, 3.2);
    }

    private void placeDragon(double p) {
        double rise = clamp01(p / 0.55);
        double launch = clamp01((p - 0.55) / 0.3);
        int n1 = a.size();
        for (int i = 0; i < n1; i++) {
            double u = rise * 1.0 - i * 0.045;
            double sz = (i < 4 ? 0.5 - i * 0.02 : 0.42 - 0.18 * i / n1) * scale;
            if (u < 0) {
                a.get(i).size(0.001f);
                continue;
            }
            double ang = u * Math.PI * 4.2;
            double rad = (1.7 - 0.35 * launch) * scale;
            double y = u * (h + 2.5) + launch * launch * 16 - i * 0.0;
            Vector3f pos = new Vector3f((float) (Math.cos(ang) * rad), (float) y, (float) (Math.sin(ang) * rad));
            Vector3f tan = new Vector3f((float) -Math.sin(ang), 0.35f + (float) (launch * 3), (float) Math.cos(ang)).normalize();
            double fade = 1 - launch * 0.85 * ((double) (i + 1) / n1);
            a.get(i).at(pos).size((float) (sz * 1.5 * fade) + 0.001f, (float) (sz * fade) + 0.001f, (float) (sz * fade) + 0.001f).rot(along(tan).rotateY(1.5708f));
        }
        for (int i = 0; i < c.size(); i++) {
            double ang = Math.PI * 2 * i / c.size() + p * 2;
            double q = ease((p - 0.1) / 0.5);
            double fade = clamp01(1 - (p - 0.65) / 0.25);
            Vector3f pos = new Vector3f((float) (Math.cos(ang) * 2.8 * q * scale), (float) (0.2 + 2.2 * q * (i % 3) / 2.0), (float) (Math.sin(ang) * 2.8 * q * scale));
            float s = (float) (0.5 * fade * scale) + 0.001f;
            c.get(i).at(pos).size(s, s * 0.4f, s * 0.7f).rot(new Quaternionf().rotationY((float) -ang));
        }
        burstShards(p, 0.58, 4.0 * scale, 0, 0.22);
        flashAt(p, 0.55, 0.22, 2.0);
    }

    private void placeIce(double p) {
        double grow = ease(p / 0.3);
        double shatter = clamp01((p - 0.5) / 0.1);
        for (int i = 0; i < a.size(); i++) {
            double ang = ph.get(i);
            double rad = (1.1 + 0.2 * (i % 2)) * scale;
            double len = (h * (0.9 + 0.35 * (i % 3) / 2.0) + 0.6) * grow * (1 - shatter);
            Vector3f base = new Vector3f((float) (Math.cos(ang) * rad), 0f, (float) (Math.sin(ang) * rad));
            Vector3f tip = new Vector3f((float) (Math.cos(ang) * rad * 0.35), (float) len, (float) (Math.sin(ang) * rad * 0.35));
            if (len <= 0.01) {
                a.get(i).size(0.001f);
            } else {
                line(a.get(i), base, tip, (float) (0.32 * (1 - shatter * 0.5) * scale));
            }
        }
        float disc = (float) (3.6 * scale * ease(p / 0.25) * (1 - clamp01((p - 0.7) / 0.3))) + 0.001f;
        for (int i = 0; i < b.size(); i++) {
            b.get(i).at(0f, 0.04f + 0.02f * i, 0f).size(disc, 0.04f, disc).rot(new Quaternionf().rotationY((float) (i * 0.5 + p)));
        }
        burstShards(p, 0.5, 4.2 * scale, 1.4, 0.24);
        groundRing(c, clamp01((p - 0.5) / 0.4), 5.0 * scale, 0.4f, false);
        flashAt(p, 0.5, 0.2, 2.2);
    }

    private void placeSwordRain(double p) {
        for (int i = 0; i < a.size(); i++) {
            double start = ph.get(i);
            double q = clamp01((p - start) / 0.3);
            double out = clamp01(1 - (p - 0.75) / 0.25);
            Vector3f sp = v.get(i);
            Vector3f at = new Vector3f(sp.x * 2.2f * (float) scale, 0f, sp.z * 2.2f * (float) scale);
            if (i == 0) {
                at.set(0f, 0f, 0f);
            }
            if (q <= 0 || out <= 0) {
                a.get(i).size(0.001f);
                continue;
            }
            float y = (float) (14 * (1 - q * q * q)) + 0.8f;
            Vector3f from = new Vector3f(at).add(0f, y + 1.4f, 0f);
            Vector3f to = new Vector3f(at).add(0f, y - 1.4f, 0f);
            line(a.get(i), from, to, (float) (0.22 * out * scale) + 0.001f);
        }
        groundRing(c, clamp01((p - 0.3) / 0.5), 4.0 * scale, 0.3f, false);
        burstShards(p, 0.35, 3.0 * scale, 0.9, 0.2);
        flashAt(p, 0.3, 0.2, 1.8);
    }

    private void placePhoenix(double p) {
        double rise = ease(p / 0.45);
        double out = clamp01(1 - (p - 0.65) / 0.3);
        double flap = Math.sin(p * Math.PI * 6) * 0.35;
        Vector3f cen = new Vector3f(0f, (float) (0.5 + rise * (h + 1.5)), 0f);
        for (int i = 0; i < a.size(); i++) {
            int wing = i < 6 ? 1 : -1;
            int k = i % 6;
            double ang = 0.35 + k * 0.28 + flap * wing;
            float len = (float) ((1.2 + k * 0.45) * scale * out * rise);
            Vector3f dir = new Vector3f(r).mul(wing * (float) Math.cos(ang)).add(0f, (float) Math.sin(ang) + 0.2f, 0f).add(new Vector3f(n).mul(-0.3f));
            Vector3f tip = new Vector3f(cen).add(new Vector3f(dir).mul(len));
            line(a.get(i), cen, tip, (float) (0.2 * scale) + 0.001f);
        }
        for (int i = 0; i < b.size(); i++) {
            Vector3f pos = new Vector3f(cen).add(new Vector3f(n).mul(-0.5f * i * (float) scale)).add(0f, -0.35f * i * (float) scale, 0f);
            float s2 = (float) ((i < 2 ? 0.5 : 0.3) * out * scale) + 0.001f;
            b.get(i).at(pos).size(s2).rot(new Quaternionf().rotationXYZ((float) (age * 0.4 + i), (float) i, 0f));
        }
        groundRing(c, clamp01((p - 0.1) / 0.5), 3.6 * scale, 0.4f, false);
        burstShards(p, 0.6, 4.0 * scale, -1.0, 0.22);
        flashAt(p, 0.55, 0.2, 2.0);
    }

    private void placeGalaxy(double p) {
        double pull = ease(p / 0.6);
        Vector3f cen = new Vector3f(0f, (float) (h * 0.5), 0f);
        for (int i = 0; i < b.size(); i++) {
            boolean outer = i >= 8;
            double rad = ((outer ? 4.0 : 2.4) * (1 - pull) + 0.1) * scale;
            double ang = ph.get(i) + p * (outer ? -9 : 11);
            Vector3f pos = new Vector3f(cen).add((float) (Math.cos(ang) * rad), (float) (Math.sin(ang * 0.7 + i) * 0.5 * rad * 0.4), (float) (Math.sin(ang) * rad));
            float s2 = (float) (0.2 * scale * (p < 0.62 ? 1 : clamp01(1 - (p - 0.62) / 0.05))) + 0.001f;
            b.get(i).at(pos).size(s2).rot(new Quaternionf().rotationXYZ((float) ang, (float) (ang * 0.6), 0f));
        }
        double beam = clamp01((p - 0.62) / 0.1) * clamp01(1 - (p - 0.82) / 0.18);
        for (int i = 0; i < a.size(); i++) {
            float w = (float) ((i == 0 ? 0.4 : 0.9 + 0.3 * i) * beam * scale) + 0.001f;
            a.get(i).at(0f, 12f, 0f).size(w, 26f, w).rot(new Quaternionf().rotationY((float) (age * (0.3 + i * 0.1))));
        }
        groundRing(c, clamp01((p - 0.62) / 0.38), 6.0 * scale, 0.4f, false);
        burstShards(p, 0.62, 4.5 * scale, 0.6, 0.22);
        flashAt(p, 0.6, 0.2, 2.8);
    }

    private void placeShadow(double p) {
        for (int i = 0; i < a.size(); i++) {
            double start = 0.05 + i * 0.07;
            double q = clamp01((p - start) / 0.18);
            double out = clamp01(1 - (p - start - 0.2) / 0.3);
            double ang = i * Math.PI / 3 + 0.4;
            Vector3f dir = new Vector3f(r).mul((float) Math.cos(ang)).add(0f, (float) Math.sin(ang) * 0.9f, 0f).add(new Vector3f(n).mul((float) Math.sin(ang * 2) * 0.4f));
            Vector3f c0 = center();
            Vector3f from = new Vector3f(c0).sub(new Vector3f(dir).mul(2.6f * (float) scale));
            Vector3f to = new Vector3f(c0).add(new Vector3f(dir).mul(2.6f * (float) scale));
            Vector3f cur = new Vector3f(from).lerp(to, (float) ease(q));
            if (q <= 0 || out <= 0) {
                a.get(i).size(0.001f);
                b.get(i).size(0.001f);
            } else {
                line(a.get(i), from, cur, (float) (0.2 * out * scale) + 0.001f);
                line(b.get(i), from, cur, (float) (0.08 * out * scale) + 0.001f);
            }
        }
        groundRing(c, clamp01((p - 0.5) / 0.5), 4.5 * scale, 0.4f, false);
        burstShards(p, 0.55, 3.4 * scale, 1.0, 0.22);
        flashAt(p, 0.5, 0.2, 2.0);
    }

    @Override
    protected void tick(int dt) {
        place();
        model.flush(dt);
        if (age >= life) {
            finish();
        }
    }

    @Override
    protected void onStop() {
        model.remove();
    }
}
