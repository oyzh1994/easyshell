import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * HSQLDB container helper.
 * Supports running SQL/PSM scripts with BEGIN ATOMIC ... END blocks and single SQL statements.
 */
public final class HsqldbTool {

    private HsqldbTool() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            throw new IllegalArgumentException("usage: HsqldbTool init <url> <user> <password> <script> | exec <url> <user> <password> <sql>");
        }
        String mode = args[0];
        if ("init".equalsIgnoreCase(mode) && args.length == 5) {
            runInit(args[1], args[2], args[3], args[4]);
            return;
        }
        if ("exec".equalsIgnoreCase(mode) && args.length >= 5) {
            StringBuilder sql = new StringBuilder();
            for (int i = 4; i < args.length; i++) {
                if (i > 4) {
                    sql.append(' ');
                }
                sql.append(args[i]);
            }
            runExec(args[1], args[2], args[3], sql.toString());
            return;
        }
        throw new IllegalArgumentException("usage: HsqldbTool init <url> <user> <password> <script> | exec <url> <user> <password> <sql>");
    }

    private static void runInit(String url, String user, String password, String scriptPath) throws Exception {
        String script = Files.readString(Path.of(scriptPath), StandardCharsets.UTF_8);
        List<String> statements = split(script);
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            connection.setAutoCommit(true);
            int index = 0;
            for (String sql : statements) {
                index++;
                String trimmed = sql.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try (Statement statement = connection.createStatement()) {
                    statement.execute(trimmed);
                } catch (Exception ex) {
                    throw new IllegalStateException("HSQLDB init failed at statement " + index
                            + ": " + trimmed, ex);
                }
            }
        }
        System.out.println("HSQLDB init completed: " + statements.size() + " statements");
    }

    private static void runExec(String url, String user, String password, String sql) throws Exception {
        String statementSql = sql.trim();
        while (statementSql.endsWith(";")) {
            statementSql = statementSql.substring(0, statementSql.length() - 1).trim();
        }
        try (Connection connection = DriverManager.getConnection(url, user, password);
             Statement statement = connection.createStatement()) {
            boolean hasResult = statement.execute(statementSql);
            if (!hasResult) {
                System.out.println("update=" + statement.getUpdateCount());
                return;
            }
            try (ResultSet resultSet = statement.getResultSet()) {
                ResultSetMetaData metaData = resultSet.getMetaData();
                int count = metaData.getColumnCount();
                StringBuilder header = new StringBuilder();
                for (int i = 1; i <= count; i++) {
                    if (i > 1) {
                        header.append(" | ");
                    }
                    header.append(metaData.getColumnLabel(i));
                }
                System.out.println(header);
                while (resultSet.next()) {
                    StringBuilder row = new StringBuilder();
                    for (int i = 1; i <= count; i++) {
                        if (i > 1) {
                            row.append(" | ");
                        }
                        row.append(resultSet.getString(i));
                    }
                    System.out.println(row);
                }
            }
        }
    }

    private static List<String> split(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean singleQuote = false;
        boolean doubleQuote = false;
        boolean lineComment = false;
        int blockDepth = 0;
        int length = script.length();
        for (int i = 0; i < length; i++) {
            char ch = script.charAt(i);
            if (lineComment) {
                current.append(ch);
                if (ch == '\n') {
                    lineComment = false;
                }
                continue;
            }
            if (singleQuote) {
                current.append(ch);
                if (ch == '\'') {
                    if (i + 1 < length && script.charAt(i + 1) == '\'') {
                        current.append(script.charAt(++i));
                    } else {
                        singleQuote = false;
                    }
                }
                continue;
            }
            if (doubleQuote) {
                current.append(ch);
                if (ch == '"') {
                    if (i + 1 < length && script.charAt(i + 1) == '"') {
                        current.append(script.charAt(++i));
                    } else {
                        doubleQuote = false;
                    }
                }
                continue;
            }
            if (ch == '-' && i + 1 < length && script.charAt(i + 1) == '-') {
                lineComment = true;
                current.append(ch).append(script.charAt(++i));
                continue;
            }
            if (ch == '\'') {
                singleQuote = true;
                current.append(ch);
                continue;
            }
            if (ch == '"') {
                doubleQuote = true;
                current.append(ch);
                continue;
            }
            if (Character.isLetter(ch) || ch == '_') {
                int start = i;
                while (i + 1 < length) {
                    char next = script.charAt(i + 1);
                    if (!Character.isLetterOrDigit(next) && next != '_') {
                        break;
                    }
                    i++;
                }
                String word = script.substring(start, i + 1).toUpperCase(Locale.ROOT);
                if ("BEGIN".equals(word)) {
                    blockDepth++;
                } else if ("END".equals(word) && blockDepth > 0) {
                    blockDepth--;
                }
                current.append(script, start, i + 1);
                continue;
            }
            if (ch == ';' && blockDepth == 0) {
                addStatement(statements, current);
                continue;
            }
            current.append(ch);
        }
        addStatement(statements, current);
        return statements;
    }

    private static void addStatement(List<String> statements, StringBuilder current) {
        String sql = current.toString().trim();
        boolean meaningful = false;
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                meaningful = true;
                break;
            }
        }
        if (meaningful) {
            statements.add(sql);
        }
        current.setLength(0);
    }
}
