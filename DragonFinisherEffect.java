package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Ket lieu "Rong Thang Thien": mot con rong nang luong khong lo trao len tu cho nan nhan,
 * uon luon xoan oc bay thang len troi roi vo thanh mua manh sang.
 */
public final class DragonFinisherEffect extends ActiveEffect {

    private static final int SEGMENTS = 12;
    private static final int LIFE = 50;
    private static final float S = 1.5f;

    private record HeadPart(Part part, Vector3f offset, Quaternionf rot, Vector3f size) {
    }

    private final Location center;
    private final List<Material> blocks;
    private final Color glow;
    private final double phi0;
    private final List<HeadPart> head = new ArrayList<>();
    private final Part[] shell = new Part[SEGMENTS];
    private final Part[] core = new Part[SEGMENTS];
    private Part jaw;
    private Model model;
    private Vector headPos = new Vector();

    public DragonFinisherEffect(AstraxSkillWeapon plugin, Player killer, LivingEntity victim, Location where) {
        super(plugin, killer);
        this.center = where.clone();
        this.blocks = FinisherEffect.loadBlocks(plugin);
        this.glow = FinisherEffect.loadGlow(plugin);
        this.phi0 = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        build();
        Combat.sound(plugin, center, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.6f, 1.3f);
    }

    private Material block(int i) {
        return blocks.get(Math.floorMod(i, blocks.size()));
    }

    private void headPart(Material m, float sx, float sy, float sz, float ox, float oy, float oz,
                          Quaternionf rot, boolean glowing) {
        Part p = model.block(m);
        if (glowing) {
            p.glow(glow);
        }
        head.add(new HeadPart(p, new Vector3f(ox, oy, oz), rot, new Vector3f(sx, sy, sz)));
        if (oy == -0.4f && oz == 0.72f) {
            jaw = p;
        }
    }

    private void build() {
        model = new Model(plugin, center);
        Quaternionf id = new Quaternionf();
        headPart(block(0), 0.95f, 0.7f, 1.0f, 0, 0, 0, id, true);
        headPart(block(0), 0.62f, 0.4f, 0.75f, 0, -0.1f, 0.82f, id, false);
        headPart(block(1), 0.55f, 0.14f, 0.72f, 0, -0.4f, 0.72f, Rot.euler(14, 0, 0), false);
        headPart(block(1), 0.16f, 0.16f, 0.16f, 0.31f, 0.2f, 0.42f, id, true);
        headPart(block(1), 0.16f, 0.16f, 0.16f, -0.31f, 0.2f, 0.42f, id, true);
        headPart(block(2), 0.13f, 0.13f, 0.9f, 0.3f, 0.5f, -0.4f, Rot.euler(-38, 8, 0), false);
        headPart(block(2), 0.13f, 0.13f, 0.9f, -0.3f, 0.5f, -0.4f, Rot.euler(-38, -8, 0), false);
        headPart(block(3), 0.22f, 0.22f, 0.6f, 0.52f, -0.05f, 0.1f, Rot.euler(0, 25, 0), true);
        headPart(block(3), 0.22f, 0.22f, 0.6f, -0.52f, -0.05f, 0.1f, Rot.euler(0, -25, 0), true);
        for (int k = 0; k < SEGMENTS; k++) {
            shell[k] = model.block(block(3)).glow(glow);
            core[k] = model.block(block(2));
        }
        for (HeadPart h : head) {
            h.part().rot(h.rot());
        }
        update(0);
        model.flush(fx().interval());
    }

    private Vector path(double u) {
        double ang = phi0 + u * 0.5;
        double rho = Math.min(4.2, 1.0 + 0.16 * u);
        return new Vector(Math.cos(ang) * rho, u * 0.78 - 0.5, Math.sin(ang) * rho);
    }

    private void update(int t) {
        double uh = 0.8 + t * 0.62;
        Vector hp = path(uh);
        Vector tan = path(uh + 0.15).subtract(hp);
        Quaternionf hq = Rot.facing(tan);
        headPos = hp;
        for (HeadPart h : head) {
            Vector3f off = new Vector3f(h.offset()).mul(S);
            hq.transform(off);
            h.part().at((float) hp.getX() + off.x, (float) hp.getY() + off.y, (float) hp.getZ() + off.z)
                    .size(h.size().x * S, h.size().y * S, h.size().z * S)
                    .rot(new Quaternionf(hq).mul(h.rot()));
        }
        if (jaw != null) {
            jaw.rot(new Quaternionf(hq).mul(Rot.euler((float) (12 + 10 * Math.sin(t * 0.5)), 0, 0)));
        }
        for (int k = 0; k < SEGMENTS; k++) {
            double u = uh - 1.3 - k * 0.95;
            boolean visible = u >= 0;
            shell[k].show(visible);
            core[k].show(visible);
            if (!visible) {
                continue;
            }
            Vector p = path(u);
            Vector tg = path(u + 0.15).subtract(p);
            Quaternionf q = Rot.facing(tg).rotateZ((float) Math.toRadians(k * 20));
            float w = Math.max(0.35f, 1.0f - 0.05f * k) * S;
            shell[k].at((float) p.getX(), (float) p.getY(), (float) p.getZ()).size(w, w * 0.9f, 1.25f * S).rot(q);
            core[k].at((float) p.getX(), (float) p.getY(), (float) p.getZ()).size(w * 0.55f, w * 0.5f, 1.3f * S).rot(q);
        }
    }

    @Override
    protected void tick(int dt) {
        update(age);
        model.flush(dt);
        if (age % 10 == 0) {
            Combat.sound(plugin, center.clone().add(headPos), Sound.ENTITY_ENDER_DRAGON_FLAP, 1.2f, 1.1f);
        }
        if (age >= LIFE) {
            Combat.sound(plugin, center.clone().add(headPos), Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.4f);
            Model m = model;
            model = null;
            plugin.effects().run(new ShatterEffect(plugin, owner, m,
                    center.toVector().add(headPos).add(new Vector(0, -1.5, 0)), 0.45, 28));
            finish();
        }
    }

    @Override
    protected void onStop() {
        if (model != null) {
            model.remove();
            model = null;
        }
    }
}
