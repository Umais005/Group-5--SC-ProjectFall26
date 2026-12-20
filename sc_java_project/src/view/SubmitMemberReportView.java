package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import controller.MemberReportsController.SubmitMemberReportController;
import model.Events.Event;
import model.Result;
import model.Rules;
import model.Support.Session;
import model.Users.TeamMember;
import model.Users.User;

/** Submit member report. */
public class SubmitMemberReportView extends FunctionPanel {
    private final SubmitMemberReportController controller = new SubmitMemberReportController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextField txtMember = InputKit.readOnly(28), txtTeam = InputKit.readOnly(28), txtMode = InputKit.readOnly(28), txtFile = InputKit.readOnly(22);
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final JTextArea txtSummary = InputKit.area(6, 28, 1000, Rules.TEXT_TYPING);
    private final JLabel lblCount = InputKit.counter(txtSummary, 1000), lblHint = InputKit.hintLabel();
    private final JButton btnBrowse = new JButton("Choose file..."), btnSubmit = new JButton("Submit report"), btnCancel = new JButton("Cancel");
    private File file;

    public SubmitMemberReportView() {
        super("Report your work on an event that has been held");
        User u = Session.current;
        txtMember.setText(u.name);
        txtTeam.setText(u instanceof TeamMember ? ((TeamMember) u).teamName : "");
        if (controller.allowed()) for (Event e : controller.events()) comboEvent.addItem(e);   // DEFINED IN: controller/MemberReportsController.java -> SubmitMemberReportController.allowed(); controller/MemberReportsController.java -> SubmitMemberReportController.events()
        comboEvent.setSelectedIndex(-1);
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        JPanel filePanel = new JPanel(new BorderLayout(6, 0));
        filePanel.add(txtFile, BorderLayout.CENTER);
        filePanel.add(btnBrowse, BorderLayout.EAST);
        InputKit.addRow(form, g, r++, "Team Member [system retrieved]:", txtMember);
        InputKit.addRow(form, g, r++, "Team [system retrieved]:", txtTeam);
        InputKit.addRow(form, g, r++, "Event* (held events of your group):", comboEvent);
        InputKit.addRow(form, g, r++, "Report type [system decided]:", txtMode);
        InputKit.addRow(form, g, r++, "Summary* (20-1000 characters):", new JScrollPane(txtSummary));
        InputKit.addRow(form, g, r++, "", lblCount);
        InputKit.addRow(form, g, r++, "Attachment* (PDF, DOCX, TXT; max 10 MB):", filePanel);
        form.setBorder(new TitledBorder("Report details"));
        buttons.add(btnCancel);
        buttons.add(btnSubmit);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboEvent.addActionListener(e -> {
            Event sel = (Event) comboEvent.getSelectedItem();
            txtMode.setText(sel == null ? "" : controller.reportStatus(sel));   // DEFINED IN: controller/MemberReportsController.java -> SubmitMemberReportController.reportStatus()
            update();
        });
        InputKit.onChange(txtSummary, this::update);
        btnBrowse.addActionListener(e -> browse());
        btnCancel.addActionListener(e -> goDashboard());
        btnSubmit.addActionListener(e -> submit());
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/MemberReportsController.java -> SubmitMemberReportController.allowed()
            InputKit.setEnabledDeep(form, false);
            Theme.setHint(lblHint, controller.blockedMessage(), false);   // DEFINED IN: controller/MemberReportsController.java -> SubmitMemberReportController.blockedMessage()
            btnSubmit.setEnabled(false);
        } else if (comboEvent.getItemCount() == 0) {
            InputKit.setEnabledDeep(form, false);
            Theme.setHint(lblHint, "Your group has no held events to report on yet.", false);
            btnSubmit.setEnabled(false);
        } else update();
    }

    private void browse() {
        JFileChooser fc = new JFileChooser();
        fc.setAcceptAllFileFilterUsed(false);
        fc.setFileFilter(new FileNameExtensionFilter("Reports (*.pdf, *.docx, *.txt)", SubmitMemberReportController.EXTENSIONS));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        String problem = controller.fileProblem(f);   // DEFINED IN: controller/MemberReportsController.java -> SubmitMemberReportController.fileProblem()
        if (problem != null) {
            JOptionPane.showMessageDialog(this, problem, "Invalid File", JOptionPane.ERROR_MESSAGE);
            return;
        }
        file = f;
        txtFile.setText(f.getName());
        update();
    }

    private void update() {
        String hint = controller.check((Event) comboEvent.getSelectedItem(), txtSummary.getText(), file);   // DEFINED IN: controller/MemberReportsController.java -> SubmitMemberReportController.check()
        btnSubmit.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Submit report'." : hint, hint == null);
    }

    private void submit() {
        Result res = controller.submit((Event) comboEvent.getSelectedItem(), txtSummary.getText(), file);   // DEFINED IN: controller/MemberReportsController.java -> SubmitMemberReportController.submit()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Submission Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Report Submitted", JOptionPane.INFORMATION_MESSAGE);
        changed();
        goDashboard();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblCount);
        Theme.note(lblHint);
        Theme.primary(btnSubmit);
        finishLayout();
    }
}

