import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class TmpDbRepair {
    private static final String URL = "jdbc:mysql://192.168.199.204:3306/h_oj?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai";

    public static void main(String[] args) throws Exception {
        try (Connection conn = DriverManager.getConnection(URL, "hoj", "hoj123456")) {
            conn.setAutoCommit(false);
            try {
                exec(conn, "DROP TABLE IF EXISTS problem_tag_backup_20260802");
                exec(conn, "CREATE TABLE problem_tag_backup_20260802 AS SELECT * FROM problem_tag");
                System.out.println("orphans before=" + scalar(conn,
                        "SELECT COUNT(*) FROM problem_tag pt LEFT JOIN tag t ON t.id = pt.tag_id WHERE t.id IS NULL"));

                String mapping = "SELECT '3000000000000000001' old_id, '2000000000000000001' new_id"
                        + " UNION ALL SELECT '3000000000000000002','2000000000000000004'"
                        + " UNION ALL SELECT '3000000000000000003','2000000000000000005'"
                        + " UNION ALL SELECT '3000000000000000004','2000000000000000003'"
                        + " UNION ALL SELECT '3000000000000000007','2000000000000000002'"
                        + " UNION ALL SELECT '3000000000000000008','2000000000000000013'"
                        + " UNION ALL SELECT '3000000000000000009','2000000000000000010'"
                        + " UNION ALL SELECT '3000000000000000011','2000000000000000007'"
                        + " UNION ALL SELECT '3000000000000000015','2000000000000000012'";
                int remapped = exec(conn, "UPDATE problem_tag pt JOIN (" + mapping + ") m ON pt.tag_id = m.old_id SET pt.tag_id = m.new_id");
                System.out.println("remapped=" + remapped);

                int inserted = exec(conn, "INSERT IGNORE INTO problem_tag (id, problem_id, tag_id) VALUES"
                        + " ('6000000000000000001','2000000000000000001','2000000000000000021'),"
                        + " ('6000000000000000002','2000000000000000002','2000000000000000021'),"
                        + " ('6000000000000000003','2000000000000000003','2000000000000000021'),"
                        + " ('6000000000000000004','2000000000000000004','2000000000000000021'),"
                        + " ('6000000000000000005','2000000000000000005','2000000000000000022'),"
                        + " ('6000000000000000006','2000000000000000006','2000000000000000022'),"
                        + " ('6000000000000000007','2000000000000000007','2000000000000000022'),"
                        + " ('6000000000000000008','2000000000000000008','2000000000000000022'),"
                        + " ('6000000000000000009','2000000000000000009','2000000000000000023'),"
                        + " ('6000000000000000010','20000000000000000010','2000000000000000023'),"
                        + " ('6000000000000000011','20000000000000000011','2000000000000000023'),"
                        + " ('6000000000000000012','20000000000000000012','2000000000000000023')");
                System.out.println("difficulty associations inserted=" + inserted);

                conn.commit();

                System.out.println("orphans after=" + scalar(conn,
                        "SELECT COUNT(*) FROM problem_tag pt LEFT JOIN tag t ON t.id = pt.tag_id WHERE t.id IS NULL"));
                System.out.println("problem_tag count after=" + scalar(conn, "SELECT COUNT(*) FROM problem_tag"));

                System.out.println("--- tags with association counts after ---");
                ResultSet rs = conn.createStatement().executeQuery(
                        "SELECT t.id, t.name, t.category, COUNT(pt.problem_id) AS cnt "
                        + "FROM tag t LEFT JOIN problem_tag pt ON pt.tag_id = t.id "
                        + "GROUP BY t.id, t.name, t.category ORDER BY t.category, t.name");
                while (rs.next()) {
                    System.out.println(rs.getString("id") + " | " + rs.getString("name")
                            + " | " + rs.getString("category") + " | cnt=" + rs.getInt("cnt"));
                }

                System.out.println("--- filter checks ---");
                filter(conn, "2000000000000000001", "数组");
                filter(conn, "2000000000000000021", "简单");
                filter(conn, "2000000000000000004", "哈希表");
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
