package gui;

import device.DisplayListener;
import device.SevenSegmentDisplay;

import javax.swing.*;
import java.awt.*;

public class SevenSegmentPanel extends JPanel implements DisplayListener {
    private SevenSegmentDisplay display;

    public SevenSegmentPanel(SevenSegmentDisplay display){
        this.display = display;
        display.setListener(this);

        setPreferredSize(new Dimension(720, 200));
        setBackground(Color.BLACK);
    }
    protected void paintComponent(Graphics g){
        super.paintComponent(g);

        int[] digits = display.getDigits();
        int j = digits.length - 1;
        for (int i = 0; i < digits.length; i++){
            drawDisplay(g, digits[j], i*120);
            j--; //Display the least significant digit on the right
        }
    }

    private void drawDisplay(Graphics g, int value, int xOffset){
        // Segment A
        g.setColor((value & 0b00000001) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillRect(30 + xOffset, 20, 50, 10);

        // Segment B
        g.setColor((value & 0b00000010) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillRect(80 + xOffset, 30, 10, 50);

        // Segment C
        g.setColor((value & 0b00000100) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillRect(80 + xOffset, 90, 10, 50);

        // Segment D
        g.setColor((value & 0b00001000) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillRect(30 + xOffset, 140, 50, 10);

        // Segment E
        g.setColor((value & 0b00010000) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillRect(20 + xOffset, 90, 10, 50);

        // Segment F
        g.setColor((value & 0b00100000) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillRect(20 + xOffset, 30, 10, 50);

        // Segment G
        g.setColor((value & 0b01000000) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillRect(30 + xOffset, 80, 50, 10);

        //DP
        g.setColor((value & 0b10000000) != 0 ? Color.RED : new Color(128, 128, 128, 80));
        g.fillOval(95 + xOffset, 140, 10, 10);
    }

    @Override
    public void displayUpdated() {
        repaint();
    }
}
