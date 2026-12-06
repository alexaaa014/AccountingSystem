import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

/**
 * Tab 7: ADJUSTING ENTRIES
 * Adjusting entries are made at the end of the period, after the trial balance, to bring
 * the accounts up to date. Examples:
 *   - Supplies used:       debit Office Supplies Expenses,   credit Office Supplies Inventory
 *   - Depreciation:        debit Depreciation expense,       credit Accumulated Depreciation
 *   - Rent/insurance used: debit Rent/Insurance Expenses,    credit Prepaid Rent/Insurance
 *   - Unpaid expense:      debit the expense account,        credit Accounts Payable
 *   - Interest earned:     debit Interests Receivable,       credit Interest Income
 *
 * The form on top is the same as New Transaction, but saves the entry as type ADJUSTING.
 * The table below lists every adjusting entry made so far.
 */
public class AdjustingEntriesPanel extends JPanel implements Refreshable {

    private final NewTransactionPanel form = new NewTransactionPanel("ADJUSTING", this::loadList);
    private final DefaultTableModel model = Util.readOnlyModel(
            "Date", "Entry #", "Description", "Account", "Debit", "Credit");

    public AdjustingEntriesPanel() {
        setLayout(new BorderLayout(8, 8));

        JLabel hint = new JLabel("<html>Adjusting entries bring the accounts up to date at the end of the period "
                + "(supplies used, depreciation, expired prepayments, unpaid expenses, interest earned).</html>");
        hint.setBorder(BorderFactory.createEmptyBorder(10, 14, 0, 14));

        JPanel top = new JPanel(new BorderLayout());
        top.add(hint, BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);

        JTable table = new JTable(model);
        Util.rightAlign(table, 4, 5);
        Util.widths(table, 90, 60, 220, 340, 100, 100);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder("Adjusting entries made so far"));

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        form.refresh();
        loadList();
    }

    /** List all adjusting entries. */
    private void loadList() {
        model.setRowCount(0);
        String sql = "SELECT e.entry_date, e.id, e.description, a.code || ' - ' || a.name, l.debit, l.credit "
                + "FROM journal_entries e "
                + "JOIN journal_lines l ON l.entry_id = e.id "
                + "JOIN accounts a ON a.code = l.account_code "
                + "WHERE e.entry_type = 'ADJUSTING' ORDER BY e.entry_date, e.id, l.id";
        try (Connection c = Database.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            while (rs.next()) {
                double d = rs.getDouble(5), cr = rs.getDouble(6);
                model.addRow(new Object[]{rs.getString(1), rs.getLong(2), rs.getString(3), rs.getString(4),
                        d == 0 ? "" : Util.money(d), cr == 0 ? "" : Util.money(cr)});
            }
        } catch (SQLException ex) {
            Util.error(this, "Could not load adjusting entries:\n" + ex.getMessage());
        }
    }
}
