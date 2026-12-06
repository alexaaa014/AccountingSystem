import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Tab 6: TRIAL BALANCE        (adjusted = false -> regular transactions only)
 * Tab 8: ADJUSTED TRIAL BALANCE (adjusted = true  -> regular + adjusting entries)
 *
 * - Read the "as of" date, check it is valid
 * - Load each account's total debits and credits up to that date
 * - Show each account's balance on its debit or credit side
 * - Total debits equal total credits?  yes -> balanced (green) / no -> out of balance (red)
 */
public class TrialBalancePanel extends JPanel implements Refreshable {

    private final boolean adjusted;
    private final JTextField dateField = new JTextField(10);
    private final DefaultTableModel model = Util.readOnlyModel("Code", "Account", "Debit", "Credit");
    private final JLabel statusLabel = new JLabel(" ");

    public TrialBalancePanel(boolean adjusted) {
        this.adjusted = adjusted;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel(adjusted ? "ADJUSTED trial balance (includes adjusting entries).  "
                                    : "Trial balance (before adjustments).  "));
        top.add(new JLabel("As of (YYYY-MM-DD):"));
        dateField.setText(LocalDate.now().toString());
        top.add(dateField);
        JButton go = new JButton("Generate");
        go.addActionListener(e -> refresh());
        top.add(go);

        JTable table = new JTable(model);
        Util.rightAlign(table, 2, 3);
        Util.widths(table, 100, 460, 130, 130);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        LocalDate asOf = Util.parseDate(dateField.getText());
        if (asOf == null) {
            statusLabel.setText(" ");
            Util.warn(this, "Please enter a valid date (YYYY-MM-DD).");
            return;
        }

        List<Reports.Balance> list;
        try {
            list = Reports.load("0000-01-01", asOf.toString(), adjusted);
        } catch (SQLException ex) {
            statusLabel.setText("Report unavailable");
            statusLabel.setForeground(Color.RED);
            Util.error(this, "Trial balance unavailable:\n" + ex.getMessage());
            return;
        }

        double totalDebit = 0, totalCredit = 0;
        int rows = 0;
        for (Reports.Balance b : list) {
            double net = Util.round2(b.net());
            if (net == 0) continue;                       // skip accounts with a zero balance
            if (net > 0) {                                // debit balance
                model.addRow(new Object[]{b.code(), b.name(), Util.money(net), ""});
                totalDebit += net;
            } else {                                      // credit balance
                model.addRow(new Object[]{b.code(), b.name(), "", Util.money(-net)});
                totalCredit += -net;
            }
            rows++;
        }

        if (rows == 0) {
            statusLabel.setText("No entries up to this date");
            statusLabel.setForeground(Color.GRAY);
            return;
        }

        model.addRow(new Object[]{"", "TOTAL", Util.money(totalDebit), Util.money(totalCredit)});
        if (Math.abs(totalDebit - totalCredit) < 0.005) {
            statusLabel.setText("Balanced: total debits " + Util.money(totalDebit)
                    + " = total credits " + Util.money(totalCredit));
            statusLabel.setForeground(new Color(0, 130, 0));
        } else {
            statusLabel.setText("OUT OF BALANCE: debits " + Util.money(totalDebit)
                    + " vs credits " + Util.money(totalCredit));
            statusLabel.setForeground(Color.RED);
        }
    }
}
