package org.example.radialpower;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class LivePressureRow {
    private final StringProperty name;
    private final StringProperty angle;
    private final StringProperty status;
    private final StringProperty pressure;

    public LivePressureRow(String name, String angle, String status, String pressure) {
        this.name = new SimpleStringProperty(name);
        this.angle = new SimpleStringProperty(angle);
        this.status = new SimpleStringProperty(status);
        this.pressure = new SimpleStringProperty(pressure);
    }

    // Getter & Setter mit JavaFX Properties (garantiert flüssiges, fehlerfreies UI-Update)
    public String getName() { return name.get(); }
    public StringProperty nameProperty() { return name; }
    public void setName(String name) { this.name.set(name); }

    public String getAngle() { return angle.get(); }
    public StringProperty angleProperty() { return angle; }
    public void setAngle(String angle) { this.angle.set(angle); }

    public String getStatus() { return status.get(); }
    public StringProperty statusProperty() { return status; }
    public void setStatus(String status) { this.status.set(status); }

    public String getPressure() { return pressure.get(); }
    public StringProperty pressureProperty() { return pressure; }
    public void setPressure(String pressure) { this.pressure.set(pressure); }
}