import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.font.GlyphVector;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hello Kitty-inspired Accounting System.
 * Keeps the existing accounting panels. The navigation is a vertical menu on the
 * LEFT side of the window, grouped by accounting workflow:
 * Setup, Recording, Posting, Period-end.
 *
 * The look (fonts, icons, rounded cards, buttons, tables) lives in Theme.java.
 */
public class MainWindow extends JFrame {

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JPanel navigation = new Theme.Card(Theme.HEADER_BG, 18, 8);

    private final Map<String, JPanel> pages = new HashMap<>();
    private final List<NavItem> navItems = new ArrayList<>();
    private final List<NavButton> navButtons = new ArrayList<>();

    // Page heading shown above the content (changes with the selected menu item)
    private final JLabel pageTitle = new JLabel(" ");
    private final JLabel pageDesc = new JLabel(" ");

    private static final Color PINK = new Color(239, 163, 197);
    private static final Color PALE_PINK = new Color(255, 240, 247);
    private static final Color DEEP_PINK = new Color(198, 79, 134);
    private static final Color TEXT = new Color(119, 66, 91);
    private static final Color GROUP_TEXT = new Color(190, 110, 152);
    private static final Color WHITE = Color.WHITE;
    private static final Color BORDER_PINK = new Color(244, 214, 228);
    private static final Color HOVER_PINK = new Color(255, 238, 246);

    /** One menu entry: which group it belongs to, its card key, icon name and label. */
    private record NavItem(String group, String key, String icon, String label) {}

    /** A short line under each page title. */
    private static final Map<String, String> DESCRIPTIONS = Map.ofEntries(
            Map.entry("dashboard",       "A quick overview of your books as of today."),
            Map.entry("accounts",        "Preset chart of accounts based on the Philippine UACS."),
            Map.entry("newTransaction",  "Record a new entry: one debit account and one credit account."),
            Map.entry("transactions",    "Search and export every recorded transaction."),
            Map.entry("journal",         "Entries in date order, with their debit and credit lines."),
            Map.entry("ledger",          "Activity of one account, with a running balance."),
            Map.entry("trialBalance",    "Total debits and credits per account, before adjustments."),
            Map.entry("adjusting",       "End-of-period entries that bring the accounts up to date."),
            Map.entry("adjustedBalance", "Trial balance that includes the adjusting entries."),
            Map.entry("incomeStatement", "Income, expenses and net income for a period."),
            Map.entry("balanceSheet",    "Assets, liabilities and equity as of a date."));

    public MainWindow() {
        super("ACCOUNTING SYSTEM");
        applyPinkTheme();

        // Dashboard (read-only overview). Its shortcut buttons open other tabs.
        DashboardPanel dashboard = new DashboardPanel(this::showCard);

        // Existing accounting panels: their features and database logic are retained.
        ChartOfAccountsPanel chart = new ChartOfAccountsPanel();
        TransactionsPanel transactions = new TransactionsPanel();
        NewTransactionPanel newTx = new NewTransactionPanel("REGULAR",
                () -> showCard("transactions"));
        GeneralJournalPanel journal = new GeneralJournalPanel();
        GeneralLedgerPanel ledger = new GeneralLedgerPanel();
        TrialBalancePanel trialBalance = new TrialBalancePanel(false);
        AdjustingEntriesPanel adjusting = new AdjustingEntriesPanel();
        TrialBalancePanel adjustedTrialBalance = new TrialBalancePanel(true);
        IncomeStatementPanel incomeStatement = new IncomeStatementPanel();
        BalanceSheetPanel balanceSheet = new BalanceSheetPanel();

        // Menu grouped by workflow (second text = icon name, see Theme.icon)
        addPage("OVERVIEW",   "dashboard",       "dashboard",    "Dashboard",         dashboard);

        addPage("SETUP",      "accounts",        "accounts",     "Accounts",          chart);

        addPage("RECORDING",  "newTransaction",  "newEntry",     "New Entry",         newTx);
        addPage("RECORDING",  "transactions",    "transactions", "Transactions",      transactions);
        addPage("RECORDING",  "journal",         "journal",      "Journal",           journal);

        addPage("POSTING",    "ledger",          "ledger",       "Ledger",            ledger);
        addPage("POSTING",    "trialBalance",    "trial",        "Trial Balance",     trialBalance);

        addPage("PERIOD-END", "adjusting",       "adjusting",    "Adjusting Entries", adjusting);
        addPage("PERIOD-END", "adjustedBalance", "adjusted",     "Adjusted Balance",  adjustedTrialBalance);
        addPage("PERIOD-END", "incomeStatement", "income",       "Income Statement",  incomeStatement);
        addPage("PERIOD-END", "balanceSheet",    "balance",      "Balance Sheet",     balanceSheet);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(PALE_PINK);

        // ---- header: logo + title on the left, today's date on the right ----
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PINK);
        header.setBorder(new EmptyBorder(14, 22, 13, 22));

