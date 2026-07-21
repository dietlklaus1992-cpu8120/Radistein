package org.example.radialpower;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Point3D;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javax.swing.table.DefaultTableModel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class HelloApplication extends Application {

    private static HelloController controllerInstance;
    private static TableView<LivePressureRow> tableView;
    private static ObservableList<LivePressureRow> tableData;

    private static TextArea scienceTerminal;

    // --- NEU: Liste der aktiv ausgewählten Himmelskörper, die im Fenster bleiben sollen ---
    private static final List<Himmelskoerper> activeHimmelskoerperList = new ArrayList<>();

    private void startSimulationThread() {
        Thread simulationThread = new Thread(() -> {
            try {
                double angle = 0.0;
                int ticks = 0;

                while (!Thread.currentThread().isInterrupted()) {
                    final Himmelskoerper aktuellerKoerper = selectedHimmelskoerper;

                    // Dynamische Werte des primär selektierten Körpers
                    double orbitRadius = aktuellerKoerper.getKreBa().doubleValue();
                    double masse = aktuellerKoerper.getGeKra().doubleValue();
                    double dichte = aktuellerKoerper.getDichte().doubleValue();
                    double tempK = aktuellerKoerper.getTemp().doubleValue();

                    double berechneterRadius = 0.0;
                    if (dichte > 0) {
                        berechneterRadius = Math.pow((3.0 * masse) / (4.0 * Math.PI * dichte), 1.0 / 3.0);
                    }

                    // Sonden-Position basierend auf der Bahn des primär ausgewählten Körpers
                    double x = Math.cos(angle) * orbitRadius;
                    double y = Math.sin(angle) * orbitRadius;
                    Point3D realPos = new Point3D(x, y, 0.0);

                    double totalPressure = 0.0;

                    for (int i = 0; i < cones.size(); i++) {
                        RadiationCone cone = cones.get(i);
                        double pressure = cone.calculateRadiationPressure(realPos);
                        totalPressure += pressure;

                        LivePressureRow row = tableData.get(i);
                        row.setStatus(pressure > 0.0 ? "AKTIV (Im Kegel)" : "Inaktiv (Schatten)");
                        row.setPressure(String.format("%.4E Pa", pressure));
                    }

                    LivePressureRow totalRow = tableData.get(tableData.size() - 1);
                    totalRow.setPressure(String.format("%.4E Pa", totalPressure));

                    // Synchronisierung mit Zentristein-Kalkulator
                    zentristeinKalkulator.Volumen = aktuellerKoerper.getVolumen();
                    zentristeinKalkulator.BaGe = aktuellerKoerper.getBaGe();
                    zentristeinKalkulator.GeKra = aktuellerKoerper.getGeKra();
                    zentristeinKalkulator.KreBa = aktuellerKoerper.getKreBa();
                    zentristeinKalkulator.Temp = aktuellerKoerper.getTemp();
                    zentristeinKalkulator.Dichte = aktuellerKoerper.getDichte();
                    zentristeinKalkulator.Strahlungsdruck3 = new BigDecimal("0.736");

                    DefaultTableModel tempModel = new DefaultTableModel();
                    for (int col = 0; col < 32; col++) {
                        tempModel.addColumn("Col" + col);
                    }
                    for (int row = 0; row < 5; row++) {
                        tempModel.addRow(new Object[32]);
                    }

                    javax.swing.JTable dummyTable = new javax.swing.JTable(tempModel);
                    zentristeinKalkulator.tableRef = dummyTable;

                    zentristeinKalkulator.calcRad1Obj1Act(tempModel);
                    double velocity = aktuellerKoerper.getBaGe().doubleValue(); // v in m/s
                    // Delta-Zeit pro Simulationstick (bei 50ms Sleep-Time z.B. 0.05 Sekunden)
                    double dt = 0.05;

                    // Zeitraffer-Faktor (da echte Planeten-Orbits Tage/Jahre dauern)
                    double timeScale = 1.0E5;

                    // Angular Velocity: omega = v / r
                    if (orbitRadius > 0) {
                        double omega = velocity / orbitRadius;
                        angle += omega * dt * timeScale; // Dynamisches Takten!
                    }
                    BigDecimal zentristeinDruck = zentristeinKalkulator.getStrahlungsdruck();
                    if (zentristeinDruck == null) {
                        zentristeinDruck = BigDecimal.ZERO;
                    }

                    if (ticks % 20 == 0) {
                        AstrophysicsEngine.EvaluationResult result = AstrophysicsEngine.evaluateHimmelskoerper(
                                aktuellerKoerper.toString(),
                                BigDecimal.valueOf(masse),
                                BigDecimal.valueOf(berechneterRadius),
                                BigDecimal.valueOf(orbitRadius),
                                BigDecimal.valueOf(tempK)
                        );

                        final int currentTicks = ticks;
                        final String habDetails = result.habitabilityDetails;
                        final boolean hasAnomaly = result.hasAnomaly;
                        final String warning = result.anomalyWarning;
                        final String zentristeinDruckString = zentristeinDruck.toPlainString();

                        final double finalRealX = realPos.getX();
                        final double finalRealY = realPos.getY();
                        final String finalKoerperName = aktuellerKoerper.toString();

                        Platform.runLater(() -> {
                            scienceTerminal.appendText(String.format(
                                    "\n[Scan-Tick %d] Objekt: %s | Koordinaten: [X: %.2E, Y: %.2E]\n",
                                    currentTicks, finalKoerperName, finalRealX, finalRealY
                            ));
                            scienceTerminal.appendText(String.format(
                                    ">> Zentristein-Strahlungsdruck-Kraft: %s Newton\n",
                                    zentristeinDruckString
                            ));
                            scienceTerminal.appendText(">> Habitable Zone: " + habDetails + "\n");
                            if (hasAnomaly) {
                                scienceTerminal.appendText("⚠️ PHYSIKALISCHE ANOMALIE: " + warning + "\n");
                            } else {
                                scienceTerminal.appendText(">> System-Integrität: " + warning + "\n");
                            }
                            scienceTerminal.selectEnd();
                            scienceTerminal.deselect();
                        });
                    }

                    // Virtueller Orbit-Wert für den Hauptkörper
                    double visualScaleX = Math.cos(angle) * orbitRadius;
                    final double finalVisualX = visualScaleX;

                    // 1. Erstelle eine finale Kopie des aktuellen Winkels
                    final double finalAngle = angle;
                    final double finalTempK = tempK;
                    final double finalZentristeinDruckDouble = zentristeinDruck.doubleValue();

                    Platform.runLater(() -> {
                        if (controllerInstance != null) {
                            // 2. Nutze hier die finale Kopie "finalAngle" statt "angle"
                            controllerInstance.setAngle(finalAngle);
                            controllerInstance.updateRadiationData(finalTempK, finalZentristeinDruckDouble);
                        }
                        tableView.refresh();
                    });

                    angle += 0.05;
                    ticks++;
                    Thread.sleep(50);
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        simulationThread.setDaemon(true);
        simulationThread.start();
    }
    private static final List<RadiationCone> cones = new ArrayList<>();

    static {
        cones.add(new RadiationCone("Kegel ALPHA (Fokussiert)", new Point3D(1, 0, 0), 30.0, 4.0E17));
        cones.add(new RadiationCone("Kegel BETA (Breitband)", new Point3D(-0.7, 0.7, 0), 60.0, 2.5E17));
        cones.add(new RadiationCone("Kegel GAMMA (Hochenergie)", new Point3D(0.5, -0.8, 0), 15.0, 9.0E17));
    }

    public static List<RadiationCone> getCones() {
        return cones;
    }

    private static ComboBox<Himmelskoerper> himmelskoerperComboBox;
    private static Himmelskoerper selectedHimmelskoerper;
    private static final Strahlungsdruckkalkulation zentristeinKalkulator = new Strahlungsdruckkalkulation();

    @Override
    public void start(Stage stage) {
        VBox mainLayout = new VBox();
        mainLayout.setStyle("-fx-background-color: #111111;");
        mainLayout.setPadding(new Insets(10));
        mainLayout.setSpacing(10);

        HBox selectionBar = new HBox();
        selectionBar.setSpacing(15);
        selectionBar.setPadding(new Insets(5));
        selectionBar.setStyle("-fx-background-color: #222222; -fx-background-radius: 5;");

        Label selectLabel = new Label("Himmelskörper für Simulation wählen:");
        selectLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        himmelskoerperComboBox = new ComboBox<>();

        ObservableList<Himmelskoerper> options = FXCollections.observableArrayList();
        options.addAll(Planet.values());
        options.addAll(Mond.values());
        himmelskoerperComboBox.setItems(options);

        himmelskoerperComboBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Himmelskoerper item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.toString());
            }
        });
        himmelskoerperComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Himmelskoerper item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.toString());
            }
        });

        // Startkonfiguration
        himmelskoerperComboBox.getSelectionModel().select(Planet.ERDE);
        selectedHimmelskoerper = Planet.ERDE;
        activeHimmelskoerperList.add(Planet.ERDE); // Erdumlaufbahn von Anfang an drin

        // Reset-Button, falls die GUI zu voll wird
        Button btnReset = new Button("Reset Auswahl");
        btnReset.setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-font-weight: bold;");
        btnReset.setOnAction(e -> {
            activeHimmelskoerperList.clear();
            activeHimmelskoerperList.add(selectedHimmelskoerper);
            scienceTerminal.appendText("\n[System] Auswahl zurückgesetzt auf: " + selectedHimmelskoerper + "\n");
        });

        // Listener bei Wechsel des Himmelskörpers
        himmelskoerperComboBox.setOnAction(e -> {
            selectedHimmelskoerper = himmelskoerperComboBox.getSelectionModel().getSelectedItem();
            if (selectedHimmelskoerper != null) {
                // Wenn noch nicht in der Liste, füge ihn hinzu
                if (!activeHimmelskoerperList.contains(selectedHimmelskoerper)) {
                    activeHimmelskoerperList.add(selectedHimmelskoerper);
                }
                scienceTerminal.appendText("\n[System] Ziel gewechselt zu: " + selectedHimmelskoerper + " (aktiviert)\n");
            }
        });

        selectionBar.getChildren().addAll(selectLabel, himmelskoerperComboBox, btnReset);

        HBox topSplit = new HBox();
        topSplit.setSpacing(10);

        Pane containerPane = new Pane();
        containerPane.setPrefSize(400, 400);

        tableView = new TableView<>();
        tableView.setPrefWidth(450);
        tableView.setStyle("-fx-background-color: #222222;");

        setupTableColumns();
        topSplit.getChildren().addAll(containerPane, tableView);

        scienceTerminal = new TextArea();
        scienceTerminal.setEditable(false);
        scienceTerminal.setPrefHeight(150);
        scienceTerminal.setStyle("-fx-control-inner-background: #000000; -fx-text-fill: #33FF33; -fx-font-family: 'Courier New';");
        scienceTerminal.setText("=== ASTROPHYSICS ENGINE LIVE-DIAGNOSTICS ===\nStarte Sonden-Scans...\n");

        mainLayout.getChildren().addAll(selectionBar, topSplit, scienceTerminal);

        controllerInstance = new HelloController();
        // Übergib dem Controller die dynamische Liste der aktiven Körper
        controllerInstance.setActiveHimmelskoerperList(activeHimmelskoerperList);

        Scene scene = new Scene(mainLayout, 870, 640);
        stage.setTitle("Wissenschaftlicher Sonnensimulator & Konsistenz-Prüfer");
        stage.setScene(scene);
        stage.show();

        controllerInstance.setContainerPane(containerPane);
        controllerInstance.initialize();

        for (RadiationCone cone : cones) {
            tableData.add(new LivePressureRow(cone.getName(), String.format("%.1f°", cone.getAngleDegrees()), "Berechne...", "0.0 Pa"));
        }
        tableData.add(new LivePressureRow("--- GESAMTDRUCK ---", "", "", "0.0 Pa"));

        startSimulationThread();
    }

    private void setupTableColumns() {
        TableColumn<LivePressureRow, String> nameCol = new TableColumn<>("Sektor / Kegel");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(160);

        TableColumn<LivePressureRow, String> angleCol = new TableColumn<>("Öffnung");
        angleCol.setCellValueFactory(new PropertyValueFactory<>("angle"));
        angleCol.setPrefWidth(80);

        TableColumn<LivePressureRow, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(110);

        TableColumn<LivePressureRow, String> pressureCol = new TableColumn<>("Strahlungsdruck");
        pressureCol.setCellValueFactory(new PropertyValueFactory<>("pressure"));
        pressureCol.setPrefWidth(100);

        tableView.getColumns().addAll(nameCol, angleCol, statusCol, pressureCol);

        tableData = FXCollections.observableArrayList();
        tableView.setItems(tableData);
    }

    public static void main(String[] args) {
        launch(args);
    }
}