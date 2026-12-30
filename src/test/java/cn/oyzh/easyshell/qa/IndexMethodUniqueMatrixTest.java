package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db2.generator.table.Db2TableCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * 数据库测试矩阵 · 索引方法 × 唯一性组合。
 *
 * <p>缺陷背景：设计页允许同时勾选「唯一」与任意「索引方法」（见用户截图：唯一 +
 * BITMAP），但真库实测多组互斥：Oracle UNIQUE BITMAP → ORA-00968；达梦 UNIQUE
 * BITMAP/CLUSTER → 语法错误；PostgreSQL 非 BTREE 方法不支持唯一；SQLServer 列存储
 * 索引不能唯一。旧生成器无条件拼接「UNIQUE + 方法前缀」，产出方言拒绝的 DDL，
 * 用户保存报语法错误；在隐式提交的方言上先 DROP 再 CREATE 失败甚至丢失旧索引。</p>
 *
 * <p>修复：共存能力收在 {@link ShellIndexHelper#methodAllowed} /
 * {@link ShellIndexHelper#uniqueMethodPrefix}，生成器在唯一性与方法互斥时保留唯一约束、
 * 降级方法前缀为默认 B-tree。本矩阵锁定两件事：①能力判定与真库证据一致；②各生成器
 * 实际产出的 DDL 不含非法组合、且唯一约束不丢失。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class IndexMethodUniqueMatrixTest {

    /**
     * 真库实测：唯一索引与各方法是否兼容（ Oracle 23c / 达梦 / PG / SQLServer 容器）。
     */
    private static final Map<DBDialect, Map<String, Boolean>> UNIQUE_METHOD = new LinkedHashMap<>();
    static {
        UNIQUE_METHOD.put(DBDialect.ORACLE, m("BTREE", true, "BITMAP", false, "FUNCTION", true));
        UNIQUE_METHOD.put(DBDialect.DAMENG, m("BTREE", true, "BITMAP", false, "CLUSTER", false,
                "HASH", true, "SPATIAL", true));
        UNIQUE_METHOD.put(DBDialect.POSTGRESQL, m("BTREE", true, "HASH", false, "GIN", false,
                "GIST", false, "BRIN", false, "SPGIST", false));
        UNIQUE_METHOD.put(DBDialect.SQLSERVER, m("CLUSTERED", true, "NONCLUSTERED", true,
                "COLUMNSTORE", false, "CLUSTERED COLUMNSTORE", false, "NONCLUSTERED COLUMNSTORE", false));
        UNIQUE_METHOD.put(DBDialect.MYSQL, m("BTREE", true, "HASH", true));
        UNIQUE_METHOD.put(DBDialect.MARIADB, m("BTREE", true, "HASH", true));
        UNIQUE_METHOD.put(DBDialect.TIDB, m("BTREE", true, "HASH", true));
        UNIQUE_METHOD.put(DBDialect.DOLT, m("BTREE", true, "HASH", true));
        UNIQUE_METHOD.put(DBDialect.IRIS, m("BTREE", true, "BITMAP", false));
        UNIQUE_METHOD.put(DBDialect.GREATSQL, m("BTREE", true, "HASH", true));
        UNIQUE_METHOD.put(DBDialect.DB2, m("BTREE", true, "CLUS", true, "CLUSTER", true));
    }

    private static Map<String, Boolean> m(Object... kv) {
        Map<String, Boolean> r = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            r.put((String) kv[i], (Boolean) kv[i + 1]);
        }
        return r;
    }

    /**
     * 能力判定矩阵：ShellIndexHelper 的判定必须与真库证据逐格一致（唯一/非唯一两种情形）。
     */
    @Test
    public void uniqueMethodCapabilityMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (Map.Entry<DBDialect, Map<String, Boolean>> d : UNIQUE_METHOD.entrySet()) {
            for (Map.Entry<String, Boolean> e : d.getValue().entrySet()) {
                String method = e.getKey();
                boolean expectedUnique = e.getValue();
                boolean actualUnique = ShellIndexHelper.uniqueMethodAllowed(d.getKey(), method);
                matrix.record("capability.unique:" + method, d.getKey().name(),
                        actualUnique == expectedUnique ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                        "期望唯一兼容=" + expectedUnique + " 实际=" + actualUnique);
                // 非唯一索引一律保留方法，不受唯一性互斥影响
                boolean nonUniqueKept = ShellIndexHelper.methodAllowed(d.getKey(), method, false);
                matrix.record("capability.nonunique:" + method, d.getKey().name(),
                        nonUniqueKept ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                        "非唯一索引应保留方法");
            }
        }
        System.out.println(matrix.render("Unique × index-method capability by dialect"));
        assertFalse("唯一×方法能力矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * DDL 生成矩阵：4 个互斥方言用真实对象构造建表参数，断言产出的 DDL 合法、唯一不丢。
     */
    @Test
    public void ddlGenerationMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();

        // ---- Oracle ----
        matrix.record("ddl.oracle.unique+bitmap", "ORACLE",
                assertDdl(oracle("BITMAP", true), "CREATE UNIQUE INDEX", "BITMAP")
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+位图应降级为 UNIQUE INDEX（无 BITMAP）");
        matrix.record("ddl.oracle.nonunique+bitmap", "ORACLE",
                assertDdl(oracle("BITMAP", false), "CREATE BITMAP INDEX", "UNIQUE")
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "非唯一位图应保留 CREATE BITMAP INDEX（无 UNIQUE）");
        matrix.record("ddl.oracle.unique+btree", "ORACLE",
                assertDdl(oracle("BTREE", true), "CREATE UNIQUE INDEX", null)
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+B-tree 应生成 UNIQUE INDEX");

        // ---- 达梦 ----
        matrix.record("ddl.dameng.unique+bitmap", "DAMENG",
                assertDdl(dameng("BITMAP", true), "CREATE UNIQUE INDEX", "BITMAP")
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+位图应降级为 UNIQUE INDEX（无 BITMAP）");
        matrix.record("ddl.dameng.unique+cluster", "DAMENG",
                assertDdl(dameng("CLUSTER", true), "CREATE UNIQUE INDEX", "CLUSTER")
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+聚集应降级为 UNIQUE INDEX（无 CLUSTER）");
        matrix.record("ddl.dameng.nonunique+bitmap", "DAMENG",
                assertDdl(dameng("BITMAP", false), "CREATE BITMAP INDEX", null)
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "非唯一位图应保留 CREATE BITMAP INDEX");

        // ---- PostgreSQL ----
        matrix.record("ddl.pg.unique+hash", "POSTGRESQL",
                assertDdl(pg("HASH", true), "CREATE UNIQUE INDEX", "USING HASH")
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+HASH 应降级为 UNIQUE INDEX（无 USING HASH）");
        matrix.record("ddl.pg.nonunique+hash", "POSTGRESQL",
                assertDdl(pg("HASH", false), "USING HASH", null)
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "非唯一 HASH 应保留 USING HASH");
        matrix.record("ddl.pg.unique+btree", "POSTGRESQL",
                assertDdl(pg("BTREE", true), "CREATE UNIQUE INDEX", null)
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+BTREE 应生成 UNIQUE INDEX");

        // ---- SQLServer ----
        matrix.record("ddl.sqlserver.unique+columnstore", "SQLSERVER",
                assertDdl(sqlserver("COLUMNSTORE", true), "CREATE UNIQUE INDEX", "COLUMNSTORE")
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+列存储应降级为 UNIQUE INDEX（无 COLUMNSTORE）");
        matrix.record("ddl.sqlserver.nonunique+columnstore", "SQLSERVER",
                assertDdl(sqlserver("COLUMNSTORE", false), "CREATE COLUMNSTORE INDEX", null)
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "非唯一列存储应保留 COLUMNSTORE");
        matrix.record("ddl.sqlserver.unique+clustered", "SQLSERVER",
                assertDdl(sqlserver("CLUSTERED", true), "CREATE UNIQUE CLUSTERED INDEX", null)
                        ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                "唯一+聚集应保留 UNIQUE CLUSTERED INDEX");

        System.out.println(matrix.render("Index DDL by method × unique"));
        assertFalse("索引 DDL 生成矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    // ------------------------------------------------------------------
    // 断言辅助：assertDdl(生成SQL, 必须包含的片段, 必须不含的片段)
    // ------------------------------------------------------------------
    private static boolean assertDdl(List<String> sqlList, String mustContain, String mustNotContain) {
        String sql = String.join("\n", sqlList).toUpperCase();
        boolean ok = sql.contains(mustContain.toUpperCase());
        if (mustNotContain != null && sql.contains(mustNotContain.toUpperCase())) {
            ok = false;
        }
        if (!ok) {
            System.out.println("  [DDL] expected contain=" + mustContain + " notContain=" + mustNotContain
                    + " but got:\n" + String.join("\n", sqlList));
        }
        return ok;
    }

    private static List<String> oracle(String method, boolean unique) {
        OracleTable table = new OracleTable();
        table.setSchema("DEMO");
        table.setName("T_IDX");
        OracleColumn col = new OracleColumn("NAME");
        col.setType("VARCHAR2");
        col.setSize(60);
        OracleIndex index = new OracleIndex();
        index.setName("IDX_MU");
        index.setTableName("T_IDX");
        index.setSchema("DEMO");
        index.setType("NORMAL");
        index.setMethod(method);
        index.setUnique(unique);
        index.setCreated(true);
        index.addColumn("NAME");
        DBTableCreateParam<OracleTable> param = new DBTableCreateParam<>(table);
        param.setTableName("T_IDX");
        param.setColumns(DBColumns.of(List.of(col)));
        param.setIndexes(DBIndexs.of(List.of(index)));
        return DBTableCreateSqlGenerator.generateSql(param, OracleTableCreateSqlGenerator.class);
    }

    private static List<String> dameng(String method, boolean unique) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("T_IDX");
        DamengColumn col = new DamengColumn("NAME");
        col.setType("VARCHAR");
        col.setSize(60);
        DamengIndex index = new DamengIndex();
        index.setName("IDX_MU");
        index.setTableName("T_IDX");
        index.setSchema("DEMO");
        index.setType("NORMAL");
        index.setMethod(method);
        index.setUnique(unique);
        index.setCreated(true);
        index.addColumn("NAME");
        DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table);
        param.setTableName("T_IDX");
        param.setColumns(DBColumns.of(List.of(col)));
        param.setIndexes(DBIndexs.of(List.of(index)));
        return DBTableCreateSqlGenerator.generateSql(param, DamengTableCreateSqlGenerator.class);
    }

    private static List<String> pg(String method, boolean unique) {
        PostgresqlTable table = new PostgresqlTable();
        table.setSchema("public");
        table.setName("t_idx");
        PostgresqlColumn col = new PostgresqlColumn("name");
        col.setType("VARCHAR");
        col.setSize(60);
        PostgresqlIndex index = new PostgresqlIndex();
        index.setName("idx_mu");
        index.setTableName("t_idx");
        index.setSchema("public");
        index.setType("NORMAL");
        index.setMethod(method);
        index.setUnique(unique);
        index.setCreated(true);
        index.addColumn("name");
        DBTableCreateParam<PostgresqlTable> param = new DBTableCreateParam<>(table);
        param.setTableName("t_idx");
        param.setColumns(DBColumns.of(List.of(col)));
        param.setIndexes(DBIndexs.of(List.of(index)));
        return DBTableCreateSqlGenerator.generateSql(param, PostgresqlTableCreateSqlGenerator.class);
    }

    private static List<String> sqlserver(String method, boolean unique) {
        SqlServerTable table = new SqlServerTable();
        table.setSchema("dbo");
        table.setName("T_IDX");
        SqlServerColumn col = new SqlServerColumn("NAME");
        col.setType("NVARCHAR");
        col.setSize(60);
        SqlServerIndex index = new SqlServerIndex();
        index.setName("IDX_MU");
        index.setTableName("T_IDX");
        index.setSchema("dbo");
        index.setType("NORMAL");
        index.setMethod(method);
        index.setUnique(unique);
        index.setCreated(true);
        index.addColumn("NAME");
        DBTableCreateParam<SqlServerTable> param = new DBTableCreateParam<>(table);
        param.setTableName("T_IDX");
        param.setColumns(DBColumns.of(List.of(col)));
        param.setIndexes(DBIndexs.of(List.of(index)));
        return DBTableCreateSqlGenerator.generateSql(param, SqlServerTableCreateSqlGenerator.class);
    }
}
