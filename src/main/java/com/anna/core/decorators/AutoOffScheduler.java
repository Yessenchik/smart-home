package com.anna.core.decorators;

import com.anna.core.Device;
import javafx.application.Platform;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class AutoOffScheduler {
    private AutoOffScheduler(){}

    private static final ScheduledExecutorService EXEC =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "AutoOffScheduler");
                t.setDaemon(true);
                return t;
            });

    // Track one pending task per device so we can replace/cancel
    private static final Map<Device, ScheduledFuture<?>> PENDING = new ConcurrentHashMap<>();

    public static void schedule(Device device, int seconds, Runnable onFinish) {
        int s = Math.max(1, seconds);

        // Cancel any previous
        var prev = PENDING.remove(device);
        if (prev != null) prev.cancel(false);

        if (!device.isOn()) {
            // nothing to do if already off
            return;
        }

        ScheduledFuture<?> f = EXEC.schedule(() -> {
            try {
                if (device.isOn()) device.toggle();
            } finally {
                PENDING.remove(device);
                if (onFinish != null) Platform.runLater(onFinish);
            }
        }, s, TimeUnit.SECONDS);

        PENDING.put(device, f);
    }

    public static void cancel(Device device) {
        var f = PENDING.remove(device);
        if (f != null) f.cancel(false);
    }
}