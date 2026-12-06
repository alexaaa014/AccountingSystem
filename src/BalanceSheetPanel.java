import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Tab 10: BALANCE SHEET
 * - Load account totals up to the report date (regular + adjusting entries)
 * - Query ok?  no -> report unavailable, error dialog
 * - yes -> for each account: net = debit - credit
 * - Asset = liabilities + equity?
 *      asset     -> add to total assets
 *      liability -> add to liabilities
 *      equity    -> add to equity
 * - Balance asset, liability and equity -> show balanced (or not balanced)
 *
 * Income and expense accounts are rolled into equity as "current net income / (loss)",
 * so the sheet still balances before the books are closed.
 */
public class BalanceSheetPanel extends JPanel implements Refreshable {

    private final JTextField dateField = new JTextField(10);
    private final DefaultTableModel model = Util.readOnlyModel("Section", "Account", "Amount");
    private final JLabel statusLabel = new JLabel(" ");

    public BalanceSheetPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Report date (YYYY-MM-DD):"));
        dateField.setText(LocalDate.now().toString());
        top.add(dateField);
        JButton go = new JButton("Generate");
        go.addActionListener(e -> refresh());
        top.add(go);

        JTable table = new JTable(model);
        Util.rightAlign(table, 2);
        Util.widths(table, 100, 480, 150);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        LocalDate reportDate = Util.parseDate(dateField.getText());
        if (reportDate == null) {
            statusLabel.setText(" ");
            Util.warn(this, "Please enter a valid report date (YYYY-MM-DD).");
            return;
        }

        // Load account totals up to report date
        List<Reports.Balance> list;
        try {
            list = Reports.load("0000-01-01", reportDate.toString(), true);
        } catch (SQLException ex) {
            // Query not ok -> report unavailable, error dialog
            statusLabel.setText("Report unavailable");
            statusLabel.setForeground(Color.RED);
            Util.error(this, "Balance sheet unavailable:\n" + ex.getMessage());
            return;
        }

        double totalAssets = 0, totalLiabilities = 0, totalEquity = 0, earnings = 0;
        List<Object[]> assetRows = new ArrayList<>();
        List<Object[]> liabilityRows = new ArrayList<>();
        List<Object[]> equityRows = new ArrayList<>();

        for (Reports.Balance b : list) {
            double net = Util.round2(b.net());                  // net = debit - credit
            if (net == 0) continue;
            String label = b.code() + " - " + b.name();
            switch (b.type()) {
                case "ASSET" -> {                               // add to total assets
                    totalAssets += net;
                    assetRows.add(new Object[]{"Assets", label, Util.money(net)});
                }
                case "LIABILITY" -> {                           // add to liabilities
                    totalLiabilities += -net;
                    liabilityRows.add(new Object[]{"Liabilities", label, Util.money(-net)});
                }
                case "EQUITY" -> {                              // add to equity
                    totalEquity += -net;
                    equityRows.add(new Object[]{"Equity", label, Util.money(-net)});
                }
                default -> earnings += -net;                    // income (+) and expenses (-)
            }
        }

        earnings = Util.round2(earnings);
        if (earnings != 0) {
            totalEquity += earnings;
            equityRows.add(new Object[]{"Equity", "Current net income / (loss)", Util.money(earnings)});
        }

        assetRows.forEach(model::addRow);
        model.addRow(new Object[]{"", "TOTAL ASSETS", Util.money(totalAssets)});
        liabilityRows.forEach(model::addRow);
        model.addRow(new Object[]{"", "TOTAL LIABILITIES", Util.money(totalLiabilities)});
        equityRows.forEach(model::addRow);
        model.addRow(new Object[]{"", "TOTAL EQUITY", Util.money(totalEquity)});

        // Balance asset, liability and equity
        double liabPlusEquity = totalLiabilities + totalEquity;
        if (Math.abs(totalAssets - liabPlusEquity) < 0.005) {
            statusLabel.setText("Balanced: assets " + Util.money(totalAssets)
                    + " = liabilities + equity " + Util.money(liabPlusEquity));
            statusLabel.setForeground(new Color(0, 130, 0));
        } else {
            statusLabel.setText("NOT balanced: assets " + Util.money(totalAssets)
                    + " vs liabilities + equity " + Util.money(liabPlusEquity));
            statusLabel.setForeground(Color.RED);
        }
    }
}
