import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.List;

/** View Activity Media. */
public class ViewActivityMediaView extends ScreenFrame {
    private final ViewActivityMediaController controller = new ViewActivityMediaController();
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final DefaultListModel<Media> listModel = new DefaultListModel<>();
    private final JList<Media> thumbs = new JList<>(listModel);
    private final JScrollPane thumbScroll = new JScrollPane(thumbs);
    private final JPanel preview = new JPanel(new BorderLayout()), filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));
    private final JLabel lblPreview = new JLabel("", SwingConstants.CENTER), lblInfo = new JLabel(" "), lblHint = InputKit.hintLabel();

    public ViewActivityMediaView() {
        super("View Activity Media", "Browse the photos and videos uploaded for your group's activities");
        for (Event e : controller.events()) comboEvent.addItem(e);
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
        if (!controller.allowed()) {
            comboEvent.setEnabled(false);
            Theme.setHint(lblHint, controller.blockedMessage(), false);
        } else Theme.setHint(lblHint, "Select an activity to see its media.", true);
    }

    @SuppressWarnings("unchecked")
    private void load() {
        listModel.clear();
        show(null);
        Result res = controller.load((Event) comboEvent.getSelectedItem());
        if (!res.ok) {
            Theme.setHint(lblHint, res.message, false);
            return;
        }
        for (Media m : (List<Media>) res.data) listModel.addElement(m);
        Theme.setHint(lblHint, res.message, !listModel.isEmpty());
        if (listModel.isEmpty()) lblPreview.setText(ViewActivityMediaController.EMPTY);
        else thumbs.setSelectedIndex(0);
    }

    private void show(Media m) {
        if (m == null) {
            lblPreview.setText("");
            lblInfo.setText(" ");
            return;
        }
        lblPreview.setText((Status.VIDEO.equals(m.mediaType) ? "[ VIDEO ]  " : "[ PHOTO ]  ") + m.fileName);
        lblInfo.setText(controller.describe(m));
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
