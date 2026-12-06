package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;

/** Cot sang bung len tai diem va cham: loi trang, vo thuy tinh phat sang va ba vong sang troi len cao. Trang tri. */
public final class LightPillarEffect extends ActiveEffect {

    private static final int LIFE = 14;
    private static final int RINGS = 5;

    private final Model model;
    private final Part shell;
    private final Part core;
    private final Part flash;
    private final Part[] shards = new Part[8];
    private final Part[] rings = new Part[RINGS];
    private final float height;
    private final float width;

    public LightPillarEffect(AstraxSkillWeapon plugin, LivingEntity owner, Location at, SkillDefinition def,
                             double height, double width) {
        super(plugin, owner);
        this.height = (float) Math.max(2.0, height);
        this.width = (float) Math.max(0.3, width);
        model = new Model(plugin, at);
        shell = model.block(def.block(0)).glow(def.glowColor());
        core = model.block(def.block(1));
        flash = model.block(def.block(3)).glow(def.glowColor());
        for (int i = 0; i < shards.length; i++) {
            shards[i] = model.block(def.block(i % 4)).glow(def.glowColor());
        }
        for (int i = 0; i < RINGS; i++) {
            rings[i] = model.block(def.block(3)).glow(def.glowColor());
        }
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void place() {
        double p = Math.min(1.0, (double) age / LIFE);
        double env = p < 0.2 ? p / 0.2 : (1 - p) / 0.8;
        float w = (float) (width * Math.max(0.001, env));
        shell.size(w * 1.7f, height, w * 1.7f).at(0, height / 2f, 0).rot(new Quaternionf().rotationY(age * 0.4f));
        core.size(w * 0.7f, height, w * 0.7f).at(0, height / 2f, 0);
        float fs = (float) (width * 3.2 * (1 - p) + 0.01);
        flash.size(fs).at(0, 0.4f, 0).rot(new Quaternionf().rotationXYZ(age * 0.5f, age * 0.4f, 0.785f));
        for (int i = 0; i < shards.length; i++) {
            double a = Math.PI * 2 * i / shards.length + age * 0.35;
            double rr = width * (2.2 + 1.4 * p);
            float h = (float) (height * (0.15 + 0.85 * p) * (0.4 + 0.6 * ((i % 4) / 3.0)));
            float ss = (float) (width * 0.55 * Math.max(0.001, env));
            shards[i].at((float) (Math.cos(a) * rr), h, (float) (Math.sin(a) * rr)).size(ss * 0.5f, ss * 2.2f, ss * 0.5f)
                    .rot(new Quaternionf().rotationXYZ(age * 0.5f + i, age * 0.3f, 0.4f));
        }
        for (int i = 0; i < RINGS; i++) {
            float prog = (float) (((p * 1.5) + i / (double) RINGS) % 1.0);
            float rw = w * (3.4f - 2.2f * prog);
            rings[i].size(rw, 0.1f, rw).at(0, prog * height, 0).rot(new Quaternionf().rotationY(age * 0.6f + i));
        }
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
