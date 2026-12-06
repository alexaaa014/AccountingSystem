import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Small helpers shared by all tabs. */
public class Util {

    /** One account in a drop-down box. */
    public record AccountItem(String code, String name, String type, String normal) {
        @Override
        public String toString() {
            return code + " - " + name;
        }
    }

    /** Parses an ISO calendar date written as YYYY-MM-DD. Returns null if invalid. */
    public static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /** 1,234.50 ; negative numbers are shown in brackets: (1,234.50) */
    public static String money(double v) {
        if (v < 0) return "(" + String.format("%,.2f", -v) + ")";
        return String.format("%,.2f", v);
    }

    /** Round to centavos so tiny decimal errors don't build up. */
    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** A table model whose cells cannot be edited by typing. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    /** Align the given columns to the right (for money). */
    public static void rightAlign(JTable table, int... columns) {
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(DefaultTableCellRenderer.RIGHT);
        for (int c : columns) table.getColumnModel().getColumn(c).setCellRenderer(right);
    }

    /** Set the starting width (in pixels) of each column. */
    public static void widths(JTable table, int... pixels) {
        for (int i = 0; i < pixels.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(pixels[i]);
        }
    }

    // ---- Styled dialogs (see Dialogs.java) ----

    public static void warn(Component parent, String msg) {
        Dialogs.show(parent, Dialogs.Kind.WARNING, "Warning", msg);
    }

    public static void error(Component parent, String msg) {
        Dialogs.show(parent, Dialogs.Kind.ERROR, "Something went wrong", msg);
    }

    public static void info(Component parent, String msg) {
        Dialogs.show(parent, Dialogs.Kind.INFO, "Success", msg);
    }

    /** Styled Yes/Cancel dialog. Returns true if the user confirms. */
    public static boolean confirm(Component parent, String msg, String title) {
        return Dialogs.confirm(parent, title, msg);
    }
}
