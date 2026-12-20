package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Mo hinh RONG TAY (western dragon) 3D cho boss: than cuong trang, co cong, dau co sung - rang - mat sang, duoi uon luon,
 * bon chan, doi canh xuong co mang, lua phun khi ra chieu, vong hao quang khi thuc tinh. Hoan toan la Display Entity.
 */
public final class WesternDragonEffect extends ActiveEffect implements BossVisual {

    private final LivingEntity boss;
    private final Model model;
    private final float u;
    private final boolean awakened;
    private final List<Material> mats;
    private final Color glow;
    private final Color accent;

    private final Part[] torso = new Part[3];
    private final Part[] neck = new Part[4];
    private final Part[] tail = new Part[8];
    private final Part[][] leg = new Part[4][3];
    private final Part[][] arm = new Part[2][2];
    private final Part[][] finger = new Part[2][4];
    private final Part[][] mem = new Part[2][3];
    private final Part[] spine = new Part[6];
    private final Part[] teeth = new Part[4];
    private final Part[] horn = new Part[4];
    private final Part[] eye = new Part[2];
    private final Part[] crest = new Part[3];
    private final Part[] blade = new Part[2];
    private final Part[] ring = new Part[12];
    private final Part[] flame = new Part[5];
    private Part belly;
    private Part skull;
    private Part snout;
    private Part jaw;
    private Part core;
    private int raised;

    public WesternDragonEffect(AstraxSkillWeapon plugin, LivingEntity boss, List<Material> blocks, Color glow, Color accent,
                               double scale, boolean awakened) {
        super(plugin, boss);
        this.boss = boss;
        this.u = (float) Math.max(0.5, scale) * 0.55f;
        this.awakened = awakened;
        this.glow = glow;
        this.accent = accent;
        this.mats = blocks.isEmpty() ? List.of(Material.BLACK_CONCRETE, Material.PURPLE_CONCRETE, Material.CRYING_OBSIDIAN, Material.PURPLE_STAINED_GLASS) : blocks;
        this.model = new Model(plugin, boss.getLocation());
        model.budget(plugin.getConfig().getInt("boss.dragon-parts", 110));
        build();
        place();
        model.flush(fx().interval());
    }

    private Part mk(int mat, boolean bright) {
        return model.block(mats.get(Math.floorMod(mat, mats.size()))).glow(bright ? accent : glow);
    }

    private void build() {
        // than, dau, canh, chan: la phan quan trong nhat nen tao truoc (chat luong thap se bo bot phan trang tri o cuoi)
        for (int i = 0; i < 3; i++) {
            torso[i] = mk(0, false);
        }
        skull = mk(0, false);
        snout = mk(0, false);
        jaw = mk(2, false);
        for (int sd = 0; sd < 2; sd++) {
            for (int i = 0; i < 2; i++) {
                arm[sd][i] = mk(2, false);
            }
            for (int i = 0; i < 4; i++) {
                finger[sd][i] = mk(2, false);
            }
            for (int i = 0; i < 3; i++) {
                mem[sd][i] = mk(3, false);
            }
        }
        for (int k = 0; k < 4; k++) {
            leg[k][0] = mk(0, false);
            leg[k][1] = mk(0, false);
            leg[k][2] = mk(2, false);
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i] = mk(0, false);
        }
        for (int i = 0; i < neck.length; i++) {
            neck[i] = mk(0, false);
        }
        belly = mk(1, false);
        for (int i = 0; i < eye.length; i++) {
            eye[i] = mk(1, true);
        }
        for (int i = 0; i < horn.length; i++) {
            horn[i] = mk(2, false);
        }
        for (int i = 0; i < teeth.length; i++) {
            teeth[i] = mk(1, true);
        }
        for (int i = 0; i < spine.length; i++) {
            spine[i] = mk(1, i % 2 == 1);
        }
        for (int i = 0; i < crest.length; i++) {
            crest[i] = mk(2, false);
        }
        for (int i = 0; i < blade.length; i++) {
            blade[i] = mk(1, true);
        }
        core = mk(1, true);
        for (int i = 0; i < flame.length; i++) {
            flame[i] = mk(1, true);
        }
        for (int i = 0; i < ring.length; i++) {
            ring[i] = mk(1, true);
        }
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    @Override
    public void raise(int ticks) {
        raised = Math.max(raised, ticks);
    }

