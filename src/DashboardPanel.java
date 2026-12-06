import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * DASHBOARD: a quick overview of the whole system. It only READS the data
 * (it never saves anything) and uses the same rules as the reports:
 *  - Total assets / liabilities / equity .... same as the Balance Sheet (up to today,
 *                                             regular + adjusting entries; income and
 *                                             expenses are rolled into equity)
 *  - Net income .............................. same as the Income Statement (Jan 1 to today)
 *  - Books status ............................ total debits vs total credits (like the Trial Balance)
 *  - Income vs Expenses chart ................ the Income Statement rules, month by month (last 6 months)
 *  - Recent transactions ..................... the 5 newest journal entries
 *  - Quick actions ........................... jump to another tab
 */
public class DashboardPanel extends JPanel implements Refreshable {

    private static final Color GREEN = new Color(46, 150, 110);
    private static final Color RED = new Color(212, 70, 98);

    private final StatCard assetsCard = new StatCard("assets", "Total Assets", Theme.DEEP_PINK);
    private final StatCard liabilitiesCard = new StatCard("trial", "Total Liabilities", new Color(222, 140, 60));
    private final StatCard equityCard = new StatCard("equity", "Total Equity", new Color(150, 100, 190));
    private final StatCard incomeCard = new StatCard("income", "Net Income", GREEN);
    private final Chip statusChip = new Chip();
    private final BarChart chart = new BarChart();
    private final DefaultTableModel recentModel =
            Util.readOnlyModel("Date", "Description", "Debit", "Credit", "Amount");
    private final Consumer<String> goTo;

    /** Everything the dashboard shows, loaded in one go. */
    record Data(double assets, double liabilities, double equity, double netIncome,
                boolean balanced, double difference,
                String[] months, double[] income, double[] expenses, List<Object[]> recent) {}

    /** @param goTo called with a tab key ("newTransaction", "ledger" ...) when a shortcut is clicked */
    public DashboardPanel(Consumer<String> goTo) {
        this.goTo = goTo;
        setLayout(new BorderLayout());

        ScrollContent content = new ScrollContent();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(4, 4, 8, 4));

        // ---- welcome banner (+ books status on the right) ----
        Theme.Card banner = new Theme.Card(new Color(255, 240, 247), 16, 4);
        JLabel hello = new JLabel("Welcome to Accounting System!");
        hello.setFont(Theme.font(Font.BOLD, 18));
        hello.setForeground(Theme.TITLE);
        JLabel tag = new JLabel("Manage. Record. Balance.");
        tag.setFont(Theme.font(Font.ITALIC, 13));
        tag.setForeground(Theme.MUTED);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(hello);
        words.add(tag);
        JPanel chipBox = new JPanel(new GridBagLayout());
        chipBox.setOpaque(false);
        chipBox.add(statusChip);
        banner.add(words, BorderLayout.CENTER);
        banner.add(chipBox, BorderLayout.EAST);
        content.add(fixed(banner, 62));
        content.add(Box.createVerticalStrut(6));

