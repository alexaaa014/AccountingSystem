import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Tab 5: GENERAL LEDGER
 * - User picks an account
 * - Load that account's lines by date
 * - Calculate running balance
 * - Activity?  yes -> show lines and ending balance
 *              no  -> "No entries for this account"
 */
public class GeneralLedgerPanel extends JPanel implements Refreshable {

    private final JComboBox<Util.AccountItem> accountBox = new JComboBox<>();
    private final DefaultTableModel model = Util.readOnlyModel(
            "Date", "Entry #", "Type", "Description", "Debit", "Credit", "Running balance");
    private final JLabel statusLabel = new JLabel(" ");
    private boolean loadingAccounts = false;

    public GeneralLedgerPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        accountBox.setMaximumRowCount(15);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Account:"));
        top.add(accountBox);
        JButton show = new JButton("Show ledger");
        show.addActionListener(e -> loadLedger());
        top.add(show);
        accountBox.addActionListener(e -> {
            if (!loadingAccounts) loadLedger();
        });

        JTable table = new JTable(model);
        Util.rightAlign(table, 4, 5, 6);
        Util.widths(table, 90, 60, 90, 330, 110, 110, 130);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    /** Fill the account picker, then show the selected account. */
    @Override
    public void refresh() {
        loadingAccounts = true;
        Object previous = accountBox.getSelectedItem();
        accountBox.removeAllItems();
        try (Connection c = Database.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT code, name, type, normal FROM accounts ORDER BY code")) {
            while (rs.next()) {
                accountBox.addItem(new Util.AccountItem(rs.getString(1), rs.getString(2),
                        rs.getString(3), rs.getString(4)));
            }
        } catch (SQLException ex) {
            Util.error(this, "Could not load accounts:\n" + ex.getMessage());
        }
        if (previous != null) accountBox.setSelectedItem(previous);
        loadingAccounts = false;
        loadLedger();
    }

    /** Load that account's lines by date and calculate the running balance. */
    private void loadLedger() {
        model.setRowCount(0);
        Util.AccountItem account = (Util.AccountItem) accountBox.getSelectedItem();
        if (account == null) {
            statusLabel.setText("No accounts yet.");
            statusLabel.setForeground(Color.GRAY);
            return;
        }

        // The balance grows on the account's normal side (debit or credit).
        boolean debitNormal = account.normal().equals("DEBIT");

        String sql = "SELECT e.entry_date, e.id, e.entry_type, e.description, l.debit, l.credit "
                + "FROM journal_lines l JOIN journal_entries e ON e.id = l.entry_id "
                + "WHERE l.account_code = ? ORDER BY e.entry_date, e.id, l.id";

        List<Object[]> rows = new ArrayList<>();
        double balance = 0;
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, account.code());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double d = rs.getDouble(5), cr = rs.getDouble(6);
                    balance += debitNormal ? (d - cr) : (cr - d); // running balance
                    rows.add(new Object[]{rs.getString(1), rs.getLong(2), rs.getString(3), rs.getString(4),
                            d == 0 ? "" : Util.money(d), cr == 0 ? "" : Util.money(cr), Util.money(balance)});
                }
            }
        } catch (SQLException ex) {
            Util.error(this, "Could not load the ledger:\n" + ex.getMessage());
            return;
        }

        // Activity?
        if (rows.isEmpty()) {
            statusLabel.setText("No entries for this account");
            statusLabel.setForeground(Color.GRAY);
        } else {
            rows.forEach(model::addRow);
            statusLabel.setText("Ending balance: " + Util.money(balance));
            statusLabel.setForeground(Color.BLACK);
        }
    }
}
