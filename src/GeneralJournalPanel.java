import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

/**
 * Tab 4: GENERAL JOURNAL
 * - Read date and keyword filters
 * - Filter valid?  no -> clear table, show warning
 * - Query entries with debit and credit lines
 * - Any rows?  no -> "No matching entries"
 * - yes -> add up all the debits and credits
 * - Debit equal credit?  yes -> grey "books are equal"
 *                        no  -> red warning: out of balance
 */
public class GeneralJournalPanel extends JPanel implements Refreshable {

    private final JTextField fromField = new JTextField(10);
    private final JTextField toField = new JTextField(10);
    private final JTextField keywordField = new JTextField(14);
    private final DefaultTableModel model = Util.readOnlyModel(
            "Date", "Entry #", "Type", "Description", "Account", "Debit", "Credit");
    private final JLabel statusLabel = new JLabel(" ");

    public GeneralJournalPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(new JLabel("From (YYYY-MM-DD):"));
        filters.add(fromField);
        filters.add(new JLabel("To:"));
        filters.add(toField);
        filters.add(new JLabel("Keyword:"));
        filters.add(keywordField);
        JButton search = new JButton("Search");
        search.addActionListener(e -> refresh());
        filters.add(search);

        JTable table = new JTable(model);
        Util.rightAlign(table, 5, 6);
        Util.widths(table, 90, 60, 90, 220, 320, 100, 100);
        add(filters, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        // Read date and keyword filters
        String fromText = fromField.getText().trim();
        String toText = toField.getText().trim();
        LocalDate from = fromText.isEmpty() ? LocalDate.of(1900, 1, 1) : Util.parseDate(fromText);
        LocalDate to = toText.isEmpty() ? LocalDate.of(9999, 12, 31) : Util.parseDate(toText);
        String keyword = "%" + keywordField.getText().trim() + "%";

        // Filter valid?
        if (from == null || to == null || from.isAfter(to)) {
            model.setRowCount(0);
            statusLabel.setText(" ");
            Util.warn(this, "Invalid filter. Use YYYY-MM-DD and make sure the start is not after the end.");
            return;
        }

        // Query entries with debit and credit lines (whole entries, so they stay balanced)
        String sql = "SELECT e.entry_date, e.id, e.entry_type, e.description, "
                + "a.code || ' - ' || a.name, l.debit, l.credit "
                + "FROM journal_entries e "
                + "JOIN journal_lines l ON l.entry_id = e.id "
                + "JOIN accounts a ON a.code = l.account_code "
                + "WHERE e.entry_date BETWEEN ? AND ? "
                + "AND (e.description LIKE ? OR EXISTS ("
                + "   SELECT 1 FROM journal_lines l2 JOIN accounts a2 ON a2.code = l2.account_code "
                + "   WHERE l2.entry_id = e.id AND (a2.code LIKE ? OR a2.name LIKE ?))) "
                + "ORDER BY e.entry_date, e.id, l.id";

        model.setRowCount(0);
        double totalDebit = 0, totalCredit = 0;
        int rows = 0;
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            ps.setString(3, keyword);
            ps.setString(4, keyword);
            ps.setString(5, keyword);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double d = rs.getDouble(6), cr = rs.getDouble(7);
                    model.addRow(new Object[]{rs.getString(1), rs.getLong(2), rs.getString(3),
                            rs.getString(4), rs.getString(5),
                            d == 0 ? "" : Util.money(d), cr == 0 ? "" : Util.money(cr)});
                    totalDebit += d;
                    totalCredit += cr;
                    rows++;
                }
            }
        } catch (SQLException ex) {
            Util.error(this, "Query failed:\n" + ex.getMessage());
            return;
        }

        // Any rows?
        if (rows == 0) {
            statusLabel.setText("No matching entries");
            statusLabel.setForeground(Color.GRAY);
            return;
        }

        // Add up all the debits and credits; are they equal?
        String totals = "Total debit: " + Util.money(totalDebit) + "   |   Total credit: " + Util.money(totalCredit);
        if (Math.abs(totalDebit - totalCredit) < 0.005) {
            statusLabel.setText(totals + "   |   Books are equal");
            statusLabel.setForeground(Color.GRAY);
        } else {
            statusLabel.setText(totals + "   |   WARNING: out of balance by "
                    + Util.money(Math.abs(totalDebit - totalCredit)));
            statusLabel.setForeground(Color.RED);
        }
    }
}
