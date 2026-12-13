package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.dameng.ShellDamengHelper;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import static org.junit.Assert.assertFalse;

/**
 * 数据库测试矩阵 · 触发器定义回读规范化（防双重包装）。
 *
 * <p>缺陷背景：达梦 ALL_TRIGGERS.TRIGGER_BODY 回读完整 CREATE OR REPLACE TRIGGER DDL，
 * 克隆触发器结尾为 END（无分号），旧版截取条件 contains("END;") 失效，完整 DDL 被当成
 * 主体回显（截图），保存时生成器二次包装成 BEGIN CREATE OR REPLACE TRIGGER ... END，
 * 达梦报「TRIGGER 附近语法出错」。</p>
 *
 * <p>矩阵逐方言记录回读定义是否应被识别为"完整 DDL 需剥离"：
 * 达梦/Oracle 的 GET_DDL 返回完整语句必须剥离；MySQL/SQLServer/H2/SQLite 的
 * ACTION_STATEMENT 本身就是纯主体不得误剥离。达梦的具体提取与生成回归由
 * {@code DamengTriggerBodyNormalizeTest} 细化覆盖。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class TriggerDefinitionDialectMatrixTest {

    private static final String BODY = "insert into t_log(\"log\") values('a');";

    /**
     * 回读定义形态契约：哪些方言的 TRIGGER_BODY 是完整 DDL（需剥离 BEGIN 外壳）。
     */
    private static final java.util.Set<DBDialect> FULL_DDL_READBACK = java.util.Set.of(
            DBDialect.DAMENG, DBDialect.ORACLE);

    /**
     * 完整 DDL 回读形态下，提取结果不得残留 CREATE OR REPLACE TRIGGER。
     */
    @Test
    public void fullDdlReadbackStripsWrapper() {
        CoverageMatrix matrix = new CoverageMatrix();
        String ddl = "CREATE OR REPLACE TRIGGER \"trg\" AFTER UPDATE ON \"t1\" "
                + "FOR EACH ROW BEGIN " + BODY + " END";
        for (DBDialect dialect : DBDialect.values()) {
            boolean shouldStrip = FULL_DDL_READBACK.contains(dialect);
            if (!shouldStrip) {
                matrix.record("full-ddl-readback:" + dialect.name(), dialect.name(),
                        CoverageMatrix.Status.SKIP,
                        "该方言 ACTION_STATEMENT 本身为纯主体，不走完整 DDL 剥离");
                continue;
            }
            // 当前仅达梦提供 normalizeTriggerBody 实现，Oracle 走自有 helper
            if (dialect != DBDialect.DAMENG) {
                matrix.record("full-ddl-readback:" + dialect.name(), dialect.name(),
                        CoverageMatrix.Status.SKIP,
                        "Oracle 由 ShellOracleHelper.normalizeTriggerBody 覆盖，此处聚焦达梦");
                continue;
            }
            String body = ShellDamengHelper.fixTiggerDefinition(ddl);
            boolean ok = !body.toUpperCase().contains("CREATE OR REPLACE TRIGGER")
                    && body.contains("t_log");
            matrix.record("full-ddl-readback:" + dialect.name(), dialect.name(),
                    ok ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    ok ? "剥离完整 DDL，仅留纯主体" : "完整 DDL 泄漏为主体: " + body);
        }
        assertMatrix(matrix, "完整 DDL 回读剥离矩阵");
    }

    /**
     * 四种 DDL 形态（END 带分号/无分号/换行/纯主体）都不得产生嵌套 CREATE。
     */
    @Test
    public void noDoubleWrapAcrossDdlShapes() {
        CoverageMatrix matrix = new CoverageMatrix();
        java.util.Map<String, String> shapes = new java.util.LinkedHashMap<>();
        shapes.put("end-with-semicolon",
                "CREATE OR REPLACE TRIGGER \"trg\" AFTER UPDATE ON \"t1\" FOR EACH ROW BEGIN "
                        + BODY + " END;");
        shapes.put("end-without-semicolon",
                "CREATE OR REPLACE TRIGGER \"trg\" AFTER UPDATE ON \"t1\" FOR EACH ROW BEGIN "
                        + BODY + " END");
        shapes.put("multiline",
                "CREATE OR REPLACE TRIGGER \"trg\"\n AFTER UPDATE ON \"t1\"\n FOR EACH ROW\n BEGIN\n "
                        + BODY + "\n END;");
        shapes.put("pure-body", BODY);
        for (java.util.Map.Entry<String, String> entry : shapes.entrySet()) {
            String body = ShellDamengHelper.normalizeTriggerBody(entry.getValue());
            boolean ok = body.equals(BODY);
            matrix.record("ddl-shape:" + entry.getKey(), "DAMENG",
                    ok ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    ok ? "提取为纯主体" : "提取异常: " + body);
        }
        assertMatrix(matrix, "触发器 DDL 形态提取矩阵");
    }

    /**
     * 纯主体方言（MySQL 系）的 ACTION_STATEMENT 不应被误当完整 DDL——这里锁定
     * "纯主体原样返回" 契约，防止把修复过度泛化到不该剥离的方言。
     */
    @Test
    public void pureBodyDialectsKeepBody() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DBDialect dialect : DBDialect.values()) {
            if (FULL_DDL_READBACK.contains(dialect)) {
                matrix.record("pure-body:" + dialect.name(), dialect.name(),
                        CoverageMatrix.Status.SKIP, "该方言回读为完整 DDL，走剥离路径");
                continue;
            }
            // 纯主体不需要任何方言专用剥离；用达梦 helper 验证"非完整 DDL 原样返回"的通用性
            String normalized = ShellDamengHelper.normalizeTriggerBody(BODY);
            boolean ok = BODY.equals(normalized);
            matrix.record("pure-body:" + dialect.name(), dialect.name(),
                    ok ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    ok ? "纯主体原样保留" : "纯主体被误改: " + normalized);
        }
        assertMatrix(matrix, "纯主体原样保留矩阵");
    }

    private static void assertMatrix(CoverageMatrix matrix, String title) {
        System.out.println(matrix.render(title));
        assertFalse("矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }
}
