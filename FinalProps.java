package com.astrax.skillweapon.skill.divine;

import com.astrax.skillweapon.effect.Part;
import com.astrax.skillweapon.skill.divine.DivineSkill.Anchor;
import com.astrax.skillweapon.skill.divine.DivineSkill.Prop;
import com.astrax.skillweapon.skill.divine.DivineSkill.Stage;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Mo hinh 3D bo sung cho 6 ky nang cuoi: rong nho, tran kiem, nhat thuc, thuan thu, cong khong gian... */
final class FinalProps {

    static final Color[] RAINBOW = {
            Color.fromRGB(0xFF3B30), Color.fromRGB(0xFF9500), Color.fromRGB(0xFFD60A), Color.fromRGB(0x34C759),
            Color.fromRGB(0x5AC8FA), Color.fromRGB(0x0A84FF), Color.fromRGB(0xBF5AF2), Color.fromRGB(0xFF6FB5),
            Color.fromRGB(0xFFFFFF)
    };

    static final Material[] RAINBOW_MAT = {
            Material.RED_CONCRETE, Material.ORANGE_CONCRETE, Material.YELLOW_CONCRETE, Material.LIME_CONCRETE,
            Material.CYAN_CONCRETE, Material.BLUE_CONCRETE, Material.PURPLE_CONCRETE, Material.PINK_CONCRETE,
            Material.WHITE_CONCRETE
    };

    private FinalProps() {
    }

    static float s(double x) {
        return (float) Math.sin(x);
    }

    static float c(double x) {
        return (float) Math.cos(x);
    }

