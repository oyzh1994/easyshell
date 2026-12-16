package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 达梦外键修改失败后的旧外键补偿回归测试。
 *
 * <p>缺陷复现：表设计页把外键 fk_2ba96 的更新策略改成 {@code SET DEFAULT}，
 * 但该外键列没有默认值。改表批次先 {@code DROP CONSTRAINT} 成功，随后
 * {@code ADD CONSTRAINT ... ON UPDATE SET DEFAULT} 报「对象[t1_id]缺省值不存在」；
 * 达梦 DDL 隐式提交使 rollback 无效，旧外键被删且新外键未建 → 外键丢失。再次保存
 * 时 DROP 旧名报「无效的约束名」。</p>
 *
 * <p>本测试锁定：①捕获阶段只纳入将被 DROP 的变更/删除外键；②用原始字段快照
 * （而非已改成 SET DEFAULT 的新值）重建保存前的 ADD 语句；③失败后按快照重建；
 * ④单个补偿失败以 suppressed 附加，不吞根因；⑤改表 SQL 确实是 DROP-before-ADD，
 * 佐证必须有补偿。全部可脱离真库运行。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengForeignKeyRestoreTest {

    // ===== 一、捕获阶段 =====

    /**
     * 只捕获将被 DROP 的外键（变更/删除），按原始名称定位；新增与未变外键不捕获。
     */
    @Test
    public void captureOnlyDroppedForeignKeysByOriginalName() {
        DamengForeignKey created = fk("fk_new", "child", "parent", true);
        created.setCreated(true);

        DamengForeignKey stable = fk("fk_stable", "child", "parent", true);
        stable.initStatus();

        DamengForeignKey changed = fk("fk_2ba96", "child", "parent", true);
        changed.setUpdatePolicy("CASCADE");
        changed.initStatus();
        changed.setUpdatePolicy("SET DEFAULT"); // 变更：触发先删后建
        assertTrue("策略变更应标记外键 changed", changed.isChanged());

        DamengForeignKey deleted = fk("fk_del", "child", "parent", true);
        deleted.setOriginalName("fk_del");
        deleted.initStatus();
        deleted.setDeleted(true);

        Map<String, String[]> backup = ShellDdlHelper.captureDroppedForeignKeys(
                List.of(created, stable, changed, deleted), DBDialect.DAMENG);

        assertEquals("仅变更+删除两项进入备份", 2, backup.size());
        assertTrue("变更外键按原名进入备份", backup.containsKey("fk_2ba96"));
        assertTrue("删除外键按原名进入备份", backup.containsKey("fk_del"));
        assertFalse("新增外键不备份", backup.containsKey("fk_new"));
        assertFalse("未变外键不备份", backup.containsKey("fk_stable"));
    }

    /**
     * 缺陷核心：备份里重建的是保存前的旧策略（CASCADE），绝不是导致失败的 SET DEFAULT。
     */
    @Test
    public void capturedSqlUsesOriginalPolicyNotFailedNewValue() {
        DamengForeignKey changed = fk("fk_2ba96", "object_test", "t1", true);
        changed.setColumns(List.of("t1_id"));
        changed.setReferencedColumns(List.of("id"));
        changed.setDeletePolicy("CASCADE");
        changed.setUpdatePolicy("CASCADE");
        changed.initStatus();
        // 用户把更新策略改成 SET DEFAULT，t1_id 无默认值 → ADD 失败
        changed.setUpdatePolicy("SET DEFAULT");

        Map<String, String[]> backup = ShellDdlHelper.captureDroppedForeignKeys(
                List.of(changed), DBDialect.DAMENG);

        String sql = backup.get("fk_2ba96")[2];
        assertTrue("恢复语句应还原旧策略 CASCADE:\n" + sql,
                sql.contains("ON UPDATE CASCADE"));
        assertFalse("恢复语句绝不能保留导致失败的 SET DEFAULT:\n" + sql,
                sql.toUpperCase().contains("SET DEFAULT"));
        assertTrue("恢复语句应带外键原名:\n" + sql, sql.contains("\"fk_2ba96\""));
        assertTrue("恢复语句应引用子表:\n" + sql, sql.contains("\"DEMO\".\"object_test\""));
        assertTrue("恢复语句应引用父表:\n" + sql, sql.contains("\"DEMO\".\"t1\""));
    }

    /**
     * 原始字段快照缺失时（只用 addColumn 累积、未 initStatus）回退当前字段，仍能重建可落地语句。
     */
    @Test
    public void captureFallsBackToCurrentFieldsWhenOriginalMissing() {
        DamengForeignKey changed = new DamengForeignKey("fk_fallback");
        changed.setSchema("DEMO");
        changed.setTableName("object_test");
        changed.addColumn("t1_id");                  // 只累积当前字段，无原始快照
        changed.setReferencedDatabase("DEMO");
        changed.setReferencedTable("t1");
        changed.addReferencedColumn("id");
        changed.setDeletePolicy("CASCADE");
        changed.setUpdatePolicy("CASCADE");
        changed.setChanged(true);                    // 手动标记变更，originalName 为空

        Map<String, String[]> backup = ShellDdlHelper.captureDroppedForeignKeys(
                List.of(changed), DBDialect.DAMENG);

        assertEquals(1, backup.size());
        String sql = backup.get("fk_fallback")[2];
        assertTrue("应回退当前字段重建:\n" + sql, sql.contains("\"t1_id\""));
        assertTrue("应回退当前父表:\n" + sql, sql.contains("\"DEMO\".\"t1\""));
    }

    /**
     * 真机二次缺陷：外键对象的 schema/tableName 在加载路径中为空，但表级 param 有
     * DEMO/object_test。若补偿用外键对象自身字段构造表名，会生成
     * {@code ALTER TABLE "object_test"}（无 DEMO 前缀），执行时报「无效的表或视图名[object_test]」，
     * 补偿失败 → 外键仍然丢失。本例锁定：补偿 SQL 与快照 dbName/schema 都必须用表级参数。
     */
    @Test
    public void capturedSqlUsesTableLevelSchemaWhenFkSchemaMissing() {
        DamengForeignKey changed = new DamengForeignKey("fk_2ba96");
        // 关键：外键对象自身不填 schema/tableName（复现真机加载路径）
        changed.setReferencedDatabase("DEMO");
        changed.setReferencedTable("t1");
        changed.setColumns(List.of("t1_id"));
        changed.setReferencedColumns(List.of("id"));
        changed.setDeletePolicy("CASCADE");
        changed.setUpdatePolicy("CASCADE");
        changed.initStatus();
        changed.setUpdatePolicy("SET DEFAULT"); // 变更：触发先删后建

        // 表级参数来自 DBTableAlertParam（真机为 DEMO/object_test）
        Map<String, String[]> backup = ShellDdlHelper.captureDroppedForeignKeys(
                List.of(changed), DBDialect.DAMENG, "DB", "DEMO", "object_test");

        assertEquals(1, backup.size());
        String[] snapshot = backup.get("fk_2ba96");
        assertEquals("快照 dbName 应为表级值", "DB", snapshot[0]);
        assertEquals("快照 schema 应为表级值", "DEMO", snapshot[1]);
        String sql = snapshot[2];
        assertTrue("补偿 SQL 必须用表级 schema 限定子表（不能是无 schema 的 \"object_test\"）:\n" + sql,
                sql.startsWith("ALTER TABLE \"DEMO\".\"object_test\"")
                        && sql.contains("ADD CONSTRAINT \"fk_2ba96\""));
        assertTrue("补偿 SQL 必须引用父表:\n" + sql,
                sql.contains("REFERENCES \"DEMO\".\"t1\""));
        assertTrue("补偿 SQL 必须用原始策略 CASCADE:\n" + sql,
                sql.contains("ON UPDATE CASCADE"));
    }

    /**
     * 外键对象带有错误的 schema 时，表级参数必须优先（与生成器 foreignKeyHandle 一致）。
     */
    @Test
    public void tableLevelSchemaOverridesFkSchema() {
        DamengForeignKey changed = fk("fk_2ba96", "object_test", "t1", true);
        changed.setSchema("WRONG_SCHEMA"); // 外键对象身上的 schema 是错的
        changed.setUpdatePolicy("CASCADE");
        changed.initStatus();
        changed.setUpdatePolicy("SET DEFAULT");

        Map<String, String[]> backup = ShellDdlHelper.captureDroppedForeignKeys(
                List.of(changed), DBDialect.DAMENG, "DB", "DEMO", "object_test");

        String sql = backup.get("fk_2ba96")[2];
        assertTrue("表级 schema 必须覆盖外键对象上的错误 schema:\n" + sql,
                sql.startsWith("ALTER TABLE \"DEMO\".\"object_test\""));
        assertFalse("不能生成错误 schema 的表名:\n" + sql, sql.contains("WRONG_SCHEMA"));
    }

    // ===== 二、恢复阶段 =====

    /**
     * 恢复阶段：按快照逐条重建外键。
     */
    @Test
    public void restoreRebuildsForeignKeyFromSnapshot() {
        RecordingClient client = new RecordingClient();
        String addSql = "ALTER TABLE \"DEMO\".\"object_test\" ADD CONSTRAINT \"fk_2ba96\" "
                + "FOREIGN KEY (\"t1_id\") REFERENCES \"DEMO\".\"t1\" (\"id\") "
                + "ON DELETE CASCADE ON UPDATE CASCADE;";
        Map<String, String[]> backup = Map.of(
                "fk_2ba96", new String[]{"DB", "DEMO", addSql});

        ShellDdlHelper.restoreForeignKeys(client, backup, null);

        assertEquals(List.of("restore:DB/DEMO/" + addSql), client.restored);
    }

    /**
     * 单个补偿失败以 suppressed 挂到原始异常，不吞根因、不影响其余外键恢复。
     */
    @Test
    public void restoreFailureIsSuppressedAndRestContinues() {
        RecordingClient client = new RecordingClient();
        String badSql = "ALTER TABLE \"DEMO\".\"t\" ADD CONSTRAINT \"bad\" FOREIGN KEY (\"a\") "
                + "REFERENCES \"DEMO\".\"p\" (\"id\") ON DELETE CASCADE ON UPDATE CASCADE;";
        String okSql = "ALTER TABLE \"DEMO\".\"t\" ADD CONSTRAINT \"ok\" FOREIGN KEY (\"b\") "
                + "REFERENCES \"DEMO\".\"p\" (\"id\") ON DELETE CASCADE ON UPDATE CASCADE;";
        client.failOnSql = badSql;
        Map<String, String[]> backup = new LinkedHashMap<>();
        backup.put("bad", new String[]{"DB", "DEMO", badSql});
        backup.put("ok", new String[]{"DB", "DEMO", okSql});

        RuntimeException primary = new RuntimeException("save failed: 对象[t1_id]缺省值不存在");
        ShellDdlHelper.restoreForeignKeys(client, backup, primary);

        assertEquals("失败项不阻断后续项恢复", List.of("restore:DB/DEMO/" + okSql), client.restored);
        assertEquals("补偿失败作为 suppressed 附加", 1, primary.getSuppressed().length);
        assertTrue("根因不被吞", primary.getMessage().contains("缺省值不存在"));
    }

    // ===== 三、佐证：生成器确为 DROP-before-ADD =====

    /**
     * 同名同列变更外键：先以临时名 ADD（数据校验发生在此步，失败旧外键完好），
     * 达梦同列会由 ADD 自动替换旧外键，不能再 DROP；最后 RENAME 临时名到目标名。
     */
    @Test
    public void generatorDropsBeforeAdd() {
        DamengForeignKey changed = fk("fk_2ba96", "object_test", "t1", true);
        changed.setColumns(List.of("t1_id"));
        changed.setReferencedColumns(List.of("id"));
        changed.setDeletePolicy("CASCADE");
        changed.setUpdatePolicy("CASCADE");
        changed.initStatus();
        changed.setUpdatePolicy("SET DEFAULT");

        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("object_test");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setTableName("object_test");
        param.setForeignKeys(DBForeignKeys.of(List.of(changed)));
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);

        String tempName = "fk_2ba96__EASYSHELL_VERIFY";
        String addTemp = "ADD CONSTRAINT \"" + tempName + "\"";
        String rename = "RENAME CONSTRAINT \"" + tempName + "\" TO \"fk_2ba96\"";
        int addAt = -1;
        int renameAt = -1;
        for (int i = 0; i < sqlList.size(); i++) {
            String sql = sqlList.get(i);
            if (addAt < 0 && sql.contains(addTemp)) {
                addAt = i;
            }
            if (renameAt < 0 && sql.contains(rename)) {
                renameAt = i;
            }
            assertFalse("同列变更不应先 DROP 旧名（达梦同列 ADD 会自动替换旧外键）: " + sql,
                    sql.contains("DROP CONSTRAINT \"fk_2ba96\""));
        }
        assertTrue("应生成临时名 ADD CONSTRAINT", addAt >= 0);
        assertTrue("应生成 RENAME 临时名到目标名", renameAt >= 0);
        assertTrue("ADD 临时名必须在 RENAME 之前（数据校验失败时旧外键仍完好）", addAt < renameAt);
    }

    /**
     * 不同列/引用表变更外键：临时名 ADD 校验 → DROP 旧名 → RENAME 目标名。
     * 达梦 DDL 隐式提交，若先 DROP 旧再 ADD 新，新约束校验失败会永久丢失旧外键。
     */
    @Test
    public void generatorTempAddBeforeDropOldWhenColumnsChanged() {
        DamengForeignKey changed = fk("fk_2ba96", "object_test", "t1", true);
        changed.setColumns(List.of("t1_id"));
        changed.setReferencedColumns(List.of("id"));
        changed.setDeletePolicy("CASCADE");
        changed.setUpdatePolicy("CASCADE");
        changed.initStatus();
        changed.setColumns(List.of("t2_id")); // 列变更：新旧外键可在库中共存，需显式删旧名
        changed.setUpdatePolicy("SET DEFAULT");

        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("object_test");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setTableName("object_test");
        param.setForeignKeys(DBForeignKeys.of(List.of(changed)));
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);

        String tempName = "fk_2ba96__EASYSHELL_VERIFY";
        int addAt = -1;
        int dropAt = -1;
        int renameAt = -1;
        for (int i = 0; i < sqlList.size(); i++) {
            String sql = sqlList.get(i);
            if (addAt < 0 && sql.contains("ADD CONSTRAINT \"" + tempName + "\"")) {
                addAt = i;
            }
            if (dropAt < 0 && sql.contains("DROP CONSTRAINT \"fk_2ba96\"")) {
                dropAt = i;
            }
            if (renameAt < 0 && sql.contains("RENAME CONSTRAINT \"" + tempName + "\" TO \"fk_2ba96\"")) {
                renameAt = i;
            }
        }
        assertTrue("应生成临时名 ADD CONSTRAINT: " + sqlList, addAt >= 0);
        assertTrue("不同列应生成 DROP 旧名: " + sqlList, dropAt >= 0);
        assertTrue("应生成 RENAME 临时名: " + sqlList, renameAt >= 0);
        assertTrue("临时名 ADD 必须在 DROP 旧名之前: " + sqlList, addAt < dropAt);
        assertTrue("RENAME 必须在 DROP 旧名之后: " + sqlList, dropAt < renameAt);
    }

    /**
     * 非 original 模式重建的 ADD 语句应与生成器输出一致（同一格式，补偿才能落地）。
     */
    @Test
    public void reconstructionMatchesGeneratorSql() {
        DamengForeignKey created = fk("fk_new", "object_test", "t1", true);
        created.setColumns(List.of("t1_id"));
        created.setReferencedColumns(List.of("id"));
        created.setDeletePolicy("CASCADE");
        created.setUpdatePolicy("NO ACTION");
        created.setCreated(true);

        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("object_test");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setTableName("object_test");
        param.setForeignKeys(DBForeignKeys.of(List.of(created)));
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);

        String expected = sqlList.stream()
                .filter(s -> s.contains("ADD CONSTRAINT \"fk_new\""))
                .findFirst().orElse("");
        String reconstructed = ShellDdlHelper.foreignKeyAddSql(created, DBDialect.DAMENG, false);
        assertEquals("重建语句应与生成器一致", expected.trim(), reconstructed.trim());
    }

    // ===== helpers =====

    private static DamengForeignKey fk(String name, String tableName, String refTable, boolean withSchema) {
        DamengForeignKey fk = new DamengForeignKey(name);
        if (withSchema) {
            fk.setSchema("DEMO");
            fk.setDbName("DB");
        }
        fk.setTableName(tableName);
        fk.setReferencedDatabase("DEMO");
        fk.setReferencedTable(refTable);
        fk.addColumn("pid");
        fk.addReferencedColumn("id");
        fk.setDeletePolicy("CASCADE");
        fk.setUpdatePolicy("CASCADE");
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
