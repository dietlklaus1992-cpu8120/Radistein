package org.example.radialpower;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.geometry.Point3D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.ArrayList;
import java.util.List;

public class HelloController {

    @FXML
    private Pane containerPane;

    private Canvas canvas;
    private GraphicsContext gc;
    private WritableImage img;
    private PixelWriter pw;

    private double time = 0.0;
    private volatile double currentAngle = 0.0; // Wird vom Simulationsthread synchronisiert

    private volatile double currentTemperature = 1.0;
    private volatile double currentRadiationPressure = 0.5;

    private final int WIDTH = 400;
    private final int HEIGHT = 400;

    private Sphere_h sunSphere;
    private double rotationAngle = 0.0;

    // --- NEU: Liste der aktiven Himmelskörper, die der Controller zeichnen soll ---
    private List<Himmelskoerper> activeHimmelskoerperList = new ArrayList<>();

    public void setContainerPane(Pane pane) {
        this.containerPane = pane;
    }

    public void setActiveHimmelskoerperList(List<Himmelskoerper> list) {
        this.activeHimmelskoerperList = list;
    }

    public void setAngle(double angle) {
        this.currentAngle = angle;
    }

    public void updateRadiationData(double temp, double radiationPressure) {
        this.currentTemperature = Math.min(2.0, Math.max(0.1, temp / 10000000.0));
        this.currentRadiationPressure = Math.min(2.0, Math.max(0.0, radiationPressure / 1.0E15));
    }

