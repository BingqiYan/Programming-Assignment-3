package edu.adelaide.fir3.util;

public class GeoUtil {
    public static int lngToX(double lng, int width) {
        double ratio = (lng + 180.0) / 360.0;
        return (int)Math.round(ratio * width);
    }
    public static int latToY(double lat, int height) {
        double ratio = (90.0 - lat) / 180.0;
        return (int)Math.round(ratio * height);
    }
}