    static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    static double ease(double t) {
        double x = clamp(t, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** Doi mau vien phat sang mot lan cho ca prop. */
    private static void tint(Part[] ps, Color col) {
        for (Part p : ps) {
            p.glow(col);
        }
    }

    /** Rong nho 17 phan (than 9, dau, ham, 2 sung, 4 thanh canh); dau huong +Z, than keo ve -Z. */
    static Prop miniDragon(Stage st, Anchor a, Vector off, float sc, Material mat, Color col) {
        st.paint = mat;
        final boolean[] tinted = {false};
        Prop p = st.prop(a, off, 17, sc, (ps, s) -> {
            if (!tinted[0]) {
                tinted[0] = true;
                tint(ps, col);
            }
            float t = s.age;
            float[][] pt = new float[10][3];
            for (int i = 0; i <= 9; i++) {
                float u = i / 9f;
                pt[i][0] = s(t * 0.25 - u * 5) * 0.7f * u;
                pt[i][1] = c(t * 0.2 - u * 4) * 0.4f * u;
                pt[i][2] = -u * 5.5f;
            }
            for (int i = 0; i < 9; i++) {
                float u = i / 9f;
                DivineProps.bar(ps[i], pt[i][0], pt[i][1], pt[i][2], pt[i + 1][0], pt[i + 1][1], pt[i + 1][2], 0.75f - u * 0.5f);
            }
            ps[9].at(pt[0][0], pt[0][1], pt[0][2] + 0.5f).size(0.95f, 0.75f, 1.3f);
            ps[10].at(pt[0][0], pt[0][1] - 0.4f, pt[0][2] + 1.0f).size(0.7f, 0.2f, 0.9f)
                    .rot(new Quaternionf().rotationX(0.1f + 0.2f * s(t * 0.3)));
            for (int k = 0; k < 2; k++) {
                float sg = k == 0 ? 1 : -1;
                DivineProps.bar(ps[11 + k], sg * 0.3f, 0.4f, pt[0][2] + 0.1f, sg * 0.55f, 1.2f, pt[0][2] - 0.8f, 0.16f);
            }
            float flap = s(t * 0.35) * 0.8f;
            for (int sd = 0; sd < 2; sd++) {
                float sg = sd == 0 ? 1 : -1;
                for (int k = 0; k < 2; k++) {
                    DivineProps.bar(ps[13 + sd * 2 + k], sg * 0.4f, 0.3f, -0.8f - k * 0.5f,
                            sg * (2.6f + k * 1.2f), 1.1f + flap - k * 0.3f, -1.8f - k * 1.2f, 0.2f);
                }
            }
        });
        st.paint = null;
        return p;
    }

    /** Vong kiem treo (mui kiem huong xuong, hop ve tam khi ket thuc). n phan. */
    static Prop bladeRing(Stage st, Anchor a, Vector off, int n, float radius, float height, float spin, float len, Material mat) {
        st.paint = mat;
        Prop p = st.prop(a, off, n, 1f, (ps, s) -> {
            double f = s.struck ? ease(s.since / 16.0) : 0;
            float rf = (float) (1 - 0.88 * f);
            float hf = (float) (1 - 0.97 * f * f);
            float pulse = 1f + 0.3f * Math.max(0f, 1f - (s.age % 8) / 4f);
            for (int i = 0; i < n; i++) {
                double ang = Math.PI * 2 * i / n + s.age * spin * (1 - f);
                float rr = radius * rf;
                float y = height * hf + 0.4f * s(s.age * 0.1 + i);
                Vector3f d = new Vector3f(-c(ang) * 0.22f, -1f, -s(ang) * 0.22f).normalize();
                float l = len * pulse;
                ps[i].at(c(ang) * rr + d.x * l / 2, y + d.y * l / 2, s(ang) * rr + d.z * l / 2)
                        .size(0.2f * pulse, l, 0.06f)
                        .rot(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z).rotateY((float) ang));
            }
        });
        st.paint = null;
        return p;
    }

    /** Tran do kiem nam ngang tren mat dat: 6 net luc giac, 24 kiem toa tia, 6 ngoc. 36 phan. */
    static Prop swordArray(Stage st, Anchor a, Vector off, float r, float sc) {
        return st.prop(a, off, 36, sc, (ps, s) -> {
            float spin = s.age * 0.012f;
            for (int i = 0; i < 6; i++) {
                double ang = Math.PI / 3 * i + spin;
                float len = r * 1.75f;
                ps[i].at(0, 0.12f, 0).size(0.35f, 0.1f, len).rot(new Quaternionf().rotationY((float) ang));
            }
            for (int i = 0; i < 24; i++) {
                double ang = Math.PI * 2 * i / 24 - spin * 2;
                float rr = r * (i % 2 == 0 ? 1.05f : 0.8f);
                float l = r * (i % 2 == 0 ? 0.42f : 0.28f);
                ps[6 + i].at(c(ang) * rr, 0.18f, s(ang) * rr).size(0.26f, 0.1f, l)
                        .rot(new Quaternionf().rotationY((float) (Math.PI / 2 - ang)));
            }
            for (int i = 0; i < 6; i++) {
                double ang = Math.PI / 3 * i + spin + Math.PI / 6;
                ps[30 + i].at(c(ang) * r * 0.35f, 0.5f + 0.2f * s(s.age * 0.15 + i), s(ang) * r * 0.35f).size(0.42f)
                        .rot(new Quaternionf().rotationXYZ(s.age * 0.1f, s.age * 0.12f, 0.6f));
            }
        });
    }

    /** Chin dau rong xep thanh bieu tuong tren troi (mat phang XY): co, dau, sung, ngoc tam. 36 phan. */
    static Prop nineHeads(Stage st, Anchor a, Vector off, float r, float sc) {
        final boolean[] tinted = {false};
        return st.prop(a, off, 36, sc, (ps, s) -> {
            if (!tinted[0]) {
                tinted[0] = true;
                for (int k = 0; k < 9; k++) {
                    for (int j = 0; j < 3; j++) {
                        ps[k * 3 + j].glow(RAINBOW[k]);
                    }
                }
                ps[27].glow(Color.WHITE);
            }
            float pulse = 1f + 0.08f * s(s.age * 0.3);
            for (int k = 0; k < 9; k++) {
                double ang = Math.PI / 2 + Math.PI * 2 * k / 9 + s.age * 0.01;
                float x = c(ang) * r;
                float y = s(ang) * r;
                DivineProps.bar(ps[k * 3], 0, 0, 0, x * 0.82f, y * 0.82f, 0, 0.5f);
                ps[k * 3 + 1].at(x, y, 0).size(1.15f * pulse, 1.0f * pulse, 1.5f * pulse)
                        .rot(new Quaternionf().rotationZ((float) (ang - Math.PI / 2)));
                DivineProps.bar(ps[k * 3 + 2], x * 1.05f, y * 1.05f, 0.1f, x * 1.28f, y * 1.28f, 0.1f, 0.22f);
            }
            ps[27].at(0, 0, 0).size(1.8f * pulse).rot(new Quaternionf().rotationXYZ(s.age * 0.12f, s.age * 0.1f, 0.6f));
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2 * i / 8 - s.age * 0.05;
                ps[28 + i].at(c(ang) * r * 1.5f, s(ang) * r * 1.5f, 0).size(0.45f)
                        .rot(new Quaternionf().rotationXYZ(s.age * 0.2f, i, 0.5f));
            }
        });
    }

