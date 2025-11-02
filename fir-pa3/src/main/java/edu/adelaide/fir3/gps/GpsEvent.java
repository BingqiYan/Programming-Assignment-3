package edu.adelaide.fir3.gps;

/** 纯 Java 版 GPS 事件数据结构 */
public class GpsEvent {
    private final long timestamp;     // 毫秒
    private final double latitude;    // 十进制度
    private final double longitude;   // 十进制度
    private final double altitude;    // 米（没有就用 0）

    public GpsEvent(long timestamp, double latitude, double longitude, double altitude) {
        this.timestamp = timestamp;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;
    }

    public long getTimestamp()  { return timestamp; }
    public double getLatitude() { return latitude; }
    public double getLongitude(){ return longitude; }
    public double getAltitude() { return altitude; }
}
