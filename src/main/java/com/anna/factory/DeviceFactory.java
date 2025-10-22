package com.anna.factory;

import com.anna.core.Device;
import com.anna.core.devices.*;

public class DeviceFactory {
    public static Device create(String type){
        return switch(type.toLowerCase()){
            case "light" -> new Light();
            case "tv" -> new TV();
            case "fridge" -> new Fridge();
            case "microwave" -> new Microwave();
            case "pc" -> new PC();
            case "thermostat" -> new Thermostat();
            case "door" -> new Door();
            case "window" -> new WindowBlind();
            default -> throw new IllegalArgumentException("Unknown device: " + type);
        };
    }
}