import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * One shared query used by the Trial Balance, Adjusted Trial Balance,
 * Income Statement and Balance Sheet: "total debits and credits per account
 * between two dates".
 */
public class Reports {

    /** Totals for one account. */
    public record Balance(String code, String name, String type, String normal,
                          double debit, double credit) {
        /** debit minus credit (positive = debit balance, negative = credit balance) */
        public double net() { return debit - credit; }
    }

    /**
     * @param from             first date included (YYYY-MM-DD)
     * @param to               last date included (YYYY-MM-DD)
     * @param includeAdjusting false = regular transactions only (unadjusted),
     *                         true  = regular + adjusting entries (adjusted)
     */
    public static List<Balance> load(String from, String to, boolean includeAdjusting) throws SQLException {
        String sql = "SELECT a.code, a.name, a.type, a.normal, "
                + "COALESCE(SUM(x.debit), 0), COALESCE(SUM(x.credit), 0) "
                + "FROM accounts a "
                + "LEFT JOIN ( "
                + "   SELECT jl.account_code, jl.debit, jl.credit "
                + "   FROM journal_lines jl JOIN journal_entries e ON e.id = jl.entry_id "
                + "   WHERE e.entry_date BETWEEN ? AND ? "
                + "   AND (? = 1 OR e.entry_type = 'REGULAR') "
                + ") x ON x.account_code = a.code "
                + "GROUP BY a.code, a.name, a.type, a.normal ORDER BY a.code";

        List<Balance> list = new ArrayList<>();
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, from);
            ps.setString(2, to);
            ps.setInt(3, includeAdjusting ? 1 : 0);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Balance(rs.getString(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getDouble(5), rs.getDouble(6)));
                }
            }
        }
        return list;
    }
}
