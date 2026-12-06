package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.joml.Quaternionf;

import java.util.List;

/**
 * Mo hinh 3D bam theo boss, ghep tu BlockDisplay/ItemDisplay: quang hao, canh nang luong, tinh the bay quanh.
 * Che do fullBody: ve luon than hinh (dau, than, tay, chan, vu khi) va boss that duoc lam vo hinh.
 * Chi la hieu ung hinh anh; hitbox van la sinh vat that.
 */
public final class BossModelEffect extends ActiveEffect implements BossVisual {

    private static final int HALO = 8;
    private static final int WING = 5;
    private static final int ORB = 4;

    private final LivingEntity boss;
    private final boolean fullBody;
    private final float s;
    private final Model model;
    private final Part[] halo = new Part[HALO];
    private final Part[] wingL = new Part[WING];
    private final Part[] wingR = new Part[WING];
    private final Part[] orbs = new Part[ORB];
    private Part head;
    private Part torso;
    private Part armL;
    private Part armR;
    private Part legL;
    private Part legR;
    private Part weapon;
    private int raised;
    private double lastX;
    private double lastZ;
    private double walk;

    public BossModelEffect(AstraxSkillWeapon plugin, LivingEntity boss, List<Material> blocks, Color glow,
                           boolean fullBody, double scale, Material weaponItem) {
        super(plugin, boss);
        this.boss = boss;
        this.fullBody = fullBody;
        this.s = (float) Math.max(0.5, scale);
        this.model = new Model(plugin, boss.getLocation());
        List<Material> b = blocks.isEmpty() ? List.of(Material.LIGHT_BLUE_STAINED_GLASS, Material.WHITE_CONCRETE) : blocks;
        for (int i = 0; i < HALO; i++) {
            halo[i] = model.block(b.get(i % b.size())).glow(glow);
        }
        for (int i = 0; i < WING; i++) {
            wingL[i] = model.block(b.get(i % b.size())).glow(glow);
            wingR[i] = model.block(b.get((i + 1) % b.size())).glow(glow);
        }
        for (int i = 0; i < ORB; i++) {
            orbs[i] = model.block(b.get((i + 2) % b.size())).glow(glow);
        }
        if (fullBody) {
            Material m0 = b.get(0);
            Material m1 = b.get(1 % b.size());
            Material m2 = b.get(2 % b.size());
            head = model.block(m1).glow(glow);
            torso = model.block(m0);
            armL = model.block(m2);
            armR = model.block(m2);
            legL = model.block(m1);
            legR = model.block(m1);
            if (weaponItem != null) {
                weapon = model.item(new ItemStack(weaponItem), ItemDisplay.ItemDisplayTransform.FIXED);
            }
        }
        lastX = boss.getLocation().getX();
        lastZ = boss.getLocation().getZ();
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    /** Gio tay len khi boss dang ra chieu. */
    public void raiseArms(int ticks) {
        raised = Math.max(raised, ticks);
    }

    @Override
    public void raise(int ticks) {
        raiseArms(ticks);
    }

    @Override
    public void retire() {
        finish();
    }

    private void place() {
        double t = age;
        float h = 1.9f * s;
        // quang hao
        for (int i = 0; i < HALO; i++) {
            double a = Math.PI * 2 * i / HALO + t * 0.12;
            halo[i].at((float) (Math.cos(a) * 0.55 * s), h + 0.45f * s, (float) (Math.sin(a) * 0.55 * s))
                    .size(0.2f * s, 0.07f * s, 0.2f * s).rot(new Quaternionf().rotationY((float) -a));
        }
        // canh
        float flap = (float) (Math.sin(t * 0.18) * 0.16);
        for (int i = 0; i < WING; i++) {
            float len = (1.7f - 0.26f * i) * s;
            float x = (0.3f + 0.34f * i) * s;
            float y = (1.45f + 0.12f * i) * s;
            float ang = 0.35f + 0.13f * i + flap;
            wingL[i].at(x, y, -0.3f * s).size(0.16f * s, len, 0.06f * s).rot(new Quaternionf().rotationZ(-ang).rotateX(-0.2f));
            wingR[i].at(-x, y, -0.3f * s).size(0.16f * s, len, 0.06f * s).rot(new Quaternionf().rotationZ(ang).rotateX(-0.2f));
        }
        // tinh the bay quanh
        for (int i = 0; i < ORB; i++) {
            double a = Math.PI * 2 * i / ORB - t * 0.09;
            float y = (float) (h * 0.55 + Math.sin(t * 0.15 + i * 1.6) * 0.35 * s);
            orbs[i].at((float) (Math.cos(a) * 1.35 * s), y, (float) (Math.sin(a) * 1.35 * s)).size(0.3f * s)
                    .rot(new Quaternionf().rotationXYZ((float) (t * 0.25), (float) (t * 0.2), 0.785f));
        }
        if (!fullBody) {
            return;
        }
        float sw = (float) (Math.sin(walk) * 0.7);
        float armSwing = raised > 0 ? -2.5f : sw;
        legL.at(-0.15f * s, 0.4f * s, 0).size(0.28f * s, 0.8f * s, 0.28f * s).rot(new Quaternionf().rotationX(sw));
        legR.at(0.15f * s, 0.4f * s, 0).size(0.28f * s, 0.8f * s, 0.28f * s).rot(new Quaternionf().rotationX(-sw));
        torso.at(0, 1.2f * s, 0).size(0.62f * s, 0.8f * s, 0.32f * s);
        head.at(0, 1.78f * s, 0).size(0.5f * s).rot(new Quaternionf().rotationY((float) (Math.sin(t * 0.05) * 0.15)));
        armL.at(-0.45f * s, 1.3f * s, 0).size(0.22f * s, 0.8f * s, 0.22f * s).rot(new Quaternionf().rotationX(-armSwing));
        armR.at(0.45f * s, 1.3f * s, 0).size(0.22f * s, 0.8f * s, 0.22f * s).rot(new Quaternionf().rotationX(armSwing));
        if (weapon != null) {
            weapon.at(0.5f * s, raised > 0 ? 2.1f * s : 0.95f * s, 0.45f * s).size(1.5f * s)
                    .rot(new Quaternionf().rotationX(raised > 0 ? -0.4f : 0.8f).rotateZ(0.4f));
        }
    }

    @Override
    protected void tick(int dt) {
        if (!boss.isValid() || boss.isDead()) {
            finish();
            return;
        }
        double x = boss.getLocation().getX();
        double z = boss.getLocation().getZ();
        double moved = Math.hypot(x - lastX, z - lastZ);
        lastX = x;
        lastZ = z;
        walk += Math.min(1.2, moved * 2.2 + 0.0);
        if (raised > 0) {
            raised = Math.max(0, raised - dt);
        }
        float yaw = boss.getLocation().getYaw();
        model.moveTo(boss.getLocation());
        model.rotation(new Quaternionf().rotationY((float) -Math.toRadians(yaw)));
        place();
        model.flush(dt);
    }

    @Override
    protected void onStop() {
        model.remove();
    }
}
