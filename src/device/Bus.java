package device;

public class Bus implements Device {
    public record Mapping(int base, int size, Device device) {
        public int end() {return base + size - 1;}
    }

    private final Mapping[] map = new Mapping[0x10000];
    private final Mapping unmapped = new Mapping(0, 0x10000, new OpenBus());

    public Bus() {
        java.util.Arrays.fill(map, unmapped);
    }

    public Mapping attach(int base, int size, Device d) {
        int end = base + size - 1;
        if (size <= 0 || base < 0 || end > 0xFFFF) throw new IllegalArgumentException("bad range");
        for (int a = base; a <= end; a++)
            if (map[a] != unmapped) throw new IllegalStateException("overlap at " + Integer.toHexString(a));
        Mapping m = new Mapping(base, size, d);
        for (int a = base; a <= end; a++) map[a] = m;
        return m;
    }


    public int read(int addr) {
        int a = addr & 0xFFFF;
        Mapping m = map[a];
        return m.device().read(a - m.base());
    }

    public void write(int addr, int value) {
        int a = addr & 0xFFFF;
        Mapping m = map[a];
        m.device().write(a - m.base(), value & 0xFF);
    }

    public void load(int addr, int value) {
        int a = addr & 0xFFFF;
        Mapping m = map[a];
        m.device().load(a - m.base(), value & 0xFF);
    }
}
