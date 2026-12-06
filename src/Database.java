import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Shared database helper (SQLite). Needs the sqlite-jdbc driver on the classpath.
 * The database file "accounting_uacs.db" is created next to the app the first time it runs.
 */
public class Database {

    private static final String URL = "jdbc:sqlite:accounting_uacs.db";

    public static Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(URL);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON"); // make SQLite enforce the REFERENCES below
        }
        return c;
    }

    /** Creates the tables if needed and loads the preset UACS chart of accounts. */
    public static void init() throws SQLException {
        try (Connection c = connect()) {
            try (Statement s = c.createStatement()) {
                s.execute("CREATE TABLE IF NOT EXISTS accounts ("
                        + "code TEXT PRIMARY KEY, "          // UACS object code, unique
                        + "name TEXT NOT NULL, "
                        + "type TEXT NOT NULL, "             // ASSET, LIABILITY, EQUITY, INCOME, EXPENSE
                        + "normal TEXT NOT NULL, "           // DEBIT or CREDIT (the side that increases it)
                        + "active INTEGER NOT NULL DEFAULT 1)");
                s.execute("CREATE TABLE IF NOT EXISTS journal_entries ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "entry_date TEXT NOT NULL, "       // YYYY-MM-DD
                        + "description TEXT NOT NULL, "
                        + "entry_type TEXT NOT NULL DEFAULT 'REGULAR')"); // REGULAR or ADJUSTING
                s.execute("CREATE TABLE IF NOT EXISTS journal_lines ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "entry_id INTEGER NOT NULL REFERENCES journal_entries(id), "
                        + "account_code TEXT NOT NULL REFERENCES accounts(code), "
                        + "debit REAL NOT NULL DEFAULT 0, "
                        + "credit REAL NOT NULL DEFAULT 0)");
            }
            // Load the preset chart. INSERT OR IGNORE = skip accounts that are already there.
            c.setAutoCommit(false);
            try (PreparedStatement ins = c.prepareStatement(
                    "INSERT OR IGNORE INTO accounts(code, name, type, normal, active) VALUES(?,?,?,?,1)")) {
                for (String[] a : Chart.ACCOUNTS) {
                    ins.setString(1, a[0]);
                    ins.setString(2, a[1]);
                    ins.setString(3, a[2]);
                    ins.setString(4, a[3]);
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            c.commit();
        }
    }

    /**
     * Saves one journal entry with its two lines (one debit, one credit).
     * Either both lines are saved or neither is (commit / rollback).
     */
    public static void postEntry(String date, String description, String entryType,
                                 String debitCode, String creditCode, double amount) throws SQLException {
        try (Connection c = connect()) {
            c.setAutoCommit(false);                          // begin DB transaction
            try {
                long entryId;
                try (PreparedStatement e = c.prepareStatement(
                        "INSERT INTO journal_entries(entry_date, description, entry_type) VALUES(?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    e.setString(1, date);
                    e.setString(2, description);
                    e.setString(3, entryType);
                    e.executeUpdate();
                    try (ResultSet keys = e.getGeneratedKeys()) {
                        keys.next();
                        entryId = keys.getLong(1);
                    }
                }
                try (PreparedStatement l = c.prepareStatement(
                        "INSERT INTO journal_lines(entry_id, account_code, debit, credit) VALUES(?,?,?,?)")) {
                    l.setLong(1, entryId);                   // debit line
                    l.setString(2, debitCode);
                    l.setDouble(3, amount);
                    l.setDouble(4, 0);
                    l.executeUpdate();

                    l.setLong(1, entryId);                   // credit line
                    l.setString(2, creditCode);
                    l.setDouble(3, 0);
                    l.setDouble(4, amount);
                    l.executeUpdate();
                }
                c.commit();                                  // saved ok -> commit
            } catch (SQLException ex) {
                c.rollback();                                // saved not ok -> rollback
                throw ex;
            }
        }
    }
}
