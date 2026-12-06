import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.*;
import java.util.Locale;

/**
 * Look and feel of the whole app (looks only - no accounting logic here).
 *   Theme.install()      once, before the windows are built: fonts and colors
 *   Theme.apply(panel)   once, after the pages are built: styles every table, button,
 *                        text box and drop-down inside it (rounded, padded, clear)
 *   Theme.icon(...)      crisp vector icons drawn in code (no image files needed)
 *   Theme.Card           rounded white "card" panel with a soft shadow
 */
public class Theme {

    // ---- colors ----
    public static final Color PINK = new Color(239, 163, 197);
    public static final Color PALE_PINK = new Color(255, 240, 247);
    public static final Color DEEP_PINK = new Color(198, 79, 134);
    public static final Color TEXT = new Color(119, 66, 91);
    public static final Color TITLE = new Color(130, 55, 90);
    public static final Color MUTED = new Color(160, 118, 141);
    public static final Color BORDER = new Color(244, 214, 228);
    public static final Color FIELD_BORDER = new Color(228, 188, 210);
    public static final Color HEADER_BG = new Color(252, 228, 239);
    public static final Color ROW_LINE = new Color(251, 235, 243);
    public static final Color ZEBRA = new Color(255, 250, 253);
    public static final Color SELECT = new Color(255, 226, 238);

    // ---- fonts: Segoe UI on Windows (clear and modern), otherwise the best one available ----
    private static String family;

    public static Font font(int style, int size) {
        if (family == null) {
            family = "SansSerif";
            for (String f : new String[]{"Segoe UI", "SF Pro Text", "Helvetica Neue", "Inter", "Noto Sans"}) {
                if (new Font(f, Font.PLAIN, 12).getFamily(Locale.ENGLISH).equalsIgnoreCase(f)) {
                    family = f;
                    break;
                }
            }
        }
        return new Font(family, style, size);
    }

