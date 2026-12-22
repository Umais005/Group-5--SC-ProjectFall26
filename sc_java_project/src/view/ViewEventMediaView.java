package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import controller.EventMediaController.ViewEventMediaController;
import model.Events.Event;
import model.Events.Media;
import model.MediaStorage;
import model.Result;
import model.Support.Status;

/** View Event Media. */
public class ViewEventMediaView extends FunctionPanel {
    private final ViewEventMediaController controller = new ViewEventMediaController();
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final DefaultListModel<Media> listModel = new DefaultListModel<>();
    private final JList<Media> thumbs = new JList<>(listModel);
    private final JScrollPane thumbScroll = new JScrollPane(thumbs);
    private final JPanel preview = new JPanel(new BorderLayout()), filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));
    private final JLabel lblPreview = new JLabel("", SwingConstants.CENTER), lblInfo = new JLabel(" "), lblHint = InputKit.hintLabel();

    public ViewEventMediaView() {
        super("Browse the photos and videos uploaded for your group's activities");
        for (Event e : controller.events()) comboEvent.addItem(e);   // DEFINED IN: controller/EventMediaController.java -> ViewEventMediaController.events()
        comboEvent.setSelectedIndex(-1);
        filters.setBorder(new TitledBorder("Activity (selection only)"));
        filters.add(new JLabel("Activity:"));
        filters.add(comboEvent);
        thumbs.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        thumbs.setCellRenderer((list, m, i, sel, focus) -> {
            JLabel l = new JLabel((Status.VIDEO.equals(m.mediaType) ? "[VIDEO]  " : "[PHOTO]  ") + m.fileName);
            l.setOpaque(true);
            l.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            l.setBackground(sel ? Theme.LIGHT : Color.WHITE);
            return l;
        });
        thumbScroll.setBorder(new TitledBorder("Thumbnails"));
        thumbScroll.setPreferredSize(new Dimension(280, 300));
        preview.setBorder(new TitledBorder("Preview"));
        preview.add(lblPreview, BorderLayout.CENTER);
        preview.add(lblInfo, BorderLayout.SOUTH);
        JPanel centre = new JPanel(new BorderLayout(8, 8));
        centre.add(thumbScroll, BorderLayout.WEST);
        centre.add(preview, BorderLayout.CENTER);
        body.add(filters, BorderLayout.NORTH);
        body.add(centre, BorderLayout.CENTER);
        body.add(lblHint, BorderLayout.SOUTH);
        comboEvent.addActionListener(e -> load());
        thumbs.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) show(thumbs.getSelectedValue()); });
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/EventMediaController.java -> ViewEventMediaController.allowed()
            comboEvent.setEnabled(false);
            Theme.setHint(lblHint, controller.blockedMessage(), false);   // DEFINED IN: controller/EventMediaController.java -> ViewEventMediaController.blockedMessage()
        } else Theme.setHint(lblHint, "Select an activity to see its media.", true);
    }

    @SuppressWarnings("unchecked")
    private void load() {
        listModel.clear();
        show(null);
        Result res = controller.load((Event) comboEvent.getSelectedItem());   // DEFINED IN: controller/EventMediaController.java -> ViewEventMediaController.load()
        if (!res.ok) {
            Theme.setHint(lblHint, res.message, false);
            return;
        }
        for (Media m : (List<Media>) res.data) listModel.addElement(m);
        Theme.setHint(lblHint, res.message, !listModel.isEmpty());
        if (listModel.isEmpty()) lblPreview.setText(ViewEventMediaController.EMPTY);
        else thumbs.setSelectedIndex(0);
    }

    private void show(Media m) {
        if (m == null) {
            lblPreview.setIcon(null);
            lblPreview.setText("");
            lblInfo.setText(" ");
            return;
        }
        lblPreview.setIcon(null);
        lblPreview.setText((Status.VIDEO.equals(m.mediaType) ? "[ VIDEO ]  " : "[ PHOTO ]  ") + m.fileName);
        File f = MediaStorage.fileOf(m);
        if (f != null && Status.PHOTO.equals(m.mediaType)) {
            try {
                BufferedImage img = ImageIO.read(f);
                if (img != null) {
                    int w = Math.max(200, preview.getWidth() - 30), h = Math.max(200, preview.getHeight() - 60);
                    double k = Math.min(1.0, Math.min((double) w / img.getWidth(), (double) h / img.getHeight()));
                    lblPreview.setIcon(new ImageIcon(img.getScaledInstance((int) (img.getWidth() * k), (int) (img.getHeight() * k), Image.SCALE_SMOOTH)));
                    lblPreview.setText("");
                }
            } catch (java.io.IOException ignored) { /* keep the text placeholder */ }
        }
        lblInfo.setText(controller.describe(m));   // DEFINED IN: controller/EventMediaController.java -> ViewEventMediaController.describe()
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblHint);
        Theme.note(lblInfo);
        lblPreview.setFont(Theme.TITLE);
        preview.setBackground(Color.WHITE);
        finishLayout();
    }
}

