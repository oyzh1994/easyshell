package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.qa.QaDefaults;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * DB2 目录查询语句校验。
 * <p>
 * DB2 在 prepare 阶段就会校验表名与列名（SQLCODE=-204/-206），因此把客户端源码里
 * 所有针对 SYSCAT/SYSIBM 的语句抽出来逐条 prepare，可以在不启动界面、不构造连接管理器
 * 的情况下发现"列名写错"这类问题（例如 SYSCAT.TABCONST 并没有 CONSTTYPE 列）。
 * <p>
 * 未启动 DB2 时自动跳过。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class Db2CatalogSqlIntegrationTest {

    private static final Pattern TEXT_BLOCK = Pattern.compile("\"\"\"(.*?)\"\"\"", Pattern.DOTALL);

    private static final Pattern STRING_LITERAL = Pattern.compile("\"((?:[^\"\\\\\\n]|\\\\.)*)\"");

    private static final Pattern CONCAT_CHAIN = Pattern.compile(
            "\"((?:[^\"\\\\\\n]|\\\\.)*)\"(?:\\s*\\+\\s*\"(?:[^\"\\\\\\n]|\\\\.)*\")*");

    private static final List<String> STATEMENT_PREFIXES = List.of(
            "SELECT", "INSERT", "UPDATE", "DELETE", "MERGE", "VALUES", "WITH", "CALL", "CREATE", "DROP", "ALTER");

    private static String url;

    private static String user;

    private static String password;

    private static boolean available;

    /**
     * 检查Environment
     */
    @BeforeClass
    public static void checkEnvironment() {
        url = System.getProperty("db2.url", "jdbc:db2://127.0.0.1:15000/TESTDB");
        user = System.getProperty("db2.user", "db2inst1");
        password = System.getProperty("db2.password", "easyshell");
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("DB2");
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            available = connection.isValid(5);
        } catch (Exception ex) {
            available = false;
        }
    }

    /**
     * 源码中所有目录查询语句都必须能被 DB2 正常解析
     */
    @Test
    public void catalogStatementsArePreparable() throws Exception {
        Assume.assumeTrue("本地未启动 DB2，跳过目录语句校验", available);
        Path root = Paths.get("src/main/java/cn/oyzh/easyshell");
        assertTrue("未找到源码目录：" + root.toAbsolutePath(), Files.isDirectory(root));
        List<Statement> statements = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(root)) {
            for (Path file : stream.filter(p -> p.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                if (!source.contains("SYSCAT.") && !source.contains("SYSIBM.")) {
                    continue;
                }
                statements.addAll(this.extract(file, source));
            }
        }
        assertTrue("未抽取到任何目录查询语句", !statements.isEmpty());

        List<String> failures = new ArrayList<>();
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("DB2");
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            int checked = 0;
            for (Statement statement : statements) {
                if (!this.isPreparable(statement.sql())) {
                    continue;
                }
                checked++;
                try (PreparedStatement prepared = connection.prepareStatement(statement.sql())) {
                    // JCC 在 prepare 阶段不会校验列名，必须触发一次 describe
                    prepared.getParameterMetaData().getParameterCount();
                } catch (Exception ex) {
                    if (!this.isSyntaxError(ex)) {
                        // 权限不足、系统表禁止变更等非语法问题不计入
                        continue;
                    }
                    failures.add(statement.file() + " -> " + ex.getMessage()
                            + System.lineSeparator() + "    " + statement.head());
                }
            }
            // 抽取逻辑失效时（比如正则不匹配）也要让用例失败，避免空跑
            assertTrue("抽取的目录语句过少，疑似解析异常：" + checked, checked >= 30);
        }
        assertTrue("以下目录查询语句在 DB2 上无法解析："
                + System.lineSeparator() + String.join(System.lineSeparator(), failures), failures.isEmpty());
    }

    /**
     * 是否为语法/对象解析类错误
     * <ul>
     *     <li>-204：对象不存在</li>
     *     <li>-206：列名不存在</li>
     *     <li>-104：SQL 语法错误</li>
     *     <li>-007：语句包含非法字符</li>
     *     <li>-060：对象类型不匹配</li>
     * </ul>
     *
     * @param ex 参数
     */
    private boolean isSyntaxError(Exception ex) {
        String message = String.valueOf(ex.getMessage());
        return message.contains("SQLCODE=-204") || message.contains("SQLCODE=-206")
                || message.contains("SQLCODE=-104") || message.contains("SQLCODE=-007")
                || message.contains("SQLCODE=-060");
    }

    /**
     * 判断是否为Preparable
     *
     * @param sql SQL
     * @return 是否满足条件
     */
    private boolean isPreparable(String sql) {
        String text = sql.strip().toUpperCase(Locale.ROOT);
        if (!text.contains("SYSCAT.") && !text.contains("SYSIBM.")) {
            return false;
        }
        // 复合语句与例程体交给 DB2 的编译器，prepare 不作为校验手段
        if (text.startsWith("BEGIN") || text.contains("CREATE OR REPLACE")) {
            return false;
        }
        return STATEMENT_PREFIXES.stream().anyMatch(text::startsWith);
    }

    /**
     * 提取
     *
     * @param file 文件
     * @param source 来源
     * @return 结果集合
     */
    private List<Statement> extract(Path file, String source) {
        Set<String> unique = new LinkedHashSet<>();
        List<Statement> statements = new ArrayList<>();
        Matcher blocks = TEXT_BLOCK.matcher(source);
        List<int[]> blockSpans = new ArrayList<>();
        while (blocks.find()) {
            blockSpans.add(new int[]{blocks.start(), blocks.end()});
            if (this.isCommented(source, blocks.start())) {
                continue;
            }
            this.collect(file, blocks.group(1), unique, statements);
        }
        // 普通字符串拼接：去掉文本块后再匹配 "..." 与 "..." + "..." 形式
        StringBuilder rest = new StringBuilder(source);
        for (int[] span : blockSpans) {
            for (int i = span[0]; i < span[1]; i++) {
                rest.setCharAt(i, ' ');
            }
        }
        Matcher chains = CONCAT_CHAIN.matcher(rest);
        while (chains.find()) {
            if (this.isCommented(rest, chains.start())) {
                continue;
            }
            StringBuilder sql = new StringBuilder();
            Matcher literals = STRING_LITERAL.matcher(chains.group(0));
            while (literals.find()) {
                sql.append(literals.group(1));
            }
            this.collect(file, sql.toString(), unique, statements);
        }
        return statements;
    }

    /**
     * 收集
     *
     * @param file 文件
     * @param sql SQL
     * @param unique 参数
     * @param statements 参数
     */
    private void collect(Path file, String sql, Set<String> unique, List<Statement> statements) {
        String text = sql.strip();
        if (text.length() < 20) {
            return;
        }
        if (!text.contains("SYSCAT.") && !text.contains("SYSIBM.")) {
            return;
        }
        // 还原 Java 的格式占位符，避免 prepare 时报语法错误
        text = text.replace("%s", "NULL").replace("%d", "1").replace("%S", "NULL");
        if (!unique.add(text)) {
            return;
        }
        statements.add(new Statement(file.getFileName().toString(), text));
    }

    /**
     * 判断位置所在行是否属于注释（被注释掉的旧实现同样不该参与校验）
     *
     * @param source 来源
     * @param index 索引
     */
    private boolean isCommented(CharSequence source, int index) {
        int lineStart = index;
        while (lineStart > 0 && source.charAt(lineStart - 1) != '\n') {
            lineStart--;
        }
        String line = source.subSequence(lineStart, index).toString().stripLeading();
        return line.startsWith("//") || line.startsWith("*") || line.startsWith("* ");
    }

    private record Statement(String file, String sql) {
        /**
         * 获取head
         *
         * @return 结果字符串
         */
        String head() {
            return this.sql.lines().filter(line -> !line.isBlank()).findFirst().orElse("").strip();
        }
    }
}