    @Override
    public void retire() {
        finish();
    }

    private static float sn(double x) {
        return (float) Math.sin(x);
    }

    private Vector3f p(float x, float y, float z) {
        return new Vector3f(x * u, y * u, z * u);
    }

    private static void bar(Part q, Vector3f a, Vector3f b, float w) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length();
        if (len < 1.0E-4f) {
            len = 1.0E-4f;
            d.set(0, 1, 0);
        }
        d.div(len);
        q.at((a.x + b.x) / 2f, (a.y + b.y) / 2f, (a.z + b.z) / 2f).size(w, len, w)
                .rot(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z));
    }

    private void place() {
        float t = age;
        boolean r = raised > 0;
        boolean moving = boss.getVelocity().lengthSquared() > 0.004;
        float breath = sn(t * 0.08) * 0.05f;
        float hover = sn(t * 0.06) * 0.12f + (r ? 0.25f : 0f);
        // ---- than
        torso[0].at(p(0, 1.95f + hover + breath, 0.7f)).size(1.6f * u, 1.5f * u, 1.5f * u);
        torso[1].at(p(0, 1.85f + hover, -0.4f)).size(1.4f * u, 1.3f * u, 1.4f * u);
        torso[2].at(p(0, 1.75f + hover, -1.4f)).size(1.2f * u, 1.15f * u, 1.2f * u);
        belly.at(p(0, 1.2f + hover, -0.1f)).size(0.9f * u, 0.2f * u, 3.4f * u);
        for (int k = 0; k < spine.length; k++) {
            float z = 1.3f - k * 0.55f;
            float y = (k < 2 ? 2.85f : k < 4 ? 2.65f : 2.45f) + hover;
            spine[k].at(p(0, y + 0.1f * sn(t * 0.2 + k), z)).size(0.18f * u, (0.55f - k * 0.04f) * u, 0.3f * u)
                    .rot(new Quaternionf().rotationX(-0.35f));
        }
        core.at(p(0, 2.0f + hover, 1.5f)).size((0.42f + 0.06f * sn(t * 0.3)) * u)
                .rot(new Quaternionf().rotationXYZ(t * 0.07f, t * 0.09f, 0.5f));
        // ---- co + dau
        Vector3f[] n = new Vector3f[5];
        float[][] base = {{0, 2.3f, 1.3f}, {0, 2.8f, 1.8f}, {0, 3.3f, 2.2f}, {0, 3.7f, 2.6f}, {0, 3.85f, 3.0f}};
        for (int i = 0; i < 5; i++) {
            float sway = sn(t * 0.05 + i * 0.4) * 0.12f * i;
            n[i] = p(sway, base[i][1] + hover + (r ? 0.15f * i : 0f), base[i][2] + (r ? 0.1f * i : 0f));
        }
        for (int i = 0; i < 4; i++) {
            bar(neck[i], n[i], n[i + 1], (0.95f - i * 0.1f) * u);
        }
        Vector3f hc = new Vector3f(n[4]).add(p(0, 0.05f, 0.35f));
        Quaternionf hq = new Quaternionf().rotationX(r ? 0.05f : 0.22f);
        skull.at(hp(hc, hq, 0, 0.1f, 0)).size(0.95f * u, 0.8f * u, 1.1f * u).rot(hq);
        snout.at(hp(hc, hq, 0, -0.05f, 0.9f)).size(0.65f * u, 0.5f * u, 0.9f * u).rot(hq);
        float open = r ? 0.65f : 0.12f + 0.04f * sn(t * 0.1);
        Quaternionf jq = new Quaternionf(hq).rotateX(open);
        Vector3f jc = hp(hc, hq, 0, -0.35f, 0.25f).add(jq.transform(p(0, 0, 0.55f)));
        jaw.at(jc).size(0.55f * u, 0.18f * u, 1.0f * u).rot(jq);
        for (int i = 0; i < 4; i++) {
            float sg = i % 2 == 0 ? 1 : -1;
            teeth[i].at(hp(hc, hq, sg * 0.22f, -0.35f, i < 2 ? 0.7f : 1.2f)).size(0.08f * u, 0.24f * u, 0.08f * u).rot(hq);
        }
        for (int sd = 0; sd < 2; sd++) {
            float sg = sd == 0 ? 1 : -1;
            bar(horn[sd], hp(hc, hq, sg * 0.3f, 0.4f, -0.3f), hp(hc, hq, sg * 0.6f, 1.0f, -1.3f), 0.17f * u);
            bar(horn[2 + sd], hp(hc, hq, sg * 0.5f, 0.0f, 0.1f), hp(hc, hq, sg * 0.95f, 0.1f, -0.45f), 0.12f * u);
            eye[sd].at(hp(hc, hq, sg * 0.5f, 0.2f, 0.4f)).size((r ? 0.26f : 0.18f) * u).rot(hq);
        }
        for (int k = 0; k < crest.length; k++) {
            crest[k].at(hp(hc, hq, 0, 0.5f, -0.3f - k * 0.35f)).size(0.12f * u, 0.42f * u, 0.12f * u)
                    .rot(new Quaternionf(hq).rotateX(-0.5f));
        }
        // ---- duoi
        Vector3f prev = p(0, 1.7f + hover, -2.0f);
        for (int j = 0; j < tail.length; j++) {
            float x = sn(t * 0.09 - (j + 1) * 0.55) * 0.14f * (j + 1);
            Vector3f nx = p(x, 1.6f + hover - (j + 1) * 0.11f + (j > 4 ? (j - 4) * 0.1f : 0f), -2.0f - (j + 1) * 0.95f);
            bar(tail[j], prev, nx, (1.0f - j * 0.1f) * u);
            prev = nx;
        }
        blade[0].at(prev).size(0.75f * u, 0.12f * u, 0.75f * u).rot(new Quaternionf().rotationY(0.785f));
        blade[1].at(prev).size(0.12f * u, 0.75f * u, 0.75f * u).rot(new Quaternionf().rotationY(0.785f));
        // ---- chan
        float[][] anchor = {{0.85f, 1.5f, 0.95f}, {-0.85f, 1.5f, 0.95f}, {0.85f, 1.55f, -1.4f}, {-0.85f, 1.55f, -1.4f}};
        for (int k = 0; k < 4; k++) {
            boolean front = k < 2;
            float sg = anchor[k][0] > 0 ? 1 : -1;
            float stride = moving ? sn(t * 0.35 + (k == 0 || k == 3 ? 0 : Math.PI)) * 0.45f : 0f;
            float lift = moving ? Math.max(0f, sn(t * 0.35 + (k == 0 || k == 3 ? 0 : Math.PI))) * 0.25f : 0f;
            Vector3f a = p(anchor[k][0], anchor[k][1] + hover, anchor[k][2]);
            Vector3f kn = front ? p(sg * 1.15f, 0.8f + hover * 0.5f, 1.35f + stride * 0.5f) : p(sg * 1.05f, 0.85f + hover * 0.5f, -1.9f + stride * 0.5f);
            Vector3f ft = front ? p(sg * 1.0f, 0.2f + lift, 1.05f + stride) : p(sg * 1.0f, 0.2f + lift, -1.5f + stride);
            bar(leg[k][0], a, kn, (front ? 0.42f : 0.55f) * u);
            bar(leg[k][1], kn, ft, (front ? 0.32f : 0.38f) * u);
            leg[k][2].at(ft.x, ft.y - 0.08f * u, ft.z + (front ? 0.25f : 0.3f) * u).size((front ? 0.5f : 0.6f) * u, 0.22f * u, (front ? 0.8f : 0.9f) * u);
        }
        // ---- canh
        float angle = (sn(t * (r ? 0.38 : 0.14)) * (r ? 0.7f : 0.45f)) + 0.15f;
        float[][] el = {{2.0f, 1.6f, -0.4f}, {4.4f, 2.6f, -1.0f}};
        float[][] tips = {{7.6f, 1.6f, -2.2f}, {6.8f, -0.4f, -4.4f}, {4.8f, -1.6f, -5.4f}, {2.4f, -1.2f, -4.8f}};
        for (int sd = 0; sd < 2; sd++) {
            float sg = sd == 0 ? 1 : -1;
            Quaternionf fq = new Quaternionf().rotationZ(sg * angle);
            Vector3f sh = p(sg * 0.75f, 2.55f + hover, 0.45f);
            Vector3f elb = wing(fq, sh, sg, el[0]);
            Vector3f wr = wing(fq, sh, sg, el[1]);
            bar(arm[sd][0], sh, elb, 0.3f * u);
            bar(arm[sd][1], elb, wr, 0.26f * u);
            Vector3f[] tp = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                tp[i] = wing(fq, sh, sg, tips[i]);
                bar(finger[sd][i], wr, tp[i], 0.13f * u);
            }
            for (int i = 0; i < 3; i++) {
                membrane(mem[sd][i], wr, tp[i], tp[i + 1]);
            }
        }
        // ---- trang tri: lua phun + hao quang
        Vector3f mouth = hp(hc, hq, 0, -0.25f, 1.4f);
        Vector3f fd = hq.transform(new Vector3f(0, -0.15f, 1f));
        for (int k = 0; k < flame.length; k++) {
            float sz = (0.5f + 0.35f * k) * u;
            flame[k].show(r);
            flame[k].at(new Vector3f(mouth).add(new Vector3f(fd).mul((1.0f + k * 1.1f) * u)).add(0, sn(t * 0.7 + k) * 0.15f * u, 0))
                    .size(sz).rot(new Quaternionf().rotationXYZ(t * 0.2f + k, t * 0.17f, k));
        }
        for (int i = 0; i < ring.length; i++) {
            ring[i].show(awakened);
            double ang = Math.PI * 2 * i / ring.length + t * 0.03;
            ring[i].at(p((float) Math.cos(ang) * 2.0f, 3.9f + (float) Math.sin(ang) * 2.0f + hover, 1.0f))
                    .size(0.26f * u).rot(new Quaternionf().rotationXYZ(0.5f, (float) ang, 0.3f));
        }
    }

    private Vector3f hp(Vector3f c, Quaternionf q, float x, float y, float z) {
        return new Vector3f(c).add(q.transform(p(x, y, z)));
    }

    private Vector3f wing(Quaternionf fq, Vector3f shoulder, float sg, float[] rel) {
        Vector3f v = p(sg * rel[0], rel[1], rel[2]);
        fq.transform(v);
        return v.add(shoulder);
    }

    /** Mang canh: hinh chu nhat det nam giua co tay va hai dau ngon. */
    private void membrane(Part q, Vector3f wrist, Vector3f a, Vector3f b) {
        Vector3f mid = new Vector3f(a).add(b).mul(0.5f);
        Vector3f x = new Vector3f(b).sub(a);
        float chord = x.length();
        Vector3f z = new Vector3f(mid).sub(wrist);
        float depth = z.length();
        if (chord < 1.0E-4f || depth < 1.0E-4f) {
            q.show(false);
            return;
        }
        x.div(chord);
        Vector3f nrm = new Vector3f(x).cross(z).normalize();
        Vector3f z2 = new Vector3f(nrm).cross(x).normalize();
        Quaternionf rq = new Quaternionf().setFromNormalized(new Matrix3f(x, nrm, z2));
        Vector3f c = new Vector3f(wrist).add(new Vector3f(z).mul(0.62f));
        q.show(true);
        q.at(c).size(chord * 0.62f, 0.05f * u, depth * 0.72f).rot(rq);
    }

    @Override
    protected void tick(int dt) {
        if (!boss.isValid() || boss.isDead()) {
            finish();
            return;
        }
        if (raised > 0) {
            raised = Math.max(0, raised - dt);
        }
        model.moveTo(boss.getLocation());
        model.rotation(new Quaternionf().rotationY((float) -Math.toRadians(boss.getLocation().getYaw())));
        place();
        model.flush(dt);
    }

    @Override
    protected void onStop() {
        model.remove();
    }
}
