package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Common window settings for every screen. */
public abstract class BaseFrame extends JFrame {
    public BaseFrame(String title) {
        super("Eco-Drive - " + title);
        setSize(1040, 720);
        setMinimumSize(new Dimension(860, 620));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
    }
}

