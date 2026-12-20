package com.astrax.skillweapon.effect;

import org.bukkit.util.Vector;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Cac phep quay thuong dung cho mo hinh. */
public final class Rot {

    private Rot() {
    }

    public static Vector3f v(Vector b) {
        return new Vector3f((float) b.getX(), (float) b.getY(), (float) b.getZ());
    }

    /** Quay truc +Z cua mo hinh ve huong dir (khong lat). */
    public static Quaternionf facing(Vector dir) {
        Vector d = dir.clone();
        if (d.lengthSquared() < 1.0E-8) {
            return new Quaternionf();
        }
        d.normalize();
        float yaw = (float) Math.atan2(d.getX(), d.getZ());
        float pitch = (float) Math.asin(Math.max(-1.0, Math.min(1.0, -d.getY())));
        return new Quaternionf().rotationY(yaw).rotateX(pitch);
    }

    /** Quay truc +Y cua mo hinh ve huong dir. */
    public static Quaternionf upTo(Vector dir) {
        Vector d = dir.clone();
        if (d.lengthSquared() < 1.0E-8) {
            return new Quaternionf();
        }
        d.normalize();
        return new Quaternionf().rotationTo(new Vector3f(0, 1, 0), v(d));
    }

    /** Quaternion tu 3 truc truc chuan (anh cua X, Y, Z cua mo hinh), he toa do thuan tay phai. */
    public static Quaternionf basis(Vector3f x, Vector3f y, Vector3f z) {
        Matrix3f m = new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z);
        return new Quaternionf().setFromNormalized(m);
    }

    public static Quaternionf axis(Vector3f axis, float radians) {
        return new Quaternionf().fromAxisAngleRad(axis, radians);
    }

    public static Quaternionf euler(float xDeg, float yDeg, float zDeg) {
        return new Quaternionf().rotationXYZ((float) Math.toRadians(xDeg), (float) Math.toRadians(yDeg),
                (float) Math.toRadians(zDeg));
    }
}
