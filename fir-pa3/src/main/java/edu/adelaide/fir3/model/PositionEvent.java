package edu.adelaide.fir3.model;

public class PositionEvent {
    public final String satelliteId;
    public final LatLng latLng;
    public final double altitudeMeters;
    public final long timestampMs;

    public PositionEvent(String satelliteId, LatLng latLng, double altitudeMeters, long ts) {
        this.satelliteId = satelliteId; this.latLng = latLng; this.altitudeMeters = altitudeMeters; this.timestampMs = ts;
    }
}
