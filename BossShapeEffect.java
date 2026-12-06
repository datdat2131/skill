package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Mo hinh 3D day du cho boss khong phai nguoi: RONG (than ran theo vet di, canh vo), CAY (than cay co mat quai vat,
 * canh va re), PHA LE (loi + vong ma phap + manh bay). Sinh vat that vo hinh, chi la hinh anh cua Display Entity.
 */
public final class BossShapeEffect extends ActiveEffect implements BossVisual {

    public enum Shape { DRAGON, TREE, CRYSTAL }

    private static final int SEGS = 18;

    private final LivingEntity boss;
    private final Shape shape;
    private final float s;
    private final Model model;
    private final Part[] ps;
    private final Deque<float[]> trail = new ArrayDeque<>();
    private int raised;

    public BossShapeEffect(AstraxSkillWeapon plugin, LivingEntity boss, Shape shape, List<Material> blocks, Color glow,
                           Color accent, double scale) {
        super(plugin, boss);
        this.boss = boss;
        this.shape = shape;
        this.s = (float) Math.max(0.6, scale);
        this.model = new Model(plugin, boss.getLocation());
        List<Material> b = blocks.isEmpty() ? List.of(Material.OBSIDIAN, Material.GOLD_BLOCK) : blocks;
        int n = switch (shape) {
            case DRAGON -> SEGS + 14;
            case TREE -> 26;
            case CRYSTAL -> 33;
        };
        ps = new Part[n];
        for (int i = 0; i < n; i++) {
            ps[i] = model.block(b.get(i % b.size())).glow(i % 3 == 2 ? accent : glow);
        }
        for (int i = 0; i < 90; i++) {
            trail.add(new float[]{0, 0, 0});
        }
        lastX = boss.getLocation().getX();
        lastY = boss.getLocation().getY();
        lastZ = boss.getLocation().getZ();
        place();
        model.flush(fx().interval());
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

    private static float cs(double x) {
        return (float) Math.cos(x);
    }

    private static void bar(Part p, float ax, float ay, float az, float bx, float by, float bz, float w) {
        float dx = bx - ax;
        float dy = by - ay;
        float dz = bz - az;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4f) {
            len = 1.0E-4f;
        }
        p.at((ax + bx) / 2f, (ay + by) / 2f, (az + bz) / 2f).size(w, len, w)
                .rot(new Quaternionf().rotationTo(0, 1, 0, dx / len, dy / len, dz / len));
    }

    private void place() {
        switch (shape) {
            case DRAGON -> dragon();
            case TREE -> tree();
            case CRYSTAL -> crystal();
        }
    }

    /** Doi diem cuc bo (x ben, y cao, z truoc mat) sang toa do the gioi theo huong nhin cua boss. */
    private Vector3f rot(float x, float y, float z) {
        Vector3f v = new Vector3f(x, y, z);
        new Quaternionf().rotationY((float) -Math.toRadians(boss.getLocation().getYaw())).transform(v);
        return v;
    }

