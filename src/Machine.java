import cpu.CPU;
import device.*;
import loader.S19Loader;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * The whole computer: bus, memory, peripherals and CPU, plus the thread that runs the CPU
 * No Swing in here, so the GUI and the CLI can both use it
 *
 * Threading: start()/stop() are meant to be called from the GUI thread. Everything that
 * touches the CPU or memory is synchronized on this Machine, and the run loop holds the
 * same lock while it executes a batch, so GUI actions never land mid-instruction
 */
public class Machine {
    // ---- Memory map ----
    public static final int RAM_BASE      = 0x0000, RAM_SIZE      = 0xC000; // 0000-BFFF
    public static final int KEYPAD_BASE   = 0xC000, KEYPAD_SIZE   = 0x100;  // C000-C0FF
    public static final int DISPLAY_BASE  = 0xC100, DISPLAY_SIZE  = 0x100;  // C100-C105 used (one byte per digit)
    public static final int TRAFFIC_BASE  = 0xC200, TRAFFIC_SIZE  = 0x100;  // C200
    // C300-C3FF reserved for the custom interrupt-driven input
    public static final int INPUT_BASE    = 0xC300, INPUT_SIZE    = 0x100;  // C300 position, C301 status/control
    public static final int RAM_BASE2 = 0xc400, RAM_SIZE2 = 0x2c00 ;
    // C400-C500 reserved for monitor use
    // C500-ROM_BASE is for random garbage
    public static final int ROM_BASE      = 0xF000, ROM_SIZE      = 0x1000; // F000-FFFF, vectors at FFF8-FFFF

    private final Bus bus = new Bus();
    private final RAM ram = new RAM();
    public final RAM ram2 = new RAM();
    private final ROM rom = new ROM(ROM_BASE, ROM_SIZE);
    private final Keypad keypad = new Keypad();
    private final SevenSegmentDisplay display = new SevenSegmentDisplay();
    private final TrafficLight trafficLight = new TrafficLight();
    // lambda calls Machine.setIRQ when it runs
    private final AbsoluteEncoder encoder = new AbsoluteEncoder(level -> setIRQ(level));
    private final CPU cpu;

    // ---- Run loop state ----
    private volatile boolean running = false;
    private volatile int stepsPerTick = 250; // ~250k instructions/sec at 1 ms per tick, roughly real 6800 speed
    private Thread runner;
    private volatile Consumer<Exception> errorListener = e -> {};

    private int lastEntry = -1; // entry address from the last loaded program's S9 record

    public Machine() {
        bus.attach(RAM_BASE, RAM_SIZE, ram);
        bus.attach(KEYPAD_BASE, KEYPAD_SIZE, keypad);
        bus.attach(DISPLAY_BASE, DISPLAY_SIZE, display);
        bus.attach(TRAFFIC_BASE, TRAFFIC_SIZE, trafficLight);
        bus.attach(INPUT_BASE, INPUT_SIZE, encoder);
        bus.attach(RAM_BASE2, RAM_SIZE2, ram2);
        bus.attach(ROM_BASE, ROM_SIZE, rom);
        cpu = new CPU(bus);
    }

    // ---- Accessors for the GUI panels ----
    public Keypad getKeypad() { return keypad; }
    public SevenSegmentDisplay getDisplay() { return display; }
    public TrafficLight getTrafficLight() { return trafficLight; }
    public AbsoluteEncoder getEncoder() { return encoder; }

    // ---- Loading ----

    /** Loads an S19 into memory (wherever its addresses point). Returns the S9 entry address */
    public synchronized int loadProgram(String path) throws IOException {
        lastEntry = S19Loader.load(path, bus);
        return lastEntry;
    }

    /** Wipes the ROM and loads a new one. Call reset() afterwards to boot it */
    public synchronized void loadRom(String path) throws IOException {
        rom.clear();
        S19Loader.load(path, bus);
    }

    // ---- CPU control ----

    public synchronized void reset() {
        cpu.reset();
        encoder.reset();
        trafficLight.reset();
    }

    public synchronized void step() { cpu.step(); }

    public synchronized void clearRam() { ram.clear(); }

    /** Jumps to the entry address of the last loaded program (handy before the monitor can do it) */
    public synchronized boolean jumpToEntry() {
        if (lastEntry < 0) return false;
        cpu.stopWaiting();
        cpu.setPC(lastEntry);
        return true;
    }

    public void nmi() { cpu.requestNMI(); }

    public void setIRQ(boolean level) { cpu.setIRQ(level); }

    public synchronized Registers registers() {
        return new Registers(cpu.getAccA(), cpu.getAccB(), cpu.getIdx(), cpu.getSp(), cpu.getPc(),
                cpu.getConditionCodes().getValue(), cpu.isWaiting());
    }

    public record Registers(int a, int b, int x, int sp, int pc, int cc, boolean waiting) {}

    // ---- Run loop ----

    public boolean isRunning() { return running; }

    public void setStepsPerTick(int n) { stepsPerTick = Math.max(1, n); }

    /** Called (on the CPU thread) if the CPU throws, e.g. an unimplemented opcode. The CPU is stopped first */
    public void setErrorListener(Consumer<Exception> listener) { errorListener = listener; }

    public void start() {
        if (running) return;
        running = true;
        runner = new Thread(this::runLoop, "cpu");
        runner.setDaemon(true); // don't keep the app alive after the window closes
        runner.start();
    }

    /** Stops the CPU thread and waits for it to finish its current batch */
    public void stop() {
        running = false;
        Thread t = runner;
        runner = null;
        if (t != null && t != Thread.currentThread()) {
            try {
                t.join(); // must NOT hold the Machine lock here, or the run loop could never finish
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void runLoop() {
        while (running) {
            try {
                synchronized (this) {
                    int n = stepsPerTick;
                    for (int i = 0; i < n && running; i++) cpu.step();
                }
            } catch (RuntimeException e) {
                running = false;
                errorListener.accept(e);
                return;
            }
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}
