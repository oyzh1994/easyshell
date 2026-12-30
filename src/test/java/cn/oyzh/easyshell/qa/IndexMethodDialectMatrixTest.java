package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 数据库测试矩阵 · 索引方法按方言生成。
 *
 * <p>缺陷背景：设计页曾把所有数据库支持的索引方法（BTREE/HASH/BITMAP/CLUSTER/FULLTEXT/
 * SPATIAL/FUNCTION）一次性当作 {@code CREATE <METHOD> INDEX} 前缀生成，达梦对
 * {@code CREATE HASH INDEX} 报语法错误。索引方法必须按方言的实际 DDL 能力裁剪。</p>
 *
 * <p>本矩阵对 9 个方言逐一记录「哪些方法可作 CREATE INDEX 前缀」，锁定各方言能力边界，
 * 杜绝把 A 方言的方法套到 B 方言。达梦的具体 DDL/SQL 生成与失败补偿编排由
 * {@code DamengIndexMethodTest} 细化覆盖。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class IndexMethodDialectMatrixTest {

    /**
     * 各方言允许作为 CREATE INDEX 前缀的方法（与 ShellIndexHelper 能力表对照）。
     */
    private static final Map<DBDialect, List<String>> ALLOWED = new LinkedHashMap<>();
    private static final Map<DBDialect, List<String>> FORBIDDEN = new LinkedHashMap<>();

    static {
        ALLOWED.put(DBDialect.DAMENG, List.of("BITMAP", "CLUSTER", "SPATIAL"));
        ALLOWED.put(DBDialect.ORACLE, List.of("BITMAP"));
        ALLOWED.put(DBDialect.DB2, List.of("CLUSTER", "CLUSTERED"));
        ALLOWED.put(DBDialect.MYSQL, List.of());
        ALLOWED.put(DBDialect.MARIADB, List.of());
        ALLOWED.put(DBDialect.TIDB, List.of());
        ALLOWED.put(DBDialect.DOLT, List.of());
        ALLOWED.put(DBDialect.GREATSQL, List.of());
        ALLOWED.put(DBDialect.POSTGRESQL, List.of());
        ALLOWED.put(DBDialect.SQLSERVER, List.of());
        ALLOWED.put(DBDialect.SQLITE, List.of());
        ALLOWED.put(DBDialect.H2, List.of());
        ALLOWED.put(DBDialect.IRIS, List.of("BITMAP"));

        // 达梦被明确禁止的前缀（含本次缺陷的 HASH）
        FORBIDDEN.put(DBDialect.DAMENG, List.of("HASH", "FULLTEXT", "FUNCTION", "BTREE", "NORMAL"));
        FORBIDDEN.put(DBDialect.ORACLE, List.of("HASH", "CLUSTER", "SPATIAL", "BTREE"));
        FORBIDDEN.put(DBDialect.MYSQL, List.of("HASH", "BTREE", "BITMAP"));
        FORBIDDEN.put(DBDialect.TIDB, List.of("HASH", "BTREE", "BITMAP"));
        FORBIDDEN.put(DBDialect.DOLT, List.of("HASH", "BTREE", "BITMAP"));
        FORBIDDEN.put(DBDialect.GREATSQL, List.of("HASH", "BTREE", "BITMAP"));
        FORBIDDEN.put(DBDialect.POSTGRESQL, List.of("HASH", "GIN", "GIST", "BTREE"));
        FORBIDDEN.put(DBDialect.IRIS, List.of("HASH", "BTREE", "CLUSTER"));
    }

    @Test
    public void indexMethodPrefixMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (Map.Entry<DBDialect, List<String>> entry : ALLOWED.entrySet()) {
            DBDialect dialect = entry.getKey();
            for (String method : entry.getValue()) {
                if (ShellIndexHelper.isIndexMethodPrefix(dialect, method)) {
                    matrix.record("allow:" + method, dialect.name(),
                            CoverageMatrix.Status.PASS, "可作 CREATE INDEX 前缀");
                } else {
                    matrix.record("allow:" + method, dialect.name(),
                            CoverageMatrix.Status.FAIL, "方言能力表缺失该前缀");
                }
            }
        }
        for (Map.Entry<DBDialect, List<String>> entry : FORBIDDEN.entrySet()) {
            DBDialect dialect = entry.getKey();
            for (String method : entry.getValue()) {
                if (!ShellIndexHelper.isIndexMethodPrefix(dialect, method)) {
                    matrix.record("forbid:" + method, dialect.name(),
                            CoverageMatrix.Status.PASS, "不得拼成 CREATE INDEX 前缀");
                } else {
                    matrix.record("forbid:" + method, dialect.name(),
                            CoverageMatrix.Status.FAIL, "会把非法方法拼成前缀");
                }
            }
        }
        System.out.println(matrix.render("Index method prefix by dialect"));
        assertFalse("索引方法方言矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());

        // 兜底断言：达梦绝不为本次缺陷方法生成前缀
        assertTrue("达梦 BITMAP 前缀", ShellIndexHelper.isIndexMethodPrefix(DBDialect.DAMENG, "BITMAP"));
        assertFalse("达梦 HASH 不得作前缀", ShellIndexHelper.isIndexMethodPrefix(DBDialect.DAMENG, "HASH"));
    }

    /**
     * 达梦 SPATIAL 索引的列类型校验矩阵。
     *
     * <p>截图回归：把普通字符列的索引方法改成 SPATIAL 后保存，数据库报
     * 「索引指定了无效的列」，而 DROP INDEX 已隐式提交，旧索引丢失。矩阵锁定
     * 两种场景：普通列必须在生成 DROP 之前拒绝；空间列仍能生成 SPATIAL 前缀。</p>
     */
    @Test
    public void spatialIndexColumnMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DBDialect dialect : ALLOWED.keySet()) {
            if (dialect != DBDialect.DAMENG) {
                matrix.record("spatial-index:plain-column", dialect.name(),
                        CoverageMatrix.Status.SKIP, "仅达梦 CREATE SPATIAL INDEX 列校验在此覆盖");
                matrix.record("spatial-index:geometry-column", dialect.name(),
                        CoverageMatrix.Status.SKIP, "仅达梦 CREATE SPATIAL INDEX 列校验在此覆盖");
                continue;
            }
            matrix.record("spatial-index:plain-column", dialect.name(),
                    rejectedBeforeDrop("name22", "VARCHAR")
                            ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    "普通列必须在 DROP 前拒绝 SPATIAL");
            matrix.record("spatial-index:geometry-column", dialect.name(),
                    generatedWithSpatialPrefix("geom", "ST_GEOMETRY")
                            ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    "空间列仍应生成 CREATE SPATIAL INDEX");
        }
        System.out.println(matrix.render("Dameng spatial index column validation"));
        assertFalse("SPATIAL 列校验矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 达梦索引方式“回显 vs 可新建”矩阵。
     *
     * <p>用户反馈：选择大部分索引方式后刷新都回显 BTREE。根因是把 DDL 能力裁剪误用到
     * 数据字典回显层，同时通用下拉仍放出当前生成器无法落地的方法。矩阵锁定：真实类型
     * 必须照实回显；但不可落地的方法不得作为可新建选项放出，避免“选了没生效”。</p>
     */
    @Test
    public void methodEchoMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        List<String> options = ShellIndexHelper.damengIndexMethodOptions(null);
        for (DBDialect dialect : ALLOWED.keySet()) {
            if (dialect != DBDialect.DAMENG) {
                matrix.record("method-echo:real-type", dialect.name(),
                        CoverageMatrix.Status.SKIP, "仅达梦索引方式回显在此覆盖");
                matrix.record("method-option:selectable", dialect.name(),
                        CoverageMatrix.Status.SKIP, "仅达梦索引方式下拉在此覆盖");
                continue;
            }
            for (String method : List.of("HASH", "FULLTEXT", "FUNCTION")) {
                matrix.record("method-echo:" + method, dialect.name(),
                        method.equals(damengReadbackMethod(method))
                                ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                        "数据库真实类型应照实回显");
                matrix.record("method-option:forbid-" + method, dialect.name(),
                        !options.contains(method)
                                ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                        "不可落地的方法不应作为可新建选项");
            }
            for (String method : List.of("BTREE", "BITMAP", "CLUSTER", "SPATIAL")) {
                matrix.record("method-option:allow-" + method, dialect.name(),
                        options.contains(method)
                                ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                        "可落地的方法应保留在下拉中");
            }
        }
        System.out.println(matrix.render("Dameng index method echo vs selectable"));
        assertFalse("索引方式回显矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 克隆索引定义解析矩阵。
     *
     * <p>截图回归：达梦聚集索引定义为 {@code CREATE OR REPLACE CLUSTER INDEX ...}，
     * 旧正则只认 {@code CLUSTERED}（SQLServer）不认 {@code CLUSTER}，导致克隆时名称
     * 不被替换，执行的是原索引的原地 REPLACE：既不报错也不产生新索引。矩阵锁定：
     * ①所有方言的 CLUSTER 定义都应能被解析/改名（正则与方言无关）；②达梦必须显式
     * 拦截并提示聚集索引不可克隆，其它方言不套用达梦规则。</p>
     */
    @Test
    public void clusterIndexCloneDefinitionMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        String definition = "CREATE OR REPLACE CLUSTER INDEX \"DEMO\".\"IDX_CLUSTER\" "
                + "ON \"DEMO\".\"T\" (\"C1\" ASC) STORAGE(ON \"MAIN\", CLUSTERBTR)";
        String expectedName = "IDX_CLUSTER";
        String renamed = ShellIndexHelper.renameDefinition(definition, "IDX_CLUSTER_COPY");

        for (DBDialect dialect : ALLOWED.keySet()) {
            boolean parsed = expectedName.equals(ShellIndexHelper.parseIndexName(definition))
                    && ShellIndexHelper.isCreateIndexSql(definition);
            boolean renamedOk = renamed.contains("\"IDX_CLUSTER_COPY\"")
                    && !renamed.contains("\"IDX_CLUSTER\"");
            matrix.record("cluster-definition:parse-rename", dialect.name(),
                    parsed && renamedOk ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                    "CLUSTER 定义必须可解析并改名，避免原地 REPLACE 静默失败");

            String message = ShellIndexHelper.damengClusterCloneMessage(definition, dialect);
            if (dialect == DBDialect.DAMENG) {
                matrix.record("cluster-clone:prompt", dialect.name(),
                        message != null && message.contains("clustered index")
                                ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                        "达梦聚集索引克隆必须显式提示");
            } else {
                matrix.record("cluster-clone:prompt", dialect.name(),
                        message == null ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                        "非达梦方言不得套用达梦聚集索引规则");
            }
        }
        System.out.println(matrix.render("Cluster index clone definition by dialect"));
        assertFalse("聚集索引克隆定义矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static String damengReadbackMethod(String type) {
        DamengIndex index = new DamengIndex();
        index.type(type, 1);
        return index.getMethod();
    }

    private static boolean rejectedBeforeDrop(String columnName, String columnType) {
        try {
            alterSpatial(columnName, columnType);
            return false;
        } catch (ShellException ex) {
            return ex.getMessage() != null && ex.getMessage().contains("spatial columns");
        }
    }

    private static boolean generatedWithSpatialPrefix(String columnName, String columnType) {
        // 改表路径已改为「CREATE OR REPLACE SPATIAL INDEX」原子替换（避免 DROP 后 CREATE
        // 失败丢旧索引），断言需同时接受新语法，否则几何列场景假 FAIL。
        String sql = String.join("\n", alterSpatial(columnName, columnType)).toUpperCase();
        return sql.contains("CREATE SPATIAL INDEX")
                || sql.contains("CREATE OR REPLACE SPATIAL INDEX");
    }

    private static List<String> alterSpatial(String columnName, String columnType) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DamengIndex index = new DamengIndex();
        index.setName("idx_spatial_matrix");
        index.setOriginalName("idx_spatial_matrix");
        index.setTableName("t1");
        index.setSchema("DEMO");
        index.addColumn(columnName);
        index.setMethod("SPATIAL");
        index.setChanged(true);

        DamengColumn column = new DamengColumn(columnName);
        column.setType(columnType);
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setTableName("t1");
        param.setColumns(DBColumns.of(List.of(column)));
        param.setIndexes(DBIndexs.of(List.of(index)));
        return DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
    }
}
