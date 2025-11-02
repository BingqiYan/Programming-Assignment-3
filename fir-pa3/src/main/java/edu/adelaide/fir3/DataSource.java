package edu.adelaide.fir3;

import edu.adelaide.fir3.model.PositionEvent;

public interface DataSource extends AutoCloseable {
    void play();
    void pause();
    void reset();
    @Override void close();

    interface PositionCallback { void onPosition(PositionEvent pe); }
    interface FinishedCallback { void onFinished(); }
}
