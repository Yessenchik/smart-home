package com.anna.core.devices;
import com.anna.core.Device;
import com.anna.factory.DeviceRegistry;

public class SmartOven implements Device {
    private boolean on;
    @Override public String getName(){ return "SmartOven"; }
    @Override public void toggle(){ on = !on; }
    @Override public boolean isOn(){ return on; }
    public static void register(){ DeviceRegistry.register("SmartOven", SmartOven::new); }
}