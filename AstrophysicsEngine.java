package org.example.radialpower;

import java.math.BigDecimal;

public class AstrophysicsEngine {

    private static final double SIGMA = 5.670374419E-8; // Stefan-Boltzmann-Konstante
    private static final double GRAVITY_G = 6.67430E-11; // Gravitationskonstante
    private static final double LIGHT_SPEED_C = 299792458.0; // Lichtgeschwindigkeit

    public static class EvaluationResult {
        public final boolean isHabitable;
        public final String habitabilityDetails;
        public final boolean hasAnomaly;
        public final String anomalyWarning;

        public EvaluationResult(boolean isHabitable, String habitabilityDetails, boolean hasAnomaly, String anomalyWarning) {
            this.isHabitable = isHabitable;
            this.habitabilityDetails = habitabilityDetails;
            this.hasAnomaly = hasAnomaly;
            this.anomalyWarning = anomalyWarning;
        }
    }
    public static EvaluationResult evaluateMond(String name, BigDecimal mass, BigDecimal radius, Himmelskoerper parent, BigDecimal temp, BigDecimal mondBahnradius) {
        if (mass == null || radius == null || temp == null) {
            return new EvaluationResult(false, "Unvollständige Daten", false, "Keine Anomalien prüfbar");
        }

        double m = mass.doubleValue();
        double r = radius.doubleValue();
        double t = temp.doubleValue();

        // 1. Sonnenabstand = Abstand des Mutterplaneten zur Sonne (Fallback: 1 AE = 1.496E11 m)
        double distanceToSun = (parent != null) ? parent.getKreBa().doubleValue() : 1.496E11;

        boolean isHabitable = false;
        String habDetails = "Außerhalb der habitablen Zone";
        boolean hasAnomaly = false;
        StringBuilder warnings = new StringBuilder();

        // 2. KONSISTENZ-PRÜFUNG: Dichte-Anomalie (z. B. Schwarzes Loch)
        if (r > 0) {
            double volume = (4.0 / 3.0) * Math.PI * Math.pow(r, 3);
            double density = m / volume;

            if (density > 1.0E12) {
                double schwarzschildRadius = (2.0 * GRAVITY_G * m) / (LIGHT_SPEED_C * LIGHT_SPEED_C);
                if (r > schwarzschildRadius) {
                    hasAnomaly = true;
                    warnings.append(String.format("Dichte-Inkonsistency! Objekt hat extreme Dichte (%.2E kg/m³). ", density));
                }
            }
        }

        // 3. HABITABLE ZONE BERECHNEN (basierend auf der Distanz zur Sonne)
        double sunLuminosity = 3.828E26;
        double innerBoundary = 0.95 * 1.496E11 * Math.sqrt(sunLuminosity / 3.828E26);
        double outerBoundary = 1.37 * 1.496E11 * Math.sqrt(sunLuminosity / 3.828E26);

        if (distanceToSun >= innerBoundary && distanceToSun <= outerBoundary) {
            isHabitable = true;
            habDetails = String.format("HABITABEL! Orbit des Mutterkorpers (%.2E m) liegt im flüssigen Wasserbereich.", distanceToSun);
        } else {
            habDetails = String.format("Nicht habitabel (Soll-Bereich: %.2E m - %.2E m, Ist-Abstand: %.2E m)", innerBoundary, outerBoundary, distanceToSun);
        }

        // 4. ROCHE-LIMIT-PRÜFUNG: Zerreißt der Mutterplanet den Mond?
        if (parent != null && r > 0 && mondBahnradius != null) {
            double parentMass = parent.getGeKra().doubleValue();
            double parentDensity = parent.getDichte().doubleValue();

            if (parentDensity > 0) {
                // Radius des Mutterplaneten aus Masse und Dichte ermitteln
                double parentRadius = Math.pow((3.0 * parentMass) / (4.0 * Math.PI * parentDensity), 1.0 / 3.0);

                double objVolume = (4.0 / 3.0) * Math.PI * Math.pow(r, 3);
                double objDensity = m / objVolume;

                // Roche-Limit bezogen auf den Mutterplaneten
                double rocheLimitPlanet = 2.44 * parentRadius * Math.pow(parentDensity / objDensity, 1.0 / 3.0);

                // WICHTIG: Hier den echten Bahnradius des Mondes um den Planeten verwenden!
                double mondAbstand = mondBahnradius.doubleValue();

                if (mondAbstand < rocheLimitPlanet) {
                    hasAnomaly = true;
                    warnings.append(String.format("Roche-Kollaps! Abstand zum Mutterplaneten (%.2E m) ist kleiner als das Roche-Limit (%.2E m). Der Mond wird zerrissen! ", mondAbstand, rocheLimitPlanet));
                }
            }
        }

        if (warnings.length() == 0) {
            warnings.append("Physikalisch stabil.");
        }

        // WICHTIG: Die fehlende Rückgabeanweisung
        return new EvaluationResult(isHabitable, habDetails, hasAnomaly, warnings.toString());
    }

