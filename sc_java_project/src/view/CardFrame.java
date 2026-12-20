package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Small centred card on the landscape background: welcome, login and sign up screens. */
public class CardFrame extends BaseFrame {
    protected final JPanel card = new Theme.Card();

    public CardFrame(String title, int cardWidth, int cardHeight) {
        super(title);
        Theme.Background bg = new Theme.Background();
        bg.setLayout(new GridBagLayout());
        setContentPane(bg);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 45, 28, 45));
        card.setPreferredSize(new Dimension(cardWidth, cardHeight));
        bg.add(card);
    }
}

