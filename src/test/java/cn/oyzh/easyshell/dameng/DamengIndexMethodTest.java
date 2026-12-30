package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.fx.db.column.DBColumns;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * 达梦索引方法按方言生成 + 索引修改失败保留旧索引回归测试。
 *
 * <p>缺陷复现：表设计页把索引方法（method）写进 DDL 前缀，达梦分支曾把 HASH/FULLTEXT 等
 * 一律拼成 {@code CREATE HASH INDEX}，达梦报「第 1 行[HASH]附近语法错误」；且该批次先
 * {@code DROP INDEX} 后 {@code CREATE INDEX}，达梦 DDL 隐式提交使 rollback 无效，CREATE
 * 失败后旧索引被删且未恢复 → 索引丢失。</p>
 *
 * <p>本测试锁定两点：①方法前缀按方言能力收敛（达梦仅 BITMAP/CLUSTER/SPATIAL）；②批次失败
 * 后按保存前快照重建被 DROP 的索引。均可脱离真库运行。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengIndexMethodTest {

    // ===== 一、索引方法按方言生成 =====

    /**
     * 方言能力判定：达梦仅 BITMAP/CLUSTER/SPATIAL 可作 CREATE INDEX 前缀。
     */
    @Test
    public void indexMethodPrefixByDialect() {
        assertTrue("达梦 BITMAP 应为合法前缀",
                ShellIndexHelper.isIndexMethodPrefix(DBDialect.DAMENG, "BITMAP"));
        assertTrue("达梦 CLUSTER 应为合法前缀",
                ShellIndexHelper.isIndexMethodPrefix(DBDialect.DAMENG, "CLUSTER"));
        assertTrue("达梦 SPATIAL 应为合法前缀",
                ShellIndexHelper.isIndexMethodPrefix(DBDialect.DAMENG, "SPATIAL"));
        for (String illegal : List.of("HASH", "FULLTEXT", "FUNCTION", "BTREE", "NORMAL")) {
            assertFalse("达梦不应把 " + illegal + " 拼成 CREATE INDEX 前缀",
                    ShellIndexHelper.isIndexMethodPrefix(DBDialect.DAMENG, illegal));
        }
        // 其他方言各自的能力，不串味：MySQL/PG 的 HASH 走 USING 后缀而非 CREATE 前缀
        assertFalse("MySQL 的 HASH 走 USING 后缀，不作 CREATE 前缀",
                ShellIndexHelper.isIndexMethodPrefix(DBDialect.MYSQL, "HASH"));
        assertFalse("Oracle 不支持 HASH 前缀",
                ShellIndexHelper.isIndexMethodPrefix(DBDialect.ORACLE, "HASH"));
        assertTrue("Oracle 支持 BITMAP 前缀",
                ShellIndexHelper.isIndexMethodPrefix(DBDialect.ORACLE, "BITMAP"));
        assertEquals("BITMAP ", ShellIndexHelper.indexMethodPrefix(DBDialect.DAMENG, "bitmap"));
        assertEquals("", ShellIndexHelper.indexMethodPrefix(DBDialect.DAMENG, "hash"));
    }

    /**
     * 数据字典回读只负责真实回显：NORMAL/未知类型归一为 BTREE，HASH/FULLTEXT/FUNCTION
     * 等数据库真实存在的类型必须保留，不能被误显示成 BTREE。DDL 是否输出对应前缀由
     * methodPrefix 单独裁剪。
     */
    @Test
    public void readbackMethodKeepsRealType() {
        assertEquals("BTREE", methodOfType("NORMAL"));
        assertEquals("BTREE", methodOfType("BTREE"));
        assertEquals("HASH", methodOfType("HASH"));
        assertEquals("FULLTEXT", methodOfType("FULLTEXT"));
        assertEquals("FULLTEXT", methodOfType("CONTEXT"));
        assertEquals("FUNCTION", methodOfType("FUNCTION"));
        assertEquals("BITMAP", methodOfType("BITMAP"));
        assertEquals("CLUSTER", methodOfType("CLUSTER"));
        assertEquals("SPATIAL", methodOfType("SPATIAL"));
    }

    /**
     * 下拉框只暴露当前生成器能正确落地的方式；不可新建的旧类型仍补入列表用于回显。
     */
    @Test
    public void methodOptionsSeparateDisplayFromCreation() {
        List<String> options = ShellIndexHelper.damengIndexMethodOptions(null);
        assertTrue("BTREE 应可选", options.contains("BTREE"));
        assertTrue("BITMAP 应可选", options.contains("BITMAP"));
        assertTrue("CLUSTER 应可选", options.contains("CLUSTER"));
        assertTrue("SPATIAL 应可选", options.contains("SPATIAL"));
        assertFalse("HASH 不应作为可新建方式放出", options.contains("HASH"));
        assertFalse("FULLTEXT 不应作为可新建方式放出", options.contains("FULLTEXT"));
        assertFalse("FUNCTION 不应作为可新建方式放出", options.contains("FUNCTION"));

        // 旧库/外部定义的真实类型仍要能显示在下拉中，避免回显成 BTREE
        assertTrue("已有 HASH 索引应保留真实回显",
                ShellIndexHelper.damengIndexMethodOptions("HASH").contains("HASH"));
        assertTrue("已有 FULLTEXT 索引应保留真实回显",
                ShellIndexHelper.damengIndexMethodOptions("FULLTEXT").contains("FULLTEXT"));
        assertTrue("已有 FUNCTION 索引应保留真实回显",
                ShellIndexHelper.damengIndexMethodOptions("FUNCTION").contains("FUNCTION"));
    }

    /**
     * methodPrefix 不再为 HASH 输出前缀；即使外部数据仍带 HASH 也不生成非法 DDL。
     */
    @Test
    public void methodPrefixNeverEmitsHash() {
        DamengIndex index = index("idx_x", "NAME", "HASH", true);
        assertEquals("", index.methodPrefix());

        index.setMethod("FULLTEXT");
        assertEquals("", index.methodPrefix());

        index.setMethod("BITMAP");
        assertEquals("BITMAP ", index.methodPrefix());
    }

    /**
     * 表设计页改表 SQL 中不再出现 CREATE HASH INDEX（缺陷的直接产物）。
     */
    @Test
    public void alterSqlNeverCreatesHashIndex() {
        DamengIndex changed = index("index_cac4d", "name22", "HASH", false);
        changed.setOriginalName("index_cac4d");
        changed.setChanged(true);

        List<String> sqlList = alterSql(List.of(changed));
        String sql = String.join("\n", sqlList);
        assertFalse("改表 SQL 不得含 CREATE HASH INDEX:\n" + sql,
                sql.toUpperCase().contains("CREATE HASH INDEX"));
        // 改表路径为 CREATE OR REPLACE INDEX 原子替换，两种语法都表示方法已降级。
        String upper = sql.toUpperCase();
        assertTrue("应退化为普通 CREATE [OR REPLACE] INDEX:\n" + sql,
                upper.contains("CREATE INDEX \"INDEX_CAC4D\"")
                        || upper.contains("CREATE OR REPLACE INDEX \"INDEX_CAC4D\""));
    }

    /**
     * 建表 SQL 同样不产出 CREATE HASH INDEX。
     */
    @Test
    public void createSqlNeverCreatesHashIndex() {
        DamengIndex hash = index("idx_hash", "NAME", "HASH", true);
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DamengColumn id =
                new DamengColumn("ID");
        id.setType("INT");
        id.setPrimaryKey(true);
        DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table);
        param.setTableName("t1");
        param.setColumns(DBColumns.of(List.of(id)));
        param.setIndexes(DBIndexs.of(List.of(hash)));
        String sql = String.join("\n", DBTableCreateSqlGenerator.generateSql(param, DamengTableCreateSqlGenerator.class));
        assertFalse("建表 SQL 不得含 CREATE HASH INDEX:\n" + sql,
                sql.toUpperCase().contains("CREATE HASH INDEX"));
    }

    /**
     * 截图场景：普通字符列上把索引方法改成 SPATIAL，必须在生成 DROP INDEX 之前拒绝，
     * 否则数据库报「索引指定了无效的列」后旧索引已因隐式提交被删掉。
     */
    @Test
    public void spatialOnNonSpatialColumnRejectedBeforeDrop() {
        DamengIndex spatial = index("index_fbac7", "name22", "SPATIAL", false);
        spatial.setOriginalName("index_fbac7");
        spatial.setChanged(true);

        try {
            alterSql(List.of(spatial), List.of(column("name22", "VARCHAR")));
            fail("普通列上的 SPATIAL 索引应在生成 DDL 前被拒绝");
        } catch (ShellException ex) {
            assertTrue("错误应提示空间类型列: " + ex.getMessage(),
                    ex.getMessage() != null && ex.getMessage().contains("spatial columns"));
        }
    }

    /**
     * 空间列上的 SPATIAL 索引仍应正常生成，不能被一刀切禁用。
     */
    @Test
    public void spatialOnSpatialColumnStillGenerated() {
        DamengIndex spatial = index("idx_geo", "geom", "SPATIAL", false);
        spatial.setOriginalName("idx_geo");
        spatial.setChanged(true);

        List<String> sqlList = alterSql(List.of(spatial), List.of(column("geom", "ST_GEOMETRY")));
        String sql = String.join("\n", sqlList);
        // 改表路径为 CREATE OR REPLACE SPATIAL INDEX，两种语法都表示前缀未被裁剪。
        String upper = sql.toUpperCase();
        assertTrue("应保留达梦 SPATIAL 前缀:\n" + sql,
                upper.contains("CREATE SPATIAL INDEX")
                        || upper.contains("CREATE OR REPLACE SPATIAL INDEX"));
    }

    /**
     * 建表路径同样不能生成普通列上的 SPATIAL 索引。
     */
    @Test
    public void createSqlRejectsSpatialOnNonSpatialColumn() {
        DamengIndex spatial = index("idx_geo", "name22", "SPATIAL", false);
        spatial.setCreated(true);
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table);
        param.setTableName("t1");
        param.setColumns(DBColumns.of(
                List.of(column("name22", "VARCHAR"))));
        param.setIndexes(DBIndexs.of(List.of(spatial)));

        try {
            DBTableCreateSqlGenerator.generateSql(param, DamengTableCreateSqlGenerator.class);
            fail("建表时普通列上的 SPATIAL 索引应被拒绝");
        } catch (ShellException ex) {
            assertTrue(ex.getMessage() != null && ex.getMessage().contains("spatial columns"));
        }
    }

    // ===== 二、索引修改失败保留旧索引 =====

    /**
     * 捕获阶段：只捕获将被删除/变更的索引，按 originalName 读取旧定义。
     */
    @Test
    public void captureOnlyDroppedIndexesByOriginalName() {
        RecordingClient client = new RecordingClient("CREATE INDEX \"idx_old\" ON \"t1\" (\"NAME\")");

        DamengIndex created = index("idx_new", "NAME", "BTREE", true);
        created.setCreated(true);
        DamengIndex stable = index("idx_stable", "QTY", "BTREE", true);
        stable.initStatus();
        DamengIndex changed = index("idx_new_name", "QTY", "BTREE", true);
        changed.setOriginalName("idx_old_name");
        changed.setChanged(true);
        DamengIndex deleted = index("idx_del", "NAME", "BTREE", true);
        deleted.setOriginalName("idx_del");
        deleted.initStatus();
        deleted.setDeleted(true);

        Map<String, String[]> backup = ShellDdlHelper.captureDroppedIndexDefinitions(
                client, List.of(created, stable, changed, deleted));

        assertEquals("仅变更+删除两项进入备份", 2, backup.size());
        assertTrue("变更索引用 originalName 定位", backup.containsKey("idx_old_name"));
        assertTrue("删除索引用原名定位", backup.containsKey("idx_del"));
        assertFalse("新增索引不备份", backup.containsKey("idx_new"));
        assertFalse("未变索引不备份", backup.containsKey("idx_stable"));
        assertTrue("探针按原名读取旧定义", client.readNames.contains("idx_old_name"));
        assertTrue(client.readNames.contains("idx_del"));
    }

    /**
     * 数据库侧读不到旧定义时，退回设计页加载的原始定义，保证补偿快照不为空。
     */
    @Test
    public void captureFallsBackToOriginalDefinition() {
        RecordingClient client = new RecordingClient(null);
        DamengIndex changed = index("idx_new_name", "NAME", "SPATIAL", false);
        changed.setOriginalName("idx_old_name");
        changed.setOriginalDefinition("CREATE INDEX \"idx_old_name\" ON \"t1\" (\"NAME\")");
        changed.setChanged(true);

        Map<String, String[]> backup = ShellDdlHelper.captureDroppedIndexDefinitions(
                client, List.of(changed));

        assertEquals(1, backup.size());
        assertEquals("CREATE INDEX \"idx_old_name\" ON \"t1\" (\"NAME\")",
                backup.get("idx_old_name")[2]);
    }

    /**
     * 恢复阶段：按快照的库/模式/旧定义逐条重建。
     */
    @Test
    public void restoreRebuildsIndexFromSnapshot() {
        RecordingClient client = new RecordingClient("CREATE INDEX \"idx_old\" ON \"t1\" (\"NAME\")");
        Map<String, String[]> backup = Map.of(
                "idx_old", new String[]{"DB", "DEMO", "CREATE INDEX \"idx_old\" ON \"t1\" (\"NAME\")"});

        ShellDdlHelper.restoreIndexes(client, backup, null);

        assertEquals(List.of("restore:DB/DEMO/CREATE INDEX \"idx_old\" ON \"t1\" (\"NAME\")"),
                client.restored);
    }

    /**
     * 恢复阶段：单个补偿失败以 suppressed 挂到原始异常，不吞根因、不影响其余索引恢复。
     */
    @Test
    public void restoreFailureIsSuppressedAndRestContinues() {
        RecordingClient client = new RecordingClient("CREATE INDEX \"ok\" ON \"t1\" (\"NAME\")");
        client.failOnDefinition = "CREATE INDEX \"bad\" ON \"t1\" (\"QTY\")";
        Map<String, String[]> backup = new java.util.LinkedHashMap<>();
        backup.put("bad", new String[]{"DB", "DEMO", "CREATE INDEX \"bad\" ON \"t1\" (\"QTY\")"});
        backup.put("ok", new String[]{"DB", "DEMO", "CREATE INDEX \"ok\" ON \"t1\" (\"NAME\")"});

        RuntimeException primary = new RuntimeException("save failed: CREATE HASH INDEX error");
        ShellDdlHelper.restoreIndexes(client, backup, primary);

        assertEquals("失败项不阻断后续项恢复",
                List.of("restore:DB/DEMO/CREATE INDEX \"ok\" ON \"t1\" (\"NAME\")"),
                client.restored);
        assertEquals("补偿失败作为 suppressed 附加", 1, primary.getSuppressed().length);
    }

    // ===== helpers =====

    private static String methodOfType(String type) {
        DamengIndex index = new DamengIndex();
        index.type(type, 1);
        return index.getMethod();
    }

    private static DamengIndex index(String name, String column, String method, boolean unique) {
        DamengIndex index = new DamengIndex();
        index.setName(name);
        index.setTableName("t1");
        index.setDbName(null);
        index.setSchema("DEMO");
        index.addColumn(column);
        index.setMethod(method);
        index.setUnique(unique);
        return index;
    }

    private static List<String> alterSql(List<DamengIndex> indexes) {
        return alterSql(indexes, List.of());
    }

    private static List<String> alterSql(List<DamengIndex> indexes, List<? extends DBColumn> columns) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setTableName("t1");
        param.setColumns(DBColumns.of(columns));
        param.setIndexes(DBIndexs.of(indexes));
        return DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
    }

    private static DBColumn column(String name, String type) {
        DamengColumn column =
                new DamengColumn(name);
        column.setType(type);
        return column;
    }

    /**
     * 记录 selectIndexDefinition / parseDdlList / executeIndexSql 调用的最小 DBClient 实现。
     */
    private static class RecordingClient implements DBClient {
        private final String definition;
        private final List<String> readNames = new ArrayList<>();
        private final List<String> restored = new ArrayList<>();
        private String failOnDefinition;

        private RecordingClient(String definition) {
            this.definition = definition;
        }

        @Override
        public String selectIndexDefinition(DBIndex object) {
            readNames.add(object.getName());
            return definition;
        }

        @Override
        public List<String> parseDdlList(String ddl) {
            return List.of(ddl);
        }

        @Override
        public void executeIndexSql(String database, String schema, List<String> sqlList) {
            for (String sql : sqlList) {
                if (sql.equals(failOnDefinition)) {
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
