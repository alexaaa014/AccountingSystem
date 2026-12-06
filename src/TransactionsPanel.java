import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.time.LocalDate;

/**
 * Tab 3: TRANSACTIONS
 * - Read filters (dates, account keyword)
 * - Dates valid, start not after end?
 *      no  -> clear table, show warning
 *      yes -> query database, newest first
 * - Query ok?  no -> error dialog
 *              yes -> show rows, count, total
 * - Export CSV?  yes -> write results to CSV file
 */
public class TransactionsPanel extends JPanel implements Refreshable {

    private final JTextField fromField = new JTextField(10);
    private final JTextField toField = new JTextField(10);
    private final JTextField keywordField = new JTextField(14);
    private final DefaultTableModel model = Util.readOnlyModel(
            "Entry #", "Date", "Type", "Description", "Account", "Debit", "Credit");
    private final JLabel summary = new JLabel(" ");

    public TransactionsPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(new JLabel("From (YYYY-MM-DD):"));
        filters.add(fromField);
        filters.add(new JLabel("To:"));
        filters.add(toField);
        filters.add(new JLabel("Account keyword:"));
        filters.add(keywordField);
        JButton search = new JButton("Search");
        search.addActionListener(e -> refresh());
        filters.add(search);
        JButton export = new JButton("Export CSV");
        export.addActionListener(e -> exportCsv());
        filters.add(export);

        JTable table = new JTable(model);
        Util.rightAlign(table, 5, 6);
        Util.widths(table, 60, 90, 90, 220, 320, 100, 100);
        add(filters, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        // Read filters
        String fromText = fromField.getText().trim();
        String toText = toField.getText().trim();
        LocalDate from = fromText.isEmpty() ? LocalDate.of(1900, 1, 1) : Util.parseDate(fromText);
        LocalDate to = toText.isEmpty() ? LocalDate.of(9999, 12, 31) : Util.parseDate(toText);
        String keyword = "%" + keywordField.getText().trim() + "%";

        // Dates valid, start not after end?
        if (from == null || to == null || from.isAfter(to)) {
            model.setRowCount(0);
            summary.setText(" ");
            Util.warn(this, "Invalid dates. Use YYYY-MM-DD and make sure the start is not after the end.");
            return;
        }

        // Query database, newest first
        String sql = "SELECT e.id, e.entry_date, e.entry_type, e.description, "
                + "a.code || ' - ' || a.name, l.debit, l.credit "
                + "FROM journal_lines l "
                + "JOIN journal_entries e ON e.id = l.entry_id "
                + "JOIN accounts a ON a.code = l.account_code "
                + "WHERE e.entry_date BETWEEN ? AND ? AND (a.code LIKE ? OR a.name LIKE ?) "
                + "ORDER BY e.entry_date DESC, e.id DESC, l.id";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            ps.setString(3, keyword);
            ps.setString(4, keyword);

            model.setRowCount(0);
            int count = 0;
            double totalDebit = 0, totalCredit = 0;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double d = rs.getDouble(6), cr = rs.getDouble(7);
                    model.addRow(new Object[]{rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5),
                            d == 0 ? "" : Util.money(d), cr == 0 ? "" : Util.money(cr)});
                    totalDebit += d;
                    totalCredit += cr;
                    count++;
                }
            }
            // Show rows, count, total
            summary.setText("Rows: " + count + "   |   Total debit: " + Util.money(totalDebit)
                    + "   |   Total credit: " + Util.money(totalCredit));
        } catch (SQLException ex) {
            Util.error(this, "Query failed:\n" + ex.getMessage()); // error dialog
        }
    }

    /** Write results to CSV file. */
    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("transactions.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        try (PrintWriter out = new PrintWriter(chooser.getSelectedFile(), "UTF-8")) {
            for (int c = 0; c < model.getColumnCount(); c++) {
                out.print(csv(model.getColumnName(c)) + (c < model.getColumnCount() - 1 ? "," : "\n"));
            }
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    out.print(csv(String.valueOf(model.getValueAt(r, c)))
                            + (c < model.getColumnCount() - 1 ? "," : "\n"));
                }
            }
            Util.info(this, "Saved to " + chooser.getSelectedFile().getName());
        } catch (IOException ex) {
            Util.error(this, "Could not write the file:\n" + ex.getMessage());
        }
    }

    private String csv(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
