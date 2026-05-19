import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class TmpDbQuery {
    private static final String URL = "jdbc:mysql://192.168.199.204:3306/h_oj?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai";

    public static void main(String[] args) throws Exception {
        try (Connection conn = DriverManager.getConnection(URL, "hoj", "hoj123456");
             Statement st = conn.createStatement()) {
            System.out.println("--- orphan problem_tag rows ---");
            ResultSet rs = st.executeQuery(
                    "SELECT pt.id, pt.problem_id, pt.tag_id, t.name "
                    + "FROM problem_tag pt LEFT JOIN tag t ON t.id = pt.tag_id "
                    + "WHERE t.id IS NULL ORDER BY pt.id");
            while (rs.next()) {
                System.out.println(rs.getString("id") + " | " + rs.getString("problem_id")
                        + " | " + rs.getString("tag_id") + " | " + rs.getString("name"));
            }

            System.out.println("--- rows for P4/P10/P12 ---");
            rs = st.executeQuery(
                    "SELECT id, problem_id, tag_id FROM problem_tag "
                    + "WHERE problem_id IN ('2000000000000000004','2000000000000000010','2000000000000000012') "
                    + "ORDER BY problem_id, id");
            while (rs.next()) {
                System.out.println(rs.getString("id") + " | " + rs.getString("problem_id")
                        + " | " + rs.getString("tag_id"));
            }

            System.out.println("--- target tags ---");
            rs = st.executeQuery(
                    "SELECT id, name, category FROM tag "
                    + "WHERE id IN ('2000000000000000007','2000000000000000012')");
            while (rs.next()) {
                System.out.println(rs.getString("id") + " | " + rs.getString("name")
                        + " | " + rs.getString("category"));
            }
        }
    }
}
