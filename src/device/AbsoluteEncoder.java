package device;

import java.util.function.Consumer;

// I know you probably meant an incremental encoder but I thought an absolute encoder would be more fun

/**
 * absolute position rotary encoder with an interrupt on change
 * 
 * registers (offset from base):
 *   0  POSITION  read:  current position 0-255 (gray coded) reading acknowledges the interrupt
 *   1  STATUS    read:  bit 7 = changed since last POSITION read, bit 0 = interrupt enable
 *                write: bit 0 = interrupt enable
 *
 * The GUI thread calls setPosition(), the CPU thread calls read()/write()
 * Everything is synced so position, pending and the IRQ line always change together
 */
public class AbsoluteEncoder implements Device {
    public static final int POSITIONS = 256;

    private final Consumer<Boolean> irq; // drives the CPU's IRQ line

    private int position = 0;
    private boolean pending = false;     // position changed and the CPU hasn't read it yet
    private boolean irqEnable = false;   // off at reset, the program turns it on

    public AbsoluteEncoder(Consumer<Boolean> irq) {
        this.irq = irq;
    }

    /** Called by the GUI when the knob moves */
    public synchronized void setPosition(int p) {
        p = Math.floorMod(p, POSITIONS);
        if (p == position) return;  // no real change, no interrupt
        position = p;
        pending = true;
        updateIrq();
    }

    public synchronized int getPosition() { return position; }

    public synchronized int read(int offset) {
        switch (offset) {
            case 0 -> {
                pending = false; // reading the position acknowledges the interrupt
                updateIrq();
                return position ^ (position >> 1);
            }
            case 1 -> {
                return (pending ? 0x80 : 0) | (irqEnable ? 0x01 : 0);
            }
            default -> {
                return 0xFF; // unused addresses
            }
        }
    }

    public synchronized void write(int offset, int value) {
        if (offset == 1) {
            irqEnable = (value & 0x01) != 0;
            updateIrq();
        }
        // POSITION is read-only, other offsets ignored
    }

    /** recompute the line from the state, so enabling with a change already pending fires right away */
    private void updateIrq() {
        irq.accept(pending && irqEnable);
    }

    public void reset() {
        irqEnable = false;
    }
}
