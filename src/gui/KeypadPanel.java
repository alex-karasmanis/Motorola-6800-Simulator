package gui;

import device.Keypad;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class KeypadPanel extends JPanel {
    private static final int[] KEYS = {
        0xD, 0xE, 0xF,
        0xA, 0xB, 0xC,
        0x7, 0x8, 0x9,
        0x4, 0x5, 0x6,
        0x1, 0x2, 0x3,
        0x0, -1,  -1
    };

    public KeypadPanel(Keypad keypad) {
        setLayout(new GridLayout(6, 3, 4, 4));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        for (int key : KEYS) {
            if (key < 0) { add(new JLabel()); continue; }

            JButton b = new JButton(Integer.toHexString(key).toUpperCase());
            b.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e)  { keypad.setKey(key, true); }
                @Override public void mouseReleased(MouseEvent e) { keypad.setKey(key, false); }
            });
            add(b);
        }
    }
}