    private void dragon() {
        float t = age;
        float h = 1.2f * s;
        // than: cac diem vet di (tuong doi vi tri boss)
        Vector3f[] pt = new Vector3f[SEGS + 1];
        float[][] hist = trail.toArray(new float[0][]);
        for (int i = 0; i <= SEGS; i++) {
            int idx = Math.min(hist.length - 1, i * 4);
            float[] hp = hist[hist.length - 1 - idx];
            float u = i / (float) SEGS;
            pt[i] = new Vector3f(hp[0] + sn(t * 0.12 - i * 0.7) * 0.5f * s * u, h + hp[1] - u * 0.4f * s + sn(t * 0.1 - i * 0.6) * 0.5f * s * u, hp[2]);
        }
        for (int i = 0; i < SEGS; i++) {
            float u = i / (float) SEGS;
            bar(ps[i], pt[i].x, pt[i].y, pt[i].z, pt[i + 1].x, pt[i + 1].y, pt[i + 1].z, (1.1f - u * 0.8f) * s * 0.8f);
        }
        float open = raised > 0 ? 0.55f : 0.15f;
        Vector3f head = rot(0, h + 0.2f * s, 0.8f * s);
        ps[SEGS].at(head.x, head.y, head.z).size(1.3f * s, 1.0f * s, 1.6f * s)
                .rot(new Quaternionf().rotationY((float) -Math.toRadians(boss.getLocation().getYaw())));
        Vector3f jaw = rot(0, h - 0.4f * s, 1.4f * s);
        ps[SEGS + 1].at(jaw.x, jaw.y, jaw.z).size(1.0f * s, 0.3f * s, 1.3f * s)
                .rot(new Quaternionf().rotationY((float) -Math.toRadians(boss.getLocation().getYaw())).rotateX(open));
        for (int k = 0; k < 2; k++) {
            float sg = k == 0 ? 1 : -1;
            Vector3f a = rot(sg * 0.45f * s, h + 0.7f * s, 0.4f * s);
            Vector3f b = rot(sg * 0.75f * s, h + 1.6f * s, -0.8f * s);
            bar(ps[SEGS + 2 + k], a.x, a.y, a.z, b.x, b.y, b.z, 0.2f * s);
            Vector3f e = rot(sg * 0.4f * s, h + 0.4f * s, 1.5f * s);
            ps[SEGS + 4 + k].at(e.x, e.y, e.z).size(0.25f * s);
        }
        float flap = sn(t * (raised > 0 ? 0.4 : 0.18)) * 0.9f;
        for (int sd = 0; sd < 2; sd++) {
            float sg = sd == 0 ? 1 : -1;
            for (int k = 0; k < 4; k++) {
                Vector3f a = rot(sg * 0.7f * s, h + 0.6f * s, -0.4f * s - k * 0.15f * s);
                Vector3f b = rot(sg * (3.2f + k * 1.3f) * s, h + (1.8f - k * 0.35f + flap) * s, -(1.2f + k * 1.5f) * s);
                bar(ps[SEGS + 6 + sd * 4 + k], a.x, a.y, a.z, b.x, b.y, b.z, 0.26f * s);
            }
        }
    }

    private void tree() {
        float t = age;
        float sway = sn(t * 0.05) * 0.15f;
        for (int i = 0; i < 3; i++) {
            Vector3f c = rot(sway * i * 0.4f, (0.9f + i * 1.7f) * s, 0);
            ps[i].at(c.x, c.y, c.z).size((1.7f - i * 0.2f) * s, 1.8f * s, (1.7f - i * 0.2f) * s)
                    .rot(new Quaternionf().rotationY((float) -Math.toRadians(boss.getLocation().getYaw())));
        }
        float eye = raised > 0 ? 0.45f : 0.28f;
        for (int k = 0; k < 2; k++) {
            Vector3f e = rot((k == 0 ? -0.4f : 0.4f) * s, 3.4f * s, 0.9f * s);
            ps[3 + k].at(e.x, e.y, e.z).size(eye * s);
        }
        Vector3f m = rot(0, 2.7f * s, 0.9f * s);
        ps[5].at(m.x, m.y, m.z).size(0.9f * s, (raised > 0 ? 0.6f : 0.25f) * s, 0.2f * s)
                .rot(new Quaternionf().rotationY((float) -Math.toRadians(boss.getLocation().getYaw())));
        for (int k = 0; k < 6; k++) {
            float ang = (float) (Math.PI * 2 * k / 6) + sway;
            Vector3f a = rot(cs(ang) * 0.7f * s, 3.8f * s, sn(ang) * 0.7f * s);
            Vector3f b = rot(cs(ang) * 3.0f * s, (4.8f + sn(t * 0.08 + k) * 0.5f) * s, sn(ang) * 3.0f * s);
            bar(ps[6 + k], a.x, a.y, a.z, b.x, b.y, b.z, 0.4f * s);
        }
        for (int k = 0; k < 4; k++) {
            float ang = (float) (Math.PI / 2 * k) + 0.7f;
            float reach = (2.4f + (raised > 0 ? 1.2f : 0f) + 0.3f * sn(t * 0.1 + k)) * s;
            Vector3f a = rot(cs(ang) * 0.6f * s, 0.6f * s, sn(ang) * 0.6f * s);
            Vector3f b = rot(cs(ang) * reach, 0.1f, sn(ang) * reach);
            bar(ps[12 + k], a.x, a.y, a.z, b.x, b.y, b.z, 0.5f * s);
        }
        for (int k = 0; k < 6; k++) {
            float ang = (float) (Math.PI * 2 * k / 6) + t * 0.01f;
            Vector3f c = rot(cs(ang) * 2.4f * s, (5.4f + (k % 2) * 0.8f) * s, sn(ang) * 2.4f * s);
            ps[16 + k].at(c.x, c.y, c.z).size(1.8f * s, 1.2f * s, 1.8f * s);
        }
        for (int k = 0; k < 4; k++) {
            float ang = (float) (Math.PI / 2 * k) + t * 0.03f;
            Vector3f c = rot(cs(ang) * 3.4f * s, (1.0f + 0.6f * sn(t * 0.09 + k * 2)) * s, sn(ang) * 3.4f * s);
            ps[22 + k].at(c.x, c.y, c.z).size(0.45f * s).rot(new Quaternionf().rotationXYZ(t * 0.1f, t * 0.12f, 0.6f));
        }
    }

