package org.example.radialpower;

import javafx.geometry.Point3D;

public class RadiationCone {
    private final String name;
    private final Point3D direction; // Richtungsvektor des Kegels (normalisiert)
    private final double halfAngle;   // Öffnungswinkel des Kegels (in Radiant)
    private final double intensity;   // Grundintensität der Strahlung im Kegel (z.B. in W/m²)

    public RadiationCone(String name, Point3D direction, double angleDegrees, double intensity) {
        this.name = name;
        this.direction = direction.normalize();
        this.halfAngle = Math.toRadians(angleDegrees / 2.0);
        this.intensity = intensity;
    }

    /**
     * Prüft, ob ein Punkt im 3D-Raum innerhalb des Kegels liegt.
     * Wenn ja, wird der Strahlungsdruck berechnet (abhängig vom quadratischen Abstandsgesetz!).
     */
    public double calculateRadiationPressure(Point3D objectPos) {
        double distance = objectPos.magnitude();
        if (distance < 1.0) return 0.0; // Verhindert Division durch Null im Zentrum

        // Vektor von der Sonne zum Objekt normalisieren
        Point3D toObject = objectPos.normalize();

        // Skalarprodukt (Dot Product) zwischen der Kegelrichtung und dem Objekt-Vektor
        double dot = direction.dotProduct(toObject);
        double angleToCenter = Math.acos(Math.min(1.0, Math.max(-1.0, dot)));

        // Liegt das Objekt innerhalb des Öffnungswinkels?
        if (angleToCenter <= halfAngle) {
            // Strahlungsdruck: P = I / (c * r^2)
            // c ist die Lichtgeschwindigkeit (vereinfacht gerechnet)
            double c = 299792458.0;
            // Strahlungsleistung sinkt mit dem Quadrat der Entfernung r
            double localIntensity = intensity / (distance * distance);
            return localIntensity / c;
        }

        return 0.0; // Außerhalb des Kegels wirkt kein fokussierter Strahlungsdruck
    }

    public String getName() { return name; }
    public Point3D getDirection() { return direction; }
    public double getAngleDegrees() { return Math.toDegrees(halfAngle * 2.0); }
}