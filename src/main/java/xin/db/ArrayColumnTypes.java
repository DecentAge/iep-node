package xin.db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ArrayColumnTypes {

    public static final Map<String, String> EXPECTED;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("POLL.OPTIONS", "VARCHAR");
        m.put("SHUFFLING.RECIPIENT_PUBLIC_KEYS", "VARBINARY");
        m.put("SHUFFLING_PARTICIPANT.BLAME_DATA", "VARBINARY");
        m.put("SHUFFLING_PARTICIPANT.KEY_SEEDS", "VARBINARY");
        m.put("SHUFFLING_DATA.DATA", "VARBINARY");
        m.put("ACCOUNT_CONTROL_PHASING.WHITELIST", "BIGINT");
        EXPECTED = java.util.Collections.unmodifiableMap(m);
    }

    private ArrayColumnTypes() {}

    public static String expected(String table, String column) {
        return EXPECTED.get(table.toUpperCase() + "." + column.toUpperCase());
    }

    static String infoSchemaName(String ddlType) {
        switch (ddlType) {
            case "VARBINARY": return "BINARY VARYING";
            case "VARCHAR": return "CHARACTER VARYING";
            default: return ddlType;
        }
    }

    public static Map<String, String> elementTypes(Connection con) throws SQLException {
        Map<String, String> result = new HashMap<>();
        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT c.TABLE_NAME, c.COLUMN_NAME, e.DATA_TYPE "
                     + "FROM INFORMATION_SCHEMA.COLUMNS c LEFT JOIN INFORMATION_SCHEMA.ELEMENT_TYPES e "
                     + "ON e.OBJECT_SCHEMA = c.TABLE_SCHEMA AND e.OBJECT_NAME = c.TABLE_NAME "
                     + "AND e.OBJECT_TYPE = 'TABLE' AND e.COLLECTION_TYPE_IDENTIFIER = c.DTD_IDENTIFIER "
                     + "WHERE c.TABLE_SCHEMA = 'PUBLIC' AND c.DATA_TYPE = 'ARRAY'")) {
            while (rs.next()) {
                result.put(rs.getString(1) + "." + rs.getString(2), rs.getString(3));
            }
        }
        return result;
    }

    public static List<String> mismatches(Connection con) throws SQLException {
        Map<String, String> actual = elementTypes(con);
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, String> e : EXPECTED.entrySet()) {
            if (!actual.containsKey(e.getKey())) {
                continue;
            }
            String want = infoSchemaName(e.getValue());
            String have = actual.get(e.getKey());
            if (!want.equals(have)) {
                result.add(e.getKey() + " (expected " + want + ", found " + have + ")");
            }
        }
        return result;
    }

    public static boolean isWrong(Connection con, String key) throws SQLException {
        String have = elementTypes(con).get(key);
        return have != null && !infoSchemaName(EXPECTED.get(key)).equals(have);
    }
}
