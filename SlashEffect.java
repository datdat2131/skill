package com.astrax.skillweapon.vfx;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Part;
import com.astrax.skillweapon.effect.Rot;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Duong chem 3D ghep tu Display Entity. Duong cong nam trong mot mat phang xac dinh boi huong nhin va goc vung,
 * quet ra theo thoi gian (dau chem di truoc, duoi thu nho dan roi tu bien mat). Tam duong cong bam theo nguoi choi.
 */
public final class SlashEffect extends ActiveEffect {

    /** Thong so mot vet chem. */
    public record Spec(Vector forward, double roll, boolean reverse, SlashStyle style, VfxElement palette, String motif,
                       VfxQuality quality, int cap, double radius, double distance, double tilt, double scale,
                       double density, int delay, int combo) {
    }

    private enum Kind { STAR, DUST, EMBER, SHARD, BOLT, STREAK, ROCK, ORBIT, PANE, CRACK, RAY, HALO, SWIRL }

    private static final class Layer {
        final List<Part> parts = new ArrayList<>();
        double rad;
        double maxW;
        double thick;
        double delay;
        double hold = 3;
        double fade = 7;
        double taper = 0.7;
        double jag;
        double lenMul = 1.3;
    }

    private static final class Mote {
        Part part;
        Kind kind;
        double t0;
        double rad;
        double size;
        double phase;
        double speed;
        double sign = 1;
        double len;
        double delay;
        double ang;
        final Vector3f drift = new Vector3f();
    }

    private final Spec spec;
    private final List<Model> models = new ArrayList<>();
    private final List<Layer> layers = new ArrayList<>();
    private final List<Mote> motes = new ArrayList<>();
    private final List<Part> moon = new ArrayList<>();
    private final List<Part> moonRing = new ArrayList<>();
    private final List<Part> dragon = new ArrayList<>();
    private final List<Part> ghosts = new ArrayList<>();
    private Part sprite;
    private final Vector3f g = new Vector3f();
    private final Vector3f s = new Vector3f();
    private final Vector3f m = new Vector3f();
    private final double radius;
    private final double half;
    private final boolean reverse;
    private final Vector offset;
    private final int sweep;
    private final int life;
    private int made;

