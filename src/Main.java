import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Entry point of the Accounting System.
 * Run this file to start the app.
 */
public class Main {

    public static void main(String[] args) {
        // Create the database tables and load the UACS chart of accounts (first run only)
        try {
            Database.init();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Cannot open the database:\n" + e.getMessage()
                            + "\n\nMake sure the sqlite-jdbc jar is on the classpath.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Open the main window (the tabs load their stages)
        SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
    }
}
