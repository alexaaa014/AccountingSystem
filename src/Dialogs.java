import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Styled message dialogs (info / warning / error / confirm) that match the pink theme.
 * Rounded card, soft shadow, colored top strip, icon badge and rounded buttons.
 */
public class Dialogs {

    public enum Kind { INFO, WARNING, ERROR, CONFIRM }

    private static final Color TEXT = new Color(119, 66, 91);
    private static final Color TITLE = new Color(130, 55, 90);
    private static final int SHADOW = 12;

    private static Color accent(Kind k) {
        return switch (k) {
            case INFO -> new Color(52, 160, 120);
            case WARNING -> new Color(236, 154, 48);
            case ERROR -> new Color(212, 70, 98);
            case CONFIRM -> new Color(198, 79, 134);
        };
    }

    /** Call once at startup (MainWindow.applyPinkTheme) to make every scroll bar pink. */
    public static void installScrollBars() {
        UIManager.put("ScrollBarUI", "Dialogs$PinkScrollBarUI");
    }

    /**
     * Surer way: also paints every scroll bar that already exists inside the given window.
     * Call at the end of the MainWindow constructor:  Dialogs.installScrollBars(this);
     */
    public static void installScrollBars(Container root) {
        installScrollBars();
        applyScrollBars(root);
    }

    private static void applyScrollBars(Component c) {
        if (c instanceof JScrollBar bar) bar.setUI(new PinkScrollBarUI());
        if (c instanceof Container k) for (Component child : k.getComponents()) applyScrollBars(child);
    }

    public static void show(Component parent, Kind kind, String title, String message) {
        open(parent, kind, title, message, "OK", null);
    }

    /** Returns true if the user pressed the main (Yes) button. */
    public static boolean confirm(Component parent, String title, String message) {
        return open(parent, Kind.CONFIRM, title, message, "Yes, post it", "Cancel");
    }

    private static boolean open(Component parent, Kind kind, String title, String message,
                                String okText, String cancelText) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        // transparent corners where the system supports it; otherwise a pale pink backdrop
        boolean translucent = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                .isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
        if (translucent) d.setBackground(new Color(0, 0, 0, 0));
        boolean[] result = {false};
        JPanel card = buildCard(kind, title, message, okText, cancelText, translucent,
                () -> { result[0] = true; d.dispose(); }, d::dispose);
        d.setContentPane(card);
        d.getRootPane().setDefaultButton((JButton) card.getClientProperty("okButton"));
        d.getRootPane().registerKeyboardAction(e -> d.dispose(),         // Esc closes
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        // drag the dialog by clicking anywhere on the card
        MouseAdapter drag = new MouseAdapter() {
            Point start;
            @Override public void mousePressed(MouseEvent e) { start = e.getPoint(); }
            @Override public void mouseDragged(MouseEvent e) {
                Point p = d.getLocation();
                d.setLocation(p.x + e.getX() - start.x, p.y + e.getY() - start.y);
            }
        };
        card.addMouseListener(drag);
        card.addMouseMotionListener(drag);

        d.pack();
        d.setLocationRelativeTo(owner);
        d.setVisible(true);
        return result[0];
    }

