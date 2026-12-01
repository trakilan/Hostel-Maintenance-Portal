package hostel.ui;

import hostel.model.User;
import hostel.service.HostelException;
import hostel.service.HostelService;

import javax.swing.*;
import java.awt.*;

/** Login window. */
public class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    public LoginFrame(HostelService service) {
        super("Hostel Maintenance Portal - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JTextField username = new JTextField(15);
        JPasswordField password = new JPasswordField(15);
        JButton login = new JButton("Login");

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Hostel Maintenance & Auto-Escalation Portal");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        panel.add(title, g);

        g.gridwidth = 1;
        g.gridy = 1; panel.add(new JLabel("Username"), g);
        g.gridx = 1; panel.add(username, g);
        g.gridx = 0; g.gridy = 2; panel.add(new JLabel("Password"), g);
        g.gridx = 1; panel.add(password, g);
        g.gridy = 3; panel.add(login, g);

        login.addActionListener(e -> {
            try {
                User user = service.login(username.getText(), new String(password.getPassword()));
                service.checkEscalations();
                new DashboardFrame(service, user).setVisible(true);
                dispose();
            } catch (HostelException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Login failed",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        getRootPane().setDefaultButton(login);   // Enter key logs in

        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);
    }
}
