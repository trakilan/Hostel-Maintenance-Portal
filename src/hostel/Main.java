package hostel;

import hostel.data.DataStore;
import hostel.service.HostelService;
import hostel.ui.LoginFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.File;

/** Starting point of the application. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                // If Nimbus is not available, Java's default look is used.
            }
            try {
                DataStore store = DataStore.load(new File("data/hostel.dat"));
                HostelService service = new HostelService(store);
                service.checkEscalations();
                new LoginFrame(service).setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Could not start: " + e.getMessage());
            }
        });
    }
}
