package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import controller.ViewPastEventsController;
import model.Events.Event;
import model.Groups.Area;

/** View Past Events: history of events that have taken place or were cancelled. */
public class ViewPastEventsView extends FunctionPanel {
    private final ViewPastEventsController controller = new ViewPastEventsController();
    private final JComboBox<Object> comboArea = new JComboBox<>();
    private final JComboBox<String> comboType = new JComboBox<>(), comboStatus = new JComboBox<>(new String[]{"All", "Held", "Validated", "Cancelled"});
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Event ID", "Event", "Type", "Group", "Area", "Date", "Status", "Participants"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextArea txtDetail = new JTextArea(8, 60);
    private final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));
    private final JLabel lblHint = InputKit.hintLabel();
    private List<Event> shown = new java.util.ArrayList<>();

    public ViewPastEventsView() {
        super("Events that have ended or were cancelled - for every registered user");
        comboArea.addItem("All");
        for (Area a : controller.areas()) comboArea.addItem(a);   // DEFINED IN: controller/ViewPastEventsController.java -> ViewPastEventsController.areas()
        comboType.addItem(ViewPastEventsController.ALL);
        for (String t : controller.types()) comboType.addItem(t);   // DEFINED IN: controller/ViewPastEventsController.java -> ViewPastEventsController.types()
        filters.setBorder(new TitledBorder("Filters"));
        filters.add(new JLabel("Area:"));
        filters.add(comboArea);
        filters.add(new JLabel("Type:"));
        filters.add(comboType);
        filters.add(new JLabel("Status:"));
        filters.add(comboStatus);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        txtDetail.setEditable(false);
        txtDetail.setLineWrap(true);
        txtDetail.setWrapStyleWord(true);
        JScrollPane detail = new JScrollPane(txtDetail);
        detail.setBorder(new TitledBorder("Event details"));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), detail);
        split.setResizeWeight(0.6);
        body.add(filters, BorderLayout.NORTH);
        body.add(split, BorderLayout.CENTER);
        body.add(lblHint, BorderLayout.SOUTH);

        comboArea.addActionListener(e -> load());
        comboType.addActionListener(e -> load());
        comboStatus.addActionListener(e -> load());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetail(); });
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/ViewPastEventsController.java -> ViewPastEventsController.allowed()
            Theme.setHint(lblHint, "Please log in to see the history.", false);
        } else load();
    }

    private void load() {
        Object a = comboArea.getSelectedItem();
        shown = controller.filter(a instanceof Area ? (Area) a : null, (String) comboType.getSelectedItem(), (String) comboStatus.getSelectedItem());   // DEFINED IN: controller/ViewPastEventsController.java -> ViewPastEventsController.filter()
        tableModel.setRowCount(0);
        txtDetail.setText("");
        for (Event e : shown) {
            tableModel.addRow(new Object[]{e.eventID, e.eventName, e.eventType, controller.groupOf(e), controller.areaOf(e),   // DEFINED IN: controller/ViewPastEventsController.java -> ViewPastEventsController.groupOf(); controller/ViewPastEventsController.java -> ViewPastEventsController.areaOf()
                    e.eventDate, e.eventStatus, e.participantCount()});
        }
        Theme.setHint(lblHint, shown.isEmpty() ? "No past events match the filters." : shown.size() + " past event(s). Select one to see its details.", !shown.isEmpty());
    }

    private void showDetail() {
        int row = table.getSelectedRow();
        if (row < 0) { txtDetail.setText(""); return; }
        Object id = tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        for (Event e : shown) if (e.eventID.equals(id)) { txtDetail.setText(controller.detail(e)); txtDetail.setCaretPosition(0); return; }   // DEFINED IN: controller/ViewPastEventsController.java -> ViewPastEventsController.detail()
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblHint);
        finishLayout();
    }
}

