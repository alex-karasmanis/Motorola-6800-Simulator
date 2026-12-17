package device;

import java.util.Arrays;

public class ROM implements Device {
    private final int[] data;

    public ROM(int baseAddress, int size) {
        this.data = new int[size];
        clear();
    }

    @Override
    public int read(int address) {
        return data[address];
    }

    @Override
    public void write(int address, int value) {
        // ROM is read-only
    }

    @Override
    public void load(int address, int value) {
        data[address] = value & 0xFF;
    }

    /** Erased ROM reads $FF, like a blank EPROM */
    public void clear() {
        Arrays.fill(data, 0xFF);
    }
}
