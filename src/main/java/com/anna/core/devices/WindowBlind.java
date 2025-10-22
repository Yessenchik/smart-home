package com.anna.core.devices;

import com.anna.core.Device;
import com.anna.factory.DeviceRegistry;

public class WindowBlind implements Device {
    private boolean on;
    public String getName() { return "WindowBlind"; }
    public void toggle() { on = !on; }
    public boolean isOn() { return on; }

    public static void register(){ DeviceRegistry.register("WindowBlind", WindowBlind::new); }
}
