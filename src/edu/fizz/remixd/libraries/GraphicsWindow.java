package edu.fizz.remixd.libraries;

import javax.swing.*;
import java.awt.*;

public class GraphicsWindow extends JFrame {

    GraphicsPanel drawPanel;

    public GraphicsWindow(String title, int width, int height) {
        super(title);
        drawPanel =  new GraphicsPanel(new Dimension(width, height));
        add(drawPanel);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationByPlatform(true);
        pack();
    }

    public void resetWindow(int width, int height) {
        remove(drawPanel);
        drawPanel = new GraphicsPanel(new Dimension(width, height));
        add(drawPanel);
        pack();
    }

}
