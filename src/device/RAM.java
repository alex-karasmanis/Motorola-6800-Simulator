package device;


// ok basically we just allocate the whole space and the bus will just map the parts of the address space to this device
//
public class RAM implements Device {
    private final int size = 65536;
    private final byte[] memory = new byte[size];

    public int read(int addr) {
        return (int) memory[addr & 0xFFFF] & 0xFF;
    }

    public void write(int addr, int value) {
        memory[addr & 0xFFFF] = (byte) (value & 0xFF);
    }

    public void clear(){
        java.util.Arrays.fill(memory, (byte) 0);
    }
}
