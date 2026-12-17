import gui.DialPanel;
import gui.KeypadPanel;
import gui.SevenSegmentPanel;
import gui.TrafficLightPanel;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;

public class GuiMain {
    private static final String DEFAULT_ROM = "cpu_programs/monitor.s19";

    private final Machine machine = new Machine();
    private final JFrame frame = new JFrame("6800 Trainer");
    private final JFileChooser chooser = new JFileChooser(new File("."));

    private final JButton loadProgramBtn = new JButton("Load Program");
    private final JButton loadRomBtn = new JButton("Load ROM");
    private final JButton runBtn = new JButton("Run");
    private final JButton stopBtn = new JButton("Stop");
    private final JButton stepBtn = new JButton("Step");
    private final JButton resetBtn = new JButton("Reset");
    private final JButton nmiBtn = new JButton("NMI");
    private final JButton goBtn = new JButton("Go to Entry");

    private final JLabel regsLabel = new JLabel();
    private final JLabel statusLabel = new JLabel(" ");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GuiMain().show());
    }

    private void show() {
        chooser.setFileFilter(new FileNameExtensionFilter("S19 files", "s19", "S19"));

        // If the CPU thread crashes report it on the GUI thread
        machine.setErrorListener(e -> {
            printCpuError(e);
            SwingUtilities.invokeLater(() -> setStatus("CPU stopped: " + e.getMessage()));
        });

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(new SevenSegmentPanel(machine.getDisplay()), BorderLayout.NORTH);
        frame.add(new KeypadPanel(machine.getKeypad()), BorderLayout.CENTER);
        frame.add(new TrafficLightPanel(machine.getTrafficLight()), BorderLayout.EAST);
        frame.add(new DialPanel(machine.getEncoder()), BorderLayout.WEST);
        frame.add(buildControls(), BorderLayout.SOUTH);

        wireButtons();

        // Refresh the register readout and button states ~10 times a second
        new Timer(100, e -> refresh()).start();

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        boot();
    }

    private JPanel buildControls() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JButton b : new JButton[]{loadProgramBtn, loadRomBtn, runBtn, stopBtn, stepBtn, resetBtn, nmiBtn, goBtn}) {
            buttons.add(b);
        }

        regsLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        regsLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(0, 8, 6, 8));

        JPanel south = new JPanel();
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[]{buttons, regsLabel, statusLabel}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            south.add(c);
        }
        return south;
    }

    private void wireButtons() {
        loadProgramBtn.addActionListener(e -> {
            File f = pickFile();
            if (f == null) return;
            machine.stop();
            try {
                int entry = machine.loadProgram(f.getPath());
                setStatus(String.format("Loaded %s (entry $%04X)", f.getName(), entry));
            } catch (Exception ex) {
                showError("Couldn't load program", ex);
            }
        });

        loadRomBtn.addActionListener(e -> {
            File f = pickFile();
            if (f == null) return;
            machine.stop();
            try {
                machine.loadRom(f.getPath());
                machine.reset();
                setStatus("Loaded ROM " + f.getName() + " and reset");
            } catch (Exception ex) {
                showError("Couldn't load ROM", ex);
            }
        });

        runBtn.addActionListener(e -> { machine.start(); setStatus("Running"); });
        stopBtn.addActionListener(e -> { machine.stop(); setStatus("Stopped"); });
        stepBtn.addActionListener(e -> {
            try {
                machine.step();
            } catch (Exception ex) {
                printCpuError(ex);
                setStatus("CPU error: " + ex.getMessage());
            }
        });
        resetBtn.addActionListener(e -> { machine.reset(); setStatus("Reset"); });
        nmiBtn.addActionListener(e -> machine.nmi());
        goBtn.addActionListener(e -> {
            if (machine.jumpToEntry()) setStatus("PC set to program entry");
            else setStatus("No program loaded yet");
        });
    }

    /** Preload the monitor if it's next to the project, then boot it */
    private void boot() {
        File rom = new File(DEFAULT_ROM);
        if (!rom.exists()) {
            setStatus("No " + DEFAULT_ROM + " found in " + new File(".").getAbsolutePath() + ". Use Load ROM.");
            return;
        }
        try {
            machine.loadRom(rom.getPath());
            machine.reset();
            machine.start();
            setStatus("Booted " + DEFAULT_ROM);
        } catch (Exception ex) {
            showError("Couldn't load " + DEFAULT_ROM, ex);
        }
    }

    private void refresh() {
        Machine.Registers r = machine.registers();
        regsLabel.setText(String.format("A:%02X  B:%02X  X:%04X  SP:%04X  PC:%04X  CC:%s%s",
                r.a(), r.b(), r.x(), r.sp(), r.pc(), flags(r.cc()), r.waiting() ? "  [WAI]" : ""));

        boolean running = machine.isRunning();
        runBtn.setEnabled(!running);
        stopBtn.setEnabled(running);
        stepBtn.setEnabled(!running);
    }

    /** CCR bits 5 to 0 are H I N Z V C; show the letter if set, '.' if clear */
    private static String flags(int cc) {
        String names = "HINZVC";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append((cc & (0x20 >> i)) != 0 ? names.charAt(i) : '.');
        }
        return sb.toString();
    }

    private File pickFile() {
        return chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile() : null;
    }

    private void setStatus(String s) { statusLabel.setText(s); }

    private void printCpuError(Exception ex) {
        Machine.Registers r = machine.registers();
        System.err.printf("CPU error at PC=%04X: %s%n", r.pc(), ex);
        ex.printStackTrace();
    }

    private void showError(String title, Exception ex) {
        setStatus(title + ": " + ex.getMessage());
        JOptionPane.showMessageDialog(frame, ex.getMessage(), title, JOptionPane.ERROR_MESSAGE);
    }
}
