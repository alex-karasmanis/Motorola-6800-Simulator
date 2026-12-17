package cpu;

import device.Device;

public class CPU {

    private Device bus;

    private int accA;          // Accumulator A
    private int accB;          // Accumulator B
    private int idx;           // Index Register
    private int sp;            // Stack pointer
    private int pc;            // Program counter
    private ConditionCodes cc; // Condition Code Register
    private boolean waiting = false;

    private static final int VEC_IRQ   = 0xFFF8;
    private static final int VEC_SWI   = 0xFFFA;
    private static final int VEC_NMI   = 0xFFFC;
    private static final int VEC_RESET = 0xFFFE;
    // volatile: set from the GUI / device threads, read by the CPU thread
    private volatile boolean nmiPending = false;
    private volatile boolean irqLine = false;

    public CPU(Device bus) {
        cc = new ConditionCodes();
        this.bus = bus;
    }

    public int getAccA(){ return accA; }
    public int getAccB(){ return accB; }
    public int getIdx(){ return idx; }
    public int getSp(){ return sp; }
    public int getPc(){ return pc; }
    public void setPC(int address) { pc = address & 0xFFFF; }
    public ConditionCodes getConditionCodes(){ return cc; }

    private int fetch8() {
        int v = bus.read(pc);
        pc = (pc + 1) & 0xFFFF;
        return v;
    }
    public boolean isWaiting(){
        return waiting;
    }

    private int fetch16() {
        int high = fetch8();
        int low = fetch8();
        return (high << 8) | low;
    }

    private int addrImm() { fetch8(); return pc; }
    private int addrDir() { return fetch8(); }
    private int addrExt() { return fetch16(); }
    private int addrIdx() { return (idx + fetch8()) & 0xFFFF; }
    private int readImm() { return fetch8(); }
    private int readDir() { return bus.read(fetch8()); }
    private int readExt() { return bus.read(fetch16()); }
    private int readIdx() { return bus.read((idx + fetch8()) & 0xFFFF); }

    public void step() {
        if(nmiPending){
            nmiPending = false;
            serviceInterrupt(VEC_NMI);
            return;
        }
        if (irqLine && !cc.get(Flag.I)){
            serviceInterrupt(VEC_IRQ);
            return;
        }

        if (waiting) {
            return;
        }

        int opcode = fetch8();
        execute(opcode);
    }

