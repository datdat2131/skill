package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Mo hinh 3D bam theo boss hinh nguoi, ghep tu BlockDisplay/ItemDisplay: hai vong hao quang, doi canh long vu nhieu lop,
 * kiem bay quanh, tinh the xoay. Che do fullBody ve ca chien binh giap tru (mu sung, mat sang, vai giap, ao choang,
 * gang tay, giap chan, vu khi) va boss that duoc lam vo hinh. Chi la hieu ung hinh anh; hitbox van la sinh vat that.
 */
public final class BossModelEffect extends ActiveEffect implements BossVisual {

    private static final int HALO = 12;
    private static final int FEATHERS = 6;
    private static final int ORB = 4;
    private static final int SWORDS = 3;

    private final LivingEntity boss;
    private final boolean fullBody;
    private final float s;
    private final Model model;
    private final Color glow;
    private final List<Material> b;
    private final Part[] halo = new Part[HALO];
    private final Part[] innerHalo = new Part[8];
    private final Part[][] feather = new Part[2][FEATHERS * 2];
    private final Part[][] wingBone = new Part[2][1];
    private final Part[] orbs = new Part[ORB];
    private final Part[] swords = new Part[SWORDS];
    private final Part[] cape = new Part[3];
    private final Part[] horn = new Part[2];
    private final Part[] eye = new Part[2];
    private final Part[] pauldron = new Part[2];
    private final Part[] foreArm = new Part[2];
    private final Part[] boot = new Part[2];
    private final Part[] shin = new Part[2];
    private Part head;
    private Part crest;
    private Part torso;
    private Part abdomen;
    private Part belt;
    private Part core;
    private Part armL;
    private Part armR;
    private Part legL;
    private Part legR;
    private Part weapon;
    private int raised;
    private double lastX;
    private double lastZ;
    private double walk;
    private boolean moving;

    public BossModelEffect(AstraxSkillWeapon plugin, LivingEntity boss, List<Material> blocks, Color glow,
                           boolean fullBody, double scale, Material weaponItem) {
        super(plugin, boss);
        this.boss = boss;
        this.fullBody = fullBody;
        this.glow = glow;
        this.s = (float) Math.max(0.5, scale);
        this.model = new Model(plugin, boss.getLocation());
        model.budget(plugin.getConfig().getInt("boss.humanoid-parts", 90));
        this.b = blocks.isEmpty() ? List.of(Material.LIGHT_BLUE_STAINED_GLASS, Material.WHITE_CONCRETE) : blocks;
        if (fullBody) {
            Material m0 = m(0);
            head = model.block(m(1)).glow(glow);
            torso = model.block(m0);
            abdomen = model.block(m0);
            legL = model.block(m(1));
            legR = model.block(m(1));
            armL = model.block(m(2));
            armR = model.block(m(2));
            for (int i = 0; i < 2; i++) {
                shin[i] = model.block(m(1));
                boot[i] = model.block(m(2));
                foreArm[i] = model.block(m(2)).glow(glow);
                pauldron[i] = model.block(m(2)).glow(glow);
                horn[i] = model.block(m(3));
                eye[i] = model.block(Material.WHITE_CONCRETE).glow(Color.WHITE);
            }
            crest = model.block(m(3)).glow(glow);
            belt = model.block(m(3)).glow(glow);
            core = model.block(m(3)).glow(Color.WHITE);
            for (int i = 0; i < cape.length; i++) {
                cape[i] = model.block(m(i + 1));
            }
            if (weaponItem != null) {
                weapon = model.item(new ItemStack(weaponItem), ItemDisplay.ItemDisplayTransform.FIXED);
            }
        }
        for (int sd = 0; sd < 2; sd++) {
            wingBone[sd][0] = model.block(m(2)).glow(glow);
            for (int i = 0; i < FEATHERS * 2; i++) {
                feather[sd][i] = model.block(m(i + sd)).glow(i % 3 == 2 ? Color.WHITE : glow);
            }
        }
        for (int i = 0; i < HALO; i++) {
            halo[i] = model.block(m(i)).glow(glow);
        }
        for (int i = 0; i < innerHalo.length; i++) {
            innerHalo[i] = model.block(m(i + 2)).glow(Color.WHITE);
        }
        for (int i = 0; i < ORB; i++) {
            orbs[i] = model.block(m(i + 2)).glow(glow);
        }
        Material sm = weaponItem != null ? weaponItem : Material.NETHERITE_SWORD;
        for (int i = 0; i < SWORDS; i++) {
            swords[i] = model.item(new ItemStack(sm), ItemDisplay.ItemDisplayTransform.FIXED);
        }
        lastX = boss.getLocation().getX();
        lastZ = boss.getLocation().getZ();
        place();
        model.flush(fx().interval());
    }