    private void crystal() {
        float t = age;
        float h = 2.2f * s + 0.35f * s * sn(t * 0.07);
        ps[0].at(0, h, 0).size((1.6f + 0.25f * sn(t * 0.2)) * s)
                .rot(new Quaternionf().rotationXYZ(t * 0.05f, t * 0.08f, 0.6f));
        for (int r = 0; r < 3; r++) {
            Quaternionf tilt = new Quaternionf().rotationXYZ(0.6f * (r - 1) + t * 0.01f * r, t * 0.02f * (r + 1), 0.5f * (r - 1));
            float rad = (2.2f + r * 0.9f) * s;
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2 * i / 8 + t * (0.1 + r * 0.06) * (r % 2 == 0 ? 1 : -1);
                Vector3f v = new Vector3f(cs(ang) * rad, 0, sn(ang) * rad);
                tilt.transform(v);
                ps[1 + r * 8 + i].at(v.x, h + v.y, v.z).size(0.9f * s, 0.15f * s, 0.5f * s)
                        .rot(new Quaternionf(tilt).rotateY((float) -ang));
            }
        }
        for (int i = 0; i < 8; i++) {
            double ang = Math.PI * 2 * i / 8 - t * 0.12;
            float rr = (4.4f + 0.5f * sn(t * 0.1 + i)) * s;
            float y = h + (1.4f * sn(t * 0.08 + i * 0.9)) * s;
            ps[25 + i].at(cs(ang) * rr, y, sn(ang) * rr).size(0.35f * s, (raised > 0 ? 1.8f : 1.2f) * s, 0.35f * s)
                    .rot(new Quaternionf().rotationXYZ(0.3f, (float) ang, t * 0.05f));
        }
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
        if (shape == Shape.DRAGON) {
            // ghi vet di theo so tick de than ran bam theo sau
            for (int i = 0; i < dt; i++) {
                float[] last = trail.peekLast();
                trail.pollFirst();
                float[] cur = rotateBack(boss.getLocation());
                trail.addLast(cur != null ? cur : last);
            }
        }
        model.moveTo(boss.getLocation());
        place();
        model.flush(dt);
    }

    /** Luu vi tri hien tai o dang tuong doi so voi goc mo hinh (goc mo hinh = vi tri boss luc nay), xoay nguoc theo vi tri. */
    private float[] rotateBack(org.bukkit.Location now) {
        // moi diem lich su duoc luu tuyet doi roi quy ve tuong doi luc doc; o day luu offset 0 de vet tinh tu cac lan ghi truoc
        float[] last = trail.peekLast();
        if (last == null) {
            return new float[]{0, 0, 0};
        }
        // dich cac diem cu theo chuyen dong cua boss
        float dx = (float) (lastX - now.getX());
        float dz = (float) (lastZ - now.getZ());
        float dy = (float) (lastY - now.getY());
        lastX = now.getX();
        lastY = now.getY();
        lastZ = now.getZ();
        for (float[] p : trail) {
            p[0] += dx;
            p[1] += dy;
            p[2] += dz;
        }
        return new float[]{0, 0, 0};
    }

    private double lastX;
    private double lastY;
    private double lastZ;

    @Override
    protected void onStop() {
        model.remove();
    }
}
