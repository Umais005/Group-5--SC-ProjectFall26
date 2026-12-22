import javax.swing.SwingUtilities;
import model.Support.Session;
import view.WelcomeView;

// ============================================================================
// ENTRY POINT
// ============================================================================
/*
 * FLOW OF THE PROGRAM (MVC):  Main -> view/WelcomeView -> controller/WelcomeController -> controller/Navigator -> next View
 *   View        (view/*View.java)             builds the Swing screen, reads inputs, calls its Controller   (// DEFINED IN: comments show where)
 *   Controller  (controller/*Controller.java) validates inputs, calls its Model, returns Result to the View
 *   Model       (model/*Model.java)           screen-specific data access, calls model/EcoDriveFacade -> model/DBFacade (JDBC queries)
 *   Domain classes (model/User, Group, Event, ...) hold the data fields and business rules. The model package has no Swing imports.
 * Every method in controller/ and model/ has a "// CALLED FROM:" comment above it; every call has a "// DEFINED IN:" comment.
 * Main is in the root folder (default package) because it is the only class that is not imported by any other class.
 */
public class Main {
    public static void main(String[] args) {
        // DATABASE CONNECTION CODE: connect to MySQL and load the data before the first
        // screen opens
        try {
            Session.connect();
        } catch (RuntimeException ex) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    "Cannot connect to the database 'ecodrive'.\n" + ex.getMessage()
                            + "\n\nStart MySQL in XAMPP, import ecodrive.sql and put the MySQL JDBC driver (mysql-connector-j .jar) on the classpath.",
                    "Database Error", javax.swing.JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        SwingUtilities.invokeLater(() -> new WelcomeView().setVisible(true));
    }
}
