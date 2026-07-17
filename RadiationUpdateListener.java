package org.example.radialpower;

public interface RadiationUpdateListener {
    // Schickt die berechneten Werte beider Objekte zeitgleich an JavaFX
    void onRadiationUpdate(double abstand1, double temp1, double abstand2, double temp2, double strahlungsdruck);
}