    /** Loi nhat thuc: dia den xoay nhieu lop; phong to khi don danh. 4 phan. */
    static Prop eclipseCore(Stage st, Anchor a, Vector off, float r, float sc) {
        st.paint = Material.BLACK_CONCRETE;
        Prop p = st.prop(a, off, 4, sc, (ps, s) -> {
            float k = 1f + 0.7f * (float) (s.struck ? ease(s.since / 12.0) : 0);
            for (int i = 0; i < 3; i++) {
                ps[i].at(0, 0, 0).size(r * 1.7f * k, r * 1.7f * k, 0.8f)
                        .rot(new Quaternionf().rotationZ((float) (Math.PI / 6 * i) + s.age * 0.01f));
            }
            ps[3].at(0, 0, 0.5f).size(r * 1.1f * k).rot(new Quaternionf().rotationXYZ(s.age * 0.05f, s.age * 0.07f, 0.7f));
        });
        st.paint = null;
        return p;
    }

    /** Vanh nhat thuc: 24 tia sang + 4 ngon lua nhat hoa. 28 phan. */
    static Prop eclipseCorona(Stage st, Anchor a, Vector off, float r, float sc) {
        st.paint = Material.WHITE_CONCRETE;
        Prop p = st.prop(a, off, 28, sc, (ps, s) -> {
            float k = 1f + 0.7f * (float) (s.struck ? ease(s.since / 12.0) : 0);
            float flare = s.struck ? 1f + 0.6f * (float) ease(s.since / 18.0) : 1f;
            for (int i = 0; i < 24; i++) {
                double ang = Math.PI * 2 * i / 24 + s.age * 0.012;
                float l = r * k * (0.45f + 0.45f * Math.abs(s(s.age * 0.11 + i * 1.7))) * flare;
                float r0 = r * 0.92f * k;
                DivineProps.bar(ps[i], c(ang) * r0, s(ang) * r0, 0.2f, c(ang) * (r0 + l), s(ang) * (r0 + l), 0.2f, r * 0.1f * (i % 2 == 0 ? 1f : 0.6f));
            }
            for (int i = 0; i < 4; i++) {
                double ang = Math.PI / 2 * i + s.age * 0.03;
                float rr = r * 1.15f * k;
                ps[24 + i].at(c(ang) * rr, s(ang) * rr, 0.3f).size(r * 0.3f * flare)
                        .rot(new Quaternionf().rotationXYZ(s.age * 0.15f, s.age * 0.1f, (float) ang));
            }
        });
        st.paint = null;
        return p;
    }

