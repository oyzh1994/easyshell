package cn.oyzh.easyshell.sqlserver;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertTrue;

/**
 * SQL Server 模式限定架构守卫。
 * <p>
 * SQL Server 的 JDBC 连接无法切换会话默认模式（{@code setSchema} 是空实现），模式只能靠语句
 * 自带 {@code [模式].} 限定生效。因此所有把「库 + 模式」当作作用域的 SQL 执行入口，都必须
 * 经过 {@code ShellDdlHelper#qualifySchema}，否则对象会静默落到登录默认模式（通常是 dbo）。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class SqlServerSchemaScopeArchitectureTest {

    /**
     * 客户端源码路径
     */
    private static final Path CLIENT = Path.of("src/main/java/cn/oyzh/easyshell/sqlserver/ShellSqlServerClient.java");

    /**
     * 必须做模式注入的执行入口
     */
    private static final List<String> ENTRIES = List.of(
            "ShellSqlServerExecuteResult executeSingleSql(",
            "DBQueryResults<ShellSqlServerExecuteResult> executeSql(",
            "void executeSqlSimple(",
            "void executeTypeSql(");

    /**
     * 批量执行 SQL 的入口都带模式注入
     *
     * @throws Exception 异常
     */
    @Test
    public void executeEntriesQualifySchema() throws Exception {
        String source = this.stripComments(Files.readString(CLIENT));
        List<String> violations = new ArrayList<>();
        for (String entry : ENTRIES) {
            String body = this.methodBody(source, entry);
            if (body.isEmpty()) {
                violations.add("未找到执行入口：" + entry + "（守卫可能已失效）");
            } else if (!body.contains("ShellDdlHelper.qualifySchema")) {
                violations.add(entry + " 未经过 ShellDdlHelper.qualifySchema");
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 任何「带模式入参且按批次拆分」的执行入口都必须做模式注入
     * <p>
     * 防止将来新增「拆批次 → 直接执行」的入口绕过限定逻辑；不带模式入参的入口
     * （如 {@code executeSqlRaw}、{@code alertFunction}，其 SQL 由调用方或生成器自行限定）
     * 不在本条守卫范围内。
     *
     * @throws Exception 异常
     */
    @Test
    public void batchSplitsQualifySchema() throws Exception {
        String source = this.stripComments(Files.readString(CLIENT));
        Map<String, String> owners = this.enclosingMethods(source, "splitSqlServerBatches(");
        List<String> violations = new ArrayList<>();
        int scoped = 0;
        for (Map.Entry<String, String> entry : owners.entrySet()) {
            if (!entry.getKey().contains("schema")) {
                continue;
            }
            scoped++;
            if (!entry.getValue().contains("ShellDdlHelper.qualifySchema")) {
                violations.add(entry.getKey() + " 拆批次后未做模式注入");
            }
        }
        assertTrue("守卫未扫描到任何带模式的批次拆分，可能已失效", scoped > 0);
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 类型入口仍保留类型语义入口
     * <p>
     * {@code ShellTypeHelper#qualifySchema} 已收敛到通用实现，这里固定「类型走同一套规则」。
     *
     * @throws Exception 异常
     */
    @Test
    public void typeHelperDelegatesToSharedRule() throws Exception {
        Path typeHelper = Path.of("src/main/java/cn/oyzh/easyshell/db/type/ShellTypeHelper.java");
        String source = this.stripComments(Files.readString(typeHelper));
        assertTrue("类型模式补全未收敛到 ShellDdlHelper",
                source.contains("ShellDdlHelper.qualifySchema"));
    }

    /**
     * 查找方法内容
     *
     * @param source    源码，需先剥离注释
     * @param signature 方法签名片段
     * @return 方法内容，未找到返回空串
     */
    private String methodBody(String source, String signature) {
        int index = source.indexOf(signature);
        if (index < 0) {
            return "";
        }
        return this.bodyAt(source, index);
    }

    /**
     * 按花括号配对截取方法体
     *
     * @param source 源码
     * @param index  方法起始位置
     * @return 方法体
     */
    private String bodyAt(String source, int index) {
        int start = source.indexOf('{', index);
        if (start < 0) {
            return "";
        }
        int depth = 0;
        for (int i = start; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(index, i + 1);
            }
        }
        return "";
    }

    /**
     * 查找包含指定内容的所在方法（方法签名 → 方法体）
     *
     * @param source 源码，需先剥离注释
     * @param needle 内容
     * @return 所在方法
     */
    private Map<String, String> enclosingMethods(String source, String needle) {
        Map<String, String> result = new LinkedHashMap<>();
        int index = source.indexOf(needle);
        while (index >= 0) {
            int bodyStart = this.bodyStart(source, index);
            String signature = bodyStart < 0 ? "?" : this.signature(source, bodyStart);
            String body = bodyStart < 0 ? "" : this.bodyAt(source, bodyStart);
            result.put(signature, body);
            index = source.indexOf(needle, index + needle.length());
        }
        return result;
    }

    /**
     * 从命中位置向前回溯到所在方法体起点
     *
     * @param source 源码
     * @param index  命中位置
     * @return 方法体左花括号位置，未找到返回 -1
     */
    private int bodyStart(String source, int index) {
        int depth = 0;
        for (int i = index; i >= 0; i--) {
            char c = source.charAt(i);
            if (c == '}') {
                depth++;
            } else if (c == '{') {
                if (depth == 0) {
                    return i;
                }
                depth--;
            }
        }
        return -1;
    }

    /**
     * 方法声明的起始匹配模式（用于从命中位置回溯方法签名）
     */
    private static final Pattern METHOD_HEADER = Pattern.compile(
            "(?m)^    (?:@\\w+\\s+)*(?:public|protected|private)\\s[^;{]*\\(");

    /**
     * 提取方法签名（自上一个方法声明处到左花括号）
     *
     * @param source    源码
     * @param bodyStart 方法体左花括号位置
     * @return 方法声明（含参数列表）
     */
    private String signature(String source, int bodyStart) {
        Matcher matcher = METHOD_HEADER.matcher(source.substring(0, bodyStart));
        int start = -1;
        while (matcher.find()) {
            start = matcher.start();
        }
        return start < 0 ? "?" : source.substring(start, bodyStart).trim();
    }

    /**
     * 剥离块注释与行注释，避免已注释的旧实现被误判
     *
     * @param source 源码
     * @return 去掉注释后的源码
     */
    private String stripComments(String source) {
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "");
        stripped = stripped.replaceAll("(?m)^\\s*//.*$", "");
        return stripped.replaceAll("\\s//.*$", "");
    }
}