    private void execute(int op) {
        switch (op) {
            case 0x01 -> {} // NOP

            // LDA
            case 0x86 -> accA = load8(readImm());
            case 0x96 -> accA = load8(readDir());
            case 0xA6 -> accA = load8(readIdx());
            case 0xB6 -> accA = load8(readExt());
            case 0xC6 -> accB = load8(readImm());
            case 0xD6 -> accB = load8(readDir());
            case 0xE6 -> accB = load8(readIdx());
            case 0xF6 -> accB = load8(readExt());

            //STA
            case 0x97 -> store8(addrDir(), accA);
            case 0xA7 -> store8(addrIdx(), accA);
            case 0xB7 -> store8(addrExt(), accA);
            case 0xD7 -> store8(addrDir(), accB);
            case 0xE7 -> store8(addrIdx(), accB);
            case 0xF7 -> store8(addrExt(), accB);

            //branches
            case 0x20 -> branch(true);                                                // BRA
            case 0x22 -> branch(!cc.get(Flag.C) && !cc.get(Flag.Z));                  // BHI
            case 0x23 -> branch(cc.get(Flag.C) || cc.get(Flag.Z));                    // BLS
            case 0x24 -> branch(!cc.get(Flag.C));                                     // BCC
            case 0x25 -> branch(cc.get(Flag.C));                                      // BCS
            case 0x26 -> branch(!cc.get(Flag.Z));                                     // BNE
            case 0x27 -> branch(cc.get(Flag.Z));                                      // BEQ
            case 0x28 -> branch(!cc.get(Flag.V));                                     // BVC
            case 0x29 -> branch(cc.get(Flag.V));                                      // BVS
            case 0x2A -> branch(!cc.get(Flag.N));                                     // BPL
            case 0x2B -> branch(cc.get(Flag.N));                                      // BMI
            case 0x2C -> branch(cc.get(Flag.N) == cc.get(Flag.V));                    // BGE
            case 0x2D -> branch(cc.get(Flag.N) != cc.get(Flag.V));                    // BLT
            case 0x2E -> branch(!cc.get(Flag.Z) && cc.get(Flag.N) == cc.get(Flag.V)); // BGT
            case 0x2F -> branch(cc.get(Flag.Z) || cc.get(Flag.N) != cc.get(Flag.V));  // BLE

            // register/flag setting
            case 0x06 -> cc.setValue(accA); //TAP
            case 0x07 -> accA = cc.getValue(); //TPA
            case 0x08 -> { idx = (idx+1) &0xFFFF; cc.set(Flag.Z, idx == 0); } //INX
            case 0x09 -> { idx = (idx-1) &0xFFFF; cc.set(Flag.Z, idx ==0); } //DEX
            case 0x0A -> cc.set(Flag.V, false); //CLV
            case 0x0B -> cc.set(Flag.V, true);  //SEV
            case 0x0C -> cc.set(Flag.C, false); //CLC
            case 0x0D -> cc.set(Flag.C, true);  //SEC
            case 0x0E -> cc.set(Flag.I, false); //CLI
            case 0x0F -> cc.set(Flag.I, true);  //SEI
            // 
            case 0x16 -> accB = load8(accA); //TAB
            case 0x17 -> accA = load8(accB); //TBA
            case 0x1B -> accA = add8(accA, accB,0); //ABA

            //ADD
            case 0x8B -> accA = add8(accA, readImm(), 0);
            case 0x9B -> accA = add8(accA, readDir(), 0);
            case 0xAB -> accA = add8(accA, readIdx(), 0);
            case 0xBB -> accA = add8(accA, readExt(), 0);
            case 0xCB -> accB = add8(accB, readImm(), 0);
            case 0xDB -> accB = add8(accB, readDir(), 0);
            case 0xEB -> accB = add8(accB, readIdx(), 0);
            case 0xFB -> accB = add8(accB, readExt(), 0);


            //ADC
            case 0x89 -> accA = add8(accA, readImm(), cc.get(Flag.C)?1:0);
            case 0x99 -> accA = add8(accA, readDir(), cc.get(Flag.C)?1:0);
            case 0xA9 -> accA = add8(accA, readIdx(), cc.get(Flag.C)?1:0);
            case 0xB9 -> accA = add8(accA, readExt(), cc.get(Flag.C)?1:0);
            case 0xC9 -> accB = add8(accB, readImm(), cc.get(Flag.C)?1:0);
            case 0xD9 -> accB = add8(accB, readDir(), cc.get(Flag.C)?1:0);
            case 0xE9 -> accB = add8(accB, readIdx(), cc.get(Flag.C)?1:0);
            case 0xF9 -> accB = add8(accB, readExt(), cc.get(Flag.C)?1:0);

            //SUB
            case 0x80 -> accA = sub8(accA, readImm(), 0);
            case 0x90 -> accA = sub8(accA, readDir(), 0);
            case 0xA0 -> accA = sub8(accA, readIdx(), 0);
            case 0xB0 -> accA = sub8(accA, readExt(), 0);
            case 0xC0 -> accB = sub8(accB, readImm(), 0);
            case 0xD0 -> accB = sub8(accB, readDir(), 0);
            case 0xE0 -> accB = sub8(accB, readIdx(), 0);
            case 0xF0 -> accB = sub8(accB, readExt(), 0);


            //SBA
            case 0x10 -> accA = sub8(accA, accB, 0);
            //CBA
            case 0x11 -> sub8(accA, accB, 0);


            //SBC
            case 0x82 -> accA = sub8(accA, readImm(), cc.get(Flag.C)?1:0);
            case 0x92 -> accA = sub8(accA, readDir(), cc.get(Flag.C)?1:0);
            case 0xA2 -> accA = sub8(accA, readIdx(), cc.get(Flag.C)?1:0);
            case 0xB2 -> accA = sub8(accA, readExt(), cc.get(Flag.C)?1:0);
            case 0xC2 -> accB = sub8(accB, readImm(), cc.get(Flag.C)?1:0);
            case 0xD2 -> accB = sub8(accB, readDir(), cc.get(Flag.C)?1:0);
            case 0xE2 -> accB = sub8(accB, readIdx(), cc.get(Flag.C)?1:0);
            case 0xF2 -> accB = sub8(accB, readExt(), cc.get(Flag.C)?1:0);


            //CMP
            case 0x81 -> sub8(accA, readImm(), 0);
            case 0x91 -> sub8(accA, readDir(), 0);
            case 0xA1 -> sub8(accA, readIdx(), 0);
            case 0xB1 -> sub8(accA, readExt(), 0);
            case 0xC1 -> sub8(accB, readImm(), 0);
            case 0xD1 -> sub8(accB, readDir(), 0);
            case 0xE1 -> sub8(accB, readIdx(), 0);
            case 0xF1 -> sub8(accB, readExt(), 0);

            //AND
            case 0x84 -> accA = and8(accA, readImm());
            case 0x94 -> accA = and8(accA, readDir());
            case 0xA4 -> accA = and8(accA, readIdx());
            case 0xB4 -> accA = and8(accA, readExt());
            case 0xC4 -> accB = and8(accB, readImm());
            case 0xD4 -> accB = and8(accB, readDir());
            case 0xE4 -> accB = and8(accB, readIdx());
            case 0xF4 -> accB = and8(accB, readExt());

            //BIT
            case 0x85 -> and8(accA, readImm());
            case 0x95 -> and8(accA, readDir());
            case 0xA5 -> and8(accA, readIdx());
            case 0xB5 -> and8(accA, readExt());
            case 0xC5 -> and8(accB, readImm());
            case 0xD5 -> and8(accB, readDir());
            case 0xE5 -> and8(accB, readIdx());
            case 0xF5 -> and8(accB, readExt());

            //EOR
            case 0x88 -> accA = xor8(accA, readImm());
            case 0x98 -> accA = xor8(accA, readDir());
            case 0xA8 -> accA = xor8(accA, readIdx());
            case 0xB8 -> accA = xor8(accA, readExt());
            case 0xC8 -> accB = xor8(accB, readImm());
            case 0xD8 -> accB = xor8(accB, readDir());
            case 0xE8 -> accB = xor8(accB, readIdx());
            case 0xF8 -> accB = xor8(accB, readExt());

            //ORA
            case 0x8A -> accA = or8(accA, readImm());
            case 0x9A -> accA = or8(accA, readDir());
            case 0xAA -> accA = or8(accA, readIdx());
            case 0xBA -> accA = or8(accA, readExt());
            case 0xCA -> accB = or8(accB, readImm());
            case 0xDA -> accB = or8(accB, readDir());
            case 0xEA -> accB = or8(accB, readIdx());
            case 0xFA -> accB = or8(accB, readExt());

            //NEG
            case 0x40 -> accA = neg8(accA);
            case 0x50 -> accB = neg8(accB);
            case 0x60 -> {
                int addr = addrIdx();
                bus.write(addr, neg8(bus.read(addr)));
            }
            case 0x70 -> {
                int addr = addrExt();
                bus.write(addr, neg8(bus.read(addr)));
            }

            //COM
            case 0x43 -> accA = com8(accA);
            case 0x53 -> accB = com8(accB);
            case 0x63 -> {
                int addr = addrIdx();
                bus.write(addr, com8(bus.read(addr)));
            }
            case 0x73 -> {
                int addr = addrExt();
                bus.write(addr, com8(bus.read(addr)));
            }

            //JMP
            case 0x6E -> pc = addrIdx();
            case 0x7E -> pc = addrExt();

            //CPX
            case 0x8C -> cpx(fetch16());
            case 0x9C -> cpx(read16(addrDir()));
            case 0xAC -> cpx(read16(addrIdx()));
            case 0xBC -> cpx(read16(addrExt()));

            // LDX
            case 0xCE -> idx = load16(fetch16());
            case 0xDE -> idx = load16(read16(addrDir()));
            case 0xEE -> idx = load16(read16(addrIdx()));
            case 0xFE -> idx = load16(read16(addrExt()));

            // LDS
            case 0x8E -> sp = load16(fetch16());
            case 0x9E -> sp = load16(read16(addrDir()));
            case 0xAE -> sp = load16(read16(addrIdx()));
            case 0xBE -> sp = load16(read16(addrExt()));

            // STS
            case 0x9F -> store16(addrDir(), sp);
            case 0xAF -> store16(addrIdx(), sp);
            case 0xBF -> store16(addrExt(), sp);

            // STX
            case 0xDF -> store16(addrDir(), idx);
            case 0xEF -> store16(addrIdx(), idx);
            case 0xFF -> store16(addrExt(), idx);

            //WAI
            case 0x3E -> WAI();

            //BSR
            case 0x8D -> {
                int offset = (byte) fetch8();
                call(pc + offset);
            }

            //JSR
            case 0x9D -> call(addrDir());
            case 0xAD -> call(addrIdx());
            case 0xBD -> call(addrExt());

            //Row3
            case 0x30 -> idx = (sp+1) &0xFFFF; //TSX
            case 0x31 -> sp =  (sp+1) &0xFFFF; //INS
            //PUL
            case 0x32 -> accA = pull8();       //Pull A
            case 0x33 -> accB = pull8();       //Pull B
            case 0x34 -> sp = (sp -1) &0xFFFF; //DES
            case 0x35 -> sp = (idx-1) &0xFFFF; //TXS
            //PSH
            case 0x36 -> push8(accA);          //Push A
            case 0x37 -> push8(accB);          //Push B
            case 0x39 -> pc = pull16();        //RTS
            case 0x3B -> RTI();                //RTI
            case 0x3F -> SWI();                //SWI


            //DEC
            case 0x4A -> accA = dec8(accA); //DEC A
            case 0x5A -> accB = dec8(accB); //DEC B
            case 0x6A -> { //DEC IDX
                int adr = addrIdx();
                bus.write(adr, dec8(bus.read(adr)));
            }
            case 0x7A -> { //DEC EXT
                int adr = addrExt();
                bus.write(adr, dec8(bus.read(adr)));
            }
            //INC
            case 0x4C -> accA = inc8(accA); //INC A
            case 0x5C -> accB = inc8(accB); //INC B
            case 0x6C -> { //INC IDX
                int adr = addrIdx();
                bus.write(adr, inc8(bus.read(adr)));
            }
            case 0x7C -> { //INC EXT
                int adr = addrExt();
                bus.write(adr, inc8(bus.read(adr)));
            }

            case 0x4D -> tst(accA); //TST A
            case 0x5D -> tst(accB); //TST B
            case 0x6D -> tst(bus.read(addrIdx())); //TST IDX
            case 0x7D -> tst(bus.read(addrExt())); //TST EXT


            //CLR
            case 0x4F -> accA = clr(); //CLR A
            case 0x5F -> accB = clr(); //CLR B
            case 0x6F -> bus.write(addrIdx(), clr()); //CLR IDX
            case 0x7F -> bus.write(addrExt(), clr()); //CLR EXT

            case 0x47 -> accA = asr(accA);
            case 0x57 -> accB = asr(accB);
            case 0x67 -> { int a = addrIdx(); bus.write(a, asr(bus.read(a))); }
            case 0x77 -> { int a = addrExt(); bus.write(a, asr(bus.read(a))); }

            case 0x48 -> accA = asl(accA);
            case 0x58 -> accB = asl(accB);
            case 0x68 -> {int a = addrIdx(); bus.write(a, asl(bus.read(a))); }
            case 0x78 -> {int a = addrExt(); bus.write(a, asl(bus.read(a)));}
            case 0x49 -> accA = rol(accA);
            case 0x59 -> accB = rol(accB);
            case 0x69 -> { int a = addrIdx(); bus.write(a, rol(bus.read(a))); }
            case 0x79 -> { int a = addrExt(); bus.write(a, rol(bus.read(a))); }

            case 0x46 -> accA = ror(accA);
            case 0x56 -> accB = ror(accB);
            case 0x66 -> { int a = addrIdx(); bus.write(a, ror(bus.read(a))); }
            case 0x76 -> { int a = addrExt(); bus.write(a, ror(bus.read(a))); }

            case 0x44 -> accA = lsr(accA);
            case 0x54 -> accB = lsr(accB);
            case 0x64 -> {int a = addrIdx(); bus.write(a, lsr(bus.read(a)));}
            case 0x74 -> { int a = addrExt(); bus.write(a, lsr(bus.read(a))); }


            //DAA
            case 0x19 -> daa(); // FUCK THIS INSTRUCTION

            default -> throw new IllegalArgumentException(
                    "opcode not implemented: " + Integer.toHexString(op)
            );
        }
    }

