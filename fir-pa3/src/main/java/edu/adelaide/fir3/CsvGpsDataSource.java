package edu.adelaide.fir3;

import edu.adelaide.fir3.model.LatLng;
import edu.adelaide.fir3.model.PositionEvent;
import edu.adelaide.fir3.gps.GpsEvent;
import edu.adelaide.fir3.gps.GpsService;

import javax.swing.*;
import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * 适配器：用课程提供的 GpsService 播放 data/gps.dat，
 * 将每条 GpsEvent 转换为 GUI 使用的 PositionEvent。
 *
 * 保持原类名 CsvGpsDataSource，不改 GUI 其他代码。
 */
public class CsvGpsDataSource implements DataSource {
    private final AppState app;
    private final PositionCallback cb;
    private final FinishedCallback done;

    private final File gpsFile;
    private GpsService service;

    private final AtomicBoolean playing = new AtomicBoolean(false);

    public CsvGpsDataSource(AppState app, File file, PositionCallback cb, FinishedCallback done) {
        this.app = app;
        this.cb = cb;
        this.done = done;
        this.gpsFile = file;
    }

    @Override public void play()  {
        if (playing.get()) return;
        playing.set(true);
        startInternal();
        app.playing = true;
    }

    @Override public void pause() {
        playing.set(false);
        stopInternal();
        app.playing = false;
    }

    @Override public void reset() {
        // 停止后重新开始，从文件头播起
        pause();
        play();
    }

    @Override public void close() {
        stopInternal();
    }

    // ---------------- 内部逻辑 ----------------

    private void startInternal() {
        stopInternal(); // 确保只有一个实例
        service = new GpsService(gpsFile.getPath());

        // —— 方案 A：GpsService 提供“监听 + start()”（常见）——
        try {
            service.addListener((GpsEvent ev) -> {
                if (!playing.get()) return;
                // 如果需要过滤（All/LEO/MEO/GEO），可在这里根据 ev 携带的类型字段判断
                cb.onPosition(new PositionEvent(
                        "GPS",
                        new LatLng(ev.getLatitude(), ev.getLongitude()),
                        ev.getAltitude(),
                        ev.getTimestamp()
                ));
            });
            // 如果 GpsService 有速度控制 API，可在这里基于 app.speed 设置
            // service.setSpeedMultiplier(app.speed);

            service.start(); // 开始按其内部节奏推送事件
            return;
        } catch (Throwable ignored) {
            // 若上面方法签名不匹配，则尝试方案B
        }

        // —— 方案 B：GpsService 只有“批量读取”（例如 readAll() 返回 List<GpsEvent>）——
        try {
            List<GpsEvent> all = service.readAll();
            // 用 Swing Timer 模拟播放速度：每 tick 送 app.speed 条
            Timer timer = new Timer(40, null);
            final int[] idx = {0};
            timer.addActionListener(e -> {
                if (!playing.get()) { timer.stop(); return; }
                int sp = Math.max(1, app.speed);
                for (int k = 0; k < sp && idx[0] < all.size(); k++, idx[0]++) {
                    GpsEvent ev = all.get(idx[0]);
                    cb.onPosition(new PositionEvent(
                            "GPS",
                            new LatLng(ev.getLatitude(), ev.getLongitude()),
                            ev.getAltitude(),
                            ev.getTimestamp()
                    ));
                }
                if (idx[0] >= all.size()) {
                    timer.stop();
                    if (done != null) done.onFinished();
                }
            });
            timer.start();
            // 将 timer 实例存起来以便 pause/close，这里简化：依赖 pause() 的 playing 标志停播
        } catch (Throwable t) {
            throw new RuntimeException("GpsService 适配失败：请确认其 API（addListener/start 或 readAll）。", t);
        }
    }

    private void stopInternal() {
        try {
            if (service != null) {
                // 如果 GpsService 有 stop()/close() 之类方法，可在这里调用：
                // service.stop();
                // service.close();
            }
        } catch (Throwable ignored) {
        } finally {
            service = null;
        }
    }
}
