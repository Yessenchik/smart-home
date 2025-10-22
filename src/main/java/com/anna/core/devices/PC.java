package com.anna.core.devices;

import com.anna.core.Device;
import com.anna.factory.DeviceRegistry;

public class PC implements Device {
    private boolean on;
    public String getName() { return "PC"; }
    public void toggle() { on = !on; }
    public boolean isOn() { return on; }

    public static void register(){ DeviceRegistry.register("PC", PC::new); }
}