        // ---- four number cards ----
        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 0));
        stats.setOpaque(false);
        stats.add(assetsCard);
        stats.add(liabilitiesCard);
        stats.add(equityCard);
        stats.add(incomeCard);
        content.add(fixed(stats, 90));
        content.add(Box.createVerticalStrut(6));

        // ---- chart + recent transactions ----
        Theme.Card chartCard = new Theme.Card(Color.WHITE, 16, 6);
        chartCard.add(cardHeader("adjusted", "Income vs Expenses", null), BorderLayout.NORTH);
        chartCard.add(chart, BorderLayout.CENTER);

        JTable table = new JTable(recentModel);
        table.putClientProperty("compact", Boolean.TRUE);       // smaller text/padding so the dates fit
        Util.rightAlign(table, 4);
        Util.widths(table, 92, 100, 100, 100, 76);
        Theme.Card recentCard = new Theme.Card(Color.WHITE, 16, 6);
        recentCard.add(cardHeader("transactions", "Recent Transactions", linkButton("View All  \u2192", "transactions")),
                BorderLayout.NORTH);
        JScrollPane recentScroll = new JScrollPane(table);
        recentScroll.setPreferredSize(new Dimension(100, 100));
        recentCard.add(recentScroll, BorderLayout.CENTER);

        JPanel middle = new JPanel(new GridBagLayout());          // chart 42% | recent transactions 58%
        middle.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.gridx = 0; gc.weightx = 0.42; gc.insets = new Insets(0, 0, 0, 5);
        middle.add(chartCard, gc);
        gc.gridx = 1; gc.weightx = 0.58; gc.insets = new Insets(0, 5, 0, 0);
        middle.add(recentCard, gc);
        content.add(fixed(middle, 226));
        content.add(Box.createVerticalStrut(6));

        // ---- quick actions ----
        JLabel quick = new JLabel("Quick Actions");
        quick.setFont(Theme.font(Font.BOLD, 15));
        quick.setForeground(Theme.TITLE);
        quick.setBorder(new EmptyBorder(0, 6, 4, 0));
        JPanel quickRow = new JPanel(new BorderLayout());
        quickRow.setOpaque(false);
        quickRow.add(quick, BorderLayout.CENTER);
        content.add(fixed(quickRow, 24));

        JPanel tiles = new JPanel(new GridLayout(1, 6, 10, 0));
        tiles.setOpaque(false);
        tiles.add(new Tile("newEntry", "Add<br>Transaction", "newTransaction"));
        tiles.add(new Tile("transactions", "View<br>Transactions", "transactions"));
        tiles.add(new Tile("journal", "Open<br>Journal", "journal"));
        tiles.add(new Tile("ledger", "Open<br>Ledger", "ledger"));
        tiles.add(new Tile("trial", "Trial<br>Balance", "trialBalance"));
        tiles.add(new Tile("balance", "Balance<br>Sheet", "balanceSheet"));
        content.add(fixed(tiles, 80));

        JScrollPane scroll = new JScrollPane(content, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            show(load());
        } catch (SQLException ex) {
            Util.error(this, "Could not load the dashboard:\n" + ex.getMessage());
        }
    }

    // =====================================================================================
    //  Load the numbers (same rules as the reports)
    // =====================================================================================

    Data load() throws SQLException {
        LocalDate today = LocalDate.now();

        // Balance sheet rules: net = debit - credit; income and expenses roll into equity
        double assets = 0, liabilities = 0, equity = 0, earnings = 0, totalDebit = 0, totalCredit = 0;
        for (Reports.Balance b : Reports.load("0000-01-01", today.toString(), true)) {
            double net = Util.round2(b.net());
            totalDebit += b.debit();
            totalCredit += b.credit();
            switch (b.type()) {
                case "ASSET" -> assets += net;
                case "LIABILITY" -> liabilities += -net;
                case "EQUITY" -> equity += -net;
                default -> earnings += -net;
            }
        }
        equity += Util.round2(earnings);

        // Income statement rules, for this year
        double[] year = incomeAndExpenses(LocalDate.of(today.getYear(), 1, 1), today);
        double netIncome = Util.round2(year[0] - year[1]);

        // Month by month (last 6 months)
        String[] months = new String[6];
        double[] income = new double[6], expenses = new double[6];
        YearMonth now = YearMonth.from(today);
        for (int i = 0; i < 6; i++) {
            YearMonth ym = now.minusMonths(5 - i);
            months[i] = ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            double[] m = incomeAndExpenses(ym.atDay(1), ym.atEndOfMonth());
            income[i] = m[0];
            expenses[i] = m[1];
        }

        // The 5 newest entries: each entry has one debit line and one credit line
        String sql = "SELECT e.entry_date, e.description, da.name, ca.name, dl.debit "
                + "FROM journal_entries e "
                + "JOIN journal_lines dl ON dl.entry_id = e.id AND dl.debit > 0 "
                + "JOIN journal_lines cl ON cl.entry_id = e.id AND cl.credit > 0 "
                + "JOIN accounts da ON da.code = dl.account_code "
                + "JOIN accounts ca ON ca.code = cl.account_code "
                + "ORDER BY e.entry_date DESC, e.id DESC LIMIT 5";
        List<Object[]> recent = new ArrayList<>();
        try (Connection c = Database.connect(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            while (rs.next()) {
                recent.add(new Object[]{rs.getString(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), Util.money(rs.getDouble(5))});
            }
        }

        double diff = Util.round2(totalDebit - totalCredit);
        return new Data(assets, liabilities, equity, netIncome, Math.abs(diff) < 0.005, Math.abs(diff),
                months, income, expenses, recent);
    }

    /** {total income, total expenses} between two dates (Income Statement rules). */
    private static double[] incomeAndExpenses(LocalDate from, LocalDate to) throws SQLException {
        double income = 0, expenses = 0;
        for (Reports.Balance b : Reports.load(from.toString(), to.toString(), true)) {
            double net = Util.round2(b.net());
            if (b.type().equals("INCOME")) income += -net;
            else if (b.type().equals("EXPENSE")) expenses += net;
        }
        return new double[]{income, expenses};
    }

    // =====================================================================================
    //  Show the numbers
    // =====================================================================================

    void show(Data d) {
        assetsCard.set(peso(d.assets()), Theme.TITLE, "As of today");
        liabilitiesCard.set(peso(d.liabilities()), Theme.TITLE, "As of today");
        equityCard.set(peso(d.equity()), Theme.TITLE, "Incl. net income");
        boolean profit = d.netIncome() >= 0;
        incomeCard.setTitle(profit ? "Net Income" : "Net Loss");
        incomeCard.set(peso(d.netIncome()), profit ? GREEN : RED, "Year to date");

        if (d.balanced()) {
            statusChip.set("check", "Books are balanced", new Color(226, 246, 236), new Color(30, 120, 80));
        } else {
            statusChip.set("alert", "Out of balance by " + Util.money(d.difference()),
                    new Color(253, 228, 232), new Color(190, 50, 70));
        }

        chart.setData(d.months(), d.income(), d.expenses());
        recentModel.setRowCount(0);
        d.recent().forEach(recentModel::addRow);
    }

    private static String peso(double v) {
        return (v < 0 ? "-" : "") + "\u20B1" + Util.money(Math.abs(v));
    }

    // =====================================================================================
    //  Small building blocks
    // =====================================================================================

    /** Keeps a row at a fixed height (it still stretches sideways with the window). */
    private static JPanel fixed(JComponent inner, int height) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() { return new Dimension(super.getPreferredSize().width, height); }
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, height); }
        };
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(inner, BorderLayout.CENTER);
        return p;
    }

    private static JPanel cardHeader(String iconName, String text, JComponent right) {
        JPanel h = new JPanel(new BorderLayout());
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(0, 4, 6, 4));
        JLabel l = new JLabel(text, Theme.icon(iconName, 20, Theme.DEEP_PINK), SwingConstants.LEFT);
        l.setIconTextGap(10);
        l.setFont(Theme.font(Font.BOLD, 15));
        l.setForeground(Theme.TITLE);
        h.add(l, BorderLayout.WEST);
        if (right != null) h.add(right, BorderLayout.EAST);
        return h;
    }

    private JButton linkButton(String text, String key) {
        JButton b = new JButton(text);
        b.setUI(new BasicButtonUI());
        b.putClientProperty("themed", Boolean.TRUE);       // keep Theme.apply from restyling it
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setFont(Theme.font(Font.BOLD, 12));
        b.setForeground(Theme.DEEP_PINK);
        b.setBorder(new EmptyBorder(2, 8, 2, 4));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> goTo.accept(key));
        return b;
    }

    /** Page content that always matches the width of the window (only scrolls up/down). */
    private static class ScrollContent extends JPanel implements Scrollable {
        ScrollContent() { setOpaque(false); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 80; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** One number card: colored icon badge, name, big amount, small note. */
    private static class StatCard extends Theme.Card {
        private final JLabel name = new JLabel();
        private final JLabel value = new JLabel(" ");
        private final JLabel note = new JLabel(" ");

        StatCard(String iconName, String title, Color accent) {
            super(new Color(255, 247, 251), 16, 8);
            setLayout(new BorderLayout(12, 0));
            name.setText(title);
            name.setFont(Theme.font(Font.BOLD, 13));
            name.setForeground(Theme.TEXT);
            value.setFont(Theme.font(Font.BOLD, 22));
            value.setForeground(Theme.TITLE);
            note.setFont(Theme.font(Font.PLAIN, 12));
            note.setForeground(Theme.MUTED);

            JPanel texts = new JPanel();
            texts.setOpaque(false);
            texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
            texts.add(name);
            texts.add(value);
            texts.add(note);
            JPanel textBox = new JPanel(new GridBagLayout());
            textBox.setOpaque(false);
            textBox.add(texts);
            JPanel badgeBox = new JPanel(new GridBagLayout());
            badgeBox.setOpaque(false);
            badgeBox.add(new Badge(iconName, accent));
            add(badgeBox, BorderLayout.WEST);
            add(textBox, BorderLayout.CENTER);
        }

        void setTitle(String text) { name.setText(text); }

        void set(String amount, Color color, String small) {
            value.setText(amount);
            value.setForeground(color);
            note.setText(small);
        }
    }

    /** Round icon badge with a soft tint of its color. */
    private static class Badge extends JComponent {
        private final Icon icon;
        private final Color tint;

        Badge(String iconName, Color accent) {
            icon = Theme.icon(iconName, 22, accent);
            tint = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 38);
            setPreferredSize(new Dimension(46, 46));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(tint);
            g.fillOval(0, 0, 46, 46);
            icon.paintIcon(this, g, 12, 12);
            g.dispose();
        }
    }

    /** Small rounded status label ("Books are balanced"). */
    private static class Chip extends JLabel {
        private Color fill = new Color(226, 246, 236);

        Chip() {
            setOpaque(false);
            setFont(Theme.font(Font.BOLD, 12));
            setIconTextGap(8);
            setBorder(new EmptyBorder(6, 12, 6, 16));
        }

        void set(String iconName, String text, Color bg, Color fg) {
            fill = bg;
            setForeground(fg);
            setIcon(Theme.icon(iconName, 16, fg));
            setText(text);
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Quick action tile: icon on top, two-line label, jumps to a tab. */
    private class Tile extends JButton {
        Tile(String iconName, String text, String key) {
            super("<html><center>" + text + "</center></html>");
            setUI(new BasicButtonUI());
            putClientProperty("themed", Boolean.TRUE);     // keep Theme.apply from restyling it
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setIcon(Theme.icon(iconName, 26, Theme.DEEP_PINK));
            setVerticalTextPosition(SwingConstants.BOTTOM);
            setHorizontalTextPosition(SwingConstants.CENTER);
            setIconTextGap(6);
            setFont(Theme.font(Font.BOLD, 12));
            setForeground(Theme.TEXT);
            setBorder(new EmptyBorder(8, 6, 6, 6));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> goTo.accept(key));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape s = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 16, 16);
            g.setColor(getModel().isRollover() ? new Color(252, 226, 238) : new Color(254, 241, 247));
            g.fill(s);
            g.setColor(Theme.BORDER);
            g.draw(s);
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Grouped bar chart: income and expenses for each month. */
    private static class BarChart extends JComponent {
        private String[] months = new String[0];
        private double[] income = new double[0], expenses = new double[0];

        BarChart() { setPreferredSize(new Dimension(100, 100)); }

        void setData(String[] months, double[] income, double[] expenses) {
            this.months = months;
            this.income = income;
            this.expenses = expenses;
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            Font small = Theme.font(Font.PLAIN, 11);

            // legend (centered at the top)
            g.setFont(Theme.font(Font.PLAIN, 12));
            FontMetrics fm = g.getFontMetrics();
            String[] names = {"Income", "Expenses"};
            Color[] colors = {Theme.DEEP_PINK, Theme.PINK};
            int total = 0;
            for (String n : names) total += 10 + 6 + fm.stringWidth(n) + 18;
            int x = (w - (total - 18)) / 2;
            for (int i = 0; i < names.length; i++) {
                g.setColor(colors[i]);
                g.fillOval(x, 5, 10, 10);
                g.setColor(Theme.TEXT);
                g.drawString(names[i], x + 16, 15);
                x += 10 + 6 + fm.stringWidth(names[i]) + 18;
            }

            int left = 44, right = 8, top = 28, bottom = 22;
            int pw = w - left - right, ph = h - top - bottom;
            double max = 0;
            for (double v : income) max = Math.max(max, v);
            for (double v : expenses) max = Math.max(max, v);
            if (max <= 0 || pw <= 0 || ph <= 0) {
                g.setFont(Theme.font(Font.PLAIN, 13));
                g.setColor(Theme.MUTED);
                String msg = "No income or expenses recorded yet";
                g.drawString(msg, (w - g.getFontMetrics().stringWidth(msg)) / 2, h / 2 + 8);
                g.dispose();
                return;
            }
            double topValue = niceCeil(max);

            // grid lines + y labels
            g.setFont(small);
            for (int i = 0; i <= 4; i++) {
                double y = top + ph - ph * i / 4.0;
                g.setColor(new Color(246, 226, 236));
                g.draw(new Line2D.Double(left, y, left + pw, y));
                String label = axis(topValue * i / 4.0);
                g.setColor(Theme.MUTED);
                g.drawString(label, left - 8 - g.getFontMetrics().stringWidth(label), (float) (y + 4));
            }

            // bars
            int n = months.length;
            double groupW = pw / (double) Math.max(n, 1);
            double barW = Math.min(24, groupW * 0.28), gap = 4;
            Shape oldClip = g.getClip();
            g.setClip(new Rectangle(left, top - 4, pw, ph + 4));       // bars sit on the baseline
            for (int i = 0; i < n; i++) {
                double cx = left + groupW * i + groupW / 2;
                double[] values = {income[i], expenses[i]};
                for (int k = 0; k < 2; k++) {
                    double bh = ph * values[k] / topValue;
                    if (bh < 1) continue;
                    double bx = k == 0 ? cx - barW - gap / 2 : cx + gap / 2;
                    g.setColor(colors[k]);
                    g.fill(new RoundRectangle2D.Double(bx, top + ph - bh, barW, bh + 8, 8, 8));
                }
            }
            g.setClip(oldClip);

            // month names
            g.setFont(small);
            g.setColor(Theme.TEXT);
            for (int i = 0; i < n; i++) {
                double cx = left + groupW * i + groupW / 2;
                g.drawString(months[i], (float) (cx - g.getFontMetrics().stringWidth(months[i]) / 2.0), h - 6);
            }
            g.dispose();
        }

        private static double niceCeil(double v) {
            double exp = Math.pow(10, Math.floor(Math.log10(v)));
            double f = v / exp;
            double nf = f <= 1 ? 1 : f <= 2 ? 2 : f <= 4 ? 4 : f <= 5 ? 5 : 10;
            return nf * exp;
        }

        private static String axis(double v) {
            if (v >= 1_000_000) return trim(v / 1_000_000) + "M";
            if (v >= 1_000) return trim(v / 1_000) + "k";
            return trim(v);
        }

        private static String trim(double v) {
            return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.1f", v);
        }
    }
}
