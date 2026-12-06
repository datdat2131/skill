package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Logo chu 3D phat sang giua troi (TextDisplay): phong to dan, nhap nhay nhe roi thu nho bien mat. */
public final class LogoEffect extends ActiveEffect {

    private final TextDisplay display;
    private final int life;
    private final float size;

    public LogoEffect(AstraxSkillWeapon plugin, LivingEntity owner, Location at, String top, String bottom, float size, int life) {
        super(plugin, owner);
        this.size = size;
        this.life = Math.max(20, life);
        Component text = Component.text("✦ ", TextColor.color(0xFFD54D))
                .append(Component.text(top, TextColor.color(0xFFD54D), TextDecoration.BOLD))
                .append(Component.text(bottom, TextColor.color(0x4DB8FF), TextDecoration.BOLD))
                .append(Component.text(" ✦", TextColor.color(0xFFD54D)));
        this.display = at.getWorld().spawn(at, TextDisplay.class, td -> {
            td.text(text);
            td.setBillboard(Display.Billboard.CENTER);
            td.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            td.setBrightness(new Display.Brightness(15, 15));
            td.setShadowed(true);
            td.setSeeThrough(true);
            td.setViewRange(1.5f);
            td.setPersistent(false);
            td.setGlowing(true);
            td.setGlowColorOverride(Color.fromRGB(0xFFD54D));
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
        double grow = Math.min(1.0, age / 10.0);
        double out = p > 0.8 ? (1 - p) / 0.2 : 1.0;
        float k = (float) (size * (1 - Math.pow(1 - grow, 3)) * out * (1.0 + 0.04 * Math.sin(age * 0.5)));
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(Math.max(1, dt));
        display.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(Math.max(0.01f, k)),
                new AxisAngle4f()));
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
