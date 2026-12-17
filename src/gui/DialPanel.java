package gui;

import device.AbsoluteEncoder;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/** A round knob for the absolute encoder: drag to turn, mouse wheel for single steps */
public class DialPanel extends JPanel {
    private static final int N = AbsoluteEncoder.POSITIONS;

    private final AbsoluteEncoder encoder;
    private int position;// our own copy for drawing, only the GUI actually changes the knob

    public DialPanel(AbsoluteEncoder encoder) {
        this.encoder = encoder;
        this.position = encoder.getPosition();
        setPreferredSize(new Dimension(160, 160));

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { turnToward(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { turnToward(e.getX(), e.getY()); }
            @Override public void mouseWheelMoved(MouseWheelEvent e) { setPosition(position - e.getWheelRotation()); }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    /** Point the knob at the mouse: angle from the centre, 0 at the top, clockwise */
    private void turnToward(int mx, int my) {
        double angle = Math.atan2(mx - getWidth() / 2.0, getHeight() / 2.0 - my);  // -pi to pi
        setPosition((int) Math.round(angle / (2 * Math.PI) * N));
    }

    private void setPosition(int p) {
        position = Math.floorMod(p, N);
        encoder.setPosition(position);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = getWidth() / 2, cy = getHeight() / 2;
        int r = Math.min(cx, cy) - 10;

        // knob body
        g2.setColor(Color.DARK_GRAY);
        g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);

        // pointer from the centre toward the current position
        double angle = position * 2 * Math.PI / N;
        int px = cx + (int) Math.round(r * 0.85 * Math.sin(angle));
        int py = cy - (int) Math.round(r * 0.85 * Math.cos(angle));
        g2.setColor(Color.ORANGE);
        g2.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(cx, cy, px, py);

        // value in the middle
        String text = String.format("%02X", position ^ (position >> 1));
        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 14f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, cx - fm.stringWidth(text) / 2, cy + r / 2 + fm.getAscent() / 2);
    }
}
