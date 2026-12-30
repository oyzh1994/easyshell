package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 数据库测试矩阵 · 外键修改失败后旧定义保持。
 *
 * <p>缺陷背景：达梦表设计页把外键更新策略改成 {@code SET DEFAULT}，但外键列没有默认值。
 * 改表批次先 {@code DROP CONSTRAINT} 成功，随后 {@code ADD CONSTRAINT ... ON UPDATE SET DEFAULT}
 * 报「对象[t1_id]缺省值不存在」；达梦 DDL 隐式提交使 rollback 无效，旧外键被删且新外键未建 →
 * 外键丢失。再次保存时 DROP 旧名报「无效的约束名」。</p>
 *
 * <p>本矩阵锁定三点：①9 方言都能按各自标识符规则生成外键 ADD 语句；②失败补偿捕获的是
 * 保存前的原始策略（绝不是导致失败的 SET DEFAULT），各方言通用；③DDL 隐式提交方言在批次
 * 失败后按快照重建被 DROP 的外键、并以 suppressed 保留根因（达梦/Oracle/MySQL/MariaDB
 * 已接线，其余方言 SKIP）。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ForeignKeyFailureDialectMatrixTest {

    private static final List<DBDialect> DIALECTS = List.of(
            DBDialect.DAMENG, DBDialect.ORACLE, DBDialect.DB2,
            DBDialect.POSTGRESQL, DBDialect.MYSQL, DBDialect.MARIADB, DBDialect.TIDB, DBDialect.GREATSQL, DBDialect.DOLT,
            DBDialect.SQLSERVER, DBDialect.SQLITE, DBDialect.H2, DBDialect.IRIS);

    /**
     * 9 方言按各自标识符规则生成外键 ADD 语句。
     */
    @Test
    public void foreignKeyAddSqlDialectMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DBDialect dialect : DIALECTS) {
            DamengForeignKey fk = fk("fk_matrix", "child", "parent", dialect);
            String sql = ShellDdlHelper.foreignKeyAddSql(fk, dialect, false);
            boolean ok = sql.contains("ADD CONSTRAINT " + DBUtil.wrap("fk_matrix", dialect))
                    && sql.contains("FOREIGN KEY (" + DBUtil.wrap("pid", dialect) + ")")
                    && sql.contains("REFERENCES " + DBUtil.wrap("DEMO", "parent", dialect))
                    && sql.contains("ON DELETE CASCADE")
                    && sql.contains("ON UPDATE NO ACTION");
            matrix.record("fk-add-sql", dialect.name(),
                    ok ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    ok ? "按方言标识符规则生成 ADD CONSTRAINT" : "ADD 语句不符:\n" + sql);
        }
        System.out.println(matrix.render("Foreign key ADD SQL by dialect"));
        assertFalse("外键 ADD 方言矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 失败补偿捕获保存前的原始策略（绝不能是 SET DEFAULT），各方言通用。
     */
    @Test
    public void captureOriginalPolicyMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DBDialect dialect : DIALECTS) {
            // 直接构建：首次 setUpdatePolicy(CASCADE) 即把 CASCADE 记入原始快照（模型只在首次赋值记录原始值）。
            // 注意：复现真机加载路径——外键对象自身不填 schema/tableName，表名限定只来自表级 param。
            DamengForeignKey fk = new DamengForeignKey("fk_2ba96");
            fk.setReferencedDatabase("DEMO");
            fk.setReferencedTable("t1");
            fk.setColumns(List.of("t1_id"));
            fk.setReferencedColumns(List.of("id"));
            fk.setDeletePolicy("CASCADE");
            fk.setUpdatePolicy("CASCADE");
            fk.initStatus();
            // 用户改成 SET DEFAULT，引发 ADD 失败
            fk.setUpdatePolicy("SET DEFAULT");

            // 表级参数来自 DBTableAlertParam：dbName/schema/tableName
            Map<String, String[]> backup = ShellDdlHelper.captureDroppedForeignKeys(
                    List.of(fk), dialect, "DB", "DEMO", "object_test");
            String[] snapshot = backup.getOrDefault("fk_2ba96", new String[]{"", "", ""});
            String sql = snapshot[2];
            // 表名必须用表级 schema 限定（缺限定会在达梦报「无效的表或视图名[object_test]」导致补偿失败）
            String expectedTable = DBUtil.wrap("DEMO", "object_test", dialect);
            boolean ok = backup.size() == 1
                    && snapshot[0].equals("DB") && snapshot[1].equals("DEMO")
                    && sql.contains("ALTER TABLE " + expectedTable)
                    && sql.contains("ON UPDATE CASCADE")
                    && !sql.toUpperCase().contains("SET DEFAULT");
            matrix.record("fk-capture-original-policy", dialect.name(),
                    ok ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    ok ? "补偿快照保留旧策略 CASCADE、表名用表级 schema 限定"
                            : "快照未保留旧策略或表名缺 schema 限定:\n" + sql);
        }
        System.out.println(matrix.render("Foreign key capture original policy by dialect"));
        assertFalse("外键原始策略捕获矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * DDL 隐式提交方言批次失败后按快照重建被 DROP 的外键，恢复失败以 suppressed 附加。
     * 补偿接线覆盖达梦/Oracle/MySQL/MariaDB，其余方言 SKIP。
     */
    @Test
    public void ddlImplicitCommitFailureRestoreMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DBDialect dialect : DIALECTS) {
            boolean wired = dialect == DBDialect.DAMENG || dialect == DBDialect.ORACLE
                    || dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB || dialect == DBDialect.TIDB || dialect == DBDialect.GREATSQL
                    || dialect == DBDialect.DOLT;
            if (!wired) {
                matrix.record("fk-failure-restore", dialect.name(),
                        CoverageMatrix.Status.SKIP, "该方言无需 DROP 旧外键后重建，未接线失败补偿");
                continue;
            }
            RecordingClient client = new RecordingClient();
            String oldSql = "ALTER TABLE \"DEMO\".\"object_test\" ADD CONSTRAINT \"fk_2ba96\" "
                    + "FOREIGN KEY (\"t1_id\") REFERENCES \"DEMO\".\"t1\" (\"id\") "
                    + "ON DELETE CASCADE ON UPDATE CASCADE;";
            String badSql = oldSql.replace("fk_2ba96", "fk_bad");
            client.failOnSql = badSql;
            Map<String, String[]> backup = new LinkedHashMap<>();
            backup.put("fk_bad", new String[]{"DB", "DEMO", badSql});
            backup.put("fk_2ba96", new String[]{"DB", "DEMO", oldSql});

            RuntimeException primary = new RuntimeException("save failed: 对象[t1_id]缺省值不存在");
            ShellDdlHelper.restoreForeignKeys(client, backup, primary);

            boolean lostRestored = client.restored.stream().anyMatch(s -> s.contains("fk_2ba96"));
            boolean suppressed = primary.getSuppressed().length == 1;
            boolean rootKept = primary.getMessage().contains("缺省值不存在");
            boolean ok = lostRestored && suppressed && rootKept;
            matrix.record("fk-failure-restore", dialect.name(),
                    ok ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    ok ? "丢失外键重建 + suppressed 保留根因"
                            : "丢失外键=" + lostRestored + ", suppressed=" + suppressed + ", 根因=" + rootKept);
        }
        System.out.println(matrix.render("DDL implicit commit foreign key failure restore"));
        assertFalse("外键失败恢复矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    // ===== helpers =====

    private static DamengForeignKey fk(String name, String tableName, String refTable, DBDialect dialect) {
        DamengForeignKey fk = new DamengForeignKey(name);
        fk.setSchema("DEMO");
        fk.setDbName("DB");
        fk.setTableName(tableName);
        fk.setReferencedDatabase("DEMO");
        fk.setReferencedTable(refTable);
        fk.setColumns(List.of("pid"));
        fk.setReferencedColumns(List.of("id"));
        fk.setDeletePolicy("CASCADE");
        fk.setUpdatePolicy("NO ACTION");
        return fk;
    }

    /**
     * 记录 executeSqlList 调用、可注入失败的最小 DBClient 实现。
     */
    private static class RecordingClient implements DBClient {
        private final List<String> restored = new ArrayList<>();
        private String failOnSql;

        @Override
        public void executeSqlList(String database, String schema, List<String> sqlList) {
            for (String sql : sqlList) {
                if (sql.equals(failOnSql)) {
                    throw new IllegalStateException("restore failed: " + sql);
                }
                restored.add("restore:" + database + "/" + schema + "/" + sql);
            }
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.DAMENG;
        }

        @Override
        public DBConnManager getConnManager() {
            return null;
        }

        @Override
        public Map<String, Object> getProperties() {
            return null;
        }

        @Override
        public boolean isReadonly() {
            return false;
        }

        @Override
        public void printSql(String sql) {
        }

        @Override
        public String selectProduct() {
            return null;
        }

        @Override
        public String selectVersion() {
            return null;
        }
    }
}
