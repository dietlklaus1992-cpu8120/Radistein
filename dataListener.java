package org.example.radialpower;

public interface dataListener {
    void onDataReceived(char[][][] grid);
    char[][][] getGridData();
}