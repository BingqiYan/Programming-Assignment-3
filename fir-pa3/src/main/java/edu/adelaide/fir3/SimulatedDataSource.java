package edu.adelaide.fir3;

import edu.adelaide.fir3.model.LatLng;
import edu.adelaide.fir3.model.PositionEvent;

import javax.swing.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class SimulatedDataSource implements DataSource {
    private final AppState app;
    private final PositionCallback cb;
    private final FinishedCallback done;
    private final Timer timer;
    private double t = 0.0;

    public SimulatedDataSource(AppState app, PositionCallback cb, FinishedCallback done) {
        this.app = app; this.cb = cb; this.done = done;
        this.timer = new Timer(40, e -> tick()); // ~25fps
    }

    @Override public void play()  { if (!timer.isRunning()) timer.start(); app.playing = true; }
    @Override public void pause() { timer.stop(); app.playing = false; }
    @Override public void reset() { t = 0.0; }
    @Override public void close() { timer.stop(); }

    private void tick() {
        int sp = Math.max(1, app.speed);
        t += 0.04 * sp;

        // 三颗不同“轨道层级”的卫星（纯演示）
        emit("SAT-LEO-1", 550_000, omega("LEO") * t, latAmp("LEO") * Math.sin(t * 0.02));
        emit("SAT-MEO-1", 20_000_000, omega("MEO") * t, latAmp("MEO") * Math.sin(t * 0.02));
        emit("SAT-GEO-1", 35_786_000, omega("GEO") * t, latAmp("GEO") * Math.sin(t * 0.02));
    }

    private void emit(String id, double alt, double rad, double lat) {
        if (!"All".equalsIgnoreCase(app.filter) && !id.contains(app.filter)) return;
        double lng = Math.toDegrees(rad % (2*Math.PI)) - 180;
        cb.onPosition(new PositionEvent(id, new LatLng(lat, lng), alt, System.currentTimeMillis()));
    }

    private double omega(String cls) {
        switch (cls) {
            case "LEO": return 2*Math.PI / (90*60);
            case "MEO": return 2*Math.PI / (6*3600);
            case "GEO": return 2*Math.PI / (24*3600);
            default:    return 2*Math.PI / (3*3600);
        }
    }
    private double latAmp(String cls) {
        switch (cls) {
            case "LEO": return 35;
            case "MEO": return 15;
            case "GEO": return 0.5;
            default:    return 10;
        }
    }
}
