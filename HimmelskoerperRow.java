package org.example.radialpower;

import java.math.BigDecimal;

public class HimmelskoerperRow {
    private String name;
    private BigDecimal temp;
    private BigDecimal strahlungsdruck;

    public HimmelskoerperRow(String name, BigDecimal temp, BigDecimal strahlungsdruck) {
        this.name = name;
        // Falls die Werte im Enum null sind, weisen wir Standardwerte zu
        this.temp = (temp != null) ? temp : BigDecimal.ZERO;
        this.strahlungsdruck = (strahlungsdruck != null && strahlungsdruck.doubleValue() > 0)
                ? strahlungsdruck
                : new BigDecimal("1.0E14"); // Sinnvoller Default für den Shader
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getTemp() {
        return temp;
    }

    public void setTemp(BigDecimal temp) {
        this.temp = temp;
    }

    public BigDecimal getStrahlungsdruck() {
        return strahlungsdruck;
    }

    public void setStrahlungsdruck(BigDecimal strahlungsdruck) {
        this.strahlungsdruck = strahlungsdruck;
    }
}