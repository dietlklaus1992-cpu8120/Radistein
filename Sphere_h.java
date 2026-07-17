package org.example.radialpower;

import java.util.ArrayList;
import java.util.List;

public class Sphere_h {
    private final List<Voxel> points;

    // Konstruktor berechnet die Kugelpunkte im 3D-Raum
    public Sphere_h(double radius, int laengenSchritte, int breitenSchritte) {
        points = new ArrayList<>();
        double PI = Math.PI;

        // Verschiebung, um die Kugel standardmäßig in die Mitte deines 3D-Gitterraums zu setzen
        // (z.B. basierend auf den Maßen in GamePanel: WIDTH=1000, HEIGHT=1000, DEPTH=100)
        double center3DX = 500.0;
        double center3DY = 500.0;
        double center3DZ = 50.0;

        for (int i = 0; i <= laengenSchritte; ++i) {
            double phi = i * (2.0 * PI / laengenSchritte);

            for (int j = 0; j <= breitenSchritte; ++j) {
                double theta = j * (PI / breitenSchritte);

                // 1. 3D-Positionen berechnen
                double x = radius * Math.sin(theta) * Math.cos(phi);
                double y = radius * Math.cos(theta);
                double z = radius * Math.sin(theta) * Math.sin(phi);

                // Verschiebe die Kugel ins Zentrum deiner Welt
                double worldX = center3DX + x;
                double worldY = center3DY + y;
                double worldZ = center3DZ + z;

                // 2. Prozedurale Farbzuweisung (Regenbogen-Farben von 'A' bis 'Z' mappen!)
                // Wir nutzen den x-Wert der Kugel, um einen Typ-Charakter zu vergeben,
                // der in deiner GamePanel-Klasse unterschiedliche Farben ansteuert.
                double normalizedX = (x / radius) * 0.5 + 0.5; // Wert zwischen 0.0 und 1.0
                char voxelType = (char) ('A' + (int) (normalizedX * 25)); // Mappt auf A-Z

                // Füge den Punkt als Voxel hinzu. Depth wird später beim Rendern berechnet!
                points.add(new Voxel(worldX, worldY, worldZ, voxelType, 0.0));
            }
        }
    }

    // Liefert alle generierten Voxel-Punkte für deine Render-Pipeline
    public List<Voxel> getPoints() {
        return this.points;
    }
}