    /** Canh hoa bong toi troi cham: n phan nam det. */
    static Prop petals(Stage st, Anchor a, Vector off, int n, float radius, float height, float speed) {
        st.paint = Material.BLACK_CONCRETE;
        Prop p = st.prop(a, off, n, 1f, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                double ang = i * 2.399963 + s.age * 0.004;
                float rr = radius * (float) Math.sqrt((i + 1) / (double) n);
                float y = height - (s.age * speed + i * (height / n) * 3.7f) % height;
                float sx = s(s.age * 0.05 + i) * 0.8f;
                float sz = c(s.age * 0.04 + i * 1.3) * 0.8f;
                ps[i].at(c(ang) * rr + sx, y, s(ang) * rr + sz).size(0.55f, 0.04f, 0.3f)
                        .rot(new Quaternionf().rotationXYZ(s.age * 0.05f + i, s.age * 0.07f, 0.4f));
            }
        });
        st.paint = null;
        return p;
    }

    /** Cong hu vo thang dung: vanh 24 khoi + 8 manh xoay o giua. 32 phan. */
    static Prop portal(Stage st, Anchor a, Vector off, float r, float sc) {
        return st.prop(a, off, 32, sc, (ps, s) -> {
            for (int i = 0; i < 24; i++) {
                double ang = Math.PI * 2 * i / 24 + s.age * 0.03;
                ps[i].at(c(ang) * r, s(ang) * r, 0).size(r * 0.3f, r * 0.14f, 0.5f)
                        .rot(new Quaternionf().rotationZ((float) ang));
            }
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2 * i / 8 - s.age * 0.18;
                float rr = r * (0.25f + 0.5f * ((i % 4) / 3f));
                ps[24 + i].at(c(ang) * rr, s(ang) * rr, 0).size(r * 0.35f, 0.1f, 0.3f)
                        .rot(new Quaternionf().rotationZ((float) (ang + Math.PI / 2)));
            }
        });
    }

    /** Vong nguyen to nghieng quay quanh nguoi, tu chon vat lieu va mau. n phan. */
    static Prop ring(Stage st, Anchor a, Vector off, float radius, int n, float spin, Quaternionf tilt, float thick,
                     Material mat, Color col) {
        st.paint = mat;
        final boolean[] tinted = {false};
        Prop p = st.prop(a, off, n, 1f, (ps, s) -> {
            if (!tinted[0]) {
                tinted[0] = true;
                tint(ps, col);
            }
            Quaternionf t = new Quaternionf(tilt).rotateY(s.age * 0.02f);
            for (int i = 0; i < n; i++) {
                double ang = Math.PI * 2 * i / n + s.age * spin;
                Vector3f v = new Vector3f(c(ang) * radius, 0, s(ang) * radius);
                t.transform(v);
                ps[i].at(v.x, v.y, v.z).size(thick * 1.6f, thick, thick * 2.2f).rot(new Quaternionf(t).rotateY((float) -ang));
            }
        });
        st.paint = null;
        return p;
    }

    /**
     * Than thu bon chan 14 phan, huong +Z. variant: 0 ho, 1 rua than, 2 ky lan, 3 su tu.
     */
    static Prop beast(Stage st, Anchor a, Vector off, float sc, Material mat, Color col, int variant) {
        st.paint = mat;
        final boolean[] tinted = {false};
        Prop p = st.prop(a, off, 14, sc, (ps, s) -> {
            if (!tinted[0]) {
                tinted[0] = true;
                tint(ps, col);
            }
            float t = s.age;
            float legH = variant == 2 ? 1.5f : variant == 1 ? 0.5f : 1.0f;
            float bodyW = variant == 1 ? 2.4f : 1.2f;
            float bodyL = variant == 1 ? 3.0f : 2.6f;
            float bob = 0.08f * s(t * 0.3);
            float y0 = legH + 0.5f * bodyW * 0.5f;
            ps[0].at(0, y0 + bob, 0).size(bodyW, bodyW * 0.8f, bodyL);
            ps[1].at(0, y0 + 0.5f + bob, bodyL * 0.5f + 0.5f).size(0.9f, 0.8f, 1.0f);
            for (int k = 0; k < 4; k++) {
                float sx = k % 2 == 0 ? -1 : 1;
                float sz = k < 2 ? 1 : -1;
                float swing = s(t * 0.3 + (k == 1 || k == 2 ? Math.PI : 0)) * 0.15f;
                ps[2 + k].at(sx * bodyW * 0.38f, legH / 2f, sz * bodyL * 0.38f + swing).size(0.4f, legH, 0.4f);
            }
            DivineProps.bar(ps[6], 0, y0 + bob, -bodyL * 0.5f, 0.3f * s(t * 0.2), y0 + 0.5f, -bodyL * 0.5f - 1.8f, 0.3f);
            float hornLen = variant == 2 ? 1.6f : variant == 3 ? 0.5f : 0.9f;
            DivineProps.bar(ps[7], -0.25f, y0 + 0.9f + bob, bodyL * 0.5f + 0.6f, -0.35f, y0 + 0.9f + hornLen, bodyL * 0.5f + 0.2f, 0.16f);
            DivineProps.bar(ps[8], 0.25f, y0 + 0.9f + bob, bodyL * 0.5f + 0.6f, 0.35f, y0 + 0.9f + hornLen, bodyL * 0.5f + 0.2f, 0.16f);
            float shell = variant == 1 ? 2.6f : variant == 3 ? 1.8f : 0.6f;
            ps[9].at(0, y0 + bodyW * 0.55f + bob, 0).size(shell, variant == 1 ? 1.2f : 0.5f, shell * 0.9f)
                    .rot(new Quaternionf().rotationY(t * 0.01f));
            ps[10].at(-0.25f, y0 + 0.6f + bob, bodyL * 0.5f + 1.05f).size(0.18f);
            ps[11].at(0.25f, y0 + 0.6f + bob, bodyL * 0.5f + 1.05f).size(0.18f);
            ps[12].at(0, y0 + bodyW * 0.9f + bob, 0.2f).size(0.5f, 0.5f, 0.5f)
                    .rot(new Quaternionf().rotationXYZ(t * 0.2f, t * 0.15f, 0.7f));
            ps[13].at(0, y0 + 0.2f + bob, bodyL * 0.5f + 1.2f).size(0.3f, 0.2f, 0.3f);
        });
        st.paint = null;
        return p;
    }

    /** Mua sao bang: n vet sao roi cheo tu tren cao xuong mat dat, moi vet la mot thanh sang dai. */
    static Prop meteors(Stage st, Anchor a, Vector off, int n, float radius, float height, float speed, int startTick, Material mat) {
        st.paint = mat;
        Prop p = st.prop(a, off, n, 1f, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                double ang = i * 2.399963;
                float rr = radius * (float) Math.sqrt((i + 1) / (double) n);
                float y = height - ((s.age - startTick) * speed + i * (height / n) * 2.3f) % height;
                if (y < 0) {
                    y += height;
                }
                float drift = (height - y) * 0.35f;
                float x = c(ang) * rr + drift;
                float z = s(ang) * rr;
                float len = 2.2f + (i % 3) * 0.8f;
                DivineProps.bar(ps[i], x, y, z, x - 0.35f * len, y + 0.95f * len, z, 0.45f + (i % 2) * 0.25f);
            }
        });
        st.paint = null;
        return p.delay(startTick).appear(6);
    }

    /** Tam xoa than bien: can, 3 mui, thanh ngang, ngoc. Mui huong -Y. 14 phan. */
    static Prop trident(Stage st, Anchor a, Vector off, float len, float sc) {
        return st.prop(a, off, 14, sc, (ps, s) -> {
            float pulse = 1f + 0.05f * s(s.age * 0.35);
            DivineProps.bar(ps[0], 0, 0, 0, 0, -len, 0, 0.55f * pulse);
            DivineProps.bar(ps[1], 0, 0, 0, 0, len * 0.35f, 0, 0.4f);
            ps[2].at(0, -len, 0).size(0.9f, 1.4f, 0.9f).rot(new Quaternionf().rotationZ((float) Math.PI / 4));
            for (int k = -1; k <= 1; k += 2) {
                DivineProps.bar(ps[3 + (k + 1) / 2], k * 1.6f, -len * 0.82f, 0, k * 1.6f, -len * 1.12f, 0, 0.4f);
                DivineProps.bar(ps[5 + (k + 1) / 2], 0, -len * 0.82f, 0, k * 1.6f, -len * 0.82f, 0, 0.35f);
                ps[7 + (k + 1) / 2].at(k * 1.6f, -len * 1.18f, 0).size(0.6f, 0.9f, 0.6f)
                        .rot(new Quaternionf().rotationZ((float) Math.PI / 4));
            }
            ps[9].at(0, -len * 1.2f, 0).size(0.7f, 1.8f, 0.7f);
            ps[10].at(0, 0.3f, 0).size(1.1f).rot(new Quaternionf().rotationXYZ(s.age * 0.1f, s.age * 0.13f, 0.6f));
            for (int i = 0; i < 3; i++) {
                ps[11 + i].at(0, -len * (0.25f + 0.2f * i), 0).size(0.8f + 0.1f * i, 0.18f, 0.8f + 0.1f * i);
            }
        });
    }

    /** Xoay nuoc hinh phieu: n khoi tren duong xoan oc thu hep dan xuong dat. */
    static Prop whirlpool(Stage st, Anchor a, Vector off, int n, float radius, float height, float speed) {
        return st.prop(a, off, n, 1f, (ps, s) -> {
            for (int i = 0; i < n; i++) {
                float t = i / (float) n;
                float y = t * height;
                float rr = radius * (0.2f + 0.8f * t) * (1f + 0.06f * s(s.age * 0.2 + i));
                double ang = t * 11 + s.age * speed;
                ps[i].at(c(ang) * rr, y, s(ang) * rr).size(1.4f - t * 0.6f, 0.3f, 0.7f)
                        .rot(new Quaternionf().rotationY((float) -ang).rotateZ(0.25f));
            }
        });
    }

    /** Buc tuong song than: 6 cot x 5 hang; dinh song cuon ve phia truoc. Nam doc theo X, di ve +Z. 30 phan. */
    static Prop waveWall(Stage st, Anchor a, Vector off, float width, float height, float sc) {
        return st.prop(a, off, 30, sc, (ps, s) -> {
            float cw = width / 6f;
            float rh = height / 5f;
            for (int col = 0; col < 6; col++) {
                float x = (col - 2.5f) * cw;
                float crest = 1f + 0.18f * s(s.age * 0.25 + col * 1.1);
                for (int row = 0; row < 5; row++) {
                    int idx = col * 5 + row;
                    float curl = row >= 3 ? (row - 2) * 0.55f : 0f;
                    float y = row * rh * crest + rh * 0.5f;
                    ps[idx].at(x, y, curl).size(cw * 1.02f, rh * 1.05f, 1.3f - row * 0.1f)
                            .rot(new Quaternionf().rotationX(row >= 3 ? 0.5f * (row - 2) : 0f));
                }
            }
        });
    }
}
