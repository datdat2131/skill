package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;

/** Song xung kich lan toa tren mat dat: vong manh khoi bay ra xa, hai dia sang mo rong roi tan. Trang tri. */
public final class ShockwaveEffect extends ActiveEffect {

    private static final int LIFE = 16;
    private static final int RING = 16;

    private final Model model;
    private final Part[] chunks = new Part[RING];
    private final Part[] outer = new Part[RING];
    private final Part discOuter;
    private final Part discInner;
    private final double radius;

    public ShockwaveEffect(AstraxSkillWeapon plugin, LivingEntity owner, Location at, SkillDefinition def, double radius) {
        super(plugin, owner);
        this.radius = Math.max(1.5, radius);
        model = new Model(plugin, at.clone().add(0, 0.12, 0));
        for (int i = 0; i < RING; i++) {
            chunks[i] = model.block(def.block(i % 4)).glow(def.glowColor());
        }
        for (int i = 0; i < RING; i++) {
            outer[i] = model.block(def.block(3)).glow(def.glowColor());
        }
        discOuter = model.block(def.block(0)).glow(def.glowColor());
        discInner = model.block(def.block(1));
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void place() {
        double p = Math.min(1.0, (double) age / LIFE);
        double e = 1 - Math.pow(1 - p, 3);
        double r = radius * (0.15 + 0.95 * e);
        float w = (float) (0.9 * (1 - p) + 0.08);
        for (int i = 0; i < RING; i++) {
            double a = Math.PI * 2 * i / RING + p * 0.9;
            chunks[i].at((float) (Math.cos(a) * r), (float) (0.3 * Math.sin(p * Math.PI)), (float) (Math.sin(a) * r))
                    .size(w * 1.8f, w * 0.55f + 0.04f, w * 0.7f)
                    .rot(new Quaternionf().rotationY((float) -a).rotateZ(0.2f));
        }
        double p2 = Math.max(0.0, Math.min(1.0, p * 1.25 - 0.25));
        double e2 = 1 - Math.pow(1 - p2, 3);
        double r2 = radius * 1.6 * (0.15 + 0.95 * e2);
        float w2 = (float) (0.7 * (1 - p2) + 0.001);
        for (int i = 0; i < RING; i++) {
            double a = Math.PI * 2 * (i + 0.5) / RING - p2 * 1.2;
            outer[i].at((float) (Math.cos(a) * r2), (float) (0.5 * Math.sin(p2 * Math.PI)), (float) (Math.sin(a) * r2))
                    .size(w2 * 1.4f, w2 * 1.6f + 0.001f, w2 * 0.5f)
                    .rot(new Quaternionf().rotationY((float) -a).rotateX(0.5f));
        }
        float t = (float) Math.max(0.001, 0.05 * (1 - p));
        discOuter.size((float) (2.4 * r), t, (float) (2.4 * r)).rot(new Quaternionf().rotationY((float) (p * 1.6)));
        discInner.size((float) (1.25 * r), t * 1.2f, (float) (1.25 * r)).rot(new Quaternionf().rotationY((float) (0.785 - p * 2.2)));
    }

    @Override
    protected void tick(int dt) {
        place();
        model.flush(dt);
        if (age >= LIFE) {
            finish();
        }
    }

    @Override
    protected void onStop() {
        model.remove();
    }
}