    private int lsr(int value){
        int carry = value & 0x01;
        int result = (value & 0xFF) >> 1;
        cc.set(Flag.C, carry != 0);
        cc.set(Flag.Z, result ==0);
        cc.set(Flag.N, false);
        cc.set(Flag.V, carry != 0);
        return result;
    }
    private int ror(int value){
        int carry = value & 0x01;
        boolean oldCarry = cc.get(Flag.C);
        int result = ((value & 0xFF) >> 1)&0xFF;
        if (oldCarry) result |= 0x80;
        boolean n = (result & 0x80) != 0;
        cc.set(Flag.C, carry !=0);
        cc.set(Flag.Z, result ==0);
        cc.set(Flag.N, n);
        cc.set(Flag.V, n^cc.get(Flag.C));
        return result;
    }
    private int rol(int value){
        boolean oldCarry = cc.get(Flag.C);
        int carry = value & 0x80;
        int result = ((value & 0xFF) << 1)&0xFF;
        if (oldCarry) result |= 0x01;
        boolean n = (result & 0x80) != 0;
        cc.set(Flag.C, carry !=0);
        cc.set(Flag.Z, result ==0);
        cc.set(Flag.N, n);
        cc.set(Flag.V, n^cc.get(Flag.C));
        return result;
    }
    private int asl(int value){
        int carry = value & 0x80;
        int result = ((value & 0xFF) << 1)&0xFF;
        boolean n = (result & 0x80) != 0;
        cc.set(Flag.C, carry !=0);
        cc.set(Flag.Z, result ==0);
        cc.set(Flag.N, n);
        cc.set(Flag.V, n^cc.get(Flag.C));
        return result;
    }
    private int asr(int value){
        int carry = value & 0x01;
        int bit7 = value & 0x80;
        int result = (value & 0xFF) >> 1;
        result = result | bit7;
        boolean  n = (result & 0x80) != 0;
        cc.set(Flag.C, carry !=0);
        cc.set(Flag.Z, result ==0);
        cc.set(Flag.N, n);
        cc.set(Flag.V, n^cc.get(Flag.C));
        return result;
    }
    private int clr(){
        cc.set(Flag.C, false);
        cc.set(Flag.Z, true);
        cc.set(Flag.N, false);
        cc.set(Flag.V, false);
        return 0;
    }
    private void tst(int value) {
        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);
        cc.set(Flag.C, false);
    }
    private int dec8(int value){
        int result = (value - 1) & 0xFF;
        cc.set(Flag.N, (result & 0x80) != 0);
        cc.set(Flag.Z, result ==0);
        cc.set(Flag.V, (value == 0x80));
        return result;
    }
    private int inc8(int value){
        int result = (value + 1) & 0xFF;
        cc.set(Flag.N, (result & 0x80) != 0);
        cc.set(Flag.Z, result ==0);
        cc.set(Flag.V, (value == 0x7F));
        return result;
    }
    // LDA but doesn't assign
    private int load8(int value) {
        value &= 0xFF;
        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);
        return value;
    }

    private int load16(int value) {
        value &= 0xFFFF;
        cc.set(Flag.N, (value & 0x8000) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);

        return value;
    }

    private void store8(int addr, int value) {
        value &= 0xFF;
        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);
        bus.write(addr, value);
    }

    private void store16(int addr, int value) {
        value &= 0xFFFF;

        cc.set(Flag.N, (value & 0x8000) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);

        bus.write(addr, (value >> 8) & 0xFF);
        bus.write((addr + 1) & 0xFFFF, value & 0xFF);
    }

    private void branch(boolean condition) {
        int offset = (byte) fetch8();
        if (condition) {
            pc = (pc + offset) & 0xFFFF;
        }
    }

    private void push8(int value) {
        bus.write(sp, value & 0xFF);
        sp = (sp - 1) & 0xFFFF;
    }

    private void push16(int value) {
        push8(value & 0xFF);
        push8((value >> 8) & 0xFF);
    }


    private void call(int address) {
        push16(pc);                 // Save return address
        pc = address & 0xFFFF;      // Jump to subroutine
    }

    private int pull8(){
        sp = (sp + 1) & 0xFFFF;
        return bus.read(sp);
    }

    private int pull16(){
        int high = pull8();
        int low = pull8();
        return (high << 8) | low;
    }

    private int read16(int addr) {
        return (bus.read(addr) << 8) | bus.read((addr + 1) & 0xFFFF);
    }


    private int add8(int a, int b, int carry) {
        int result = a + b + carry;
        int value = result & 0xFF;

        cc.set(Flag.H, ((a & 0x0F) + (b & 0x0F) + carry) > 0x0F);
        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, ((~(a ^ b) & (a ^ value)) & 0x80) != 0);
        cc.set(Flag.C, result > 0xFF);

        return value;
    }

    private int neg8(int value) {
        int result = (-value) & 0xFF;

        cc.set(Flag.N, (result & 0x80) != 0);
        cc.set(Flag.Z, result == 0);
        cc.set(Flag.V, value == 0x80);
        cc.set(Flag.C, result != 0);

        return result;
    }


    private int com8(int value) {
        int result = (~value) & 0xFF;

        cc.set(Flag.N, (result & 0x80) != 0);
        cc.set(Flag.Z, result == 0);
        cc.set(Flag.V, false);
        cc.set(Flag.C, true);

        return result;
    }

    private int sub8(int a, int b, int carry) {
        int result = a - b - carry;
        int value = result & 0xFF;

        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, (((a ^ b) & (a ^ value)) & 0x80) != 0);
        cc.set(Flag.C, result < 0);

        return value;
    }

    private int and8(int a, int b) {
        int result = a & b;
        int value = result & 0xFF;

        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);

        return value;
    }

    private int xor8(int a, int b) {
        int result = a ^ b;
        int value = result & 0xFF;

        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);

        return value;
    }

    private int or8(int a, int b) {
        int result = a | b;
        int value = result & 0xFF;

        cc.set(Flag.N, (value & 0x80) != 0);
        cc.set(Flag.Z, value == 0);
        cc.set(Flag.V, false);

        return value;
    }

    private void cpx(int asdf) {
        int a = idx & 0xFFFF;
        int b = asdf & 0xFFFF;

        int result = (a - b) & 0xFFFF;

        cc.set(Flag.N, (result & 0x8000) != 0);
        cc.set(Flag.Z, result == 0);

        int hiA = (a >> 8) & 0xFF;
        int hiB = (b >> 8) & 0xFF;
        int hiResult = (result >> 8) & 0xFF;

        cc.set(Flag.V, (((hiA ^ hiB) & (hiA ^ hiResult)) & 0x80) != 0);
    }

    private void WAI() {
        pushState();
        waiting = true;
    }
    private void pushState(){
        push8(pc);       // push stack pointer low byte
        push8(pc >> 8);  // push stack pointer high byte
        push8(idx);      // push index pointer low byte
        push8(idx >> 8); // push index pointer high byte
        push8(accA);
        push8(accB);
        push8(cc.getValue());
    }

    private void serviceInterrupt(int vector){
        if (!waiting) pushState();
        waiting = false;
        cc.set(Flag.I, true);
        pc = read16(vector);
    }
    private void SWI(){
        pushState();
        cc.set(Flag.I, true);
        pc = read16(VEC_SWI);
    }
    private void RTI(){
        cc.setValue(pull8());
        accB = pull8();
        accA = pull8();
        idx = pull16();
        pc = pull16();
    }

    private void daa() {
        int a = accA & 0xFF;
        boolean h = cc.get(Flag.H);
        boolean c = cc.get(Flag.C);

        int correction = 0;

        if ((a & 0x0F) > 9 || h) {
            correction += 0x06;
        }
        if (a > 0x99 || c) {
            correction += 0x60;
        }

        int result = a + correction;

        accA = result & 0xFF;


        cc.set(Flag.N, (accA & 0x80) != 0);
        cc.set(Flag.Z, accA == 0);
        cc.set(Flag.C, c || result > 0xFF);
    }

    public void requestNMI(){
        nmiPending = true;
    }
    public void setIRQ(boolean level) { irqLine = level; }

    public void reset() {
        cc.set(Flag.I, true);
        waiting = false;
        nmiPending = false;
        pc = read16(VEC_RESET);
    }

    public void stopWaiting(){
        waiting = false;
    }

}