    /** Fonts and colors for everything Swing creates later. Call before building the window. */
    public static void install() {
        Font plain = font(Font.PLAIN, 13), bold = font(Font.BOLD, 13);
        for (String k : new String[]{"Label.font", "TextField.font", "ComboBox.font", "Table.font",
                "TextArea.font", "List.font", "ToolTip.font", "OptionPane.messageFont",
                "FileChooser.listFont", "Tree.font", "RadioButton.font", "CheckBox.font"}) {
            UIManager.put(k, plain);
        }
        for (String k : new String[]{"Button.font", "TableHeader.font", "TitledBorder.font",
                "OptionPane.buttonFont"}) {
            UIManager.put(k, bold);
        }
        UIManager.put("TitledBorder.titleColor", TITLE);
        UIManager.put("ComboBox.selectionBackground", SELECT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("List.selectionBackground", SELECT);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("TextField.selectionBackground", SELECT);
        UIManager.put("TextField.selectionForeground", TEXT);
        UIManager.put("TextField.caretForeground", DEEP_PINK);
        Dialogs.installScrollBars();
    }

    // =====================================================================================
    //  Styles everything inside a container (tables, buttons, text boxes, drop-downs ...)
    // =====================================================================================

    public static void apply(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JScrollBar || c instanceof JTableHeader) continue;
            if (c instanceof JTable t) styleTable(t);
            else if (c instanceof JButton b) styleButton(b);
            else if (c instanceof JComboBox<?> cb) { styleCombo(cb); continue; }
            else if (c instanceof JTextField tf) styleField(tf);
            else if (c instanceof JScrollPane sp) styleScroll(sp);
            else if (c instanceof JLabel l) styleStatusLabel(l);
            if (c instanceof Container k) apply(k);
        }
    }

    // ---- tables ----
    private static boolean compact(JTable t) { return Boolean.TRUE.equals(t.getClientProperty("compact")); }

    private static void styleTable(JTable t) {
        t.setRowHeight(compact(t) ? 28 : 30);
        t.setShowGrid(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(ROW_LINE);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFont(font(Font.PLAIN, 13));
        t.setForeground(TEXT);
        t.setSelectionBackground(SELECT);
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);

        TableColumnModel cm = t.getColumnModel();
        for (int i = 0; i < cm.getColumnCount(); i++) {
            TableColumn col = cm.getColumn(i);
            TableCellRenderer old = col.getCellRenderer();
            if (old instanceof CellRenderer) continue;
            int align = old instanceof DefaultTableCellRenderer d ? d.getHorizontalAlignment() : SwingConstants.LEFT;
            col.setCellRenderer(new CellRenderer(align));    // keeps the right-aligned money columns
        }
        JTableHeader h = t.getTableHeader();
        h.setDefaultRenderer(new HeaderRenderer());
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, compact(t) ? 32 : 36));
    }

    private static class CellRenderer extends DefaultTableCellRenderer {
        CellRenderer(int align) { setHorizontalAlignment(align); }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, false, row, col);
            boolean total = isTotalRow(t, row);
            boolean small = compact(t);
            setFont(font(total ? Font.BOLD : Font.PLAIN, small ? 12 : 13));
            setForeground(TEXT);
            setBackground(sel ? SELECT : total ? HEADER_BG : (row % 2 == 1 ? ZEBRA : Color.WHITE));
            setBorder(new EmptyBorder(0, small ? 8 : 12, 0, small ? 8 : 12));
            return this;
        }

        /** TOTAL / NET INCOME rows of the reports are shown in bold. */
        private static boolean isTotalRow(JTable t, int row) {
            for (int c = 0; c < t.getColumnCount(); c++) {
                Object o = t.getValueAt(row, c);
                if (o instanceof String s && (s.startsWith("TOTAL") || s.startsWith("NET INCOME")
                        || s.startsWith("NET LOSS"))) return true;
            }
            return false;
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, v, false, false, row, col);
            TableCellRenderer r = col >= 0 && col < t.getColumnCount()
                    ? t.getColumnModel().getColumn(col).getCellRenderer() : null;
            setHorizontalAlignment(r instanceof CellRenderer cr ? cr.getHorizontalAlignment() : SwingConstants.LEFT);
            boolean small = compact(t);
            setFont(font(Font.BOLD, small ? 11 : 12));
            setForeground(TITLE);
            setBackground(HEADER_BG);
            setBorder(new CompoundBorder(new MatteBorder(0, 0, 2, 0, PINK),
                    new EmptyBorder(0, small ? 8 : 12, 0, small ? 8 : 12)));
            return this;
        }
    }

    // ---- scroll panes ----
    private static void styleScroll(JScrollPane sp) {
        Border b = sp.getBorder();
        if (b instanceof TitledBorder tb) {
            tb.setTitleFont(font(Font.BOLD, 13));
            tb.setTitleColor(TITLE);
            tb.setBorder(new LineBorder(BORDER, 1));
        } else if (b != null) {
            sp.setBorder(new LineBorder(BORDER, 1));
        }
        sp.getViewport().setBackground(Color.WHITE);
        if (sp.getViewport().getView() instanceof JTable) {         // header-coloured corner above the scroll bar
            JPanel corner = new JPanel();
            corner.setBackground(HEADER_BG);
            sp.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);
        }
    }

    // ---- the small status / total line at the bottom of a page ----
    private static void styleStatusLabel(JLabel l) {
        Container p = l.getParent();
        if (p != null && p.getLayout() instanceof BorderLayout bl
                && BorderLayout.SOUTH.equals(bl.getConstraints(l))) {
            l.setFont(font(Font.PLAIN, 13));
            l.setBorder(new EmptyBorder(8, 4, 2, 4));
        }
    }

    // ---- buttons ----
    private static void styleButton(JButton b) {
        if (b.getClientProperty("themed") != null) return;
        b.putClientProperty("themed", Boolean.TRUE);
        b.setUI(new PinkButtonUI());                                  // before the border
        b.setFont(font(Font.BOLD, 13));
        b.setBorder(new EmptyBorder(8, 18, 8, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Rounded, filled button: deep pink, darker on hover, soft pink when disabled. */
    private static class PinkButtonUI extends BasicButtonUI {
        @Override public void installUI(JComponent c) {
            super.installUI(c);
            AbstractButton b = (AbstractButton) c;
            b.setOpaque(false);
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setRolloverEnabled(true);
        }

        @Override public void paint(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            ButtonModel m = b.getModel();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = !b.isEnabled() ? new Color(238, 210, 224)
                    : m.isPressed() ? new Color(160, 55, 105)
                    : m.isRollover() ? new Color(180, 62, 118) : DEEP_PINK;
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, c.getWidth(), c.getHeight(), 14, 14));
            g2.dispose();
            super.paint(g, c);
        }

        @Override protected void paintText(Graphics g, JComponent c, Rectangle r, String text) {
            AbstractButton b = (AbstractButton) c;
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(b.getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(b.isEnabled() ? Color.WHITE : new Color(165, 115, 140));
            g2.drawString(text, r.x + getTextShiftOffset(), r.y + fm.getAscent() + getTextShiftOffset());
        }
    }

    // ---- text boxes ----
    private static void styleField(JTextField tf) {
        if (tf.getClientProperty("themed") != null) return;
        tf.putClientProperty("themed", Boolean.TRUE);
        FieldBorder fb = new FieldBorder();
        tf.setFont(font(Font.PLAIN, 13));
        tf.setForeground(TEXT);
        tf.setBorder(new CompoundBorder(fb, new EmptyBorder(5, 9, 5, 9)));
        tf.addFocusListener(new FocusAdapter() {                      // deep pink outline while typing
            @Override public void focusGained(FocusEvent e) { fb.focused = true; tf.repaint(); }
            @Override public void focusLost(FocusEvent e) { fb.focused = false; tf.repaint(); }
        });
    }

    /** Thin rounded outline for text boxes and drop-downs. */
    private static class FieldBorder implements Border {
        boolean focused;
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(focused ? DEEP_PINK : FIELD_BORDER);
            g2.setStroke(new BasicStroke(focused ? 1.6f : 1.2f));
            g2.draw(new RoundRectangle2D.Double(x + 0.8, y + 0.8, w - 1.6, h - 1.6, 10, 10));
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(2, 2, 2, 2); }
        @Override public boolean isBorderOpaque() { return false; }
    }

    // ---- drop-downs ----
    private static void styleCombo(JComboBox<?> cb) {
        if (cb.getClientProperty("themed") != null) return;
        cb.putClientProperty("themed", Boolean.TRUE);
        cb.setUI(new PinkComboUI());
        cb.setBackground(Color.WHITE);
        cb.setFont(font(Font.PLAIN, 13));
        cb.setBorder(new FieldBorder());
        @SuppressWarnings("unchecked")
        JComboBox<Object> box = (JComboBox<Object>) cb;
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean sel, boolean foc) {
                super.getListCellRendererComponent(list, value, index, sel, false);
                setBorder(new EmptyBorder(5, 8, 5, 8));
                setFont(font(Font.PLAIN, 13));
                setForeground(TEXT);
                setBackground(sel ? SELECT : Color.WHITE);
                return this;
            }
        });
    }

    private static class PinkComboUI extends BasicComboBoxUI {
        @SuppressWarnings("unused")
        public static ComponentUI createUI(JComponent c) { return new PinkComboUI(); }

        @Override protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override protected void paintComponent(Graphics g) {      // small chevron
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(DEEP_PINK);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    double cx = getWidth() / 2.0, cy = getHeight() / 2.0;
                    g2.draw(new Line2D.Double(cx - 4, cy - 2, cx, cy + 2));
                    g2.draw(new Line2D.Double(cx, cy + 2, cx + 4, cy - 2));
                    g2.dispose();
                }
                @Override public Dimension getPreferredSize() { return new Dimension(28, 20); }
            };
            b.setBorder(BorderFactory.createEmptyBorder());
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setOpaque(false);
            return b;
        }

        @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            g.setColor(Color.WHITE);
            g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override protected ComboPopup createPopup() {
            BasicComboPopup p = (BasicComboPopup) super.createPopup();
            p.setBorder(new LineBorder(FIELD_BORDER, 1));
            return p;
        }
    }

    // =====================================================================================
    //  Card: rounded panel with a soft shadow (used for the menu and the content area)
    // =====================================================================================

    public static class Card extends JPanel {
        public static final int SHADOW = 4;
        private final Color fill;
        private final int arc;

        /** @param pad empty space between the card's edge and its content */
        public Card(Color fill, int arc, int pad) {
            super(new BorderLayout());
            this.fill = fill;
            this.arc = arc;
            setOpaque(false);
            setBorder(new EmptyBorder(SHADOW + pad, SHADOW + pad, SHADOW + pad, SHADOW + pad));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            for (int i = 0; i < SHADOW; i++) {                            // soft shadow
                g.setColor(new Color(150, 60, 105, 8));
                g.fill(new RoundRectangle2D.Double(i, i + 1, w - 2 * i, h - 2 * i - 1, arc + 4, arc + 4));
            }
            Shape body = new RoundRectangle2D.Double(SHADOW, SHADOW - 1, w - 2 * SHADOW, h - 2 * SHADOW, arc, arc);
            g.setColor(fill);
            g.fill(body);
            g.setColor(BORDER);
            g.draw(body);
            g.dispose();
        }
    }

    // =====================================================================================
    //  Icons: clean line icons (24 x 24 grid) drawn with Java2D, so they stay sharp at any size
    // =====================================================================================

    public static Icon icon(String name, int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                g2.scale(size / 24.0, size / 24.0);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g2, name);
                g2.dispose();
            }
        };
    }

    private static void ln(Graphics2D g, double x1, double y1, double x2, double y2) {
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private static Path2D path(double... p) {          // moveTo first point, lineTo the rest, closed
        Path2D s = new Path2D.Double();
        s.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) s.lineTo(p[i], p[i + 1]);
        s.closePath();
        return s;
    }

    private static void draw(Graphics2D g, String name) {
        switch (name) {
            case "accounts" -> {                                           // open book
                Path2D l = new Path2D.Double();
                l.moveTo(2, 4); l.lineTo(8, 4); l.quadTo(12, 4, 12, 8); l.lineTo(12, 21);
                l.quadTo(12, 18, 8, 18); l.lineTo(2, 18); l.closePath();
                Path2D r = new Path2D.Double();
                r.moveTo(22, 4); r.lineTo(16, 4); r.quadTo(12, 4, 12, 8); r.lineTo(12, 21);
                r.quadTo(12, 18, 16, 18); r.lineTo(22, 18); r.closePath();
                g.draw(l); g.draw(r);
            }
            case "newEntry" -> {                                           // plus in a circle
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                ln(g, 12, 7, 12, 17); ln(g, 7, 12, 17, 12);
            }
            case "transactions" -> {                                       // list
                g.draw(new RoundRectangle2D.Double(5, 3, 14, 18, 3, 3));
                ln(g, 8.5, 9, 15.5, 9); ln(g, 8.5, 13, 15.5, 13); ln(g, 8.5, 17, 12.5, 17);
            }
            case "journal" -> {                                            // notebook
                g.draw(new RoundRectangle2D.Double(4, 3, 16, 18, 3, 3));
                ln(g, 9, 3, 9, 21); ln(g, 12.5, 8, 16.5, 8); ln(g, 12.5, 12, 16.5, 12);
            }
            case "ledger" -> {                                             // table
                g.draw(new RoundRectangle2D.Double(3, 4, 18, 16, 3, 3));
                ln(g, 3, 10, 21, 10); ln(g, 3, 15, 21, 15); ln(g, 9, 10, 9, 20);
            }
            case "trial" -> {                                              // balance scale
                ln(g, 12, 3, 12, 20); ln(g, 8, 21, 16, 21); ln(g, 5, 6, 19, 6);
                Path2D l = new Path2D.Double();
                l.moveTo(5, 6); l.lineTo(2, 13); l.quadTo(5, 17, 8, 13); l.closePath();
                Path2D r = new Path2D.Double();
                r.moveTo(19, 6); r.lineTo(16, 13); r.quadTo(19, 17, 22, 13); r.closePath();
                g.draw(l); g.draw(r);
            }
            case "adjusting" -> {                                          // pencil
                g.draw(path(16, 3, 21, 8, 8, 21, 3, 21, 3, 16));
                ln(g, 13, 6, 18, 11);
            }
            case "adjusted" -> {                                           // bar chart
                ln(g, 18, 20, 18, 10); ln(g, 12, 20, 12, 4); ln(g, 6, 20, 6, 14);
            }
            case "income" -> {                                             // trending up
                Path2D p = new Path2D.Double();
                p.moveTo(3, 17); p.lineTo(9, 11); p.lineTo(13, 15); p.lineTo(21, 7);
                Path2D a = new Path2D.Double();
                a.moveTo(15, 7); a.lineTo(21, 7); a.lineTo(21, 13);
                g.draw(p); g.draw(a);
            }
            case "balance" -> {                                            // document
                g.draw(path(6, 3, 14, 3, 19, 8, 19, 21, 6, 21));
                Path2D fold = new Path2D.Double();
                fold.moveTo(14, 3); fold.lineTo(14, 8); fold.lineTo(19, 8);
                g.draw(fold);
                ln(g, 9, 13, 16, 13); ln(g, 9, 17, 16, 17);
            }
            case "calendar" -> {
                g.draw(new RoundRectangle2D.Double(3, 5, 18, 16, 3, 3));
                ln(g, 3, 10, 21, 10); ln(g, 8, 3, 8, 7); ln(g, 16, 3, 16, 7);
            }
            case "dashboard" -> {                                          // four tiles
                g.draw(new RoundRectangle2D.Double(3, 3, 8, 8, 2, 2));
                g.draw(new RoundRectangle2D.Double(13, 3, 8, 8, 2, 2));
                g.draw(new RoundRectangle2D.Double(3, 13, 8, 8, 2, 2));
                g.draw(new RoundRectangle2D.Double(13, 13, 8, 8, 2, 2));
            }
            case "assets" -> {                                             // wallet
                g.draw(new RoundRectangle2D.Double(3, 6, 18, 14, 3, 3));
                ln(g, 3, 10, 21, 10);
                g.draw(new Ellipse2D.Double(14.5, 12.5, 3, 3));
            }
            case "equity" -> {                                             // pie chart
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                ln(g, 12, 12, 12, 3); ln(g, 12, 12, 19.8, 16.5);
            }
            case "check" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(5, 12.5); p.lineTo(10, 17.5); p.lineTo(19, 7);
                g.draw(p);
            }
            case "alert" -> {
                g.draw(path(12, 3, 22, 20, 2, 20));
                ln(g, 12, 9, 12, 14); ln(g, 12, 17, 12, 17.1);
            }
            default -> g.draw(new Ellipse2D.Double(4, 4, 16, 16));
        }
    }
}
