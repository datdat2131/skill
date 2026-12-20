package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Ket lieu "Thang Thien": doi canh thien than khong lo xoe ra sau lung nan nhan, tru pha le vuon len troi,
 * kiem bay quanh, linh hon bay len cao roi tat ca vo tan thanh anh sang.
 */
public final class AscensionFinisherEffect extends ActiveEffect {

    private static final int FEATHERS = 7;
    private static final int SWORDS = 8;
    private static final int OPEN_TICKS = 14;
    private static final int LIFE = 48;

    private final Location center;
    private final List<Material> blocks;
    private final Color glow;
    private final Quaternionf facing;
    private final Part[] rightWing = new Part[FEATHERS];
    private final Part[] leftWing = new Part[FEATHERS];
    private final Part[] swords = new Part[SWORDS];
    private Part obeliskShell;
    private Part obeliskCore;
    private Part obeliskTop;
    private Part beam;
    private Part disc;
    private Part soul;
    private Model model;

    public AscensionFinisherEffect(AstraxSkillWeapon plugin, Player killer, LivingEntity victim, Location where) {
        super(plugin, killer);
        this.center = where.clone();
        this.blocks = FinisherEffect.loadBlocks(plugin);
        this.glow = FinisherEffect.loadGlow(plugin);
        Vector toKiller = killer.getLocation().toVector().subtract(center.toVector()).setY(0);
        if (toKiller.lengthSquared() < 1.0E-4) {
            toKiller = new Vector(0, 0, 1);
        }
        this.facing = Rot.facing(toKiller);
        model = new Model(plugin, center);
        for (int j = 0; j < FEATHERS; j++) {
            rightWing[j] = model.block(block(j % 2 == 0 ? 0 : 1)).glow(j >= FEATHERS - 3 ? glow : Color.WHITE);
            leftWing[j] = model.block(block(j % 2 == 0 ? 0 : 1)).glow(j >= FEATHERS - 3 ? glow : Color.WHITE);
        }
        for (int i = 0; i < SWORDS; i++) {
            swords[i] = model.block(block(1)).glow(glow);
        }
        obeliskShell = model.block(block(0)).glow(glow);
        obeliskCore = model.block(block(1));
        obeliskTop = model.block(block(3)).glow(glow);
        beam = model.block(block(0)).glow(glow);
        disc = model.block(block(3));
        soul = model.item(FinisherEffect.headOf(victim), ItemDisplay.ItemDisplayTransform.FIXED);
        model.rotation(facing);
        place();
        model.flush(fx().interval());
        Combat.sound(plugin, center, Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.4f);
        Combat.sound(plugin, center, Sound.ITEM_TRIDENT_THUNDER, 1.0f, 1.6f);
    }

    private Material block(int i) {
        return blocks.get(Math.floorMod(i, blocks.size()));
    }

    private void place() {
        double open = Math.min(1.0, (double) age / OPEN_TICKS);
        double eased = 1 - Math.pow(1 - open, 3);
        double flap = 0.07 * Math.sin(age * 0.35);
        for (int j = 0; j < FEATHERS; j++) {
            float len = (float) ((3.6 - 0.34 * j) * (0.4 + 0.6 * eased));
            double theta = Math.toRadians(-8 + 15.0 * j) * eased + flap * (1 + j * 0.15) + Math.toRadians(5);
            float dx = (float) Math.cos(theta);
            float dy = (float) Math.sin(theta);
            float sx = 0.45f;
            float sy = 1.7f;
            float cx = sx + dx * len / 2f;
            float cy = sy + dy * len / 2f + j * 0.05f;
            rightWing[j].at(cx, cy, -0.15f).size(len, 0.5f, 0.07f).rot(new Quaternionf().rotationZ((float) theta));
            leftWing[j].at(-cx, cy, -0.15f).size(len, 0.5f, 0.07f).rot(new Quaternionf().rotationZ((float) (Math.PI - theta)));
        }
        double orbit = age * 0.2;
        for (int i = 0; i < SWORDS; i++) {
            double a = orbit + Math.PI * 2 * i / SWORDS;
            double r = 2.5 * (0.5 + 0.5 * eased);
            swords[i].at((float) (Math.cos(a) * r), (float) (1.3 + 0.4 * Math.sin(a * 2 + age * 0.2)), (float) (Math.sin(a) * r))
                    .size(0.18f, 2.1f, 0.07f)
                    .rot(new Quaternionf().rotationY((float) -a).rotateZ((float) (0.25 * Math.sin(a))));
        }
        float oy = (float) (0.9 + 0.15 * Math.sin(age * 0.2));
        obeliskShell.at(0, oy, 0).size(0.55f, 2.7f, 0.55f).rot(new Quaternionf().rotationY(age * 0.1f));
        obeliskCore.at(0, oy, 0).size(0.24f, 2.7f, 0.24f).rot(new Quaternionf().rotationY(-age * 0.1f));
        obeliskTop.at(0, oy + 1.7f, 0).size(0.5f).rot(new Quaternionf().rotationXYZ(age * 0.2f, age * 0.15f, 0.785f));
        float bw = (float) (0.55 * Math.min(1.0, age / 8.0));
        beam.at(0, 20f, 0).size(bw, 40f, bw);
        float dsz = (float) (5.4 * eased);
        disc.at(0, 0.05f, 0).size(dsz, 0.03f, dsz).rot(new Quaternionf().rotationY(age * 0.09f));
        soul.at(0, (float) (1.7 + age * 0.035), 0).size(0.85f).rot(new Quaternionf().rotationY(age * 0.22f));
    }

    @Override
    protected void tick(int dt) {
        place();
        model.moveTo(center.toVector().add(new Vector(0, Math.min(3.0, age * 0.07), 0)));
        model.flush(dt);
        if (age >= LIFE) {
            Combat.sound(plugin, center, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.6f, 0.9f);
            Combat.sound(plugin, center, Sound.BLOCK_BEACON_DEACTIVATE, 1.4f, 1.5f);
            beam.show(false);
            disc.show(false);
            Model m = model;
            model = null;
            m.flush(plugin.effects().interval());
            plugin.effects().run(new ShatterEffect(plugin, owner, m, center.toVector().add(new Vector(0, 1.0, 0)), 0.5, 26));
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
