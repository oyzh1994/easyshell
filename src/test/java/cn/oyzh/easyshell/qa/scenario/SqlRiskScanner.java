package cn.oyzh.easyshell.qa.scenario;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * SQL 预览风险扫描（测试侧 lint）。
 *
 * <p>参考 Atlas migrate lint / Bytebase SQL Review 的规则码思路，把「能执行」
 * 与「是否安全」分开验证。这里只扫描表设计页生成的预览 SQL，不执行、不改动
 * 产品代码；规则按方言开关启用，避免把 H2/SQLite 不支持的能力误判为缺陷。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class SqlRiskScanner {

    /**
     * 风险发现：规则码 + 严重度 + 说明。
     */
    public record Finding(String code, String severity, String message) {
    }

    private static final Pattern DROP_OBJECT = Pattern.compile(
            "\\bDROP\\s+(TABLE|COLUMN)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern RENAME_OBJECT = Pattern.compile(
            "\\bRENAME\\s+(TABLE|COLUMN)\\b|\\bRENAME\\s+TO\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern DML = Pattern.compile(
            "\\b(INSERT|UPDATE|DELETE)\\b", Pattern.CASE_INSENSITIVE);

    private SqlRiskScanner() {
    }

    /**
     * 扫描预览 SQL。
     *
     * @param sql      预览 SQL
     * @param postgres 是否启用 PostgreSQL 专项规则
     * @return 风险发现列表
     */
    public static List<Finding> scan(String sql, boolean postgres) {
        List<Finding> findings = new ArrayList<>();
        if (sql == null || sql.isBlank()) {
            return findings;
        }
        Set<String> codes = new LinkedHashSet<>();
        if (DROP_OBJECT.matcher(sql).find()) {
            add(findings, codes, "DS103", "ERROR", "检测到 DROP TABLE / DROP COLUMN，需确认数据保留契约");
        }
        if (RENAME_OBJECT.matcher(sql).find()) {
            add(findings, codes, "BC101", "WARNING", "检测到 RENAME，需确认应用兼容性");
        }
        for (String raw : sql.split(";")) {
            String statement = raw.trim();
            if (statement.isEmpty()) {
                continue;
            }
            String upper = statement.toUpperCase(Locale.ROOT);
            boolean alter = upper.startsWith("ALTER");
            if (alter && upper.contains("NOT NULL") && !upper.contains("DEFAULT")) {
                add(findings, codes, "MF103", "WARNING", "新增 NOT NULL 列且无 DEFAULT，历史行可能失败或触发全表回填");
            }
            if (postgres && upper.startsWith("CREATE INDEX") && !upper.contains("CONCURRENTLY")) {
                add(findings, codes, "PG101", "WARNING", "PostgreSQL 建索引未使用 CONCURRENTLY，可能阻塞写入");
            }
            boolean ddl = alter || upper.startsWith("CREATE") || upper.startsWith("DROP");
            if (ddl && DML.matcher(statement).find()) {
                add(findings, codes, "TX101", "ERROR", "同一语句片段混用 DDL 与 DML，部分引擎不支持事务性 DDL");
            }
        }
        return findings;
    }

    /**
     * 是否存在指定规则码。
     */
    public static boolean hasCode(List<Finding> findings, String code) {
        return findings.stream().anyMatch(finding -> code.equals(finding.code()));
    }

    private static void add(List<Finding> findings, Set<String> codes,
                            String code, String severity, String message) {
        if (codes.add(code)) {
            findings.add(new Finding(code, severity, message));
        }
    }
}
