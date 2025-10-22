package com.anna.core.decorators;
import com.anna.core.Device;

public abstract class DeviceDecorator implements Device {
    protected final Device inner;
    protected DeviceDecorator(Device inner){ this.inner = inner; }
    @Override public String getName(){ return inner.getName(); }
    @Override public void toggle(){ inner.toggle(); }
    @Override public boolean isOn(){ return inner.isOn(); }
}