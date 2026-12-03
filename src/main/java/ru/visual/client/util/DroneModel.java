package ru.visual.client.util;

import net.minecraft.world.phys.Vec3;

/** Low-poly fixed-wing UAV. Geometry only: no entity, hitbox, damage or network traffic. */
public final class DroneModel {
    private final Vec3 origin;
    private final double yaw, pitch;

    private DroneModel(Vec3 origin, double yaw, double pitch) {
        this.origin = origin;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static void render(Vec3 position, Vec3 direction, double animation) {
        DroneModel m = new DroneModel(position, Math.atan2(direction.x, direction.z),
                -Math.atan2(direction.y, Math.sqrt(direction.x * direction.x + direction.z * direction.z)));
        // Fuselage and nose. The +Z end points along the flight direction.
        m.box(-0.14, -0.11, -0.8, 0.14, 0.11, 0.65, 0xFFB2B6A0);
        m.face(new double[]{-0.14, -0.1, 0.65, 0.14, -0.1, 0.65, 0, 0.02, 1.05, 0, 0.12, 0.65}, 0xFF757D67);
        m.face(new double[]{-0.14, 0.11, 0.65, 0, 0.02, 1.05, 0.14, 0.11, 0.65, 0, 0.11, 0.55}, 0xFFCED0BB);
        // Swept delta wings, with thickness and a contrasting trailing edge.
        m.face(new double[]{-0.12, 0.02, 0.42, -1.12, -0.02, -0.62, -0.15, 0.02, -0.48, -0.12, 0.02, 0.42}, 0xFF929B7C);
        m.face(new double[]{0.12, 0.02, 0.42, 0.15, 0.02, -0.48, 1.12, -0.02, -0.62, 0.12, 0.02, 0.42}, 0xFFA9B191);
        m.box(-1.1, -0.04, -0.64, 1.1, 0.0, -0.57, 0xFF444D3D);
        // Twin upright fins at the wingtips; a stabilizer at the tail.
        m.face(new double[]{-1.08, -0.02, -0.62, -1.08, 0.28, -0.62, -1.08, 0.06, -0.28, -1.08, -0.02, -0.28}, 0xFF7F896C);
        m.face(new double[]{1.08, -0.02, -0.62, 1.08, -0.02, -0.28, 1.08, 0.06, -0.28, 1.08, 0.28, -0.62}, 0xFF7F896C);
        m.box(-0.34, 0.02, -0.82, 0.34, 0.05, -0.7, 0xFF8D9778);
        m.box(-0.08, -0.08, -0.96, 0.08, 0.08, -0.8, 0xFF303831);
        // Rear pusher propeller: visible spinning blades, not a smoke substitute for a model.
        double a = animation * 0.045;
        for (int i = 0; i < 2; i++) {
            double t = a + i * Math.PI / 2;
            double x = Math.cos(t) * 0.38, y = Math.sin(t) * 0.38;
            m.face(new double[]{-x, -y, -0.98, -x + 0.025, -y + 0.04, -0.98,
                    x, y + 0.04, -0.98, x - 0.025, y, -0.98}, 0xDBD2D8C4);
        }
        m.box(-1.13, -0.04, -0.6, -1.06, 0.03, -0.5, 0xFFFF554C);
        m.box(1.06, -0.04, -0.6, 1.13, 0.03, -0.5, 0xFF62DD9A);
    }

    private Vec3 point(double x, double y, double z) {
        double yy = y * Math.cos(pitch) - z * Math.sin(pitch);
        double zz = y * Math.sin(pitch) + z * Math.cos(pitch);
        return origin.add(x * Math.cos(yaw) + zz * Math.sin(yaw), yy, -x * Math.sin(yaw) + zz * Math.cos(yaw));
    }

    private void face(double[] v, int color) {
        R3D.quad(point(v[0], v[1], v[2]), point(v[3], v[4], v[5]),
                point(v[6], v[7], v[8]), point(v[9], v[10], v[11]), color);
    }

    private void box(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
        face(new double[]{x1,y1,z1, x2,y1,z1, x2,y2,z1, x1,y2,z1}, Draw.shade(color, 0.72f));
        face(new double[]{x1,y1,z2, x1,y2,z2, x2,y2,z2, x2,y1,z2}, color);
        face(new double[]{x1,y2,z1, x2,y2,z1, x2,y2,z2, x1,y2,z2}, Draw.shade(color, 1.08f));
        face(new double[]{x1,y1,z1, x1,y1,z2, x2,y1,z2, x2,y1,z1}, Draw.shade(color, 0.6f));
        face(new double[]{x1,y1,z1, x1,y2,z1, x1,y2,z2, x1,y1,z2}, Draw.shade(color, 0.85f));
        face(new double[]{x2,y1,z1, x2,y1,z2, x2,y2,z2, x2,y2,z1}, Draw.shade(color, 0.9f));
    }
}
