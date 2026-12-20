package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import controller.EventMediaController.UploadMediaController;
import model.Events.Event;
import model.MediaStorage;
import model.Result;

/** Upload Media (Team Member). */
public class UploadMediaView extends FunctionPanel {
    private final UploadMediaController controller = new UploadMediaController();
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(new String[]{"File", "Type", "Size (KB)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5)), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JButton btnAdd = new JButton("Add files..."), btnRemove = new JButton("Remove selected"), btnUpload = new JButton("Upload");
    private final JLabel lblHint = InputKit.hintLabel();
    private final List<File> files = new ArrayList<>();

    public UploadMediaView() {
        super("Upload photos and videos of an event that has taken place into the media directory");
        for (Event e : controller.events()) comboEvent.addItem(e);   // DEFINED IN: controller/EventMediaController.java -> UploadMediaController.events()
        comboEvent.setSelectedIndex(-1);
        top.setBorder(new TitledBorder("Event (selection only)"));
        top.add(new JLabel("Event*:"));
        top.add(comboEvent);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new TitledBorder("Files to upload (photos up to 10 MB, videos up to 200 MB, max 10 files)"));
        buttons.add(btnAdd);
        buttons.add(btnRemove);
        buttons.add(btnUpload);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(top, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboEvent.addActionListener(e -> update());
        table.getSelectionModel().addListSelectionListener(e -> update());
        btnAdd.addActionListener(e -> addFiles());
        btnRemove.addActionListener(e -> removeSelected());
        btnUpload.addActionListener(e -> upload());
        applyStyle();
        if (!controller.allowed()) disable(controller.blockedMessage());   // DEFINED IN: controller/EventMediaController.java -> UploadMediaController.allowed(); controller/EventMediaController.java -> UploadMediaController.blockedMessage()
        else if (comboEvent.getItemCount() == 0) disable("Your group has no event that has taken place yet.");
        else update();
    }

    private void disable(String message) {
        comboEvent.setEnabled(false);
        btnAdd.setEnabled(false);
        btnRemove.setEnabled(false);
        btnUpload.setEnabled(false);
        Theme.setHint(lblHint, message, false);
    }

    private void addFiles() {
        JFileChooser fc = new JFileChooser();
        fc.setMultiSelectionEnabled(true);
        fc.setAcceptAllFileFilterUsed(false);
        fc.setFileFilter(new FileNameExtensionFilter("Photos and videos", "jpg", "jpeg", "png", "gif", "mp4", "mov", "avi", "mkv"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        StringBuilder problems = new StringBuilder();
        for (File f : fc.getSelectedFiles()) {
            String p = controller.fileProblem(f, files);   // DEFINED IN: controller/EventMediaController.java -> UploadMediaController.fileProblem()
            if (p != null) { problems.append(p).append('\n'); continue; }
            files.add(f);
            tableModel.addRow(new Object[]{f.getName(), MediaStorage.typeOf(f), Math.max(1, (f.length() + 1023) / 1024)});
        }
        if (problems.length() > 0) JOptionPane.showMessageDialog(this, problems.toString().trim(), "Some Files Were Not Added", JOptionPane.WARNING_MESSAGE);
        update();
    }

    private void removeSelected() {
        int[] rows = table.getSelectedRows();
        for (int i = rows.length - 1; i >= 0; i--) {
            files.remove(rows[i]);
            tableModel.removeRow(rows[i]);
        }
        update();
    }

    private void update() {
        btnRemove.setEnabled(table.getSelectedRowCount() > 0);
        btnAdd.setEnabled(files.size() < UploadMediaController.MAX_FILES);
        String hint = controller.check((Event) comboEvent.getSelectedItem(), files);   // DEFINED IN: controller/EventMediaController.java -> UploadMediaController.check()
        btnUpload.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Upload'." : hint, hint == null);
    }

    private void upload() {
        Event e = (Event) comboEvent.getSelectedItem();
        Result res = controller.upload(e, new ArrayList<>(files));   // DEFINED IN: controller/EventMediaController.java -> UploadMediaController.upload()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Upload Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Upload Complete", JOptionPane.INFORMATION_MESSAGE);
        files.clear();
        tableModel.setRowCount(0);
        changed();
        update();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.primary(btnUpload);
        Theme.note(lblHint);
        finishLayout();
    }
}