        JLabel title = new JLabel("ACCOUNTING SYSTEM");
        title.setFont(Theme.font(Font.BOLD, 24));
        title.setForeground(new Color(130, 55, 90));
        JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        heading.setOpaque(false);
        setIconImage(Logo.image(64));                        // window / taskbar icon
        heading.add(new JLabel(new ImageIcon(Logo.image(46)))); // logo in the header (drawn in code)
        heading.add(title);
        header.add(heading, BorderLayout.WEST);

        JLabel date = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy")),
                Theme.icon("calendar", 20, new Color(130, 55, 90)), SwingConstants.RIGHT);
        date.setIconTextGap(10);
        date.setFont(Theme.font(Font.BOLD, 14));
        date.setForeground(new Color(130, 55, 90));
        header.add(date, BorderLayout.EAST);

        // ---- content card: page heading on top, the selected page below ----
        JPanel workspace = new JPanel(new BorderLayout(8, 0));
        workspace.setBackground(PALE_PINK);
        workspace.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel contentFrame = new Theme.Card(WHITE, 18, 12);
        pageTitle.setFont(Theme.font(Font.BOLD, 20));
        pageTitle.setForeground(new Color(130, 55, 90));
        pageDesc.setFont(Theme.font(Font.PLAIN, 13));
        pageDesc.setForeground(Theme.MUTED);
        JPanel pageHead = new JPanel(new GridLayout(2, 1, 0, 2));
        pageHead.setOpaque(false);
        pageHead.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, BORDER_PINK),
                new EmptyBorder(2, 10, 10, 10)));
        pageHead.add(pageTitle);
        pageHead.add(pageDesc);
        cards.setBackground(WHITE);
        cards.setBorder(new EmptyBorder(6, 0, 0, 0));
        contentFrame.add(pageHead, BorderLayout.NORTH);
        contentFrame.add(cards, BorderLayout.CENTER);

        buildNavigation();

        workspace.add(navigation, BorderLayout.WEST);      // menu on the LEFT
        workspace.add(contentFrame, BorderLayout.CENTER);

        root.add(header, BorderLayout.NORTH);
        root.add(workspace, BorderLayout.CENTER);
        setContentPane(root);

        // Style every table, button, text box and drop-down inside the pages
        Theme.apply(cards);
        Dialogs.installScrollBars(this);                    // pink scroll bars everywhere

        setSize(1180, 720);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        showCard("dashboard");                              // open on the dashboard
    }

    private void addPage(String group, String key, String icon, String label, JPanel panel) {
        navItems.add(new NavItem(group, key, icon, label));
        pages.put(key, panel);
        cards.add(panel, key);
    }

    private void buildNavigation() {
        navigation.setPreferredSize(new Dimension(224, 0));

        JPanel menuStack = new JPanel();
        menuStack.setOpaque(false);
        menuStack.setLayout(new BoxLayout(menuStack, BoxLayout.Y_AXIS));

        String currentGroup = null;
        for (int i = 0; i < navItems.size(); i++) {
            final NavItem item = navItems.get(i);

            // New group? add a small heading (with a gap above it)
            if (!item.group().equals(currentGroup)) {
                currentGroup = item.group();
                menuStack.add(Box.createVerticalStrut(i == 0 ? 2 : 12));
                menuStack.add(groupLabel(currentGroup));
            }

            NavButton button = new NavButton(item.icon(), item.label());
            button.addActionListener(e -> showCard(item.key()));
            navButtons.add(button);
            menuStack.add(button);
            menuStack.add(Box.createVerticalStrut(3));
        }

        // Scroll if the window is short, so "Balance Sheet" is always reachable
        JScrollPane scroll = new JScrollPane(menuStack,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        navigation.add(scroll, BorderLayout.CENTER);
    }

    private JLabel groupLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 11));
        label.setForeground(GROUP_TEXT);
        label.setBorder(new EmptyBorder(0, 10, 5, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        return label;
    }

    private void showCard(String key) {
        cardLayout.show(cards, key);
        for (int i = 0; i < navItems.size(); i++) {
            if (navItems.get(i).key().equals(key)) {
                selectNavigation(i);
                break;
            }
        }
        JPanel selected = pages.get(key);
        if (selected instanceof Refreshable) {
            ((Refreshable) selected).refresh();
        }
    }

    private void selectNavigation(int selectedIndex) {
        for (int i = 0; i < navButtons.size(); i++) {
            navButtons.get(i).setPicked(i == selectedIndex);
        }
        NavItem item = navItems.get(selectedIndex);
        pageTitle.setText(item.label());
        pageDesc.setText(DESCRIPTIONS.getOrDefault(item.key(), " "));
    }

    private void applyPinkTheme() {
        UIManager.put("Panel.background", WHITE);
        UIManager.put("OptionPane.background", PALE_PINK);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Button.background", PINK);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("Button.font", new Font("SansSerif", Font.BOLD, 12));
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.background", WHITE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextArea.background", WHITE);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("ComboBox.background", WHITE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("Table.background", WHITE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", new Color(255, 215, 232));
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.gridColor", new Color(245, 210, 225));
        UIManager.put("TableHeader.background", PINK);
        UIManager.put("TableHeader.foreground", TEXT);
        UIManager.put("ScrollPane.background", WHITE);
        UIManager.put("TabbedPane.background", PALE_PINK);
        UIManager.put("TabbedPane.foreground", TEXT);
        Theme.install();                                     // clearer fonts + selection colors
    }

    /** One menu button: icon + label, rounded; deep pink when it is the open page. */
    private static class NavButton extends JButton {
        private final String iconName;
        private boolean picked;

        NavButton(String iconName, String label) {
            super(label);
            this.iconName = iconName;
            setUI(new BasicButtonUI());
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(12);
            setFont(Theme.font(Font.BOLD, 13));
            setBorder(new EmptyBorder(0, 12, 0, 8));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setPreferredSize(new Dimension(190, 38));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPicked(false);
        }

        void setPicked(boolean picked) {
            this.picked = picked;
            setForeground(picked ? WHITE : TEXT);
            setIcon(Theme.icon(iconName, 19, picked ? WHITE : DEEP_PINK));
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (picked) {
                g2.setColor(DEEP_PINK);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
            } else if (getModel().isRollover()) {
                g2.setColor(HOVER_PINK);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** The app logo (pink bow with a peso sign), drawn with Java2D, so no image file is needed. */
    private static class Logo {

        private static final Color FILL = new Color(250, 200, 224);
        private static final Color LINE = new Color(198, 79, 134);
        private static final double W = 230, H = 126;   // drawing space; scaled to any size

        /** Returns the logo as an image of the given height (width follows the proportions). */
        public static BufferedImage image(int height) {
            int width = (int) Math.round(height * W / H);
            BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.scale(width / W, height / H);
            draw(g);
            g.dispose();
            return img;
        }

        private static void draw(Graphics2D g) {
            // Left wing of the bow
            Path2D left = new Path2D.Double();
            left.moveTo(105, 42);
            left.curveTo(80, 20, 35, 8, 18, 24);
            left.curveTo(6, 36, 12, 56, 12, 64);
            left.curveTo(12, 72, 6, 92, 18, 104);
            left.curveTo(35, 120, 80, 108, 105, 86);
            left.closePath();
            // Right wing = mirror image of the left wing
            Shape right = new AffineTransform(-1, 0, 0, 1, W, 0).createTransformedShape(left);

            g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (Shape wing : new Shape[]{left, right}) {
                g.setColor(FILL);
                g.fill(wing);
                g.setColor(LINE);
                g.draw(wing);
            }

            // Center knot (white circle with a dark pink ring)
            Ellipse2D knot = new Ellipse2D.Double(115 - 34, 63 - 34, 68, 68);
            g.setColor(Color.WHITE);
            g.fill(knot);
            g.setStroke(new BasicStroke(9f));
            g.setColor(LINE);
            g.draw(knot);

            // Peso sign: a bold P with two lines through it
            Font font = new Font("SansSerif", Font.BOLD, 54);
            GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), "P");
            Rectangle2D b = gv.getVisualBounds();
            float ox = (float) (115 - b.getCenterX());
            float oy = (float) (63 - b.getCenterY());
            g.setColor(LINE);
            g.drawGlyphVector(gv, ox, oy);

            g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            double x1 = ox + b.getX() - 4, x2 = ox + b.getX() + b.getWidth() * 0.78;
            double top = oy + b.getY();
            g.draw(new Line2D.Double(x1, top + b.getHeight() * 0.40, x2, top + b.getHeight() * 0.40));
            g.draw(new Line2D.Double(x1, top + b.getHeight() * 0.60, x2, top + b.getHeight() * 0.60));
        }
    }
}
