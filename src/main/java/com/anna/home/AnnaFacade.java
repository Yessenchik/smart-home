package com.anna.home;

import com.anna.core.Device;
import java.util.List;

public class AnnaFacade {
    private final List<Room> rooms;

    public AnnaFacade(List<Room> rooms) {
        this.rooms = rooms;
    }

    /** Morning routine: turn ON lights, TV, and PC for a bright start. */
    public void morningRoutine() {
        System.out.println("Morning Routine activated.");
        rooms.forEach(r -> r.getDevices().forEach(d -> {
            switch (d.getName()) {
                case "Light", "TV", "PC" -> {
                    if (!d.isOn()) d.toggle();
                }
                default -> {} // ignore others
            }
        }));
    }

    public void nightMode() {
        System.out.println("Night Mode activated.");
        rooms.forEach(r -> r.getDevices().forEach(d -> {
            if (!(d.getName().equals("Fridge") || d.getName().equals("Thermostat"))) {
                if (d.isOn()) d.toggle();
            }
        }));
    }

    public void leaveHome() {
        System.out.println("Leave Home Mode activated.");
        rooms.forEach(room -> {
            room.getDevices().forEach(device -> {
                String name = device.getName();

                switch (name) {
                    case "Fridge", "Thermostat" -> {
                        // keep them ON
                        if (!device.isOn()) device.toggle();
                    }
                    case "Door", "Window" -> {
                        // if open -> close
                        if (device.isOn()) {
                            device.toggle();
                            System.out.println("Closed " + name + " in " + room.getName());
                        }
                    }
                    default -> {
                        // everything else OFF
                        if (device.isOn()) {
                            device.toggle();
                            System.out.println("Turned off " + name + " in " + room.getName());
                        }
                    }
                }
            });
        });
        System.out.println("House secured. All non-essential devices are OFF.");
    }
}