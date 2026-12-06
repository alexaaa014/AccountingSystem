import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class NewTransactionPanel extends JPanel implements Refreshable {

    private final JTextField dateField = new JTextField(10);
    private final JTextField descField = new JTextField(25);
    private final JComboBox<Util.AccountItem> debitBox = new JComboBox<>();
    private final JComboBox<Util.AccountItem> creditBox = new JComboBox<>();
    private final JTextField amountField = new JTextField(10);
    private final JButton postBtn = new JButton();
    private final JLabel statusLabel = new JLabel(" ");
    private final String entryType;
    private final Runnable afterPosted;

    public NewTransactionPanel(String entryType, Runnable afterPosted) {
        this.entryType = entryType;
        this.afterPosted = afterPosted;
        boolean adjusting = entryType.equals("ADJUSTING");
        postBtn.setText(adjusting ? "Post Adjusting Entry" : "Post Transaction");
        debitBox.setMaximumRowCount(15);
        creditBox.setMaximumRowCount(15);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.anchor = GridBagConstraints.WEST;
        addRow(form, g, 0, "Date (YYYY-MM-DD):", dateField);
        addRow(form, g, 1, "Description:", descField);
        addRow(form, g, 2, "Debit account:", debitBox);
        addRow(form, g, 3, "Credit account:", creditBox);
        addRow(form, g, 4, "Amount:", amountField);
        g.gridx = 1; g.gridy = 5;
        form.add(postBtn, g);
        postBtn.addActionListener(e -> post());
        add(form, BorderLayout.NORTH);
        add(statusLabel, BorderLayout.SOUTH);
    }

    private void addRow(JPanel p, GridBagConstraints g, int row, String label, JComponent field) {
        g.gridx = 0; g.gridy = row;
        p.add(new JLabel(label), g);
        g.gridx = 1;
        p.add(field, g);
    }

    @Override
    public void refresh() {
        List<Util.AccountItem> items = new ArrayList<>();
        try (Connection c = Database.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                     "SELECT code, name, type, normal FROM accounts WHERE active = 1 ORDER BY code")) {
            while (rs.next()) {
                items.add(new Util.AccountItem(rs.getString(1), rs.getString(2),
                        rs.getString(3), rs.getString(4)));
            }
        } catch (SQLException ex) {
            Util.error(this, "Could not load accounts:\n" + ex.getMessage());
            return;
        }
        debitBox.removeAllItems();
        creditBox.removeAllItems();
        for (Util.AccountItem a : items) {
            debitBox.addItem(a);
            creditBox.addItem(a);
        }
        if (creditBox.getItemCount() > 1) creditBox.setSelectedIndex(1);
        if (dateField.getText().isBlank()) dateField.setText(LocalDate.now().toString());
        boolean enough = items.size() >= 2;
        postBtn.setEnabled(enough);
        if (!enough) {
            statusLabel.setText("Post disabled: the chart of accounts needs at least 2 active accounts.");
            statusLabel.setForeground(Color.RED);
        }
    }

    private void post() {
        Util.AccountItem debit = (Util.AccountItem) debitBox.getSelectedItem();
        Util.AccountItem credit = (Util.AccountItem) creditBox.getSelectedItem();
        LocalDate date = Util.parseDate(dateField.getText());
        String desc = descField.getText().trim();
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim().replace(",", ""));
        } catch (NumberFormatException e) {
            amount = 0;
        }
        amount = Util.round2(amount);
        if (debit == null || credit == null || debit.code().equals(credit.code())) {
            Util.warn(this, "Debit and credit accounts must be different.");
            return;
        }
        if (date == null) {
            Util.warn(this, "Please enter a valid date (YYYY-MM-DD).");
            return;
        }
        if (amount <= 0) {
            Util.warn(this, "Amount must be greater than zero.");
            return;
        }
        if (desc.isEmpty()) {
            Util.warn(this, "Please enter a description.");
            return;
        }

        boolean ok = Util.confirm(this,
                "Post this " + (entryType.equals("ADJUSTING") ? "adjusting entry" : "transaction") + "?\n\n"
                        + "Date: " + date + "\n" + desc
                        + "\nDebit:  " + debit + "\nCredit: " + credit
                        + "\nAmount: " + Util.money(amount),
                "Please confirm");
        if (!ok) return;

        try {
            Database.postEntry(date.toString(), desc, entryType, debit.code(), credit.code(), amount);
        } catch (SQLException ex) {
            Util.error(this, "Posting failed and was rolled back:\n" + ex.getMessage());
            return;
        }
        descField.setText("");
        amountField.setText("");
        statusLabel.setText(entryType.equals("ADJUSTING") ? "Adjusting entry posted" : "Transaction posted");
        statusLabel.setForeground(new Color(0, 130, 0));
        afterPosted.run();
    }
}
