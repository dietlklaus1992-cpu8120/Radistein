package org.example.radialpower;

public class Voxel {
    public double x, y, z;
    public char type;
    public double depth;
    public double yOrigin; // Merkt sich die ursprüngliche Höhe für den Farbgradienten

    public Voxel(double x, double y, double z, char type, double depth) {
        this(x, y, z, type, depth, y);
    }

    public Voxel(double x, double y, double z, char type, double depth, double yOrigin) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.type = type;
        this.depth = depth;
        this.yOrigin = yOrigin;
    }
}