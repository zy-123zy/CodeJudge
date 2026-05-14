import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class TmpDbFinish {
    private static final String URL = "jdbc:mysql://192.168.199.204:3306/h_oj?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai";

    public static void main(String[] args) throws Exception {
        try (Connection conn = DriverManager.getConnection(URL, "hoj", "hoj123456")) {
            conn.setAutoCommit(false);
            try {
                System.out.println("orphans before=" + scalar(conn,
                        "SELECT COUNT(*) FROM problem_tag pt LEFT JOIN tag t ON t.id = pt.tag_id WHERE t.id IS NULL"));

                int updated = exec(conn,
                        "UPDATE problem_tag SET tag_id = '2000000000000000007' "
                        + "WHERE id IN ('5000000000000000007','50000000000000000021')");
                updated += exec(conn,
                        "UPDATE problem_tag SET tag_id = '2000000000000000012' "
                        + "WHERE id = '50000000000000000025'");
                System.out.println("remaining rows fixed=" + updated);

                conn.commit();

                System.out.println("orphans after=" + scalar(conn,
                        "SELECT COUNT(*) FROM problem_tag pt LEFT JOIN tag t ON t.id = pt.tag_id WHERE t.id IS NULL"));
                filter(conn, "2000000000000000007", "动态规划");
                filter(conn, "2000000000000000012", "队列");
                filter(conn, "2000000000000000001", "数组");
                filter(conn, "2000000000000000021", "简单");
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private static int exec(Connection conn, String sql) throws Exception {
        try (Statement st = conn.createStatement()) {
            return st.executeUpdate(sql);
        }
    }

    private static int scalar(Connection conn, String sql) throws Exception {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void filter(Connection conn, String tagId, String label) throws Exception {
        String sql = "SELECT p.title FROM problem p "
                + "INNER JOIN problem_tag pt ON p.id = pt.problem_id "
                + "WHERE p.is_deleted = 0 AND p.is_public = 1 AND pt.tag_id IN ('" + tagId + "') "
                + "GROUP BY p.id HAVING COUNT(DISTINCT pt.tag_id) = 1 ORDER BY p.create_time DESC";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            System.out.print(label + " filter ->");
            while (rs.next()) {
                System.out.print(" " + rs.getString(1));
            }
            System.out.println();
        }
    }
}