    /** Builds the dialog card (used by the real dialog and by the offline preview). */
    static JPanel buildCard(Kind kind, String title, String message, String okText, String cancelText,
                            boolean translucent, Runnable onYes, Runnable onNo) {
        Color accent = accent(kind);

        // ---- the card (shadow + white rounded body + colored top strip) ----
        JPanel card = new JPanel(new BorderLayout(18, 16)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                if (!translucent) {
                    g.setColor(new Color(255, 240, 247));
                    g.fillRect(0, 0, w, h);
                }
                for (int i = 0; i < SHADOW; i++) {                       // soft shadow
                    g.setColor(new Color(150, 60, 105, 9));
                    g.fill(new RoundRectangle2D.Double(i, i + 3, w - 2 * i, h - 2 * i - 3, 30, 30));
                }
                Shape body = new RoundRectangle2D.Double(SHADOW, SHADOW, w - 2 * SHADOW, h - 2 * SHADOW - 3, 24, 24);
                g.setColor(Color.WHITE);
                g.fill(body);
                g.setClip(body);                                         // top strip
                g.setColor(accent);
                g.fillRect(SHADOW, SHADOW, w - 2 * SHADOW, 7);
                g.setClip(null);
                g.setColor(new Color(244, 214, 228));                    // thin border
                g.setStroke(new BasicStroke(1f));
                g.draw(body);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(SHADOW + 24, SHADOW + 24, SHADOW + 18, SHADOW + 24));

        // ---- icon badge ----
        JComponent icon = new JComponent() {
            { setPreferredSize(new Dimension(56, 56)); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 45));
                g.fillOval(0, 0, 56, 56);
                g.setColor(accent);
                g.fillOval(7, 7, 42, 42);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (kind) {
                    case INFO -> {                                       // check mark
                        Path2D p = new Path2D.Double();
                        p.moveTo(18, 29); p.lineTo(25, 36); p.lineTo(38, 21);
                        g.draw(p);
                    }
                    case WARNING -> {                                    // exclamation
                        g.draw(new Line2D.Double(28, 17, 28, 31));
                        g.fill(new Ellipse2D.Double(25.5, 35.5, 5, 5));
                    }
                    case ERROR -> {                                      // cross
                        g.draw(new Line2D.Double(20, 20, 36, 36));
                        g.draw(new Line2D.Double(36, 20, 20, 36));
                    }
                    case CONFIRM -> {                                    // question mark
                        g.setFont(new Font("SansSerif", Font.BOLD, 28));
                        FontMetrics fm = g.getFontMetrics();
                        g.drawString("?", 28 - fm.stringWidth("?") / 2, 28 + (fm.getAscent() - fm.getDescent()) / 2);
                    }
                }
                g.dispose();
            }
        };
        JPanel iconWrap = new JPanel(new BorderLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(icon, BorderLayout.NORTH);

        // ---- title + message ----
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        titleLabel.setForeground(TITLE);

        String safe = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        JLabel msg = new JLabel("<html><body style='width:310px'>" + safe + "</body></html>");
        msg.setFont(new Font("SansSerif", Font.PLAIN, 13));
        msg.setForeground(TEXT);

        JPanel text = new JPanel(new BorderLayout(0, 8));
        text.setOpaque(false);
        text.add(titleLabel, BorderLayout.NORTH);
        text.add(msg, BorderLayout.CENTER);

        // ---- buttons ----
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        if (cancelText != null) {
            RoundButton cancel = new RoundButton(cancelText, accent, false);
            cancel.addActionListener(e -> onNo.run());
            buttons.add(cancel);
        }
        RoundButton ok = new RoundButton(okText, accent, true);
        ok.addActionListener(e -> onYes.run());
        buttons.add(ok);

        card.add(iconWrap, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);

        card.putClientProperty("okButton", ok);
        return card;
    }

    /** Rounded button: filled (main) or outlined (secondary). */
    private static class RoundButton extends JButton {
        private final Color base;
        private final boolean filled;

        RoundButton(String text, Color base, boolean filled) {
            super(text);
            this.base = base;
            this.filled = filled;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setForeground(filled ? Color.WHITE : base);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(Math.max(96, getPreferredSize().width + 28), 36));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean hover = getModel().isRollover();
            Shape s = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 22, 22);
            if (filled) {
                g.setColor(hover ? base.darker() : base);
                g.fill(s);
            } else {
                g.setColor(hover ? new Color(base.getRed(), base.getGreen(), base.getBlue(), 30) : Color.WHITE);
                g.fill(s);
                g.setColor(base);
                g.setStroke(new BasicStroke(1.5f));
                g.draw(s);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Pink, slim, rounded scroll bar (no arrow buttons). */
    public static class PinkScrollBarUI extends BasicScrollBarUI {

        private static final Color TRACK = new Color(255, 240, 247);
        private static final Color THUMB = new Color(239, 163, 197);
        private static final Color THUMB_HOVER = new Color(226, 128, 175);
        private static final Color THUMB_DRAG = new Color(198, 79, 134);
        private static final int SIZE = 12;

        /** Called by Swing when UIManager has "ScrollBarUI" = "PinkScrollBarUI". */
        public static ComponentUI createUI(JComponent c) {
            return new PinkScrollBarUI();
        }

        @Override protected JButton createDecreaseButton(int orientation) { return emptyButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return emptyButton(); }

        private JButton emptyButton() {
            JButton b = new JButton();
            Dimension zero = new Dimension(0, 0);
            b.setPreferredSize(zero);
            b.setMinimumSize(zero);
            b.setMaximumSize(zero);
            return b;
        }

        @Override public Dimension getPreferredSize(JComponent c) {
            return scrollbar.getOrientation() == Adjustable.VERTICAL
                    ? new Dimension(SIZE, 48) : new Dimension(48, SIZE);
        }

        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(TRACK);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? THUMB_DRAG : isThumbRollover() ? THUMB_HOVER : THUMB);
            double w = r.width - 4, h = r.height - 4;
            g2.fill(new RoundRectangle2D.Double(r.x + 2, r.y + 2, w, h, Math.min(w, h), Math.min(w, h)));
            g2.dispose();
        }
    }
}
