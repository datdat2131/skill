package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

/**
 * Ba kieu ket lieu theo chu de, dung mau/khoi cua chinh ky nang gay ra cu ha guc:
 * SPIRES (gai pha le trong len tu dat), METEOR (thien thach giang xuong), VORTEX (loc kiem xoay bay len troi).
 * Ket thuc bang song xung kich, cot sang va mang vo. Chi la hinh anh.
 */
public final class ThemedFinisherEffect extends ActiveEffect {

    public enum Theme { SPIRES, METEOR, VORTEX }

    private final Theme theme;
    private final SkillDefinition def;
    private final Location center;
    private final Model model;
    private final Part[] ps;
    private final int life;

    public ThemedFinisherEffect(AstraxSkillWeapon plugin, LivingEntity killer, LivingEntity victim, Location where,
                                SkillDefinition def, Theme theme) {
        super(plugin, killer);
        this.theme = theme;
        this.def = def;
        this.center = where.clone();
        this.model = new Model(plugin, center);
        int n = switch (theme) {
            case SPIRES -> 17;
            case METEOR -> 10;
            case VORTEX -> 24;
        };
        this.life = switch (theme) {
            case SPIRES -> 20;
            case METEOR -> 16;
            case VORTEX -> 24;
        };
        ps = new Part[n];
        for (int i = 0; i < n; i++) {
            ps[i] = model.block(def.block(i)).glow(def.glowColor());
            if (i % 3 == 1) {
                ps[i].glow(def.glowColor());
            }
        }
        place();
        model.flush(fx().interval());
        Combat.sound(plugin, center, Sound.ITEM_TRIDENT_THUNDER, 1.2f, 1.3f);
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void place() {
        double p = Math.min(1.0, (double) age / life);
        switch (theme) {
            case SPIRES -> spires(p);
            case METEOR -> meteor(p);
            case VORTEX -> vortex(p);
        }
    }

    private void spires(double p) {
        double e = 1 - Math.pow(1 - Math.min(1.0, p * 1.4), 3);
        for (int i = 0; i < 16; i++) {
            boolean inner = i < 8;
            double a = Math.PI * 2 * (i % 8) / 8 + (inner ? 0 : Math.PI / 8) + p * 0.6;
            double r = inner ? 1.3 : 2.6;
            float h = (float) ((inner ? 4.2 : 2.6) * e * (0.75 + 0.25 * Math.sin(i * 1.7)));
            float w = inner ? 0.42f : 0.3f;
            float tilt = inner ? 0.18f : 0.38f;
            ps[i].at((float) (Math.cos(a) * r), h / 2f, (float) (Math.sin(a) * r)).size(w, Math.max(0.01f, h), w)
                    .rot(new Quaternionf().rotationY((float) -a).rotateZ(tilt));
        }
        float ch = (float) (6.0 * e);
        ps[16].at(0, ch / 2f, 0).size(0.6f, Math.max(0.01f, ch), 0.6f).rot(new Quaternionf().rotationY((float) (p * 5)));
    }

    private void meteor(double p) {
        double fall = Math.min(1.0, p / 0.8);
        double y = 16 * (1 - fall * fall) + 1.2;
        float s = (float) (2.6 * (0.6 + 0.4 * fall));
        ps[0].at(0, (float) y, 0).size(s).rot(new Quaternionf().rotationXYZ((float) (p * 6), (float) (p * 4), 0.6f));
        ps[1].at(0.6f, (float) y + 0.9f, 0.3f).size(s * 0.55f).rot(new Quaternionf().rotationXYZ((float) (p * 9), 0.3f, (float) (p * 5)));
        ps[2].at(-0.7f, (float) y - 0.5f, -0.4f).size(s * 0.45f).rot(new Quaternionf().rotationXYZ(0.4f, (float) (p * 8), (float) (p * 7)));
        for (int i = 3; i < ps.length; i++) {
            float k = (i - 2) / (float) (ps.length - 2);
            float ty = (float) y + 2.5f * k * (float) (1.0 + 2.5 * (1 - fall));
            float tw = s * 0.5f * (1 - k) + 0.05f;
            ps[i].at(0, ty, 0).size(tw, 0.4f, tw).rot(new Quaternionf().rotationY((float) (p * 7 + i)));
        }
    }

    private void vortex(double p) {
        double shrink = 1 - p * p;
        for (int i = 0; i < ps.length; i++) {
            int ring = i / 8;
            double a = Math.PI * 2 * (i % 8) / 8 + p * (6 + ring * 2) * (ring % 2 == 0 ? 1 : -1);
            double r = (1.2 + ring * 1.0) * shrink + 0.15;
            float y = (float) (0.4 + ring * 1.3 + p * (4 + ring * 2));
            Vector dir = new Vector(-Math.sin(a) * 0.8, 0.9, Math.cos(a) * 0.8);
            ps[i].at((float) (Math.cos(a) * r), y, (float) (Math.sin(a) * r))
                    .size(0.16f, 1.5f, 0.07f).rot(Rot.upTo(dir));
        }
    }

    @Override
    protected void tick(int dt) {
        place();
        model.flush(dt);
        if (age >= life) {
            Combat.sound(plugin, center, Sound.ENTITY_GENERIC_EXPLODE, 1.3f, 0.7f);
            Combat.sound(plugin, center, Sound.BLOCK_BEACON_DEACTIVATE, 1.4f, 1.6f);
            Flair.impact(plugin, owner, center, def, theme == Theme.METEOR ? 6.0 : 4.0);
            fx().run(new ShatterEffect(plugin, owner, model, center.toVector().add(new Vector(0, 0.8, 0)), 0.4, 20));
            kept = true;
            finish();
        }
    }

    private boolean kept;

    @Override
    protected void onStop() {
        if (!kept) {
            model.remove();
        }
    }
}
