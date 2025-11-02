package edu.adelaide.fir3;

public class AppState {
    public volatile boolean playing = false;
    public volatile int speed = 1;        // 1~10
    public volatile String filter = "All"; // 预留：All/LEO/MEO/GEO
    public volatile boolean showTrails = true;
}
