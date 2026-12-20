package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;

/** Vong ma phap xoay duoi chan nguoi dung moi lan ra chieu, kem tinh the bay xoan oc. Chi la trang tri. */
public final class CastCircleEffect extends ActiveEffect {

    private static final int LIFE = 18;
    private static final int ORBIT = 6;

    private final Model model;
    private final Part outer;
    private final Part mid;
    private final Part inner;
    private final Part[] orbit = new Part[ORBIT];

    public CastCircleEffect(AstraxSkillWeapon plugin, LivingEntity player, SkillDefinition def) {
        super(plugin, player);
        Location at = player.getLocation().clone().add(0, 0.05, 0);
        model = new Model(plugin, at);
        outer = model.block(def.block(0)).glow(def.glowColor());
        mid = model.block(def.block(1));
        inner = model.block(def.block(3)).glow(def.glowColor());
        for (int i = 0; i < ORBIT; i++) {
            orbit[i] = model.block(i % 2 == 0 ? def.block(3) : def.block(0)).glow(def.glowColor());
        }
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void place() {
        double grow = Math.min(1.0, age / 5.0);
        double shrink = age > LIFE - 5 ? Math.max(0.0, (LIFE - age) / 5.0) : 1.0;
        float s = (float) (grow * grow * (3 - 2 * grow) * shrink);
        float t = age;
        outer.size(4.4f * s, 0.03f, 4.4f * s).at(0, 0, 0).rot(new Quaternionf().rotationY(t * 0.05f));
        mid.size(3.2f * s, 0.035f, 3.2f * s).at(0, 0.01f, 0).rot(new Quaternionf().rotationY(0.785f - t * 0.08f));
        inner.size(1.9f * s, 0.04f, 1.9f * s).at(0, 0.02f, 0).rot(new Quaternionf().rotationY(t * 0.11f));
        for (int i = 0; i < ORBIT; i++) {
            double a = t * 0.38 + Math.PI * 2 * i / ORBIT;
            float r = 1.9f * s;
            float y = (float) Math.min(1.3, 0.2 + t * 0.07) * s;
            orbit[i].at((float) Math.cos(a) * r, y, (float) Math.sin(a) * r).size(0.3f * s)
                    .rot(new Quaternionf().rotationXYZ(t * 0.3f, (float) a, 0.785f));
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
