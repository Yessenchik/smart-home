package com.anna.factory;

import com.anna.core.Device;
import java.util.*;
import java.util.function.Supplier;

public final class DeviceRegistry {
    private static final Map<String, Supplier<Device>> REGISTRY = new TreeMap<>();

    private DeviceRegistry() {}

    /** Register a device constructor under a public name (case-insensitive). */
    public static void register(String name, Supplier<Device> creator) {
        REGISTRY.put(name.toLowerCase(), creator);
    }

    /** Create a device by name (throws if not found). */
    public static Device create(String name) {
        Supplier<Device> maker = REGISTRY.get(name.toLowerCase());
        if (maker == null) throw new IllegalArgumentException("Unknown device: " + name);
        return maker.get();
    }

    /** List of device names for UI menus. */
    public static List<String> availableDevices() {
        return new ArrayList<>(REGISTRY.keySet());
    }

    /** One-time bootstrap for built-ins. Call this once at app start. */
    public static void bootstrapDefaults() {
        if (!REGISTRY.isEmpty()) return; // already bootstrapped
        com.anna.core.devices.Light.register();
        com.anna.core.devices.TV.register();
        com.anna.core.devices.Fridge.register();
        com.anna.core.devices.Microwave.register();
        com.anna.core.devices.PC.register();
        com.anna.core.devices.Thermostat.register();
        com.anna.core.devices.Door.register();
        com.anna.core.devices.WindowBlind.register();
        com.anna.core.devices.SmartOven.register();
    }
}