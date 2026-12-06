package com.snowyrails.cutscene;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Catmull-Rom spline for the cutscene camera and the AURORA pan. */
public final class CatmullRom {
    private CatmullRom() {}

    public static Vec3 sample(List<Vec3> points, double t) {
        if (points.isEmpty()) return Vec3.ZERO;
        if (points.size() == 1) return points.get(0);
        int n = points.size() - 1;
        double scaled = Math.max(0.0D, Math.min(1.0D, t)) * n;
        int i = Math.min(n - 1, (int) Math.floor(scaled));
        double local = scaled - i;
        Vec3 p0 = points.get(Math.max(0, i - 1));
        Vec3 p1 = points.get(i);
        Vec3 p2 = points.get(Math.min(points.size() - 1, i + 1));
        Vec3 p3 = points.get(Math.min(points.size() - 1, i + 2));
        return catmull(p0, p1, p2, p3, local);
    }

    public static Vec3 catmull(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        double x = 0.5D * ((2 * p1.x) + (-p0.x + p2.x) * t + (2 * p0.x - 5 * p1.x + 4 * p2.x - p3.x) * t2
                + (-p0.x + 3 * p1.x - 3 * p2.x + p3.x) * t3);
        double y = 0.5D * ((2 * p1.y) + (-p0.y + p2.y) * t + (2 * p0.y - 5 * p1.y + 4 * p2.y - p3.y) * t2
                + (-p0.y + 3 * p1.y - 3 * p2.y + p3.y) * t3);
        double z = 0.5D * ((2 * p1.z) + (-p0.z + p2.z) * t + (2 * p0.z - 5 * p1.z + 4 * p2.z - p3.z) * t2
                + (-p0.z + 3 * p1.z - 3 * p2.z + p3.z) * t3);
        return new Vec3(x, y, z);
    }

    /** Look-at rotation (yaw, pitch) for a camera at {@code eye} looking at {@code target}. */
    public static float[] lookAt(Vec3 eye, Vec3 target) {
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx))) - 90.0F;
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new float[]{yaw, pitch};
    }
}
