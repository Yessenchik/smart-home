package com.anna.home;
import com.anna.core.Device;
import java.util.*;

public class Room {
    private final String name;
    private final List<Device> devices = new ArrayList<>();
    public Room(String name){ this.name = name; }
    public String getName(){ return name; }
    public List<Device> getDevices(){ return devices; }
    public void addDevice(Device d){ devices.add(d); }
}