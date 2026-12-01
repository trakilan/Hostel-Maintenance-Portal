package hostel.ui;

import hostel.model.*;
import hostel.service.HostelException;
import hostel.service.HostelService;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Main window. The buttons change according to the user's role. */
public class DashboardFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final transient HostelService service;
    private final transient User user;
    private transient List<Complaint> rows = new ArrayList<>();

    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "ID", "Room", "Category", "Priority", "Status", "Worker", "Due by", "Escalation"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel summary = new JLabel();
    private final JCheckBox onlyEscalated = new JCheckBox("Show only escalated");
    private final Timer timer;

    /** An action that may fail with a HostelException. */
    private interface Action {
        void run() throws HostelException;
    }

    public DashboardFrame(HostelService service, User user) {
        super("Hostel Maintenance Portal - " + user.getFullName() + " (" + user.getRole() + ")");
        this.service = service;
        this.user = user;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        switch (user.getRole()) {
            case STUDENT:
                addButton(buttons, "New Complaint", this::newComplaint);
                addButton(buttons, "Confirm Solved", () -> service.confirm(user, selected()));
                addButton(buttons, "Reopen", this::reopen);
                break;
            case WORKER:
                addButton(buttons, "Start Work", () -> service.startWork(user, selected()));
                addButton(buttons, "Mark Resolved", this::resolve);
                break;
            default:
                addButton(buttons, "Assign Worker", this::assignWorker);
                addButton(buttons, "Report", this::showReport);
                addButton(buttons, "Export CSV", this::export);
                addButton(buttons, "Demo: Skip 24h", this::skipDay);
                if (user.getRole() == Role.CHIEF_WARDEN) {
                    addButton(buttons, "Add User", this::addUser);
                }
                buttons.add(onlyEscalated);
                onlyEscalated.addActionListener(e -> refresh());
        }
        addButton(buttons, "View Details", this::showDetails);
        addButton(buttons, "Logout", this::logout);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new EscalationColors());

        summary.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        add(buttons, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);

        // Auto-escalation: check every 30 seconds while the window is open.
        timer = new Timer(30_000, e -> perform(() -> service.checkEscalations()));
        timer.start();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                timer.stop();
            }
        });

        setSize(1050, 480);
        setLocationRelativeTo(null);
        refresh();
    }

    private void addButton(JPanel panel, String text, Action action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> perform(action));
        panel.add(button);
    }

    /** Runs an action, shows any error message and refreshes the table. */
    private void perform(Action action) {
        try {
            action.run();
        } catch (HostelException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Message",
                    JOptionPane.WARNING_MESSAGE);
        }
        refresh();
    }

    private void refresh() {
        if (!isDisplayable() && !rows.isEmpty()) {
            return;
        }
        int selectedRow = table.getSelectedRow();
        int selectedId = selectedRow >= 0 && selectedRow < rows.size()
                ? rows.get(selectedRow).getId() : -1;

        rows = new ArrayList<>();
        int pending = 0, escalated = 0;
        model.setRowCount(0);
        for (Complaint c : service.visibleTo(user)) {
            boolean isEscalated = c.getStatus().isPending() && c.getEscalationLevel() > 0;
            if (c.getStatus().isPending()) pending++;
            if (isEscalated) escalated++;
            if (onlyEscalated.isSelected() && !isEscalated) continue;
            rows.add(c);
            model.addRow(new Object[]{c.getId(), c.getRoom(), c.getCategory(), c.getPriority(),
                    c.getStatus(), service.nameOf(c.getWorkerUsername()),
                    c.getDueAt().format(Complaint.TIME_FORMAT), levelText(c.getEscalationLevel())});
        }
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getId() == selectedId) {
                table.setRowSelectionInterval(i, i);
            }
        }
        summary.setText("Pending: " + pending + "     Escalated and pending: " + escalated
                + "     App time: " + service.now().format(Complaint.TIME_FORMAT));
    }

    private static String levelText(int level) {
        return level == 0 ? "-" : level == 1 ? "L1 - Warden" : "L2 - Chief Warden";
    }

    private Complaint selected() throws HostelException {
        int row = table.getSelectedRow();
        if (row < 0) {
            throw new HostelException("Please select a complaint in the table first.");
        }
        return rows.get(row);
    }

    // ---------------- Button actions ----------------

    private void newComplaint() throws HostelException {
        JComboBox<Category> category = new JComboBox<>(Category.values());
        JComboBox<Priority> priority = new JComboBox<>(Priority.values());
        priority.setSelectedItem(Priority.MEDIUM);
        JTextArea description = new JTextArea(4, 25);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        while (ask("New Complaint", "Category", category, "Priority (HIGH 24h, MEDIUM 48h, LOW 72h)",
                priority, "Describe the problem", new JScrollPane(description))) {
            try {
                Complaint c = service.raiseComplaint(user, (Category) category.getSelectedItem(),
                        (Priority) priority.getSelectedItem(), description.getText());
                JOptionPane.showMessageDialog(this, "Complaint registered. ID: " + c.getId());
                return;
            } catch (HostelException ex) {
                // Show the error and keep the form open, so typed text is not lost.
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    private void assignWorker() throws HostelException {
        Complaint c = selected();
        List<User> workers = service.getWorkers();
        workers.sort((a, b) -> Boolean.compare(b.getSkill() == c.getCategory(),
                a.getSkill() == c.getCategory()));   // matching skill comes first
        JComboBox<User> list = new JComboBox<>(workers.toArray(new User[0]));
        if (ask("Assign Worker", "Complaint " + c.getId() + " (" + c.getCategory() + ")", list)) {
            service.assign(user, c, (User) list.getSelectedItem());
        }
    }

    private void resolve() throws HostelException {
        Complaint c = selected();
        String note = JOptionPane.showInputDialog(this, "What did you repair?");
        if (note != null) {
            service.resolve(user, c, note);
        }
    }

    private void reopen() throws HostelException {
        Complaint c = selected();
        String reason = JOptionPane.showInputDialog(this, "Why is the problem not solved?");
        if (reason != null) {
            service.reopen(user, c, reason);
        }
    }

    private void showDetails() throws HostelException {
        Complaint c = selected();
        showText("Complaint " + c.getId(),
                "Student : " + service.nameOf(c.getStudentUsername()) + "\n"
                + "Room    : " + c.getRoom() + "\n"
                + "Problem : " + c.getDescription() + "\n\nHistory\n"
                + String.join("\n", c.getHistory()));
    }

    private void showReport() {
        showText("Report", service.report());
    }

    private void export() throws HostelException {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("complaints.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (file.exists() && JOptionPane.showConfirmDialog(this, "Replace the existing file?",
                "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        service.exportCsv(user, file);
        JOptionPane.showMessageDialog(this, "Saved: " + file.getAbsolutePath());
    }

    private void skipDay() throws HostelException {
        int count = service.skipHours(user, 24);
        JOptionPane.showMessageDialog(this, "Clock moved 24 hours ahead.\n"
                + "Complaints escalated now: " + count);
    }

    private void addUser() throws HostelException {
        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        JTextField name = new JTextField();
        JComboBox<Role> role = new JComboBox<>(Role.values());
        JTextField room = new JTextField();
        JComboBox<Category> skill = new JComboBox<>(Category.values());
        if (ask("Add User", "Username", username, "Password", password, "Full name", name,
                "Role", role, "Room (students only)", room, "Skill (workers only)", skill)) {
            service.addUser(user, username.getText(), new String(password.getPassword()),
                    name.getText(), (Role) role.getSelectedItem(), room.getText(),
                    (Category) skill.getSelectedItem());
            JOptionPane.showMessageDialog(this, "User added.");
        }
    }

    private void logout() {
        dispose();
        new LoginFrame(service).setVisible(true);
    }

    // ---------------- Small helpers ----------------

    /** Shows a form. Arguments are labels and input boxes. Returns true if OK is pressed. */
    private boolean ask(String title, Object... fields) {
        return JOptionPane.showConfirmDialog(this, fields, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void showText(String title, String text) {
        JTextArea area = new JTextArea(text, 16, 55);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), title,
                JOptionPane.PLAIN_MESSAGE);
    }

    /** Yellow row = level 1, red row = level 2. */
    private class EscalationColors extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                       boolean focus, int row, int column) {
            Component cell = super.getTableCellRendererComponent(t, value, isSelected, focus,
                    row, column);
            if (!isSelected) {
                Complaint c = rows.get(row);
                int level = c.getStatus().isPending() ? c.getEscalationLevel() : 0;
                cell.setBackground(level == 2 ? new Color(255, 190, 190)
                        : level == 1 ? new Color(255, 236, 160) : Color.WHITE);
                cell.setForeground(Color.BLACK);
            }
            return cell;
        }
    }
}
