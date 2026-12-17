# Motorola 6800 Simulator

A Java simulator of a Motorola 6800 microcomputer. It simulates the CPU behaviour along with a small set of memory-mapped peripherals: a keypad, a 6-digit seven-segment display, a traffic light, and a rotary dial (absolute encoder). A monitor ROM boots the machine and lets you launch user programs from the keypad.

## Credits

Built by **Joshua Martin** ([@tuftman-0](https://github.com/tuftman-0)) and me. Thanks to Josh for his work on this project.

## Quick Start

Open the project in IntelliJ IDEA and run `GuiMain`.

> `GuiMain` is the main entry point. `Main` is a bare-bones command-line debugger (`load`, `step`, `run`, `regs`, `mem`, `nmi`, `help`).

## Assembling Programs

The programs were assembled with the online assembler at <https://beta.asm80.com/asm/6800>. Paste in an `.asm` file from `cpu_programs/src/` and export the **S19** (Motorola S-record) output. The simulator loads `.s19` files.

## Using the GUI

`GuiMain` boots the monitor ROM (`cpu_programs/monitor.s19`) automatically and starts the CPU. If the ROM is missing, use **Load ROM**.

| Button | What it does |
|---|---|
| **Load Program** | Load a user program `.s19` into memory |
| **Load ROM** | Replace the ROM and reset the CPU |
| **Run / Stop** | Run the CPU at full speed / halt it |
| **Step** | Execute a single instruction (while stopped) |
| **Reset** | Reset the CPU (restarts the monitor) |
| **NMI** | Trigger a non-maskable interrupt |
| **Go to Entry** | Jump to the entry point of the last loaded program |

Register values (A, B, X, SP, PC, and condition codes) are shown live at the bottom of the window.

## Memory Map

| Range | Device |
|---|---|
| `0000-BFFF` | RAM (user programs) |
| `C000` | Keypad |
| `C100-C105` | Seven-segment display (one byte per digit) |
| `C200` | Traffic light (bit0 red, bit1 yellow, bit2 green) |
| `C300-C301` | Dial/encoder position and status (interrupt-driven) |
| `C400-EFFF` | Extra RAM (monitor and program variables) |
| `F000-FFFF` | Monitor ROM (vectors at `FFF8-FFFF`) |

## Running the Programs

Each program lives at its own address, so they can **all be loaded at once**. Load the `.s19` with **Load Program**, press **Run**, then press the matching key on the keypad at the monitor to jump to it.

| Key | Program | Address | Description |
|---|---|---|---|
| 0 | `sum_n_iterative` | `$0000` | Sums N numbers (loop). Display shows all 9s on start |
| 1 | `sum_n_recursive` | `$0200` | Sums N numbers (recursion). Display shows all 8s on start |
| 2 | `oscillating_counter` | `$0400` | Counts up to a max (default 100), then back down, forever |
| 3 | `combo_lock` | `$0600` | Combination lock using the dial |
| 4 | `clock` | `$0800` | 24-hour clock |
| 5 | `traffic_light` | `$0A00` | Traffic light animations menu |

**Sum N (both versions):** enter how many numbers to add, then enter each one while the display counts down how many are left. The result is shown with a leading 1 to indicate a successful add. Press any key to return to the monitor.

**Oscillating Counter:** the max value can be changed (any 8-bit number) in the `.asm` file. Reset the CPU to exit.

**Clock:** reset the CPU to exit.

**Combination Lock:** the combination is **C → 3 → 7**. Turn the dial clockwise to the 1st number, reverse counter-clockwise to the 2nd, then clockwise to the 3rd. The light is red when locked, yellow when a number is accepted, and green when open. The display shows `OPEn` when unlocked. Press any key to lock it again.

**Traffic Light:** a `22` on the display means it launched. Menu options: `0` lights everything, `1` runs a green → yellow → red animation, `2` flashes the red light, `3` exits to the monitor. After each animation it returns to the menu.

## Project Layout

```
src/
  GuiMain.java      GUI entry point
  Main.java         Command-line debugger
  Machine.java      Wires up the bus, memory, devices and CPU
  cpu/              CPU, opcodes, condition codes
  device/           RAM, ROM, bus, keypad, display, traffic light, encoder
  gui/              Swing panels for the peripherals
  loader/           S19 file loader
cpu_programs/
  *.s19             Assembled programs and the monitor ROM
  src/*.asm         Assembly source
```
