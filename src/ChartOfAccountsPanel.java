import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

/**
 * Tab 1: CHART OF ACCOUNTS (read-only)
 * The accounts are preset from the Philippine UACS, so users only look things up here.
 * - Load the chart of accounts from the database
 * - Optional search by code or title
 */
public class ChartOfAccountsPanel extends JPanel implements Refreshable {

    private final DefaultTableModel model =
            Util.readOnlyModel("Code", "Account title", "Type", "Normal balance");
    private final JTextField searchField = new JTextField(18);

    public ChartOfAccountsPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Search code or title:"));
        top.add(searchField);
        JButton search = new JButton("Search");
        search.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());
        top.add(search);

        add(top, BorderLayout.NORTH);
        JTable table = new JTable(model);
        Util.widths(table, 100, 480, 100, 120);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(new JLabel("Preset chart of accounts based on the Philippine UACS (COA Revised Chart of Accounts). "
                + "Accounts are not added or edited in the app."), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        String like = "%" + searchField.getText().trim() + "%";
        String sql = "SELECT code, name, type, normal FROM accounts "
                + "WHERE code LIKE ? OR name LIKE ? ORDER BY code";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString(1), rs.getString(2),
                            rs.getString(3), rs.getString(4)});
                }
            }
        } catch (SQLException ex) {
            Util.error(this, "Could not load the chart of accounts:\n" + ex.getMessage());
        }
    }
}
