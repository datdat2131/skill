package com.astrax.skillweapon.vfx;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Chu 3D (TextDisplay) noi len roi mo dan: dung cho chu CRIT va COMBO. */
public final class FloatText extends ActiveEffect {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final TextDisplay display;
    private final int life;
    private final float size;
    private final double rise;

    public FloatText(AstraxSkillWeapon plugin, LivingEntity owner, Location at, String legacyText, Color glow, float size,
                     int life, double rise) {
        super(plugin, owner);
        this.size = size;
        this.life = Math.max(8, life);
        this.rise = rise;
        Component text = LEGACY.deserialize(Text.color(legacyText));
        this.display = at.getWorld().spawn(at, TextDisplay.class, td -> {
            td.text(text);
            td.setBillboard(Display.Billboard.CENTER);
            td.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            td.setBrightness(new Display.Brightness(15, 15));
            td.setShadowed(true);
            td.setSeeThrough(true);
            td.setViewRange(1.2f);
            td.setPersistent(false);
            td.addScoreboardTag(com.astrax.skillweapon.effect.EffectManager.TAG);
            td.setGlowing(true);
            td.setGlowColorOverride(glow);
            td.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(0.01f), new AxisAngle4f()));
        });
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    @Override
    protected void tick(int dt) {
        if (!display.isValid()) {
            finish();
            return;
        }
        double p = Math.min(1.0, (double) age / life);
        double pop = p < 0.2 ? p / 0.2 : 1.0;
        double out = p > 0.7 ? (1 - p) / 0.3 : 1.0;
        float k = (float) (size * (1 - Math.pow(1 - pop, 3)) * (1 + 0.25 * Math.sin(pop * Math.PI)) * out);
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(Math.max(1, dt));
        display.setTransformation(new Transformation(new Vector3f(0f, (float) (rise * p), 0f), new AxisAngle4f(),
                new Vector3f(Math.max(0.01f, k)), new AxisAngle4f()));
        if (age >= life) {
            finish();
        }
    }

    @Override
    protected void onStop() {
        if (display.isValid()) {
            display.remove();
        }
    }
}
