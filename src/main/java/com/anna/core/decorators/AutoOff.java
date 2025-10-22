package com.anna.core.decorators;

import com.anna.core.Device;
import java.util.concurrent.*;

public class AutoOff extends DeviceDecorator {
    private final int seconds;
    private static final ScheduledExecutorService EXEC =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "AutoOff-Thread");
                t.setDaemon(true);
                return t;
            });

    private ScheduledFuture<?> pendingOff;

    public AutoOff(Device inner, int seconds) {
        super(inner);
        this.seconds = Math.max(1, seconds);
    }

    @Override
    public void toggle() {
        inner.toggle();

        // Cancel any previous scheduled off
        if (pendingOff != null) {
            pendingOff.cancel(false);
            pendingOff = null;
        }

        // Schedule a new auto-off if device just turned on
        if (inner.isOn()) {
            pendingOff = EXEC.schedule(() -> {
                if (inner.isOn()) {
                    inner.toggle();
                    System.out.println("⏱ " + inner.getName() + " auto-turned off after " + seconds + "s");
                }
            }, seconds, TimeUnit.SECONDS);
        }
    }
}