    public SlashEffect(AstraxSkillWeapon plugin, LivingEntity owner, Spec spec) {
        super(plugin, owner);
        this.spec = spec;
        this.radius = spec.radius() * spec.scale() * (spec.style() == SlashStyle.DIVINE_IMPACT ? 1.15 : 1.0);
        this.reverse = spec.reverse();
        this.half = Math.toRadians(switch (spec.style()) {
            case CROSS -> 62;
            case DIVINE_IMPACT -> 66;
            case HUYET_NGUYET_TRAM, BACH_HO_NGUYET_TRAM, THIEN_KHUNG_NGUYET_TRAM, HUYET_NHAT_THIEN_TRAM, BANG_TINH_PHA_NGUYET -> 88;
            case ASTRA_NGUYEN_SO_TRAM -> 84;
            case KHONG_GIAN_LIET_TRAM -> 74;
            default -> 78;
        });
        this.sweep = switch (spec.style()) {
            case DIVINE_IMPACT -> 6;
            case LONG_HON_KIEM_ANH -> 9;
            case BACH_HO_NGUYET_TRAM -> 8;
            case HON_MANG_DIET_TRAM -> 7;
            case THIEN_LOI_PHA_KHONG -> 4;
            case ASTRA_NGUYEN_SO_TRAM -> 8;
            case HUYET_NGUYET_TRAM, THIEN_HA_TRAM, THIEN_KHUNG_NGUYET_TRAM, PHUONG_HOANG_LIET_TRAM, HUYET_NHAT_THIEN_TRAM,
                 BANG_TINH_PHA_NGUYET -> 6;
            case HU_KHONG_DOAN_GIOI, LOI_LONG_THIEN_TRAM -> 5;
            case KHONG_GIAN_LIET_TRAM -> 5;
            default -> 4;
        };
        this.life = spec.delay() + sweep + 3 + 8 + (spec.style() == SlashStyle.LONG_HON_KIEM_ANH
                || spec.style() == SlashStyle.HUYET_NGUYET_TRAM || spec.style() == SlashStyle.BACH_HO_NGUYET_TRAM ? 8
                : spec.style() == SlashStyle.HON_MANG_DIET_TRAM || spec.style() == SlashStyle.ASTRA_NGUYEN_SO_TRAM ? 14
                : spec.style() == SlashStyle.HUYET_NHAT_THIEN_TRAM || spec.style() == SlashStyle.HU_KHONG_DOAN_GIOI
                || spec.style() == SlashStyle.THIEN_KHUNG_NGUYET_TRAM ? 10 : 3);

        Vector f = spec.forward().clone().normalize();
        Vector r = f.clone().crossProduct(new Vector(0, 1, 0));
        if (r.lengthSquared() < 1.0E-4) {
            r = new Vector(1, 0, 0);
        }
        r.normalize();
        Vector u = r.clone().crossProduct(f).normalize();
        Vector sv = r.clone().multiply(Math.cos(spec.roll())).add(u.clone().multiply(Math.sin(spec.roll()))).normalize();
        Vector nv = f.clone().crossProduct(sv).normalize();
        double k = Math.toRadians(spec.tilt());
        Vector gv = f.clone().multiply(Math.cos(k)).subtract(nv.clone().multiply(Math.sin(k))).normalize();
        g.set((float) gv.getX(), (float) gv.getY(), (float) gv.getZ());
        s.set((float) sv.getX(), (float) sv.getY(), (float) sv.getZ());
        m.set(g).cross(s).normalize();

        // C = tam duong tron; diem giua cung nam o (mat + forward * distance)
        Location eye = owner.getEyeLocation();
        Vector mid = eye.toVector().add(f.clone().multiply(spec.distance()));
        Vector c = mid.clone().subtract(new Vector(g.x, g.y, g.z).multiply(radius));
        this.offset = c.clone().subtract(owner.getLocation().toVector());
        build();
        update();
        flushAll(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    // ------------------------------------------------------------------ tao khoi

    private Part part(Material mat, Color glow) {
        if (made >= spec.cap()) {
            return null;
        }
        Model cur = models.isEmpty() ? null : models.get(models.size() - 1);
        if (cur == null || cur.size() >= plugin.effects().maxPerEffect()) {
            cur = new Model(plugin, owner.getLocation().toVector().add(offset).toLocation(world));
            models.add(cur);
        }
        made++;
        Part p = cur.block(mat);
        if (glow != null) {
            p.glow(glow);
        }
        p.size(0.001f);
        return p;
    }

    private Layer layer(int n, Material mat, Color glow, double rad, double maxW, double thick, double delay) {
        Layer l = new Layer();
        l.rad = rad;
        l.maxW = maxW * spec.scale();
        l.thick = thick;
        l.delay = delay + spec.delay();
        for (int i = 0; i < n; i++) {
            Part p = part(mat, glow);
            if (p == null) {
                break;
            }
            l.parts.add(p);
        }
        layers.add(l);
        return l;
    }

    private Mote mote(Kind kind, Material mat, Color glow, double t0, double rad, double size) {
        Part p = part(mat, glow);
        if (p == null) {
            return null;
        }
        Mote mt = new Mote();
        mt.part = p;
        mt.kind = kind;
        mt.t0 = t0;
        mt.rad = rad;
        mt.size = size;
        mt.phase = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        mt.delay = spec.delay();
        motes.add(mt);
        return mt;
    }

    private int segs() {
        return Math.max(5, (int) Math.round(spec.quality().segments() * spec.density()));
    }

    private int extras() {
        return (int) Math.round(spec.quality().extras() * spec.density());
    }

    private void build() {
        VfxElement pal = spec.palette();
        Color glow = pal.glow();
        Color acc = pal.accent();
        Material mainMat = pal.block(0);
        Material coreMat = pal.block(1);
        Material edgeMat = pal.block(2);
        Material dustMat = pal.block(3);
        VfxQuality q = spec.quality();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        String model = pal.itemModel();
        boolean texture = model != null && !model.isBlank();
        if (texture) {
            buildSprite(model);
        }

        switch (spec.style()) {
            case CRESCENT, ELEMENTAL -> {
                layer(segs(), mainMat, glow, 0, 0.78, 0.06, 0);
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.04, 0.2, 0.09, 0.5);
                }
            }
            case CROSS -> {
                layer(segs(), mainMat, glow, 0, 0.6, 0.06, 0);
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.03, 0.16, 0.09, 0.5);
                }
            }
            case PHANTOM_ARC -> {
                layer(segs(), mainMat, glow, 0, 0.7, 0.06, 0);
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.03, 0.18, 0.09, 0.5);
                }
                if (q.ordinal() >= 1) {
                    layer(Math.max(5, segs() * 2 / 3), mainMat, glow, -0.35, 0.45, 0.04, 2.0).fade = 6;
                }
                if (q.ordinal() >= 2) {
                    layer(Math.max(5, segs() / 2), edgeMat, glow, -0.7, 0.3, 0.03, 4.0).fade = 5;
                }
            }
            case DIVINE_IMPACT -> {
                layer(segs(), mainMat, glow, 0, 0.95, 0.07, 0);
                layer(segs(), coreMat, acc, -0.05, 0.28, 0.1, 0.5);
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep - 1);
            }
            case THIEN_HA_TRAM -> {
                layer(segs(), mainMat, glow, 0, 0.9, 0.06, 0);
                if (q.core()) {
                    layer(segs(), edgeMat, glow, -0.15, 0.5, 0.05, 0.3);
                    layer(segs(), coreMat, acc, -0.04, 0.14, 0.08, 0.6);
                }
                int stars = extras();
                for (int i = 0; i < stars; i++) {
                    Mote mt = mote(Kind.STAR, i % 3 == 0 ? coreMat : dustMat, i % 2 == 0 ? acc : glow,
                            r.nextDouble(0.05, 0.85), -r.nextDouble(0.02, 0.5), r.nextDouble(0.09, 0.17));
                    if (mt != null) {
                        mt.speed = r.nextDouble(0.012, 0.03);
                    }
                }
                int dust = extras();
                for (int i = 0; i < dust; i++) {
                    Mote mt = mote(Kind.DUST, mainMat, glow, r.nextDouble(0.0, 0.95), -r.nextDouble(0.0, 0.7), r.nextDouble(0.04, 0.08));
                    if (mt != null) {
                        mt.drift.set((float) r.nextDouble(-0.015, 0.015), (float) r.nextDouble(-0.006, 0.02), (float) r.nextDouble(-0.015, 0.015));
                    }
                }
            }
            case HUYET_NGUYET_TRAM -> {
                layer(segs(), mainMat, glow, 0, 1.25, 0.07, 0).taper = 0.9;
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.02, 0.17, 0.1, 0.6);
                    layer(Math.max(5, segs() * 2 / 3), edgeMat, glow, -0.5, 0.4, 0.04, 1.5).fade = 8;
                }
                buildMoon(mainMat, edgeMat, glow, true);
                int d = extras() / 2;
                for (int i = 0; i < d; i++) {
                    Mote mt = mote(Kind.EMBER, coreMat, acc, r.nextDouble(0.1, 0.9), -r.nextDouble(0, 0.8), r.nextDouble(0.05, 0.1));
                    if (mt != null) {
                        mt.drift.set(0f, 0.045f, 0f);
                    }
                }
            }
            case KHONG_GIAN_LIET_TRAM -> {
                layer(segs(), edgeMat, glow, 0, 0.5, 0.05, 0);
                layer(segs(), coreMat, acc, -0.02, 0.12, 0.07, 0.4);
                int panes = Math.max(3, extras());
                for (int i = 0; i < panes; i++) {
                    Mote mt = mote(Kind.PANE, i % 3 == 0 ? edgeMat : mainMat, i % 2 == 0 ? glow : acc, r.nextDouble(0.05, 0.95),
                            r.nextDouble(-0.5, 0.3), r.nextDouble(0.35, 0.8));
                    if (mt != null) {
                        mt.sign = r.nextBoolean() ? 1 : -1;
                        mt.ang = r.nextDouble(Math.PI);
                        mt.speed = r.nextDouble(0.03, 0.09);
                    }
                }
                int cracks = Math.max(2, extras() * 2 / 3);
                for (int i = 0; i < cracks; i++) {
                    Mote mt = mote(Kind.CRACK, coreMat, acc, r.nextDouble(0.08, 0.92), -r.nextDouble(0, 0.2), 0.03);
                    if (mt != null) {
                        mt.ang = r.nextDouble(Math.PI * 2);
                        mt.len = r.nextDouble(0.9, 2.1);
                    }
                }
            }
            case LONG_HON_KIEM_ANH -> {
                layer(segs(), mainMat, glow, 0, 0.55, 0.05, 0);
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.03, 0.12, 0.08, 0.5);
                }
                buildDragon(coreMat, mainMat, edgeMat, glow, acc);
            }
            case THIEN_LOI_PHA_KHONG -> {
                layer(segs() + 4, mainMat, glow, 0, 0.28, 0.05, 0).jag = 0.28;
                if (q.core()) {
                    Layer core = layer(segs() + 4, coreMat, acc, -0.02, 0.1, 0.07, 0.3);
                    core.jag = 0.28;
                }
                if (q.ordinal() >= 2) {
                    Layer ghost = layer(segs(), edgeMat, glow, 0.1, 0.18, 0.04, 1.5);
                    ghost.jag = 0.5;
                    ghost.fade = 5;
                }
                int cracks = Math.max(3, extras() + 2);
                for (int i = 0; i < cracks; i++) {
                    Mote mt = mote(Kind.CRACK, i % 2 == 0 ? coreMat : mainMat, i % 2 == 0 ? acc : glow, r.nextDouble(0.04, 0.96),
                            -r.nextDouble(0, 0.15), 0.03);
                    if (mt != null) {
                        mt.ang = r.nextDouble(Math.PI * 2);
                        mt.len = r.nextDouble(0.7, 2.0);
                    }
                }
                int sparks = extras() / 2;
                for (int i = 0; i < sparks; i++) {
                    Mote mt = mote(Kind.BOLT, coreMat, acc, r.nextDouble(0.05, 0.95), -r.nextDouble(0, 0.4), 0.04);
                    if (mt != null) {
                        mt.ang = r.nextDouble(Math.PI * 2);
                        mt.len = r.nextDouble(0.4, 1.0);
                    }
                }
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep - 1);
            }
            case BACH_HO_NGUYET_TRAM -> {
                layer(Math.max(6, segs() * 3 / 4), mainMat, glow, 0, 1.15, 0.07, 0).taper = 0.9;
                if (q.core()) {
                    layer(Math.max(6, segs() * 3 / 4), coreMat, acc, -0.02, 0.15, 0.1, 0.6);
                }
                buildMoon(mainMat, coreMat, glow, false);
                buildTiger(coreMat, mainMat, edgeMat, dustMat, glow, acc);
            }
            case HON_MANG_DIET_TRAM -> {
                layer(segs(), edgeMat, glow, 0, 0.55, 0.06, 0);
                layer(segs(), coreMat, acc, -0.03, 0.2, 0.09, 0.4);
                if (q.ordinal() >= 1) {
                    Layer big = layer(Math.max(6, segs()), mainMat, acc, 0.5, 2.1, 0.12, sweep + 3.0);
                    big.taper = 0.8;
                    big.hold = 4;
                    big.fade = 7;
                    big.lenMul = 1.45;
                }
                if (q.ordinal() >= 2) {
                    Layer flash = layer(Math.max(6, segs() * 2 / 3), edgeMat, acc, 1.0, 0.7, 0.07, sweep + 3.5);
                    flash.fade = 6;
                }
                int sw = Math.max(4, extras() + extras() / 2);
                for (int i = 0; i < sw; i++) {
                    Mote mt = mote(Kind.SWIRL, i % 2 == 0 ? edgeMat : mainMat, i % 2 == 0 ? acc : glow, r.nextDouble(0.03, 0.9),
                            -r.nextDouble(0, 0.3), r.nextDouble(0.07, 0.14));
                    if (mt != null) {
                        mt.speed = r.nextDouble(0.55, 0.95) * (r.nextBoolean() ? 1 : -1);
                        mt.len = r.nextDouble(0.35, 0.8);
                    }
                }
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep + 3);
            }
            case THIEN_KHUNG_NGUYET_TRAM -> {
                layer(segs(), mainMat, glow, 0, 1.15, 0.06, 0).taper = 0.85;
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.03, 0.15, 0.09, 0.5);
                    layer(Math.max(5, segs() * 2 / 3), edgeMat, glow, -0.45, 0.4, 0.04, 1.5).fade = 8;
                }
                buildMoon(mainMat, edgeMat, glow, true);
                for (int i = 0; i < extras(); i++) {
                    Mote mt = mote(Kind.STAR, i % 3 == 0 ? coreMat : dustMat, i % 2 == 0 ? acc : glow, r.nextDouble(0.05, 0.9),
                            -r.nextDouble(0.02, 0.6), r.nextDouble(0.08, 0.16));
                    if (mt != null) {
                        mt.speed = r.nextDouble(0.012, 0.03);
                    }
                }
            }
            case PHUONG_HOANG_LIET_TRAM -> {
                layer(segs(), mainMat, glow, 0, 1.0, 0.07, 0).taper = 0.9;
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.03, 0.18, 0.1, 0.5);
                }
                if (q.ordinal() >= 1) {
                    layer(Math.max(5, segs() * 3 / 4), edgeMat, glow, 0.55, 0.7, 0.05, 1.5).fade = 8;
                    layer(Math.max(5, segs() * 3 / 4), edgeMat, acc, -0.55, 0.7, 0.05, 2.5).fade = 8;
                }
                for (int i = 0; i < extras() + 2; i++) {
                    Mote mt = mote(Kind.EMBER, i % 2 == 0 ? coreMat : dustMat, i % 2 == 0 ? acc : glow, r.nextDouble(0.05, 0.95),
                            -r.nextDouble(0, 0.8), r.nextDouble(0.06, 0.13));
                    if (mt != null) {
                        mt.drift.set(0f, 0.05f, 0f);
                    }
                }
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep);
            }
            case HU_KHONG_DOAN_GIOI -> {
                layer(segs(), edgeMat, glow, 0, 0.55, 0.05, 0);
                layer(segs(), coreMat, acc, -0.02, 0.14, 0.07, 0.3);
                Layer rift = layer(segs(), mainMat, acc, 0.0, 0.2, 0.05, 1.0);
                rift.hold = 10;
                rift.fade = 10;
                rift.lenMul = 1.5;
                for (int i = 0; i < Math.max(3, extras() / 2); i++) {
                    Mote mt = mote(Kind.PANE, i % 3 == 0 ? edgeMat : mainMat, i % 2 == 0 ? glow : acc, r.nextDouble(0.05, 0.95),
                            r.nextDouble(-0.5, 0.3), r.nextDouble(0.35, 0.8));
                    if (mt != null) {
                        mt.sign = r.nextBoolean() ? 1 : -1;
                        mt.ang = r.nextDouble(Math.PI);
                        mt.speed = r.nextDouble(0.03, 0.09);
                    }
                }
                for (int i = 0; i < Math.max(3, extras() * 2 / 3); i++) {
                    Mote mt = mote(Kind.CRACK, coreMat, acc, r.nextDouble(0.08, 0.92), -r.nextDouble(0, 0.2), 0.035);
                    if (mt != null) {
                        mt.ang = r.nextDouble(Math.PI * 2);
                        mt.len = r.nextDouble(1.3, 2.8);
                    }
                }
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep + 4);
            }
            case LOI_LONG_THIEN_TRAM -> {
                layer(segs() + 4, mainMat, glow, 0, 0.3, 0.05, 0).jag = 0.25;
                if (q.core()) {
                    layer(segs() + 4, coreMat, acc, -0.02, 0.1, 0.07, 0.3).jag = 0.25;
                }
                for (int i = 0; i < Math.max(2, extras() / 2); i++) {
                    Mote mt = mote(Kind.BOLT, coreMat, acc, r.nextDouble(0.05, 0.95), -r.nextDouble(0, 0.4), 0.04);
                    if (mt != null) {
                        mt.ang = r.nextDouble(Math.PI * 2);
                        mt.len = r.nextDouble(0.4, 1.0);
                    }
                }
                buildDragon(coreMat, mainMat, edgeMat, glow, acc);
            }
            case BANG_TINH_PHA_NGUYET -> {
                layer(segs(), mainMat, glow, 0, 0.9, 0.06, 0).taper = 0.85;
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.03, 0.14, 0.08, 0.5);
                }
                buildMoon(mainMat, edgeMat, glow, true);
                for (int i = 0; i < extras() + 2; i++) {
                    Mote mt = mote(Kind.SHARD, i % 2 == 0 ? edgeMat : coreMat, i % 2 == 0 ? glow : acc, r.nextDouble(0.1, 0.9),
                            -r.nextDouble(0.0, 0.5), r.nextDouble(0.1, 0.2));
                    if (mt != null) {
                        mt.speed = r.nextDouble(0.01, 0.03);
                    }
                }
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep + 3);
            }
            case HUYET_NHAT_THIEN_TRAM -> {
                layer(segs(), mainMat, glow, 0, 1.2, 0.07, 0).taper = 0.9;
                if (q.core()) {
                    layer(segs(), coreMat, acc, -0.02, 0.17, 0.1, 0.6);
                }
                buildMoon(mainMat, edgeMat, glow, true);
                if (q.ordinal() >= 1) {
                    Layer big = layer(Math.max(6, segs()), edgeMat, acc, 0.4, 1.9, 0.1, sweep + 2.0);
                    big.taper = 0.8;
                    big.hold = 4;
                    big.fade = 7;
                    big.lenMul = 1.4;
                }
                for (int i = 0; i < extras() / 2 + 1; i++) {
                    Mote mt = mote(Kind.EMBER, coreMat, acc, r.nextDouble(0.1, 0.9), -r.nextDouble(0, 0.8), r.nextDouble(0.05, 0.1));
                    if (mt != null) {
                        mt.drift.set(0f, 0.045f, 0f);
                    }
                }
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep + 2);
            }
            case ASTRA_NGUYEN_SO_TRAM -> {
                layer(segs(), edgeMat, glow, 0, 0.8, 0.06, 0).taper = 0.85;
                layer(segs(), mainMat, acc, -0.03, 0.45, 0.07, 0.3);
                layer(segs(), coreMat, Color.WHITE, -0.06, 0.14, 0.09, 0.6);
                buildMoon(mainMat, edgeMat, glow, true);
                if (q.ordinal() >= 1) {
                    Layer big = layer(Math.max(6, segs()), dustMat, acc, 0.5, 2.1, 0.12, sweep + 3.0);
                    big.taper = 0.8;
                    big.hold = 4;
                    big.fade = 8;
                    big.lenMul = 1.45;
                }
                for (int i = 0; i < extras() + 3; i++) {
                    Mote mt = mote(Kind.STAR, i % 3 == 0 ? coreMat : dustMat, i % 2 == 0 ? acc : glow, r.nextDouble(0.04, 0.9),
                            -r.nextDouble(0.02, 0.6), r.nextDouble(0.08, 0.17));
                    if (mt != null) {
                        mt.speed = r.nextDouble(0.012, 0.03);
                    }
                }
                for (int i = 0; i < Math.max(3, extras() / 2); i++) {
                    Mote mt = mote(Kind.SWIRL, i % 2 == 0 ? edgeMat : mainMat, i % 2 == 0 ? acc : glow, r.nextDouble(0.03, 0.9),
                            -r.nextDouble(0, 0.3), r.nextDouble(0.07, 0.13));
                    if (mt != null) {
                        mt.speed = r.nextDouble(0.55, 0.95) * (r.nextBoolean() ? 1 : -1);
                        mt.len = r.nextDouble(0.35, 0.8);
                    }
                }
                buildBurst(glow, acc, coreMat, edgeMat, spec.delay() + sweep + 3);
            }
            default -> {
            }
        }
        // hoat anh rieng cua nguyen to (khong ap dung cho kieu co bang mau rieng)
        String motif = spec.motif();
        if (motif != null && !motif.isBlank() && !spec.style().fixedPalette()) {
            int n = extras() * (spec.style() == SlashStyle.ELEMENTAL ? 2 : 1) / 2;
            for (int i = 0; i < n; i++) {
                addMotif(motif, i, mainMat, coreMat, edgeMat, dustMat, glow, acc);
            }
        }
        if (q.ordinal() >= 2 && spec.combo() >= 3 && !spec.style().fixedPalette()) {
            layer(Math.max(5, segs() / 2), edgeMat, glow, 0.35, 0.3, 0.04, 1.5).fade = 6;
        }
    }

    private void addMotif(String motif, int i, Material mainMat, Material coreMat, Material edgeMat, Material dustMat,
                          Color glow, Color acc) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double t0 = r.nextDouble(0.05, 0.95);
        switch (motif) {
            case "EMBER" -> {
                Mote mt = mote(Kind.EMBER, i % 2 == 0 ? coreMat : dustMat, i % 2 == 0 ? acc : glow, t0, -r.nextDouble(0, 0.6), r.nextDouble(0.06, 0.12));
                if (mt != null) {
                    mt.drift.set((float) r.nextDouble(-0.01, 0.01), (float) r.nextDouble(0.035, 0.07), (float) r.nextDouble(-0.01, 0.01));
                }
            }
            case "SHARD" -> {
                Mote mt = mote(Kind.SHARD, coreMat, acc, t0, -r.nextDouble(0, 0.4), r.nextDouble(0.1, 0.2));
                if (mt != null) {
                    mt.sign = r.nextBoolean() ? 1 : -1;
                    mt.ang = r.nextDouble(Math.PI);
                }
            }
            case "BOLT" -> {
                Mote mt = mote(Kind.BOLT, coreMat, acc, t0, -r.nextDouble(0, 0.5), 0.04);
                if (mt != null) {
                    mt.ang = r.nextDouble(Math.PI * 2);
                    mt.len = r.nextDouble(0.6, 1.5);
                }
            }
            case "STREAK" -> {
                Mote mt = mote(Kind.STREAK, coreMat, acc, t0, r.nextDouble(-0.6, 0.5), 0.035);
                if (mt != null) {
                    mt.len = r.nextDouble(0.8, 1.8);
                    mt.speed = r.nextDouble(0.01, 0.025);
                }
            }
            case "ROCK" -> {
                Mote mt = mote(Kind.ROCK, i % 2 == 0 ? edgeMat : dustMat, glow, t0, -r.nextDouble(0, 0.5), r.nextDouble(0.1, 0.2));
                if (mt != null) {
                    mt.drift.set((float) r.nextDouble(-0.02, 0.02), 0f, (float) r.nextDouble(-0.02, 0.02));
                }
            }
            case "ORBIT" -> {
                Mote mt = mote(Kind.ORBIT, i % 2 == 0 ? edgeMat : coreMat, i % 2 == 0 ? glow : acc, t0, r.nextDouble(0.2, 1.0), r.nextDouble(0.07, 0.14));
                if (mt != null) {
                    mt.speed = r.nextDouble(0.25, 0.5);
                }
            }
            case "STAR" -> {
                Mote mt = mote(Kind.STAR, coreMat, acc, t0, -r.nextDouble(0, 0.5), r.nextDouble(0.1, 0.18));
                if (mt != null) {
                    mt.speed = r.nextDouble(0.01, 0.025);
                }
            }
            default -> {
            }
        }
    }

    private void buildSprite(String key) {
        try {
            ItemStack it = new ItemStack(Material.PAPER);
            ItemMeta meta = it.getItemMeta();
            org.bukkit.NamespacedKey nk = org.bukkit.NamespacedKey.fromString(key);
            if (nk != null) {
                meta.setItemModel(nk);
                it.setItemMeta(meta);
            }
            if (made < spec.cap()) {
                Model md = models.isEmpty() ? null : models.get(0);
                if (md == null) {
                    md = new Model(plugin, owner.getLocation().toVector().add(offset).toLocation(world));
                    models.add(md);
                }
                made++;
                sprite = md.item(it, org.bukkit.entity.ItemDisplay.ItemDisplayTransform.FIXED);
                sprite.size(0.001f);
            }
        } catch (Throwable t) {
            sprite = null;
        }
    }

    private void buildMoon(Material mainMat, Material edgeMat, Color glow, boolean withRing) {
        double rm = radius * 0.62;
        int squares = spec.quality().ordinal() >= 1 ? 3 : 2;
        for (int i = 0; i < squares; i++) {
            Part p = part(i == 0 ? edgeMat : mainMat, null);
            if (p != null) {
                moon.add(p);
            }
        }
        int ring = !withRing ? 0 : spec.quality().ordinal() >= 2 ? 14 : spec.quality().ordinal() == 1 ? 9 : 0;
        for (int i = 0; i < ring; i++) {
            Part p = part(mainMat, glow);
            if (p != null) {
                moonRing.add(p);
            }
        }
        if (rm < 0) {
            moon.clear();
        }
    }

    private void buildBurst(Color glow, Color acc, Material coreMat, Material edgeMat, int burstDelay) {
        VfxQuality q = spec.quality();
        int rays = q.ordinal() >= 2 ? 8 : q.ordinal() == 1 ? 6 : 0;
        for (int i = 0; i < rays; i++) {
            Mote mt = mote(Kind.RAY, i % 2 == 0 ? coreMat : edgeMat, i % 2 == 0 ? acc : glow, 1.0, 0, 0.06);
            if (mt != null) {
                mt.ang = Math.PI * 2 * i / rays;
                mt.len = 1.6 + (i % 2) * 0.8;
                mt.delay = burstDelay;
            }
        }
        int ring = q.ordinal() >= 2 ? 12 : q.ordinal() == 1 ? 8 : 0;
        for (int i = 0; i < ring; i++) {
            Mote mt = mote(Kind.HALO, edgeMat, glow, 1.0, 0, 0.14);
            if (mt != null) {
                mt.ang = Math.PI * 2 * i / ring;
                mt.delay = burstDelay;
            }
        }
    }

    private void buildTiger(Material white, Material glass, Material stripe, Material dark, Color glow, Color acc) {
        // than, nguc, dau, mom, 2 tai, 4 chan, 2 khuc duoi, 3 van
        Material[] mats = {white, white, white, glass, white, white, glass, glass, glass, glass, white, glass, stripe, stripe, stripe};
        int n = switch (spec.quality()) {
            case LOW -> 6;
            case MEDIUM -> 11;
            default -> mats.length;
        };
        for (int i = 0; i < n; i++) {
            Part p = part(mats[i], i < 3 ? acc : glow);
            if (p != null) {
                dragon.add(p);
            }
        }
        int gh = switch (spec.quality()) {
            case LOW -> 0;
            case MEDIUM -> 2;
            case HIGH -> 4;
            case ULTRA -> 7;
        };
        for (int i = 0; i < gh; i++) {
            Part p = part(glass, glow);
            if (p != null) {
                ghosts.add(p);
            }
        }
    }

    private void updateTiger() {
        double ti = age - spec.delay();
        double td = ti / (sweep * 1.1);
        double tc = clamp01(td);
        double endFade = clamp01((1.14 - td) / 0.14);
        double sc = 0.62 * endFade * spec.scale() + 0.001;
        Vector3f fwd = tangent(tc);
        Vector3f up = radial(tc);
        Vector3f side = new Vector3f(m).negate();
        double bob = Math.abs(Math.sin(ti * 0.9)) * 0.25 * sc;
        Vector3f base = pt(tc, 0.12).add(new Vector3f(up).mul((float) (0.3 * sc + bob)));
        Quaternionf q = Rot.basis(fwd, up, side);
        double stride = Math.sin(ti * 1.1) * 0.55;
        int n = dragon.size();
        // [0] than [1] nguc [2] dau [3] mom [4][5] tai [6..9] chan [10][11] duoi [12..14] van
        float[][] off = {
                {0f, 0f, 0f}, {0.5f, 0.06f, 0f}, {0.95f, 0.22f, 0f}, {1.3f, 0.12f, 0f}, {0.88f, 0.5f, -0.18f}, {0.88f, 0.5f, 0.18f},
                {0.45f, -0.4f, -0.2f}, {0.45f, -0.4f, 0.2f}, {-0.4f, -0.4f, -0.2f}, {-0.4f, -0.4f, 0.2f},
                {-0.75f, 0.08f, 0f}, {-1.05f, 0.25f, 0f}, {-0.1f, 0.3f, 0f}, {0.15f, 0.3f, 0f}, {-0.3f, 0.3f, 0f}};
        float[][] sz = {
                {1.2f, 0.55f, 0.5f}, {0.7f, 0.62f, 0.55f}, {0.5f, 0.45f, 0.45f}, {0.35f, 0.22f, 0.28f}, {0.12f, 0.2f, 0.1f}, {0.12f, 0.2f, 0.1f},
                {0.18f, 0.6f, 0.16f}, {0.18f, 0.6f, 0.16f}, {0.18f, 0.6f, 0.16f}, {0.18f, 0.6f, 0.16f},
                {0.6f, 0.16f, 0.16f}, {0.5f, 0.14f, 0.14f}, {0.05f, 0.58f, 0.52f}, {0.05f, 0.62f, 0.56f}, {0.05f, 0.58f, 0.52f}};
        for (int i = 0; i < n && i < off.length; i++) {
            float ox = off[i][0] * (float) sc;
            float oy = off[i][1] * (float) sc;
            float oz = off[i][2] * (float) sc;
            if (i >= 6 && i <= 9) {
                double ph = (i % 2 == 0 ? 1 : -1) * stride;
                ox += (float) (ph * 0.3 * sc);
                oy += (float) (Math.abs(ph) * 0.12 * sc);
            }
            if (i == 10 || i == 11) {
                oy += (float) (Math.sin(ti * 0.8 + i) * 0.12 * sc);
            }
            Vector3f c = new Vector3f(base).add(new Vector3f(fwd).mul(ox)).add(new Vector3f(up).mul(oy)).add(new Vector3f(side).mul(oz));
            dragon.get(i).at(c).size(sz[i][0] * (float) sc, sz[i][1] * (float) sc, sz[i][2] * (float) sc).rot(q);
        }
        int gn = ghosts.size();
        for (int i = 0; i < gn; i++) {
            double tk = (i + 0.6) / (gn + 0.3);
            Part p = ghosts.get(i);
            double grow = clamp01((td - tk) / 0.08);
            double ar = ti - tk * sweep * 1.1;
            double k = grow * clamp01(1 - (ar - 1) / 8.0);
            if (k <= 0.01) {
                p.size(0.001f);
                continue;
            }
            p.at(pt(tk, 0.35)).size((float) (1.5 * k * spec.scale()), (float) (0.55 * k), (float) (0.5 * k)).rot(frame(tk));
        }
    }

    private void buildDragon(Material coreMat, Material mainMat, Material edgeMat, Color glow, Color acc) {
        VfxQuality q = spec.quality();
        int body = switch (q) {
            case LOW -> 4;
            case MEDIUM -> 6;
            case HIGH -> 9;
            case ULTRA -> 13;
        };
        // dau: [0] so, [1] mom, [2][3] sung, [4][5] mat; than: con lai
        int headParts = q == VfxQuality.LOW ? 2 : 6;
        for (int i = 0; i < headParts; i++) {
            Material mat = i == 0 ? coreMat : i == 1 ? mainMat : i < 4 ? edgeMat : coreMat;
            Part p = part(mat, i < 4 ? acc : glow);
            if (p != null) {
                dragon.add(p);
            }
        }
        for (int i = 0; i < body; i++) {
            Part p = part(i % 2 == 0 ? coreMat : mainMat, i % 2 == 0 ? acc : glow);
            if (p != null) {
                dragon.add(p);
            }
        }
        int gh = switch (q) {
            case LOW -> 0;
            case MEDIUM -> 3;
            case HIGH -> 6;
            case ULTRA -> 10;
        };
        for (int i = 0; i < gh; i++) {
            Part p = part(mainMat, glow);
            if (p != null) {
                ghosts.add(p);
            }
        }
    }

    // ------------------------------------------------------------------ hinh hoc

    private double th(double t) {
        return reverse ? half - 2 * half * t : -half + 2 * half * t;
    }

    private Vector3f radial(double t) {
        double a = th(t);
        return new Vector3f(g).mul((float) Math.cos(a)).add(new Vector3f(s).mul((float) Math.sin(a)));
    }

    private Vector3f pt(double t, double rad) {
        return radial(t).mul((float) (radius + rad * spec.scale()));
    }

    private Vector3f tangent(double t) {
        double a = th(t);
        return new Vector3f(g).mul((float) -Math.sin(a)).add(new Vector3f(s).mul((float) Math.cos(a))).normalize();
    }

    private Quaternionf frame(double t) {
        return Rot.basis(tangent(t), new Vector3f(m), radial(t));
    }

    /** Khung cua mat phang vet chem xoay quanh phap tuyen m mot goc ang. */
    private Quaternionf planeQ(double ang) {
        Quaternionf base = Rot.basis(new Vector3f(s), new Vector3f(m), new Vector3f(g));
        return new Quaternionf().fromAxisAngleRad(new Vector3f(m), (float) ang).mul(base);
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }

    // ------------------------------------------------------------------ cap nhat

    private void update() {
        for (Layer l : layers) {
            updateLayer(l);
        }
        for (Mote mt : motes) {
            updateMote(mt);
        }
        if (!moon.isEmpty()) {
            updateMoon();
        }
        if (!dragon.isEmpty()) {
            if (spec.style() == SlashStyle.BACH_HO_NGUYET_TRAM) {
                updateTiger();
            } else {
                updateDragon();
            }
        }
        if (sprite != null) {
            updateSprite();
        }
    }

    private void updateSprite() {
        double ti = age - spec.delay();
        double k = clamp01(ti / sweep) * clamp01(1 - (ti - sweep - 3) / 8.0);
        Vector3f c = pt(0.5, -radius * 0.45);
        float size = (float) (radius * 2.0 * k) + 0.001f;
        sprite.at(c).size(size, size, 0.01f).rot(planeQ(0));
    }

    private void updateLayer(Layer l) {
        int n = l.parts.size();
        if (n == 0) {
            return;
        }
        double segLen = (radius + l.rad) * 2 * half / n * l.lenMul;
        double ti = age - l.delay;
        double head = ti / sweep * 1.12;
        for (int i = 0; i < n; i++) {
            Part p = l.parts.get(i);
            double tk = (i + 0.5) / n;
            double grow = clamp01((head - tk) / 0.14);
            double ar = ti - tk * sweep;
            double fd = clamp01(1 - (ar - l.hold) / l.fade);
            double k = grow * fd;
            if (k <= 0.002) {
                p.size(0.001f);
                continue;
            }
            double taper = Math.pow(Math.sin(Math.PI * tk), l.taper);
            double w = l.maxW * taper * k + 0.02;
            Vector3f pos = pt(tk, l.rad - w / 2 / spec.scale());
            if (l.jag > 0) {
                double ja = l.jag * k * Math.sin(tk * 41 + age * 2.3) * Math.cos(tk * 17 - age * 1.1);
                double jb = l.jag * 0.8 * k * Math.sin(tk * 29 - age * 1.9);
                pos.add(new Vector3f(radial(tk)).mul((float) ja)).add(new Vector3f(m).mul((float) jb));
            }
            p.at(pos).size((float) segLen, (float) (l.thick * k + 0.01), (float) w).rot(frame(tk));
        }
    }

    /** He so hien thi chung cua chi tiet phu: hien khi dau chem qua, mo dan o cuoi. */
    private double vis(Mote mt) {
        double ti = age - mt.delay;
        double head = (ti / sweep) * 1.12;
        double appear = clamp01((head - mt.t0) / 0.12);
        double endFade = clamp01(1 - (age - (spec.delay() + sweep + 2)) / 9.0);
        return appear * endFade;
    }

    private void updateMote(Mote mt) {
        Part p = mt.part;
        double v = vis(mt);
        if (v <= 0.01) {
            p.size(0.001f);
            return;
        }
        double ti = Math.max(0, age - mt.delay - mt.t0 * sweep);
        float sz = (float) (mt.size * v);
        switch (mt.kind) {
            case STAR -> {
                double tt = clamp01(mt.t0 + mt.speed * ti);
                Vector3f c = pt(tt, mt.rad).add(new Vector3f(m).mul((float) (0.12 * Math.sin(mt.phase + ti * 0.6))));
                double tw = 0.55 + 0.45 * Math.sin(mt.phase + ti * 1.4);
                float a = (float) (sz * tw);
                p.at(c).size(a).rot(new Quaternionf().rotationXYZ((float) (ti * 0.4), (float) (ti * 0.5 + mt.phase), 0f));
            }
            case DUST, EMBER -> {
                Vector3f c = pt(mt.t0, mt.rad).add(new Vector3f(mt.drift).mul((float) ti));
                c.add(new Vector3f(m).mul((float) (0.07 * Math.sin(mt.phase + ti * 0.5))));
                float a = (float) (sz * (1 - clamp01(ti / 16.0) * 0.5));
                p.at(c).size(a).rot(new Quaternionf().rotationXYZ((float) ti * 0.3f, (float) mt.phase, 0f));
            }
            case SHARD -> {
                Vector3f c = pt(mt.t0, mt.rad).add(new Vector3f(radial(mt.t0)).mul((float) (0.05 * ti)))
                        .add(new Vector3f(m).mul((float) (mt.sign * 0.04 * ti)));
                p.at(c).size((float) (sz * 0.45), (float) (sz * 2.2), (float) (sz * 0.45))
                        .rot(new Quaternionf().rotationAxis((float) (mt.ang + ti * 0.15), m.x, m.y, m.z).mul(frame(mt.t0)));
            }
            case BOLT -> {
                boolean on = ((int) (age / Math.max(1, fx().interval())) + (int) (mt.phase * 3)) % 3 != 0;
                if (!on) {
                    p.size(0.001f);
                    return;
                }
                Vector3f c = pt(mt.t0, mt.rad);
                p.at(c).size((float) (0.035 * v), (float) (0.035 * v), (float) (mt.len * v)).rot(planeQ(mt.ang + ti * 0.0));
            }
            case STREAK -> {
                double tt = clamp01(mt.t0 - mt.speed * ti);
                Vector3f c = pt(tt, mt.rad);
                p.at(c).size((float) (mt.len * v), 0.03f, (float) (mt.size * v)).rot(frame(tt));
            }
            case ROCK -> {
                Vector3f c = pt(mt.t0, mt.rad).add(new Vector3f(mt.drift).mul((float) ti));
                c.y += (float) (0.05 * ti - 0.012 * ti * ti * 0.5);
                p.at(c).size(sz).rot(new Quaternionf().rotationXYZ((float) ti * 0.25f, (float) ti * 0.35f, (float) mt.phase));
            }
            case ORBIT -> {
                double prog = clamp01(ti / 14.0);
                double a = mt.phase + ti * mt.speed;
                Vector3f c = pt(mt.t0, mt.rad * (1 - prog)).add(new Vector3f(m).mul((float) (Math.sin(a) * 0.35 * (1 - prog))))
                        .add(new Vector3f(radial(mt.t0)).mul((float) (Math.cos(a) * 0.2 * (1 - prog))));
                p.at(c).size((float) (sz * (1 - prog * 0.6))).rot(new Quaternionf().rotationXYZ((float) a, (float) a, 0f));
            }
            case PANE -> {
                double sepa = Math.min(ti, 14);
                Vector3f c = pt(mt.t0, mt.rad).add(new Vector3f(m).mul((float) (mt.sign * 0.045 * sepa)))
                        .add(new Vector3f(radial(mt.t0)).mul((float) (mt.sign * 0.03 * sepa)));
                double shrink = 1 - clamp01((ti - 8) / 10.0) * 0.6;
                float w = (float) (mt.size * v * shrink);
                p.at(c).size(w, 0.025f, (float) (w * 0.62)).rot(planeQ(mt.ang + mt.sign * mt.speed * ti));
            }
            case CRACK -> {
                double grow = clamp01(ti / 3.0);
                boolean flick = ((int) (age / Math.max(1, fx().interval())) + (int) (mt.phase * 2)) % 4 != 0;
                Vector3f c = pt(mt.t0, mt.rad);
                float len = (float) (mt.len * grow * (flick ? 1 : 0.4) * v);
                p.at(c).size(0.028f, 0.028f, len).rot(planeQ(mt.ang));
            }
            case RAY -> {
                double ti2 = age - mt.delay;
                if (ti2 < 0) {
                    p.size(0.001f);
                    return;
                }
                double e = 1 - Math.pow(1 - clamp01(ti2 / 5.0), 3);
                double f2 = clamp01(1 - (ti2 - 3) / 9.0);
                Vector3f end = pt(1.0, 0);
                Vector3f dir = new Vector3f(s).mul((float) Math.cos(mt.ang)).add(new Vector3f(g).mul((float) Math.sin(mt.ang)));
                Vector3f c = new Vector3f(end).add(new Vector3f(dir).mul((float) (mt.len * 0.5 * e)));
                float len = (float) (mt.len * e * f2);
                p.at(c).size(0.05f, 0.05f, len + 0.001f).rot(Rot.basis(new Vector3f(m), new Vector3f(m).cross(dir).normalize(), dir.normalize()));
            }
            case SWIRL -> {
                double a = mt.phase + ti * mt.speed;
                double prog = clamp01(ti / 14.0);
                double rr = mt.len * (1 - prog * 0.55);
                Vector3f c = pt(mt.t0, mt.rad).add(new Vector3f(m).mul((float) (Math.cos(a) * rr)))
                        .add(new Vector3f(radial(mt.t0)).mul((float) (Math.sin(a) * rr)));
                p.at(c).size((float) (sz * (1 - prog * 0.5))).rot(new Quaternionf().rotationXYZ((float) a, (float) (a * 0.7), 0f));
            }
            case HALO -> {
                double ti2 = age - mt.delay;
                if (ti2 < 0) {
                    p.size(0.001f);
                    return;
                }
                double e = 1 - Math.pow(1 - clamp01(ti2 / 7.0), 3);
                double f2 = clamp01(1 - (ti2 - 3) / 9.0);
                Vector3f end = pt(1.0, 0);
                Vector3f dir = new Vector3f(s).mul((float) Math.cos(mt.ang)).add(new Vector3f(g).mul((float) Math.sin(mt.ang)));
                Vector3f c = new Vector3f(end).add(new Vector3f(dir).mul((float) (2.4 * e)));
                float a = (float) (mt.size * f2) + 0.001f;
                p.at(c).size(a, a * 0.6f, a * 1.6f).rot(planeQ(mt.ang));
            }
        }
    }

    private void updateMoon() {
        double ti = age - spec.delay();
        double appear = clamp01(ti / (sweep + 1.0));
        double fade = clamp01(1 - (ti - sweep - 5) / 9.0);
        double k = appear * fade;
        double rm = radius * 0.62;
        Vector3f behind = new Vector3f(m);
        if (behind.dot(new Vector3f((float) spec.forward().getX(), (float) spec.forward().getY(), (float) spec.forward().getZ())) < 0) {
            behind.negate();
        }
        Vector3f center = pt(0.5, 0).sub(new Vector3f(g).mul((float) rm)).add(behind.mul(0.35f));
        float side = (float) (rm * 1.86 * k) + 0.001f;
        for (int i = 0; i < moon.size(); i++) {
            double ang = Math.PI / 2 / moon.size() * i + ti * 0.01;
            moon.get(i).at(center).size(side, 0.02f, side).rot(planeQ(ang));
        }
        int n = moonRing.size();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            Vector3f c = new Vector3f(center).add(new Vector3f(s).mul((float) (Math.cos(a) * rm * k)))
                    .add(new Vector3f(g).mul((float) (Math.sin(a) * rm * k)));
            float len = (float) (rm * 2 * Math.PI / n * 1.25 * k) + 0.001f;
            moonRing.get(i).at(c).size(len, 0.04f, 0.07f * (float) k + 0.001f).rot(planeQ(a + Math.PI / 2));
        }
    }

    private void updateDragon() {
        double ti = age - spec.delay();
        double td = ti / (sweep * 1.25);
        int headParts = Math.min(dragon.size(), spec.quality() == VfxQuality.LOW ? 2 : 6);
        double tc = clamp01(td);
        double endFade = clamp01((1.16 - td) / 0.16);
        double weave = 0.34 * Math.sin(tc * 13 + ti * 0.6);
        Vector3f hp = pt(tc, 0.05).add(new Vector3f(m).mul((float) weave));
        Quaternionf hq = frame(tc);
        double hs = 0.36 * endFade * spec.scale();
        Vector3f fwd = tangent(tc);
        if (headParts >= 1) {
            dragon.get(0).at(hp).size((float) hs * 1.0f, (float) hs * 0.8f, (float) hs * 1.1f).rot(hq);
        }
        if (headParts >= 2) {
            dragon.get(1).at(new Vector3f(hp).add(new Vector3f(fwd).mul((float) (hs * 0.9)))).size((float) hs * 0.8f, (float) hs * 0.4f, (float) hs * 0.5f).rot(hq);
        }
        if (headParts >= 6) {
            Vector3f up = radial(tc);
            for (int i = 0; i < 2; i++) {
                float sd = i == 0 ? 1f : -1f;
                Vector3f horn = new Vector3f(hp).add(new Vector3f(up).mul((float) (hs * 0.55))).sub(new Vector3f(fwd).mul((float) (hs * 0.45)))
                        .add(new Vector3f(m).mul((float) (hs * 0.38 * sd)));
                dragon.get(2 + i).at(horn).size((float) hs * 0.14f, (float) hs * 0.14f, (float) hs * 0.8f)
                        .rot(Rot.basis(new Vector3f(m), new Vector3f(m).cross(new Vector3f(fwd).negate().add(new Vector3f(up).mul(0.6f))).normalize(),
                                new Vector3f(fwd).negate().add(new Vector3f(up).mul(0.6f)).normalize()));
                Vector3f eye = new Vector3f(hp).add(new Vector3f(fwd).mul((float) (hs * 0.45))).add(new Vector3f(up).mul((float) (hs * 0.25)))
                        .add(new Vector3f(m).mul((float) (hs * 0.52 * sd)));
                dragon.get(4 + i).at(eye).size((float) hs * 0.16f).rot(hq);
            }
        }
        double gap = 0.055;
        int bodyCount = dragon.size() - headParts;
        for (int j = 0; j < bodyCount; j++) {
            double tj = td - (j + 1) * gap;
            Part p = dragon.get(headParts + j);
            if (tj < 0) {
                p.size(0.001f);
                continue;
            }
            double tq = clamp01(tj);
            double fade = clamp01((1.16 - tj) / 0.16);
            double w = 0.34 * Math.sin(tq * 13 + ti * 0.6 - (j + 1) * 0.5);
            double sz = hs * (0.9 - 0.55 * j / Math.max(1, bodyCount)) * fade / endFadeSafe(endFade);
            Vector3f c = pt(tq, 0.05).add(new Vector3f(m).mul((float) w));
            p.at(c).size((float) (sz * 1.4), (float) (sz * 0.8), (float) (sz * 0.85)).rot(frame(tq));
        }
        int gn = ghosts.size();
        for (int i = 0; i < gn; i++) {
            double tk = (i + 0.7) / (gn + 0.4);
            Part p = ghosts.get(i);
            double grow = clamp01((td - tk) / 0.08);
            double ar = ti - tk * sweep * 1.25;
            double fd = clamp01(1 - (ar - 2) / 9.0);
            double k = grow * fd;
            if (k <= 0.01) {
                p.size(0.001f);
                continue;
            }
            double wv = 0.34 * Math.sin(tk * 13 + tk * sweep * 1.25 * 0.6);
            p.at(pt(tk, 0.05).add(new Vector3f(m).mul((float) wv))).size((float) (0.5 * k * spec.scale()), (float) (0.32 * k), (float) (0.5 * k))
                    .rot(frame(tk));
        }
    }

    private static double endFadeSafe(double v) {
        return Math.max(0.35, v);
    }

    // ------------------------------------------------------------------ vong doi

    private void flushAll(int dt) {
        for (Model md : models) {
            md.flush(dt);
        }
    }

    @Override
    protected void tick(int dt) {
        if (!owner.isValid() || owner.isDead()) {
            finish();
            return;
        }
        Vector c = owner.getLocation().toVector().add(offset);
        for (Model md : models) {
            md.moveTo(c);
        }
        update();
        flushAll(dt);
        if (age >= life) {
            finish();
        }
    }

    @Override
    protected void onStop() {
        for (Model md : models) {
            md.remove();
        }
        models.clear();
    }
}
