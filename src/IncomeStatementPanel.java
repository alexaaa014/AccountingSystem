import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Tab 9: INCOME STATEMENT
 * - Read the period (from / to) and check the dates
 * - Load each account's totals for that period (regular + adjusting entries)
 * - Income accounts:  amount = credit - debit    -> total income
 * - Expense accounts: amount = debit - credit    -> total expenses
 * - Net income = total income - total expenses   (a negative result is a net loss)
 */
public class IncomeStatementPanel extends JPanel implements Refreshable {

    private final JTextField fromField = new JTextField(10);
    private final JTextField toField = new JTextField(10);
    private final DefaultTableModel model = Util.readOnlyModel("Section", "Account", "Amount");
    private final JLabel statusLabel = new JLabel(" ");

    public IncomeStatementPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("From (YYYY-MM-DD):"));
        LocalDate today = LocalDate.now();
        fromField.setText(LocalDate.of(today.getYear(), 1, 1).toString());
        top.add(fromField);
        top.add(new JLabel("To:"));
        toField.setText(today.toString());
        top.add(toField);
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
        LocalDate from = Util.parseDate(fromField.getText());
        LocalDate to = Util.parseDate(toField.getText());
        if (from == null || to == null || from.isAfter(to)) {
            statusLabel.setText(" ");
            Util.warn(this, "Invalid dates. Use YYYY-MM-DD and make sure the start is not after the end.");
            return;
        }

        List<Reports.Balance> list;
        try {
            list = Reports.load(from.toString(), to.toString(), true);
        } catch (SQLException ex) {
            statusLabel.setText("Report unavailable");
            statusLabel.setForeground(Color.RED);
            Util.error(this, "Income statement unavailable:\n" + ex.getMessage());
            return;
        }

        double totalIncome = 0, totalExpenses = 0;
        List<Object[]> incomeRows = new ArrayList<>();
        List<Object[]> expenseRows = new ArrayList<>();
        for (Reports.Balance b : list) {
            double net = Util.round2(b.net());
            if (net == 0) continue;
            String label = b.code() + " - " + b.name();
            if (b.type().equals("INCOME")) {
                totalIncome += -net;
                incomeRows.add(new Object[]{"Income", label, Util.money(-net)});
            } else if (b.type().equals("EXPENSE")) {
                totalExpenses += net;
                expenseRows.add(new Object[]{"Expenses", label, Util.money(net)});
            }
        }

        incomeRows.forEach(model::addRow);
        model.addRow(new Object[]{"", "TOTAL INCOME", Util.money(totalIncome)});
        expenseRows.forEach(model::addRow);
        model.addRow(new Object[]{"", "TOTAL EXPENSES", Util.money(totalExpenses)});

        double net = Util.round2(totalIncome - totalExpenses);
        model.addRow(new Object[]{"", net >= 0 ? "NET INCOME" : "NET LOSS", Util.money(net)});
        if (net >= 0) {
            statusLabel.setText("Net income for the period: " + Util.money(net));
            statusLabel.setForeground(new Color(0, 130, 0));
        } else {
            statusLabel.setText("Net loss for the period: " + Util.money(-net));
            statusLabel.setForeground(Color.RED);
        }
    }
}