    @FXML
    public void initialize() {
        if (containerPane == null) {
            return;
        }

        canvas = new Canvas(WIDTH, HEIGHT);
        gc = canvas.getGraphicsContext2D();
        img = new WritableImage(WIDTH, HEIGHT);
        pw = img.getPixelWriter();

        containerPane.getChildren().clear();
        containerPane.getChildren().add(canvas);

        sunSphere = new Sphere_h(40.0, 20, 20);
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                // -----------------------------------------------------------------
                // NEU: Pulsation im Java-Code extrem dämpfen (maximal 5% Schwankung)
                // -----------------------------------------------------------------
                double pulse = Math.sin(time) * 0.05; // Schwingt jetzt nur noch um max +-5% (-0.05 bis +0.05)

                // Wir halten den Grundwert stabil bei 1.0
                currentTemperature = 1.0 + pulse;
                currentRadiationPressure = 1.0 + pulse;

                // 1. Berechne den prozeduralen Shader-Hintergrund auf der CPU
                renderShader();

                // 2. Zeichne die Strahlungskegel und das Testobjekt
                renderRadiationConesAndPlanets();

                // 3. Zeichne die rotierenden 3D-Voxel-Punkte darüber
                render3DSpherePoints();

                // Zeitschritt
                time += 0.03;
                rotationAngle += 0.01;
            }
        };
        timer.start();
    }

    // Der mathematische 2D-Shader (CPU-seitig emuliert)
    private void renderShader() {
        double halfW = WIDTH / 2.0;
        double halfH = HEIGHT / 2.0;

        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                double uvX = (x - halfW) / HEIGHT;
                double uvY = (y - halfH) / HEIGHT;
                double dist = Math.sqrt(uvX * uvX + uvY * uvY);

                // -----------------------------------------------------------------
                // NEU: Kern-Radius von 0.15 auf 0.24 vergrößert,
                // damit er exakt unter der 3D-Voxel-Kugel liegt.
                // -----------------------------------------------------------------
                // ALT: double coreRadius = 0.24 * currentTemperature;
                double coreRadius = 0.12 * currentTemperature;
                double core = smoothstep(coreRadius, coreRadius - 0.02, dist);

                double coronaSize = 0.12 + (currentRadiationPressure * 0.05);
                double corona = Math.exp(-dist * (5.0 / coronaSize)) * currentTemperature;

                // Modulierte Sinuswelle für die Expansion nach außen
                double waveSpeed = 2.0;
                double waveFrequency = 15.0;
                double wave = Math.sin(dist * waveFrequency - time * waveSpeed) * 0.5 + 0.5;

                double waveFade = smoothstep(0.5, 0.2, dist);
                double radiationField = wave * waveFade * (currentRadiationPressure * 0.4);

                double rSun = 1.0 * (core + corona);
                double gSun = (0.4 + (currentTemperature * 0.2)) * (core + corona);
                double bSun = 0.1 * (core + corona);

                double rRad = 0.4 * radiationField;
                double gRad = 0.1 * radiationField;
                double bRad = 0.8 * radiationField;

                double r = Math.min(1.0, rSun + rRad);
                double g = Math.min(1.0, gSun + gRad);
                double b = Math.min(1.0, bSun + bRad);

                pw.setColor(x, y, Color.color(r, g, b));
            }
        }
        gc.drawImage(img, 0, 0);
    }

    // Rendert die echten Voxel-Punkte aus Sphere_h im 3D-Raum
    private void render3DSpherePoints() {
        if (sunSphere == null || sunSphere.getPoints() == null) return;

        double centerX = WIDTH / 2.0;
        double centerY = HEIGHT / 2.0;

        double cosY = Math.cos(rotationAngle);
        double sinY = Math.sin(rotationAngle);

        for (Voxel voxel : sunSphere.getPoints()) {
            double lx = voxel.x - 500.0;
            double ly = voxel.y - 500.0;
            double lz = voxel.z - 50.0;

            // Rotation um Y
            double rotX = lx * cosY - lz * sinY;
            double rotZ = lx * sinY + lz * cosY;
            double rotY = ly;

            // -----------------------------------------------------------------
            // NEU: Projektionsfaktor verringert (300 -> 180), damit die
            // Kugel-Voxel schrumpfen und sich perfekt AUF dem veränderten
            // Shader-Sonnenkern von 0.24 einfinden.
            // -----------------------------------------------------------------
            double distance = 180.0;
            double projectionFactor = distance / (distance + rotZ);
            double screenX = centerX + rotX * projectionFactor;
            double screenY = centerY + rotY * projectionFactor;

            if (screenX >= 0 && screenX < WIDTH && screenY >= 0 && screenY < HEIGHT) {
                double size = Math.max(1.0, 3.0 * projectionFactor);
                double hue = ((voxel.type - 'A') / 26.0) * 360.0;
                Color voxelColor = Color.hsb(hue, 0.6, 0.8 + (currentTemperature * 0.1));

                gc.setFill(voxelColor);
                gc.fillOval(screenX - size / 2, screenY - size / 2, size, size);
            }
        }
    }

    /**
     * Rechnet den realen Abstand in Metern logarithmisch in einen sichtbaren Pixelradius
     * zwischen ca. 45 und 190 Pixeln um.
     */
    private double calculateVisualRadius(double realDistanceMeters) {
        if (realDistanceMeters <= 0) return 45.0;

        // Logarithmische Skalierung für realistische Größenordnungen im kleinen Fenster
        // Merkur (ca. 5.7E10 m) bis Pluto/Neptun (ca. 5.9E12 m)
        double minLog = Math.log10(3.0E10); // Untergrenze knapp unter Merkur
        double maxLog = Math.log10(6.0E12); // Obergrenze knapp über Pluto
        double currentLog = Math.log10(realDistanceMeters);

        double ratio = (currentLog - minLog) / (maxLog - minLog);
        ratio = Math.max(0.0, Math.min(1.0, ratio)); // Begrenzen auf 0 bis 1

        // Verteile visuell im Bereich von 45 Pixeln (nahe am Sonnenrand) bis 185 Pixeln (Bildschirmrand)
        return 45.0 + ratio * 140.0;
    }

    private void renderRadiationConesAndPlanets() {
        double centerX = WIDTH / 2.0;
        double centerY = HEIGHT / 2.0;

        List<RadiationCone> cones = HelloApplication.getCones();
        if (cones == null) return;

        // 1. Strahlungskegel zeichnen
        for (RadiationCone cone : cones) {
            Point3D dir = cone.getDirection();
            double length = 180.0;
            double targetX = centerX + dir.getX() * length;
            double targetY = centerY + dir.getY() * length;

            gc.setStroke(Color.rgb(255, 0, 100, 0.4));
            gc.setLineWidth(1.5);
            gc.strokeLine(centerX, centerY, targetX, targetY);

            gc.setFill(Color.rgb(255, 0, 100, 0.05));
            double baseAngle = Math.atan2(dir.getY(), dir.getX());
            double halfAngleRad = Math.toRadians(cone.getAngleDegrees() / 2.0);

            gc.fillArc(centerX - length, centerY - length, length * 2, length * 2,
                    Math.toDegrees(-baseAngle - halfAngleRad),
                    cone.getAngleDegrees(), javafx.scene.shape.ArcType.ROUND);
        }

        gc.setFont(new Font("Courier New", 10));

        // Positionen von Erdoberfläche & Mutterkörpern zwischenspeichern
        double erdePosX = centerX;
        double erdePosY = centerY;
        boolean erdeGefunden = false;

        // 2. Durchlauf: Mutterplaneten (Sonne-Zentrum) EINMALIG zeichnen
        for (Himmelskoerper koerper : activeHimmelskoerperList) {
            if (koerper.getParent() != null) continue; // Monde im 1. Durchlauf überspringen

            double realDistance = koerper.getKreBa().doubleValue();
            double visualOrbitRadius = calculateVisualRadius(realDistance);

            // Orbit um die Sonne zeichnen
            gc.setStroke(Color.rgb(255, 255, 255, 0.15));
            gc.setLineWidth(1.0);
            gc.strokeOval(centerX - visualOrbitRadius, centerY - visualOrbitRadius,
                    visualOrbitRadius * 2, visualOrbitRadius * 2);

            // Individuelle Winkelgeschwindigkeit pro Planet berechnen: omega = v / r
            double v = koerper.getBaGe().doubleValue();
            double r = realDistance;
            double omega = (r > 0) ? (v / r) : 0.0;

            double guiSpeedScale = 1.0E6;
            double planetAngle = currentAngle * omega * guiSpeedScale;

            // Start-Phasenverschiebung, damit sie nicht alle starr auf einer Linie starten
            if (koerper instanceof Enum) {
                planetAngle += ((Enum<?>) koerper).ordinal() * 0.8;
            }

            double objX = centerX + Math.cos(planetAngle) * visualOrbitRadius;
            double objY = centerY + Math.sin(planetAngle) * visualOrbitRadius;

            if (koerper == Planet.ERDE || koerper.toString().contains("ERDE")) {
                erdePosX = objX;
                erdePosY = objY;
                erdeGefunden = true;
            }

            // Zeichnen des Planeten
            gc.setFill(Color.BLUE);
            gc.fillOval(objX - 5, objY - 5, 10, 10);
            gc.setFill(Color.WHITE);
            gc.fillText(koerper.toString(), objX + 8, objY + 4);
        }

        // 3. Durchlauf: Monde um ihren Mutterplaneten zeichnen
        // 3. Durchlauf: Monde um ihren Mutterplaneten zeichnen
        for (Himmelskoerper koerper : activeHimmelskoerperList) {
            Himmelskoerper parent = koerper.getParent();
            if (parent == null) continue; // Reine Planeten überspringen

            double parentX = erdeGefunden ? erdePosX : centerX;
            double parentY = erdeGefunden ? erdePosY : centerY;

            double mondOrbitRadiusVisual = 25.0;

            gc.setStroke(Color.rgb(100, 200, 255, 0.3));
            gc.setLineWidth(0.8);
            gc.strokeOval(parentX - mondOrbitRadiusVisual, parentY - mondOrbitRadiusVisual,
                    mondOrbitRadiusVisual * 2, mondOrbitRadiusVisual * 2);

            // -----------------------------------------------------------------
            // KORREKTUR: Takten über das echte Umlaufzeiten-Verhältnis (Kepler / Orbit-Verhältnis)
            // -----------------------------------------------------------------
            double parentVelocity = parent.getBaGe().doubleValue();
            double parentRadius = parent.getKreBa().doubleValue();
            double parentOmega = parentVelocity / parentRadius;

            // Relatives Taktverhältnis: Der Mond umkreist die Erde ca. 13,37-mal so schnell
            // wie die Erde die Sonne umrundet (365,25 / 27,32 Tage).
            // Wenn es echte Bahndaten für Mond-Körper gibt, nutzen wir deren realen Takt:
            double moonOrbitRatio = 13.37; // Standard für Erdmond

            // Falls Sie die exakten Werten aus dem Enum rechnen möchten:
            if (koerper.getKreBa().doubleValue() > 0 && parentRadius > 0) {
                // Taktet den Mond synchron zur verstrichenen Planeten-Zeit
                double parentOrbitPeriodSeconds = (2.0 * Math.PI * parentRadius) / parentVelocity;
                double moonVelocity = koerper.getBaGe().doubleValue();
                double moonRadius = koerper.getKreBa().doubleValue();
                double moonOrbitPeriodSeconds = (2.0 * Math.PI * moonRadius) / moonVelocity;

                moonOrbitRatio = parentOrbitPeriodSeconds / moonOrbitPeriodSeconds;
            }

            // Aktueller Winkel des Planeten aufgreifen und mit dem relativen Verhältnis skalieren:
            double parentAngle = currentAngle * parentOmega * 1.0E6;
            if (parent instanceof Enum) {
                parentAngle += ((Enum<?>) parent).ordinal() * 0.8;
            }

            double mondAngle = parentAngle * moonOrbitRatio;

            double mondX = parentX + Math.cos(mondAngle) * mondOrbitRadiusVisual;
            double mondY = parentY + Math.sin(mondAngle) * mondOrbitRadiusVisual;

            gc.setFill(Color.LIGHTGRAY);
            gc.fillOval(mondX - 3, mondY - 3, 6, 6);

            gc.setStroke(Color.rgb(255, 255, 255, 0.2));
            gc.strokeLine(parentX, parentY, mondX, mondY);

            gc.setFill(Color.LIGHTYELLOW);
            gc.fillText(koerper.toString(), mondX + 6, mondY + 3);
        }
    }


    private double smoothstep(double edge0, double edge1, double x) {
        double t = Math.min(1.0, Math.max(0.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }
}