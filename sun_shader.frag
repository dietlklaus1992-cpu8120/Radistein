#ifdef GL_ES
precision mediump float;
#endif

// Inputs vom JavaFX-Programm
uniform vec2 u_resolution;         // Bildschirmauflösung (Breite, Höhe)
uniform float u_time;              // Fortlaufende Zeit für Animationen
uniform float u_temperature;       // Normierte Temperatur (z.B. 0.8 bis 1.4)
uniform float u_radiation_pressure;// Strahlungsdruck

void main() {
    // Normalisierte Koordinaten (Zentrum ist 0.0, 0.0)
    vec2 uv = (gl_FragCoord.xy - 0.5 * u_resolution.xy) / u_resolution.y;

    // Abstand zum Zentrum der Sonne
    float dist = length(uv);

    // ------------------------------------------------------------------
    // NEU: Werte auf maximal 5% Abweichung (Bereich 0.95 bis 1.05) dämpfen
    // ------------------------------------------------------------------
    float stableTemp = 1.0 + (u_temperature - 1.0) * 0.15; // Reduziert die Schwankung drastisch
    float stablePressure = 1.0 + (u_radiation_pressure - 1.0) * 0.15;

    // ------------------------------------------------------------------
    // NEU: Radius von 0.15 auf 0.20 erhöht.
    // (80 Pixel Voxel-Radius / 400 Pixel Canvas-Höhe = 0.20)
    // ------------------------------------------------------------------
    float coreRadius = 0.20 * stableTemp;
    float core = smoothstep(coreRadius, coreRadius - 0.02, dist);

    // 2. Die Korona (Glimmen der Sonne)
    // Nutzt jetzt die gedämpften Werte für eine ruhigere Aura
    float coronaSize = 0.12 + (stablePressure * 0.05);
    float corona = exp(-dist * (5.0 / coronaSize)) * stableTemp;

    // 3. Radioaktive/Strahlungs-Druckwellen (Kreisrunde Expansionswellen)
    float waveSpeed = 2.0;
    float waveFrequency = 15.0;
    float wave = sin(dist * waveFrequency - u_time * waveSpeed) * 0.5 + 0.5;

    // Die Wellen verblassen nach außen hin
    float waveFade = smoothstep(0.5, 0.2, dist);
    float radiationField = wave * waveFade * (stablePressure * 0.4);

    // Farbpalette (Gelb/Rot für die Sonne, Blau/Violett für die Wellen)
    vec3 sunColor = vec3(1.0, 0.4 + (stableTemp * 0.2), 0.1) * (core + corona);
    vec3 radiationColor = vec3(0.4, 0.1, 0.8) * radiationField;

    // Finales Bild zusammensetzen
    vec3 finalColor = sunColor + radiationColor;

    // Sanfter Alpha-Übergang am Rand
    float alpha = smoothstep(0.6, 0.2, dist);

    gl_FragColor = vec4(finalColor, alpha);
}