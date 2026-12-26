package com.nexvary.smartcleaner;

import android.app.Activity;
import android.os.*;
import android.view.*;
import android.widget.EditText;
import java.util.*;
import java.util.function.IntConsumer;
import org.junit.Test;
import static org.junit.Assert.*;

/** Sample real draws separately from Home/resume and cold-start surfaces. */
public class Interaction159Test {
    final JourneyTest lab = new JourneyTest();

    private void measure(Activity page, String name, IntConsumer action) throws Exception {
        lab.waitFor("foreground", page::hasWindowFocus);
        HandlerThread thread = new HandlerThread("frame-observer");
        thread.start();
        List<Long> durations = new ArrayList<>();
        int[] stages = {FrameMetrics.UNKNOWN_DELAY_DURATION, FrameMetrics.LAYOUT_MEASURE_DURATION,
            FrameMetrics.DRAW_DURATION, FrameMetrics.SYNC_DURATION, FrameMetrics.COMMAND_ISSUE_DURATION,
            FrameMetrics.SWAP_BUFFERS_DURATION, FrameMetrics.GPU_DURATION, FrameMetrics.DEADLINE};
        List<List<Long>> costs = new ArrayList<>();
        for (int metric : stages) costs.add(new ArrayList<>());
        int[] counters = new int[2];
        Window.OnFrameMetricsAvailableListener observer = (window, frame, dropped) -> {
            long ns = frame.getMetric(FrameMetrics.TOTAL_DURATION);
            long deadline = frame.getMetric(FrameMetrics.DEADLINE);
            counters[1] += dropped;
            if (deadline > 0 && ns > 0) {
                durations.add(ns);
                for (int k=0;k<stages.length;k++) costs.get(k).add(frame.getMetric(stages[k]));
                if (ns > deadline) counters[0]++;
            }
        };
        Window w = page.getWindow();
        lab.test.runOnMainSync(() -> w.addOnFrameMetricsAvailableListener(observer, new Handler(thread.getLooper())));
        try {
            for (int i = 0; i < 60; i++) {
                int step = i;
                lab.test.runOnMainSync(() -> action.accept(step));
                SystemClock.sleep(100);
            }
            lab.test.waitForIdleSync();
            SystemClock.sleep(250);
        } finally {
            lab.test.runOnMainSync(() -> w.removeOnFrameMetricsAvailableListener(observer));
            thread.quitSafely();
            thread.join(3000);
        }
        assertFalse(thread.isAlive());
        int n = durations.size();
        assertTrue(name + " no usable frame sample: " + n, n >= 30);
        Collections.sort(durations);
        Bundle b = new Bundle();
        b.putString("interaction159", name + " " + n + " " + counters[0] + " "
                + durations.get((int)Math.ceil(n*.95)-1)/1000000.0 + " " + counters[1]);
        StringBuilder summary=new StringBuilder(name);
        for(List<Long> series:costs){
            Collections.sort(series);
            summary.append(' ').append(series.get((int)Math.ceil(n*.95)-1)/1000000.0);
        }
        b.putString("stages159",summary.toString());
        lab.test.sendStatus(2, b);
    }

    @Test public void drawWhileEditing() throws Exception {
        org.junit.Assume.assumeTrue(Build.VERSION.SDK_INT >= 35);
        lab.setup();
        try {
            LockActivity lock = lab.open(LockActivity.class, null);
            try {
                EditText input = lock.findViewById(R.id.lockPin);
                String[] values = {"1","12","123","1234","123",""};
                measure(lock, "lock", step -> input.setText(values[step % values.length]));
                assertEquals(0, input.length());
                assertFalse(PasscodeStore.configured(lab.c));
                // Same secure window and cadence, but just one small opaque rectangle.
                // Run after the real sample. Do not include these frames in launch statistics.
                android.widget.FrameLayout[] surfaceHolder = new android.widget.FrameLayout[1];
                lab.test.runOnMainSync(() -> {
                    android.widget.FrameLayout surface=new android.widget.FrameLayout(lock);
                    surfaceHolder[0]=surface;
                    surface.addView(new View(lock),new android.widget.FrameLayout.LayoutParams(96,96));
                    lock.setContentView(surface);
                });
                lab.test.waitForIdleSync();
                measure(lock, "reference", step -> surfaceHolder[0].getChildAt(0).setBackgroundColor(
                        step%2==0 ? android.graphics.Color.GRAY : android.graphics.Color.BLACK));
            } finally { lab.close(lock); }
            AllInOneHubActivity hub = lab.open(AllInOneHubActivity.class, null);
            try {
                EditText search = hub.findViewById(R.id.toolSearch);
                String[] queries = {"p","pd","pdf","qr","zip",""};
                measure(hub, "hub", step -> {
                    if (step < 30) hub.select((step+1)%5);
                    else search.setText(queries[step%6]);
                });
                assertEquals(0, search.length());
                assertEquals(0, hub.tab);
            } finally { lab.close(hub); }
        } finally { lab.cleanup(); }
    }
}
