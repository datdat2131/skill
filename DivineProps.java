package com.astrax.skillweapon.skill.divine;

import com.astrax.skillweapon.effect.Part;
import com.astrax.skillweapon.skill.divine.DivineSkill.Anchor;
import com.astrax.skillweapon.skill.divine.DivineSkill.Prop;
import com.astrax.skillweapon.skill.divine.DivineSkill.Stage;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

/** Thu vien mo hinh 3D dung chung cho ky nang Than Thanh: rong, kiem, canh, ngai vang, mat trang, dong ho... */
public final class DivineProps {

    private DivineProps() {
    }

    static float s(double x) {
        return (float) Math.sin(x);
    }

    static float c(double x) {
        return (float) Math.cos(x);
    }

    /** Dat mot khoi thanh thanh noi hai diem (cuc bo). */
    static void bar(Part p, float ax, float ay, float az, float bx, float by, float bz, float w) {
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

    private static Vector v(double x, double y, double z) {
        return new Vector(x, y, z);
    }

    // ------------------------------------------------------------------ moi truong

    /** Tran troi nhuom mau (gia lap doi mau bau troi). */
    public static Prop sky(Stage st, Anchor a, org.bukkit.Material glass, double height, float size) {
        st.paint = glass;
        Prop p = st.prop(a, v(0, height, 0), 1, 1f, (ps, s) -> ps[0].at(0, 0, 0).size(size, 0.3f, size));
        st.paint = null;
        return p.appear(24);
    }

    /** Mat dat nhuom mau hinh vuong. */
    public static Prop ground(Stage st, Anchor a, org.bukkit.Material glass, float size) {
        st.paint = glass;
        Prop p = st.prop(a, v(0, 0.06, 0), 1, 1f, (ps, s) -> ps[0].at(0, 0, 0).size(size, 0.04f, size));
        st.paint = null;
        return p.appear(20);
    }

    // ------------------------------------------------------------------ sinh vat va vat the

    /** Rong than cuon khuc: than, dau, ham, sung, mat, hai canh. 32 phan. */
    public static Prop dragon(Stage st, Anchor a, Vector off, float sc) {
        final int segs = 18;
        return st.prop(a, off, segs + 14, sc, (ps, s) -> {
            float t = s.age;
            float[][] pt = new float[segs + 1][3];
            for (int i = 0; i <= segs; i++) {
                float u = i / (float) segs;
                pt[i][0] = s(t * 0.1 + u * 6) * 2.2f * u;
                pt[i][1] = c(t * 0.08 + u * 5) * 1.2f * u - u * 2f;
                pt[i][2] = -u * 11f;
            }
            for (int i = 0; i < segs; i++) {
                float u = i / (float) segs;
                bar(ps[i], pt[i][0], pt[i][1], pt[i][2], pt[i + 1][0], pt[i + 1][1], pt[i + 1][2], 1.1f - u * 0.8f);
            }
            ps[segs].at(pt[0][0], pt[0][1], pt[0][2] + 0.6f).size(1.5f, 1.1f, 1.8f);
            ps[segs + 1].at(pt[0][0], pt[0][1] - 0.6f, pt[0][2] + 1.2f).size(1.1f, 0.35f, 1.4f)
                    .rot(new Quaternionf().rotationX(0.15f + 0.25f * s(t * 0.3)));
            for (int k = 0; k < 2; k++) {
                float sg = k == 0 ? 1 : -1;
                bar(ps[segs + 2 + k], sg * 0.5f, 0.5f, pt[0][2], sg * 0.8f, 1.7f, pt[0][2] - 1.2f, 0.22f);
                ps[segs + 4 + k].at(sg * 0.45f, 0.25f, pt[0][2] + 1.3f).size(0.28f);
            }
            float flap = s(t * 0.18) * 0.9f;
            for (int sd = 0; sd < 2; sd++) {
                float sg = sd == 0 ? 1 : -1;
                for (int k = 0; k < 4; k++) {
                    bar(ps[segs + 6 + sd * 4 + k], sg * 0.9f, 0.6f, -1.2f - k * 0.2f,
                            sg * (3.5f + k * 1.4f), 2.0f - k * 0.4f + flap, -(2.5f + k * 1.6f), 0.28f);
                }
            }
        });
    }

    /** Thanh kiem khong lo (mui ve phia -Y neu orient = null). 14 phan. */
    public static Prop sword(Stage st, Anchor a, Vector off, float len, Quaternionf orient, float sc) {
        return st.prop(a, off, 14, sc, (ps, s) -> {
            Quaternionf q = orient == null ? new Quaternionf().rotationX((float) Math.PI) : orient;
            float pulse = 1f + 0.06f * s(s.age * 0.4);
            place(ps[0], q, 0, len * 0.5f, 0, 0.9f * pulse, len, 0.22f);
            place(ps[1], q, 0, len * 0.5f, 0, 0.35f, len * 0.98f, 0.3f);
            place(ps[2], q, 0, len + 0.35f, 0, 0.5f, 0.7f, 0.2f);
            place(ps[3], q, 0, -0.2f, 0, 2.6f, 0.28f, 0.34f);
            place(ps[4], q, 0, -1.0f, 0, 0.3f, 1.6f, 0.3f);
            place(ps[5], q, 0, -1.9f, 0, 0.55f, 0.55f, 0.55f);
            for (int i = 0; i < 8; i++) {
                float y = len * (0.12f + 0.1f * i);
                place(ps[6 + i], q, (i % 2 == 0 ? 0.5f : -0.5f), y, 0, 0.16f, 0.5f, 0.12f);
            }
        });
    }

    private static void place(Part p, Quaternionf q, float x, float y, float z, float sx, float sy, float sz) {
        org.joml.Vector3f v = new org.joml.Vector3f(x, y, z);
        q.transform(v);
        p.at(v.x, v.y, v.z).size(sx, sy, sz).rot(new Quaternionf(q));
    }

    /** Vong tron cac khoi (halo / vong phep). tilt = quaternion nghieng cua mat phang vong. */
    public static Prop halo(Stage st, Anchor a, Vector off, float radius, int n, float spin, Quaternionf tilt, float thick) {
        return st.prop(a, off, n, 1f, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                double ang = Math.PI * 2 * i / n + s.age * spin;
                org.joml.Vector3f v = new org.joml.Vector3f(c(ang) * radius, 0, s(ang) * radius);
                tilt.transform(v);
                ps[i].at(v.x, v.y, v.z).size(thick * 1.6f, thick, thick * 2.2f)
                        .rot(new Quaternionf(tilt).rotateY((float) -ang));
            }
        });
    }

    /** Doi canh (vo + long). zig = true: long gap khuc kieu set. 2 * feathers phan. */
    public static Prop wings(Stage st, Anchor a, Vector off, float span, int feathers, boolean zig, float sc) {
        return st.prop(a, off, feathers * 2, sc, (ps, s) -> {
            float flap = s(s.age * 0.16) * 0.12f;
            for (int sd = 0; sd < 2; sd++) {
                float sg = sd == 0 ? 1 : -1;
                for (int k = 0; k < feathers; k++) {
                    float u = k / (float) Math.max(1, feathers - 1);
                    float ang = -0.2f + u * 1.5f + flap;
                    float len = span * (1f - u * 0.45f);
                    float jx = zig ? s(s.age * 1.7 + k * 3.1) * 0.25f : 0f;
                    bar(ps[sd * feathers + k], sg * 0.2f, 0.2f + u * 0.3f, 0, sg * (c(ang) * len + jx), s(ang) * len + 0.2f, -0.4f - u * 0.5f,
                            zig ? 0.14f : 0.22f - u * 0.08f);
                }
            }
        });
    }

    /** Ngai vang (ghe, lung, tay vin, mui nhon, bac thang). 16 phan. */
    public static Prop throne(Stage st, Anchor a, Vector off, float sc) {
        return st.prop(a, off, 16, sc, (ps, s) -> {
            ps[0].at(0, 1.0f, 0).size(3.0f, 0.5f, 2.6f);
            ps[1].at(0, 3.4f, -1.2f).size(3.2f, 5.0f, 0.5f);
            ps[2].at(-1.7f, 1.7f, 0).size(0.4f, 1.0f, 2.4f);
            ps[3].at(1.7f, 1.7f, 0).size(0.4f, 1.0f, 2.4f);
            ps[4].at(0, 0.4f, 0.4f).size(3.6f, 0.8f, 3.2f);
            ps[5].at(0, -0.2f, 1.2f).size(4.4f, 0.4f, 1.6f);
            for (int i = 0; i < 5; i++) {
                float x = (i - 2) * 0.75f;
                float h = 1.8f - Math.abs(i - 2) * 0.35f + 0.1f * s(s.age * 0.2 + i);
                ps[6 + i].at(x, 6.0f + h / 2f, -1.2f).size(0.34f, h, 0.34f);
            }
            for (int i = 0; i < 5; i++) {
                float sg = i < 2 ? -1 : 1;
                ps[11 + i].at(i == 4 ? 0 : sg * (1.3f + (i % 2) * 0.5f), 5.7f + (i % 3) * 0.3f, -1.0f).size(0.28f, 0.28f, 0.28f)
                        .rot(new Quaternionf().rotationXYZ(s.age * 0.1f, s.age * 0.13f, 0.6f));
            }
        });
    }

    /** Mat trang khong lo (dia da lop, vong vien). 16 phan. Nam trong mat phang XY, huong ve +Z. */
    public static Prop moon(Stage st, Anchor a, Vector off, float r, float sc) {
        return st.prop(a, off, 16, sc, (ps, s) -> {
            for (int i = 0; i < 3; i++) {
                ps[i].at(0, 0, 0).size(r * 1.8f, r * 1.8f, 0.5f).rot(new Quaternionf().rotationZ((float) (Math.PI / 6 * i + s.age * 0.004)));
            }
            for (int i = 0; i < 12; i++) {
                double ang = Math.PI * 2 * i / 12;
                ps[3 + i].at(c(ang) * r * 1.05f, s(ang) * r * 1.05f, 0.1f).size(r * 0.32f, r * 0.12f, 0.8f)
                        .rot(new Quaternionf().rotationZ((float) ang));
            }
            ps[15].at(r * 0.28f, r * 0.2f, 0.35f).size(r * 0.7f, r * 0.7f, 0.3f)
                    .rot(new Quaternionf().rotationZ(0.4f));
        });
    }

    /** Cac vat nho bay quanh. kind: 0 khoi xoay, 1 mui kiem, 2 canh hoa det. */
    public static Prop orbit(Stage st, Anchor a, Vector off, int n, float radius, float speed, int kind, float sc) {
        return st.prop(a, off, n, sc, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                double ang = Math.PI * 2 * i / n + s.age * speed;
                float y = 0.5f * s(s.age * 0.15 + i * 1.3);
                float rr = radius * (1f + 0.12f * s(s.age * 0.1 + i));
                Vector3 pos = new Vector3(c(ang) * rr, y, s(ang) * rr);
                switch (kind) {
                    case 1 -> {
                        Vector tan = new Vector(-s(ang), 0.15, c(ang));
                        ps[i].at(pos.x, pos.y, pos.z).size(0.14f, 1.4f, 0.14f)
                                .rot(new Quaternionf().rotationTo(0, 1, 0, (float) tan.getX(), (float) tan.getY(), (float) tan.getZ()));
                    }
                    case 2 -> ps[i].at(pos.x, pos.y, pos.z).size(0.5f, 0.05f, 0.3f)
                            .rot(new Quaternionf().rotationXYZ(s.age * 0.2f + i, (float) -ang, 0.5f));
                    default -> ps[i].at(pos.x, pos.y, pos.z).size(0.38f)
                            .rot(new Quaternionf().rotationXYZ(s.age * 0.2f + i, s.age * 0.17f, 0.7f));
                }
            }
        });
    }

    private record Vector3(float x, float y, float z) {
    }

    /** Ho den: loi + hai vong quay. 17 phan. */
    public static Prop blackHole(Stage st, Anchor a, Vector off, float sc) {
        return st.prop(a, off, 17, sc, (ps, s) -> {
            ps[0].at(0, 0, 0).size(2.4f + 0.3f * s(s.age * 0.4)).rot(new Quaternionf().rotationXYZ(s.age * 0.2f, s.age * 0.3f, 0.6f));
            for (int r = 0; r < 2; r++) {
                Quaternionf tilt = new Quaternionf().rotationXYZ(0.5f * (r == 0 ? 1 : -1), 0, 0.4f * (r == 0 ? -1 : 1));
                float rad = 2.6f + r * 1.6f;
                for (int i = 0; i < 8; i++) {
                    double ang = Math.PI * 2 * i / 8 + s.age * (0.24 - r * 0.4);
                    org.joml.Vector3f v = new org.joml.Vector3f(c(ang) * rad, 0, s(ang) * rad);
                    tilt.transform(v);
                    ps[1 + r * 8 + i].at(v.x, v.y, v.z).size(1.3f, 0.2f, 0.7f).rot(new Quaternionf(tilt).rotateY((float) -ang));
                }
            }
        });
    }

    /** Vet nut khong gian: n thanh nhap nhay quanh diem neo. */
    public static Prop cracks(Stage st, Anchor a, Vector off, int n, float reach) {
        return st.prop(a, off, n, 1f, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                double ang = Math.PI * 2 * i / n + i * 0.7;
                float len = reach * (0.5f + 0.5f * Math.abs(s(i * 2.3)));
                float flick = (s.age + i * 3) % 14 < 10 ? 1f : 0.1f;
                float h = (i % 3) * reach * 0.3f;
                float r0 = reach * (0.3f + 0.7f * Math.abs(c(i * 1.9)));
                bar(ps[i], c(ang) * r0, h, s(ang) * r0, c(ang + 0.5) * (r0 + len * 0.5f), h + len * 0.5f, s(ang + 0.5) * (r0 + len * 0.5f),
                        0.14f * flick + 0.01f);
            }
        });
    }

    /** Chum tia thang (chum sang / tia nang luong). dir cuc bo; chay tu tick delay den delay + life. 2 phan. */
    public static Prop beam(Stage st, Anchor a, Vector from, Vector dir, float length, float width, int startTick, int life) {
        Vector d = dir.clone().normalize();
        Prop p = st.prop(a, from, 2, 1f, (ps, s) -> {
            float t = Math.max(0f, Math.min(1f, (s.age - startTick) / (float) life));
            float w = width * (1f - t * t) * (s.age >= startTick ? 1f : 0f) + 0.001f;
            bar(ps[0], 0, 0, 0, (float) (d.getX() * length), (float) (d.getY() * length), (float) (d.getZ() * length), w);
            bar(ps[1], 0, 0, 0, (float) (d.getX() * length), (float) (d.getY() * length), (float) (d.getZ() * length), w * 0.4f);
        });
        return p.delay(startTick).appear(3).until(startTick + life + 2);
    }

    /** Hinh nguoi khong lo (dau, than, vai, tay, chan). 11 phan. */
    public static Prop giant(Stage st, Anchor a, Vector off, float sc, boolean horns) {
        return st.prop(a, off, 11, sc, (ps, s) -> {
            float br = 0.08f * s(s.age * 0.12);
            ps[0].at(0, 6.4f + br, 0).size(1.4f);
            ps[1].at(0, 4.4f + br, 0).size(2.2f, 2.8f, 1.2f);
            ps[2].at(0, 5.7f + br, 0).size(3.6f, 0.7f, 1.3f);
            ps[3].at(-2.3f, 4.3f + br, 0.3f).size(0.8f, 2.8f, 0.8f).rot(new Quaternionf().rotationX(-0.5f - 0.2f * s(s.age * 0.1)));
            ps[4].at(2.3f, 4.3f + br, 0.3f).size(0.8f, 2.8f, 0.8f).rot(new Quaternionf().rotationX(-0.5f + 0.2f * s(s.age * 0.1)));
            ps[5].at(-0.7f, 1.4f, 0).size(0.9f, 2.8f, 0.9f);
            ps[6].at(0.7f, 1.4f, 0).size(0.9f, 2.8f, 0.9f);
            ps[7].at(-0.35f, 6.5f, 0.75f).size(0.28f);
            ps[8].at(0.35f, 6.5f, 0.75f).size(0.28f);
            bar(ps[9], -0.6f, 7.0f, 0, -1.3f, 8.4f, 0, horns ? 0.3f : 0.001f);
            bar(ps[10], 0.6f, 7.0f, 0, 1.3f, 8.4f, 0, horns ? 0.3f : 0.001f);
        });
    }

    /** Sung quy tren dau nguoi dung. 10 phan. */
    public static Prop horns(Stage st, float sc) {
        return st.prop(Anchor.CASTER, v(0, 2.0, 0), 10, sc, (ps, s) -> {
            for (int sd = 0; sd < 2; sd++) {
                float sg = sd == 0 ? 1 : -1;
                for (int k = 0; k < 4; k++) {
                    float x = sg * (0.25f + k * 0.2f);
                    float y = k * 0.32f + 0.05f * s(s.age * 0.2);
                    float x2 = sg * (0.25f + (k + 1) * 0.2f);
                    float y2 = (k + 1) * 0.32f;
                    bar(ps[sd * 4 + k], x, y, 0, x2, y2, 0, 0.2f - k * 0.03f);
                }
            }
            ps[8].at(0, 0.2f, 0).size(0.9f, 0.1f, 0.9f).rot(new Quaternionf().rotationY(s.age * 0.1f));
            ps[9].at(0, 0.5f + 0.1f * s(s.age * 0.3), 0).size(0.28f).rot(new Quaternionf().rotationXYZ(s.age * 0.2f, s.age * 0.2f, 0.7f));
        });
    }

    /** Dong ho khong lo (mat phang XY): 12 vach, 12 diem, kim gio/phut quay nguoc, tam. 27 phan. */
    public static Prop clock(Stage st, Anchor a, Vector off, float r, float sc) {
        return st.prop(a, off, 27, sc, (ps, s) -> {
            for (int i = 0; i < 12; i++) {
                double ang = Math.PI * 2 * i / 12;
                float r1 = r * (i % 3 == 0 ? 0.82f : 0.9f);
                bar(ps[i], c(ang) * r1, s(ang) * r1, 0, c(ang) * r * 0.98f, s(ang) * r * 0.98f, 0, i % 3 == 0 ? 0.36f : 0.2f);
                ps[12 + i].at(c(ang) * r * 1.08f, s(ang) * r * 1.08f, 0).size(0.4f).rot(new Quaternionf().rotationZ((float) ang + s.age * 0.05f));
            }
            float back = s.struck ? -s.age * 0.25f : -s.age * 0.06f;
            bar(ps[24], 0, 0, 0.1f, c(back) * r * 0.55f, s(back) * r * 0.55f, 0.1f, 0.4f);
            bar(ps[25], 0, 0, 0.2f, c(back * 12) * r * 0.8f, s(back * 12) * r * 0.8f, 0.2f, 0.25f);
            ps[26].at(0, 0, 0.1f).size(0.9f).rot(new Quaternionf().rotationZ(s.age * 0.1f).rotateX(0.7f));
        });
    }

    /** Banh rang quay (mat phang dua theo tilt). 12 phan. */
    public static Prop gear(Stage st, Anchor a, Vector off, float r, float spin, Quaternionf tilt, float sc) {
        return st.prop(a, off, 12, sc, (ps, s) -> {
            ps[0].at(0, 0, 0).size(r * 0.5f, 0.3f, r * 0.5f).rot(new Quaternionf(tilt).rotateY(s.age * spin));
            ps[1].at(0, 0, 0).size(r * 1.6f, 0.2f, r * 1.6f).rot(new Quaternionf(tilt).rotateY(s.age * spin));
            for (int i = 0; i < 10; i++) {
                double ang = Math.PI * 2 * i / 10 + s.age * spin;
                org.joml.Vector3f v = new org.joml.Vector3f(c(ang) * r, 0, s(ang) * r);
                tilt.transform(v);
                ps[2 + i].at(v.x, v.y, v.z).size(r * 0.35f, 0.3f, r * 0.45f).rot(new Quaternionf(tilt).rotateY((float) -ang));
            }
        });
    }

    /** Bieu tuong Astrax: vong, chu A, 4 mui sao, ngoc. phang: nam ngang tren mat dat. 26 phan. */
    public static Prop emblem(Stage st, Anchor a, Vector off, float r, boolean flat, float sc) {
        Quaternionf plane = flat ? new Quaternionf().rotationX((float) -Math.PI / 2) : new Quaternionf();
        return st.prop(a, off, 26, sc, (ps, s) -> {
            for (int i = 0; i < 16; i++) {
                double ang = Math.PI * 2 * i / 16 + s.age * 0.01;
                org.joml.Vector3f v = new org.joml.Vector3f(c(ang) * r, s(ang) * r, 0);
                plane.transform(v);
                ps[i].at(v.x, v.y, v.z).size(r * 0.34f, r * 0.12f, 0.5f).rot(new Quaternionf(plane).rotateZ((float) ang));
            }
            float[][] segs = {{-0.42f, -0.55f, 0f, 0.62f}, {0.42f, -0.55f, 0f, 0.62f}, {-0.22f, -0.1f, 0.22f, -0.1f}};
            for (int i = 0; i < 3; i++) {
                org.joml.Vector3f p1 = new org.joml.Vector3f(segs[i][0] * r, segs[i][1] * r, 0);
                org.joml.Vector3f p2 = new org.joml.Vector3f(segs[i][2] * r, segs[i][3] * r, 0);
                plane.transform(p1);
                plane.transform(p2);
                bar(ps[16 + i], p1.x, p1.y, p1.z, p2.x, p2.y, p2.z, r * 0.12f);
            }
            for (int i = 0; i < 4; i++) {
                double ang = Math.PI / 2 * i + Math.PI / 4;
                org.joml.Vector3f p1 = new org.joml.Vector3f(c(ang) * r * 1.08f, s(ang) * r * 1.08f, 0);
                org.joml.Vector3f p2 = new org.joml.Vector3f(c(ang) * r * 1.5f, s(ang) * r * 1.5f, 0);
                plane.transform(p1);
                plane.transform(p2);
                bar(ps[19 + i], p1.x, p1.y, p1.z, p2.x, p2.y, p2.z, r * 0.1f);
            }
            for (int i = 0; i < 3; i++) {
                org.joml.Vector3f p = new org.joml.Vector3f(0, (i - 1) * r * 0.25f, 0);
                plane.transform(p);
                ps[23 + i].at(p.x, p.y, p.z).size(r * 0.16f).rot(new Quaternionf().rotationXYZ(s.age * 0.2f, s.age * 0.1f, 0.7f));
            }
        });
    }

    /** Phuong hoang: than, dau, mo, hai canh vo canh, duoi. 20 phan (huong +Z). */
    public static Prop phoenix(Stage st, Anchor a, Vector off, float sc) {
        return st.prop(a, off, 20, sc, (ps, s) -> {
            float flap = s(s.age * 0.28) * 1.1f;
            ps[0].at(0, 0, 0).size(1.0f, 0.9f, 2.2f);
            ps[1].at(0, 0.35f, 1.4f).size(0.7f);
            ps[2].at(0, 0.3f, 2.0f).size(0.25f, 0.2f, 0.7f);
            for (int sd = 0; sd < 2; sd++) {
                float sg = sd == 0 ? 1 : -1;
                for (int k = 0; k < 5; k++) {
                    float u = k / 4f;
                    bar(ps[3 + sd * 5 + k], sg * 0.4f, 0.2f, 0.5f - u * 0.4f, sg * (2.0f + u * 2.4f), 0.6f + flap * (0.6f + u), -0.6f - u * 1.6f, 0.3f - u * 0.1f);
                }
            }
            for (int k = 0; k < 7; k++) {
                float u = k / 6f;
                bar(ps[13 + k], (u - 0.5f) * 0.6f, 0, -1.0f, (u - 0.5f) * 1.8f, -0.3f - 0.3f * s(s.age * 0.2 + k), -3.4f - u * 0.2f, 0.16f);
            }
        });
    }

    /** Mat troi: dia, tia chieu, loi. 18 phan (mat phang XY). */
    public static Prop sun(Stage st, Anchor a, Vector off, float r, float sc) {
        return st.prop(a, off, 18, sc, (ps, s) -> {
            for (int i = 0; i < 3; i++) {
                ps[i].at(0, 0, 0).size(r * 1.7f, r * 1.7f, 0.6f).rot(new Quaternionf().rotationZ((float) (Math.PI / 6 * i) + s.age * 0.01f));
            }
            for (int i = 0; i < 14; i++) {
                double ang = Math.PI * 2 * i / 14 + s.age * 0.02;
                float l = r * (0.5f + 0.35f * Math.abs(s(s.age * 0.1 + i)));
                bar(ps[3 + i], c(ang) * r * 1.0f, s(ang) * r * 1.0f, 0.1f, c(ang) * (r + l), s(ang) * (r + l), 0.1f, r * 0.12f);
            }
            ps[17].at(0, 0, 0.5f).size(r * 0.9f).rot(new Quaternionf().rotationXYZ(s.age * 0.05f, s.age * 0.06f, 0.7f));
        });
    }

    /** Thien ha: 3 canh xoan oc x 10 khoi. 30 phan, nam ngang quanh diem neo. */
    public static Prop galaxy(Stage st, Anchor a, Vector off, float sc) {
        return st.prop(a, off, 30, sc, (ps, s) -> {
            for (int arm = 0; arm < 3; arm++) {
                for (int k = 0; k < 10; k++) {
                    double ang = arm * Math.PI * 2 / 3 + k * 0.38 + s.age * 0.07;
                    float rr = 1.3f + k * 0.55f;
                    float sz = 0.7f - k * 0.045f;
                    ps[arm * 10 + k].at(c(ang) * rr, 0.15f * s(s.age * 0.1 + k), s(ang) * rr).size(sz, sz * 0.5f, sz)
                            .rot(new Quaternionf().rotationXYZ(s.age * 0.1f + k, (float) ang, 0.4f));
                }
            }
        });
    }

    /** Cac hanh tinh quay (2 co vanh dai). 7 phan. */
    public static Prop planets(Stage st, Anchor a, Vector off, float sc) {
        return st.prop(a, off, 7, sc, (ps, s) -> {
            for (int i = 0; i < 5; i++) {
                double ang = s.age * (0.05 + i * 0.012) + i * 1.3;
                float rr = 3.2f + i * 0.9f;
                float y = 1.2f + 0.9f * s(s.age * 0.05 + i);
                float size = 0.55f + (i % 3) * 0.3f;
                ps[i].at(c(ang) * rr, y, s(ang) * rr).size(size).rot(new Quaternionf().rotationXYZ(s.age * 0.05f, s.age * 0.07f, 0.4f));
                if (i == 1 || i == 3) {
                    ps[5 + (i == 3 ? 1 : 0)].at(c(ang) * rr, y, s(ang) * rr).size(size * 2.4f, 0.05f, size * 2.4f)
                            .rot(new Quaternionf().rotationXYZ(0.5f, s.age * 0.05f, 0.3f));
                }
            }
        });
    }

    /** Chom sao: 8 ngoi sao noi bang cac duong sang. 17 phan (mat phang XY). */
    public static Prop constellation(Stage st, Anchor a, Vector off, float r, float sc) {
        final float[][] pts = {{-0.9f, -0.3f}, {-0.55f, 0.2f}, {-0.1f, 0.55f}, {0.3f, 0.2f}, {0.75f, 0.5f}, {0.95f, -0.1f}, {0.4f, -0.5f}, {-0.2f, -0.45f}};
        return st.prop(a, off, 17, sc, (ps, s) -> {
            for (int i = 0; i < 8; i++) {
                float tw = 0.5f + 0.3f * s(s.age * 0.25 + i * 2);
                ps[i].at(pts[i][0] * r, pts[i][1] * r, 0).size(tw).rot(new Quaternionf().rotationXYZ(s.age * 0.1f, s.age * 0.2f, 0.7f));
            }
            for (int i = 0; i < 7; i++) {
                bar(ps[8 + i], pts[i][0] * r, pts[i][1] * r, 0, pts[i + 1][0] * r, pts[i + 1][1] * r, 0, 0.1f);
            }
            bar(ps[15], pts[2][0] * r, pts[2][1] * r, 0, pts[6][0] * r, pts[6][1] * r, 0, 0.08f);
            bar(ps[16], pts[1][0] * r, pts[1][1] * r, 0, pts[7][0] * r, pts[7][1] * r, 0, 0.08f);
        });
    }

    /** Cau nang luong nhieu lop xoay; size(Stage) cho biet ban kinh hien tai. 8 phan. */
    public static Prop orb(Stage st, Anchor a, Vector off, java.util.function.ToDoubleFunction<Stage> size, float sc) {
        return st.prop(a, off, 8, sc, (ps, s) -> {
            float r = (float) size.applyAsDouble(s);
            for (int i = 0; i < 5; i++) {
                float rr = r * (1f - i * 0.17f);
                ps[i].at(0, 0, 0).size(rr).rot(new Quaternionf().rotationXYZ(s.age * (0.1f + i * 0.04f), s.age * (0.13f - i * 0.03f), i * 0.5f));
            }
            for (int i = 0; i < 3; i++) {
                ps[5 + i].at(0, 0, 0).size(r * 1.8f, 0.08f, r * 1.8f)
                        .rot(new Quaternionf().rotationXYZ(0.6f * i, s.age * 0.1f * (i + 1), 0.4f * i));
            }
        });
    }

    /** Tinh the bang lo lung. n phan. */
    public static Prop crystals(Stage st, Anchor a, Vector off, int n, float radius, float height, float sc) {
        return st.prop(a, off, n, sc, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                double ang = i * 2.399963 + s.age * 0.01;
                float rr = radius * (0.35f + 0.65f * (float) Math.sqrt((i + 1) / (double) n));
                float y = height * (0.2f + 0.8f * Math.abs(s(i * 1.7))) + 0.5f * s(s.age * 0.07 + i);
                ps[i].at(c(ang) * rr, y, s(ang) * rr).size(0.3f, 1.1f, 0.3f)
                        .rot(new Quaternionf().rotationXYZ(0.3f, s.age * 0.05f + i, 0.2f));
            }
        });
    }

    /** Mua long vu / canh hoa roi tu tren cao. n phan. */
    public static Prop rain(Stage st, Anchor a, Vector off, int n, float radius, float height, float speed, int startTick) {
        Prop p = st.prop(a, off, n, 1f, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                double ang = i * 2.399963;
                float rr = radius * (float) Math.sqrt((i + 1) / (double) n);
                float y = height - ((s.age - startTick) * speed + i * (height / n) * 3f) % height;
                if (y < 0) {
                    y += height;
                }
                bar(ps[i], c(ang) * rr, y + 1.4f, s(ang) * rr, c(ang) * rr + 0.2f, y, s(ang) * rr, 0.18f);
            }
        });
        return p.delay(startTick).appear(6);
    }

    /** Trang luoi liem (vet chem hinh trang khuyet) tren mat dat. 28 phan, huong mo ve +X cuc bo. */
    public static Prop crescent(Stage st, Anchor a, Vector off, float r, int startTick) {
        Prop p = st.prop(a, off, 28, 1f, (ps, s) -> {
            float g = Math.min(1f, Math.max(0f, (s.age - startTick) / 10f));
            for (int i = 0; i < 14; i++) {
                double a1 = Math.toRadians(60 + 240.0 * i / 14);
                double a2 = Math.toRadians(60 + 240.0 * (i + 1) / 14);
                bar(ps[i], c(a1) * r * g, 0.1f, s(a1) * r * g, c(a2) * r * g, 0.1f, s(a2) * r * g, 0.45f);
                float r2 = r * 0.879f;
                double b1 = Math.toRadians(80 + 200.0 * i / 14);
                double b2 = Math.toRadians(80 + 200.0 * (i + 1) / 14);
                bar(ps[14 + i], (0.35f * r + c(b1) * r2) * g, 0.1f, s(b1) * r2 * g, (0.35f * r + c(b2) * r2) * g, 0.1f, s(b2) * r2 * g, 0.3f);
            }
        });
        return p.delay(startTick).appear(4);
    }
}
