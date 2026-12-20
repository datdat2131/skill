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
            case TREE -> 54;
            case CRYSTAL -> 53;
        };
        if (shape != Shape.DRAGON) {
            model.budget(plugin.getConfig().getInt("boss.shape-parts", 70));
        }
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

    private static void bar(Part p, Vector3f a, Vector3f b, float w) {
        bar(p, a.x, a.y, a.z, b.x, b.y, b.z, w);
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
        float u = s;
        boolean r = raised > 0;
        int k = 0;
        // than cay xoan, thu nho dan
        Vector3f prev = new Vector3f(0, 0, 0);
        float[] w = {2.0f, 1.7f, 1.4f, 1.1f};
        for (int i = 1; i <= 4; i++) {
            Vector3f nx = new Vector3f(sn(t * 0.04 + i) * 0.14f * i * u, 1.15f * i * u, cs(t * 0.035 + i * 1.3) * 0.1f * i * u);
            bar(ps[k++], prev, nx, w[i - 1] * u);
            prev = nx;
        }
        Vector3f crown = prev;
        // guong mat tren than
        float eye = r ? 0.45f : 0.28f;
        for (int i = 0; i < 2; i++) {
            float sg = i == 0 ? -1 : 1;
            ps[k++].at(sg * 0.38f * u, 3.3f * u, 0.7f * u).size(eye * u, eye * 0.6f * u, 0.1f * u)
                    .rot(new Quaternionf().rotationZ(sg * 0.25f));
        }
        ps[k++].at(0, 2.55f * u, 0.72f * u).size(0.95f * u, (r ? 0.7f : 0.28f) * u, 0.2f * u);
        for (int i = 0; i < 2; i++) {
            float sg = i == 0 ? -1 : 1;
            ps[k++].at(sg * 0.4f * u, 3.65f * u, 0.7f * u).size(0.6f * u, 0.1f * u, 0.12f * u).rot(new Quaternionf().rotationZ(sg * -0.35f));
        }
        // re bo ra ngoai
        for (int i = 0; i < 6; i++) {
            float ang = (float) (Math.PI * 2 * i / 6) + 0.4f;
            float reach = (2.8f + (r ? 1.0f : 0f) + 0.3f * sn(t * 0.1 + i)) * u;
            Vector3f a = new Vector3f(cs(ang) * 0.6f * u, 0.9f * u, sn(ang) * 0.6f * u);
            Vector3f m = new Vector3f(cs(ang) * reach * 0.55f, 0.75f * u, sn(ang) * reach * 0.55f);
            Vector3f e = new Vector3f(cs(ang) * reach, 0.05f, sn(ang) * reach);
            bar(ps[k++], a, m, 0.6f * u);
            bar(ps[k++], m, e, 0.38f * u);
        }
        // canh va canh phu
        Vector3f[] tip = new Vector3f[6];
        for (int i = 0; i < 6; i++) {
            float ang = (float) (Math.PI * 2 * i / 6) + sn(t * 0.03) * 0.15f;
            Vector3f a = new Vector3f(crown).add(cs(ang) * 0.5f * u, 0.1f * u, sn(ang) * 0.5f * u);
            tip[i] = new Vector3f(crown).add(cs(ang) * 3.3f * u, (1.2f + sn(t * 0.08 + i) * 0.4f) * u, sn(ang) * 3.3f * u);
            bar(ps[k++], a, tip[i], 0.45f * u);
            Vector3f mid = new Vector3f(a).lerp(tip[i], 0.55f);
            Vector3f sub = new Vector3f(mid).add(cs(ang + 0.7f) * 1.4f * u, 1.0f * u, sn(ang + 0.7f) * 1.4f * u);
            bar(ps[k++], mid, sub, 0.25f * u);
        }
        // tan la phat sang
        for (int i = 0; i < 8; i++) {
            float ang = (float) (Math.PI * 2 * i / 8) + t * 0.008f;
            ps[k++].at(cs(ang) * 2.7f * u, crown.y + (1.0f + (i % 2) * 0.9f) * u, sn(ang) * 2.7f * u)
                    .size(1.9f * u, 1.1f * u, 1.9f * u).rot(new Quaternionf().rotationY(ang));
        }
        for (int i = 0; i < 3; i++) {
            ps[k++].at(cs(i * 2.1f) * 0.7f * u, crown.y + (2.2f + 0.4f * i) * u, sn(i * 2.1f) * 0.7f * u)
                    .size((2.0f - i * 0.3f) * u, 1.3f * u, (2.0f - i * 0.3f) * u);
        }
        // bao tu bay quanh
        for (int i = 0; i < 6; i++) {
            float ang = (float) (Math.PI * 2 * i / 6) + t * 0.03f;
            ps[k++].at(cs(ang) * 3.6f * u, (1.0f + 0.9f * sn(t * 0.09 + i * 2)) * u, sn(ang) * 3.6f * u)
                    .size(0.4f * u).rot(new Quaternionf().rotationXYZ(t * 0.1f, t * 0.12f, 0.6f));
        }
        // day leo rung
        for (int i = 0; i < 4; i++) {
            Vector3f a = new Vector3f(tip[i].x, tip[i].y - 0.1f * u, tip[i].z);
            Vector3f e = new Vector3f(a.x + sn(t * 0.07 + i) * 0.3f * u, a.y - 2.0f * u, a.z);
            bar(ps[k++], a, e, 0.12f * u);
        }
    }

    private void crystal() {
        float t = age;
        float u = s;
        boolean r = raised > 0;
        float h = 2.6f * u + 0.35f * u * sn(t * 0.07);
        int k = 0;
        // vien ngoc: ba khoi xoay long nhau
        ps[k++].at(0, h, 0).size((1.7f + 0.2f * sn(t * 0.2)) * u).rot(new Quaternionf().rotationXYZ(t * 0.05f, t * 0.08f, 0.6f));
        ps[k++].at(0, h, 0).size(1.2f * u).rot(new Quaternionf().rotationXYZ(-t * 0.07f, t * 0.05f, 0.9f));
        ps[k++].at(0, h, 0).size((0.7f + 0.15f * sn(t * 0.35)) * u).rot(new Quaternionf().rotationXYZ(t * 0.11f, -t * 0.09f, 0.3f));
        // tru pha le moc tu mat dat
        for (int i = 0; i < 8; i++) {
            float ang = (float) (Math.PI * 2 * i / 8) + 0.2f;
            Vector3f a = new Vector3f(cs(ang) * 2.0f * u, 0, sn(ang) * 2.0f * u);
            Vector3f e = new Vector3f(cs(ang) * 1.2f * u, (3.2f + 0.4f * sn(t * 0.05 + i)) * u, sn(ang) * 1.2f * u);
            bar(ps[k++], a, e, 0.55f * u);
        }
        for (int i = 0; i < 8; i++) {
            float ang = (float) (Math.PI * 2 * i / 8) + 0.6f;
            Vector3f a = new Vector3f(cs(ang) * 3.2f * u, 0, sn(ang) * 3.2f * u);
            Vector3f e = new Vector3f(cs(ang) * 2.6f * u, (1.6f + 0.3f * sn(t * 0.07 + i)) * u, sn(ang) * 2.6f * u);
            bar(ps[k++], a, e, 0.35f * u);
        }
        // ba vong ma phap
        for (int rr = 0; rr < 3; rr++) {
            Quaternionf tilt = new Quaternionf().rotationXYZ(0.6f * (rr - 1) + t * 0.01f * rr, t * 0.02f * (rr + 1), 0.5f * (rr - 1));
            float rad = (2.2f + rr * 0.9f) * u;
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2 * i / 8 + t * (0.1 + rr * 0.06) * (rr % 2 == 0 ? 1 : -1);
                Vector3f v = new Vector3f(cs(ang) * rad, 0, sn(ang) * rad);
                tilt.transform(v);
                ps[k++].at(v.x, h + v.y, v.z).size(0.9f * u, 0.15f * u, 0.5f * u).rot(new Quaternionf(tilt).rotateY((float) -ang));
            }
        }
        // manh pha le bay
        for (int i = 0; i < 8; i++) {
            double ang = Math.PI * 2 * i / 8 - t * 0.12;
            float rr = (4.4f + 0.5f * sn(t * 0.1 + i)) * u;
            float y = h + (1.4f * sn(t * 0.08 + i * 0.9)) * u;
            ps[k++].at(cs(ang) * rr, y, sn(ang) * rr).size(0.35f * u, (r ? 1.8f : 1.2f) * u, 0.35f * u)
                    .rot(new Quaternionf().rotationXYZ(0.3f, (float) ang, t * 0.05f));
        }
        // tia sang tren cao + dia ma phap duoi dat
        ps[k++].at(0, h + 4.5f * u, 0).size((0.22f + 0.06f * sn(t * 0.3)) * u, 7.0f * u, (0.22f + 0.06f * sn(t * 0.3)) * u);
        ps[k++].at(0, 0.08f, 0).size(6.4f * u, 0.06f * u, 6.4f * u).rot(new Quaternionf().rotationY(t * 0.02f));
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
        if (shape != Shape.DRAGON) {
            model.rotation(new Quaternionf().rotationY((float) -Math.toRadians(boss.getLocation().getYaw())));
        }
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
