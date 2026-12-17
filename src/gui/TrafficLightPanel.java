package gui;

import device.DisplayListener;
import device.TrafficLight;

import javax.swing.*;
import java.awt.*;

public class TrafficLightPanel extends JPanel implements DisplayListener {
    private TrafficLight light;

    public TrafficLightPanel(TrafficLight light){
        this.light = light;
        light.setListener(this);

        setPreferredSize(new Dimension(160, 360));
        setBackground(Color.BLACK);
    }

    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        int value = light.getState();
        //Draw Red
        g.setColor((value & 0b001) !=0 ? Color.RED : new Color(60,0,0));
        g.fillOval(45, 30, 70, 70);
        //Draw Yellow
        g.setColor((value & 0b010) !=0 ? Color.YELLOW : new Color(60,60,0));
        g.fillOval(45, 130, 70, 70);
        //Draw Green
        g.setColor((value & 0b100) !=0 ? Color.GREEN : new Color(0,60,0));
        g.fillOval(45, 230, 70, 70);
    }


    @Override
    public void displayUpdated() {
        repaint();
    }
}