    /**
     * Analysiert einen Himmelskörper auf physikalische Konsistenz und Habitable Zonen.
     */
    public static EvaluationResult evaluateHimmelskoerper(String name, BigDecimal mass, BigDecimal radius, BigDecimal distanceToSun, BigDecimal temp) {
        if (mass == null || radius == null || distanceToSun == null || temp == null) {
            return new EvaluationResult(false, "Unvollständige Daten", false, "Keine Anomalien prüfbar");
        }

        double m = mass.doubleValue();
        double r = radius.doubleValue();
        double d = distanceToSun.doubleValue();
        double t = temp.doubleValue();

        boolean isHabitable = false;
        String habDetails = "Außerhalb der habitablen Zone";
        boolean hasAnomaly = false;
        StringBuilder warnings = new StringBuilder();

        // 1. KONSISTENZ-PRÜFUNG: Dichte-Anomalie (z.B. Schwarzes Loch vs. normaler Stern)
        if (r > 0) {
            double volume = (4.0 / 3.0) * Math.PI * Math.pow(r, 3);
            double density = m / volume;

            // Ist die Dichte physikalisch unmöglich hoch für einen normalen Planeten/Stern?
            if (density > 1.0E12) { // Typische Dichte eines Weißen Zwergs / Neutronensterns überschritten
                // Berechne echten Schwarzschild-Radius: Rs = 2GM / c^2
                double schwarzschildRadius = (2.0 * GRAVITY_G * m) / (LIGHT_SPEED_C * LIGHT_SPEED_C);
                if (r > schwarzschildRadius) {
                    hasAnomaly = true;
                    warnings.append(String.format("Dichte-Inkonsistenz! Objekt hat extreme Dichte (%.2E kg/m³), ist aber größer als sein Schwarzschild-Radius (%.2f m). Eigentlich müsste hier ein Sternen-Kollaps / Schwarzes Loch vorliegen! ", density, schwarzschildRadius));
                }
            }
        }

        // 2. HABITABLE ZONE BERECHNEN (Relativ zu unserer Sonne als Standardwert)
        // Strahlungsleistung unserer Sonne L ≈ 3.828E26 Watt
        double sunLuminosity = 3.828E26;

        // Grenzen der habitablen Zone für flüssiges Wasser (ca. 0.95 AE bis 1.37 AE für unsere Sonne)
        // 1 AE = 1.496E11 Meter
        double innerBoundary = 0.95 * 1.496E11 * Math.sqrt(sunLuminosity / 3.828E26);
        double outerBoundary = 1.37 * 1.496E11 * Math.sqrt(sunLuminosity / 3.828E26);

        if (d >= innerBoundary && d <= outerBoundary) {
            isHabitable = true;
            habDetails = String.format("HABITABEL! Orbit (%.2E m) liegt perfekt im flüssigen Wasserbereich (%.2E m - %.2E m).", d, innerBoundary, outerBoundary);
        } else {
            habDetails = String.format("Nicht habitabel (Soll-Bereich: %.2E m - %.2E m, Ist-Abstand: %.2E m)", innerBoundary, outerBoundary, d);
        }

        // 3. ROCHE-LIMIT-PRÜFUNG: Zerreißt die Sonne den Planeten?
        // Sonne-Dichte ca. 1408 kg/m³, Sonne-Radius ca. 6.9634E8 m
        double sunDensity = 1408.0;
        double sunRadius = 6.9634E8;
        if (r > 0) {
            double objVolume = (4.0 / 3.0) * Math.PI * Math.pow(r, 3);
            double objDensity = m / objVolume;
            double rocheLimit = 2.44 * sunRadius * Math.pow(sunDensity / objDensity, 1.0 / 3.0);

            if (d < rocheLimit) {
                hasAnomaly = true;
                warnings.append(String.format("Roche-Kollaps! Abstand zur Sonne (%.2E m) ist kleiner als das Roche-Limit (%.2E m). Der Himmelskörper müsste durch Gezeitenkräfte zerrissen werden und einen Ring bilden! ", d, rocheLimit));
            }
        }

        if (warnings.length() == 0) {
            warnings.append("Physikalisch stabil.");
        }

        return new EvaluationResult(isHabitable, habDetails, hasAnomaly, warnings.toString());
    }
}