package dev.lokivr.tracking;

/** Immutable 3-vector with the handful of ops the physics needs. */
public record Vec3(double x, double y, double z) {
    public static final Vec3 ZERO = new Vec3(0, 0, 0);

    public Vec3 add(Vec3 o)  { return new Vec3(x + o.x, y + o.y, z + o.z); }
    public Vec3 sub(Vec3 o)  { return new Vec3(x - o.x, y - o.y, z - o.z); }
    public Vec3 mul(double s){ return new Vec3(x * s, y * s, z * s); }
    public double dot(Vec3 o){ return x * o.x + y * o.y + z * o.z; }
    public double length()   { return Math.sqrt(dot(this)); }
    public Vec3 normalize()  { double l = length(); return l < 1e-9 ? ZERO : mul(1 / l); }
    public Vec3 lerp(Vec3 o, double t) { return new Vec3(
            x + (o.x - x) * t, y + (o.y - y) * t, z + (o.z - z) * t); }
    public Vec3 clampLength(double max) {
        double l = length();
        return l > max ? mul(max / l) : this;
    }
}
