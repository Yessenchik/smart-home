package com.anna.core.devices;

import com.anna.core.Device;
import com.anna.factory.DeviceRegistry;

public class Fridge implements Device {
    private boolean on;
    public String getName() { return "Fridge"; }
    public void toggle() { on = !on; }
    public boolean isOn() { return on; }

    public static void register(){ DeviceRegistry.register("Fridge", Fridge::new); }
}