    private Material m(int i) {
        return b.get(Math.floorMod(i, b.size()));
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

    private static void bar(Part p, Vector3f a, Vector3f c, float w) {
        Vector3f d = new Vector3f(c).sub(a);
        float len = d.length();
        if (len < 1.0E-4f) {
            len = 1.0E-4f;
            d.set(0, 1, 0);
        }
        d.div(len);
        p.at((a.x + c.x) / 2f, (a.y + c.y) / 2f, (a.z + c.z) / 2f).size(w, len, w)
                .rot(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z));
    }

    private void place() {
        double t = age;
        boolean r = raised > 0;
        float h = 1.9f * s;
        float bob = fullBody ? 0f : (float) Math.sin(t * 0.08) * 0.12f * s;
        float lift = fullBody ? 0f : 0.35f * s;
        // hai vong hao quang nguoc chieu nhau
        for (int i = 0; i < HALO; i++) {
            double a = Math.PI * 2 * i / HALO + t * 0.1;
            halo[i].at((float) (Math.cos(a) * 0.62 * s), h + 0.5f * s + bob, (float) (Math.sin(a) * 0.62 * s))
                    .size(0.16f * s, 0.07f * s, 0.2f * s).rot(new Quaternionf().rotationY((float) -a));
        }
        for (int i = 0; i < innerHalo.length; i++) {
            double a = Math.PI * 2 * i / innerHalo.length - t * 0.17;
            innerHalo[i].at((float) (Math.cos(a) * 0.38 * s), h + 0.62f * s + bob, (float) (Math.sin(a) * 0.38 * s))
                    .size(0.1f * s).rot(new Quaternionf().rotationXYZ((float) t * 0.2f, (float) a, 0.4f));
        }
        // canh long vu hai lop
        float flap = (float) (Math.sin(t * (r ? 0.32 : 0.16)) * (r ? 0.28 : 0.14));
        for (int sd = 0; sd < 2; sd++) {
            float sg = sd == 0 ? 1 : -1;
            Vector3f root = new Vector3f(sg * 0.22f * s, 1.55f * s + bob, -0.3f * s);
            Vector3f top = new Vector3f(sg * (1.4f + flap * 2.4f) * s, (2.6f + flap * 2.0f) * s + bob, -0.5f * s);
            bar(wingBone[sd][0], root, top, 0.1f * s);
            for (int i = 0; i < FEATHERS; i++) {
                float f = i / (float) (FEATHERS - 1);
                float ang = 0.3f + f * 1.55f + flap;
                float len = (2.2f - 0.7f * Math.abs(f - 0.35f) * 2.0f) * s;
                Vector3f base = new Vector3f(root).lerp(top, 1f - f * 0.85f);
                Vector3f dir = new Vector3f(sg * (float) Math.sin(ang), (float) Math.cos(ang) * 0.55f - 0.1f * f, -0.4f * f);
                dir.normalize();
                Vector3f tip = new Vector3f(base).add(new Vector3f(dir).mul(len));
                bar(feather[sd][i], base, tip, (0.16f - 0.05f * f) * s);
                Vector3f tip2 = new Vector3f(base).add(new Vector3f(dir).mul(len * 0.62f)).add(0, -0.12f * s, 0);
                bar(feather[sd][FEATHERS + i], base, tip2, 0.2f * s);
            }
        }
        // tinh the xoay
        for (int i = 0; i < ORB; i++) {
            double a = Math.PI * 2 * i / ORB - t * 0.09;
            float y = (float) (h * 0.55 + Math.sin(t * 0.15 + i * 1.6) * 0.35 * s) + lift * 0.5f;
            orbs[i].at((float) (Math.cos(a) * 1.35 * s), y, (float) (Math.sin(a) * 1.35 * s)).size(0.3f * s)
                    .rot(new Quaternionf().rotationXYZ((float) (t * 0.25), (float) (t * 0.2), 0.785f));
        }
        // kiem bay quanh
        for (int i = 0; i < SWORDS; i++) {
            double a = Math.PI * 2 * i / SWORDS + t * 0.05;
            float y = h * 0.75f + (float) Math.sin(t * 0.1 + i * 2.1) * 0.25f * s + lift * 0.5f;
            swords[i].at((float) (Math.cos(a) * 1.9 * s), y, (float) (Math.sin(a) * 1.9 * s)).size(1.3f * s)
                    .rot(new Quaternionf().rotationY((float) (-a + Math.PI / 2)).rotateZ(0.785f + (r ? 0.5f : 0f)));
        }
        if (!fullBody) {
            return;
        }
        // chien binh giap tru
        float sw = moving ? (float) (Math.sin(walk) * 0.7) : (float) (Math.sin(t * 0.07) * 0.04);
        float armSwing = r ? -2.5f : sw;
        float br = (float) Math.sin(t * 0.08) * 0.02f * s;
        legL.at(-0.16f * s, 0.9f * s, 0).size(0.3f * s, 0.8f * s, 0.3f * s).rot(new Quaternionf().rotationX(sw * 0.8f));
        legR.at(0.16f * s, 0.9f * s, 0).size(0.3f * s, 0.8f * s, 0.3f * s).rot(new Quaternionf().rotationX(-sw * 0.8f));
        shin[0].at(-0.16f * s, 0.42f * s, sw * 0.18f * s).size(0.27f * s, 0.55f * s, 0.27f * s);
        shin[1].at(0.16f * s, 0.42f * s, -sw * 0.18f * s).size(0.27f * s, 0.55f * s, 0.27f * s);
        boot[0].at(-0.16f * s, 0.1f * s, 0.06f * s + sw * 0.2f * s).size(0.32f * s, 0.2f * s, 0.5f * s);
        boot[1].at(0.16f * s, 0.1f * s, 0.06f * s - sw * 0.2f * s).size(0.32f * s, 0.2f * s, 0.5f * s);
        abdomen.at(0, 1.25f * s + br, 0).size(0.5f * s, 0.4f * s, 0.3f * s);
        belt.at(0, 1.08f * s, 0).size(0.56f * s, 0.1f * s, 0.34f * s);
        torso.at(0, 1.65f * s + br, 0).size(0.74f * s, 0.62f * s, 0.38f * s);
        core.at(0, 1.66f * s + br, 0.2f * s).size((0.15f + 0.03f * (float) Math.sin(t * 0.3)) * s)
                .rot(new Quaternionf().rotationXYZ((float) t * 0.1f, (float) t * 0.13f, 0.7f));
        head.at(0, 2.18f * s, 0).size(0.5f * s).rot(new Quaternionf().rotationY((float) (Math.sin(t * 0.05) * 0.15)));
        crest.at(0, 2.5f * s, -0.05f * s).size(0.1f * s, 0.3f * s, 0.5f * s);
        for (int i = 0; i < 2; i++) {
            float sg = i == 0 ? -1 : 1;
            horn[i].at(sg * 0.3f * s, 2.42f * s, 0).size(0.1f * s, 0.45f * s, 0.1f * s).rot(new Quaternionf().rotationZ(sg * -0.45f));
            eye[i].at(sg * 0.12f * s, 2.2f * s, 0.26f * s).size(0.12f * s, 0.06f * s, 0.04f * s);
            pauldron[i].at(sg * 0.52f * s, 1.92f * s + br, 0).size(0.4f * s, 0.2f * s, 0.46f * s)
                    .rot(new Quaternionf().rotationZ(sg * -0.3f));
        }
        armL.at(-0.52f * s, 1.58f * s, 0).size(0.2f * s, 0.55f * s, 0.2f * s).rot(new Quaternionf().rotationX(-armSwing * 0.6f));
        armR.at(0.52f * s, 1.58f * s, 0).size(0.2f * s, 0.55f * s, 0.2f * s).rot(new Quaternionf().rotationX(armSwing * 0.6f));
        foreArm[0].at(-0.52f * s, 1.12f * s, 0.05f * s * Math.max(0f, -armSwing)).size(0.24f * s, 0.45f * s, 0.24f * s)
                .rot(new Quaternionf().rotationX(-armSwing * 0.6f));
        foreArm[1].at(0.52f * s, 1.12f * s, 0.05f * s * Math.max(0f, armSwing)).size(0.24f * s, 0.45f * s, 0.24f * s)
                .rot(new Quaternionf().rotationX(armSwing * 0.6f));
        for (int i = 0; i < cape.length; i++) {
            float sway = 0.18f + (moving ? 0.25f : 0.05f) + (float) Math.sin(t * 0.1 + i) * 0.06f;
            cape[i].at((i - 1) * 0.3f * s, 1.3f * s, -0.24f * s - sway * 0.4f * s).size(0.3f * s, 1.15f * s, 0.05f * s)
                    .rot(new Quaternionf().rotationX(sway));
        }
        if (weapon != null) {
            weapon.at(0.6f * s, r ? 2.3f * s : 1.0f * s, 0.5f * s).size(1.7f * s)
                    .rot(new Quaternionf().rotationX(r ? -0.4f : 0.8f).rotateZ(0.4f));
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
        moving = moved > 0.02;
        walk += Math.min(1.2, moved * 2.2);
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
