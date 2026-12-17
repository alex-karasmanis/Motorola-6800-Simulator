import cpu.CPU;
import device.*;
import loader.S19Loader;

import java.io.IOException;
import java.util.Scanner;

public class Main {

    private static void printRegisters(CPU cpu) {
        System.out.printf("A:  %02X%n", cpu.getAccA());
        System.out.printf("B:  %02X%n", cpu.getAccB());
        System.out.printf("X:  %04X%n", cpu.getIdx());
        System.out.printf("SP: %04X%n", cpu.getSp());
        System.out.printf("PC: %04X%n", cpu.getPc());
        System.out.printf("CC: %02X%n", cpu.getConditionCodes().getValue());
    }


    public static void main(String[] args) throws IOException {
        Bus bus = new Bus();

        RAM ram = new RAM();
        int romBase = 0xF000;
        int romSize = 0xFFFF - romBase + 1;
        ROM rom = new ROM(romBase, romSize);
        // ROM rom = new ROM(romBase, romSize);

        bus.attach(0x0000, romBase-1, ram);
        bus.attach(romBase, romSize, rom);

//        Keypad keypad = new Keypad();
//        bus.attach(0xC000, 8, keypad);

        CPU cpu = new CPU(bus);
        // S19Loader.load("ROM.s19", bus);
        cpu.reset();

        // Start simulator
        Scanner in = new Scanner(System.in);
        System.out.println("M6800 Simulator. Type help for help");

        while(true){
            System.out.print("> ");
            if (!in.hasNextLine()) {
                break;
            }
            String[] t = in.nextLine().split("\\s+");
            if (t[0].isEmpty()) continue;
            try{
                switch (t[0].toLowerCase()){
                    case "load" -> {
                        // not currently used, bus will just write load stuff to whatever addresses are in the s19
                        // not sure if we want to use like relative addressing for ram vs rom
                        // Device target = t[1].equalsIgnoreCase("rom") ? rom : ram;
                        //load s19 file to either rom or and ram
                        S19Loader.load(t[1], bus);
                        // int start =
                        // cpu.setPC(start);

                        System.out.println("Loaded s19 file");
                    }
                    case "step" -> {
                        if (cpu.isWaiting()) System.out.println("CPU waiting");
                        cpu.step();
                    }
                    case "s" -> {
                        if (cpu.isWaiting()) System.out.println("CPU waiting");
                        cpu.step();
                        printRegisters(cpu);
                    }
                    case "run", "r" ->runCPU(cpu);
                    case "regs" -> printRegisters(cpu);
                    case "clear" -> {ram.clear();
                        System.out.println("Ram Cleared");}
                    case "mem" -> {
                        int addr = Integer.parseInt(t[1], 16);
                        System.out.printf("%04X: %02X%n", addr, bus.read(addr));
                    }
                    case "quit", "q" -> {return;}
                    case "reset" -> cpu.reset();
                    case "nmi" -> {
                        cpu.requestNMI();
                        System.out.println("NMI requested");
                    }

                    case "resume" -> cpu.stopWaiting();
                    case "help", "h" -> help();
                    default -> System.out.println("Unknown command");

                }
            }
            catch(ArrayIndexOutOfBoundsException e){
                System.out.println("Missing Argument");
            }
            catch(Exception e){
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
    private static void runCPU(CPU cpu) {
        while (!cpu.isWaiting()) {
            cpu.step();
        }
        System.out.println("CPU is waiting");
    }
    private static void help(){
        System.out.println("""
    Available Commands:
      load <file>  - Load an S19 file into memory
      step         - Execute one CPU instruction
      s            - Execute one CPU instruction and print registers
      run / r      - Run the CPU continuously
      regs         - Display CPU registers
      clear        - Clear RAM
      mem <address>- Read memory at a hexadecimal address
      reset        - Reset the CPU
      nmi          - Request a Non-Maskable Interrupt
      resume       - Resume CPU execution after waiting
      quit / q     - Exit the emulator
    """);
    }
}
