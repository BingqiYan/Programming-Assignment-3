package edu.adelaide.fir3.gps;

public class Example {
    public static void main(String[] args) {
        GpsService serv = new GpsService("data/gps.dat");
        serv.addListener(ev -> {
            System.out.printf("ts=%d lat=%.5f lon=%.5f alt=%.1f%n",
                    ev.getTimestamp(), ev.getLatitude(), ev.getLongitude(), ev.getAltitude());
        });
        serv.setSpeedMultiplier(10);
        serv.start();

        // 简单跑 3 秒后退出（demo 用）
        try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
        serv.stop();
    }
}
