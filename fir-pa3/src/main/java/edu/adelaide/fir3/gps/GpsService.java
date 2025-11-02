package edu.adelaide.fir3.gps;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** 纯 Java 版 GPS 数据服务（替代原 Sodium FRP 实现） */
public class GpsService {
    private final File file;
    private final List<GpsEvent> all = new ArrayList<>();
    private final List<Consumer<GpsEvent>> listeners = new CopyOnWriteArrayList<>();

    private volatile int speedMultiplier = 1; // 每 tick 发送多少条
    private volatile boolean running = false;
    private ScheduledExecutorService exec;
    private int idx = 0;

    /** 使用默认路径 data/gps.dat */
    public GpsService() {
        this("data/gps.dat");
    }

    /** 指定路径构造 */
    public GpsService(String path) {
        this.file = new File(path);
    }

    /** 读取整个文件为列表（可单元测试/一次性模式） */
    public List<GpsEvent> readAll() throws IOException {
        if (!all.isEmpty()) return all;
        if (!file.exists()) throw new FileNotFoundException("gps.dat not found: " + file.getAbsolutePath());

        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                // 允许逗号或空白分隔: timestamp,lat,lon,alt  或  timestamp lat lon alt
                String[] p = line.split("[,\\s]+");
                if (p.length < 3) continue;

                long ts = parseLongSafe(p[0], System.currentTimeMillis());
                double lat = parseDoubleSafe(p[1], 0);
                double lon = parseDoubleSafe(p[2], 0);
                double alt = (p.length >= 4) ? parseDoubleSafe(p[3], 0) : 0;

                // 归一化
                if (lat > 90) lat = 90; if (lat < -90) lat = -90;
                while (lon > 180) lon -= 360;
                while (lon < -180) lon += 360;

                all.add(new GpsEvent(ts, lat, lon, alt));
            }
        }
        return all;
    }

    /** 注册事件监听器 */
    public void addListener(Consumer<GpsEvent> listener) {
        if (listener != null) listeners.add(listener);
    }

    /** 取消注册（可选） */
    public void removeListener(Consumer<GpsEvent> listener) {
        listeners.remove(listener);
    }

    /** 设置速度倍数（每 tick 发送多少条） */
    public void setSpeedMultiplier(int m) {
        this.speedMultiplier = Math.max(1, m);
    }

    /** 开始以固定频率推送事件（40ms/tick，约 25fps） */
    public synchronized void start() {
        if (running) return;
        try {
            readAll(); // 懒加载
        } catch (IOException e) {
            throw new RuntimeException("Failed to read gps data: " + file.getAbsolutePath(), e);
        }
        running = true;
        exec = Executors.newSingleThreadScheduledExecutor();
        exec.scheduleAtFixedRate(this::tick, 0, 40, TimeUnit.MILLISECONDS);
    }

    /** 停止推送 */
    public synchronized void stop() {
        running = false;
        if (exec != null) {
            exec.shutdownNow();
            exec = null;
        }
    }

    /** 重置到文件起始位置 */
    public synchronized void reset() {
        idx = 0;
    }

    /** 是否在运行 */
    public boolean isRunning() { return running; }

    // ---------- 内部 ----------

    private void tick() {
        if (!running) return;
        int sp = Math.max(1, speedMultiplier);
        for (int k = 0; k < sp && idx < all.size(); k++, idx++) {
            GpsEvent ev = all.get(idx);
            for (Consumer<GpsEvent> c : listeners) {
                try { c.accept(ev); } catch (Throwable ignored) {}
            }
        }
        if (idx >= all.size()) {
            stop();   // 播放完成自动停止
        }
    }

    private static long parseLongSafe(String s, long def) {
        try { return Long.parseLong(s); } catch (Exception e) { return def; }
    }
    private static double parseDoubleSafe(String s, double def) {
        try { return Double.parseDouble(s); } catch (Exception e) { return def; }
    }
}
