package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerForeignKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * SQL Server 聚集索引与主键冲突的 DDL 生成回归测试。
 *
 * <p>用户场景：表 {@code EASYSHELL_SRC.OBJECT_TEST} 主键 {@code PK_OBJECT_TEST} 默认是
 * CLUSTERED，表设计页把某索引“方式”改为 CLUSTERED 后保存，生成器只产出
 * {@code CREATE CLUSTERED INDEX}，报
 * 「Cannot create more than one clustered index ... Drop the existing clustered index
 * 'PK_OBJECT_TEST' before creating another」。SQL Server 每张表只允许一个聚集索引，
 * 主键必须先降为 NONCLUSTERED；且主键被外键引用时 DROP 会被阻塞（含自引用外键）。
 * 本类锁定建表/改表两条路径的 SQL 生成，纯 SQL 断言、不需要真库。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerClusteredIndexDdlTest {

    private static final String DB = "EASYSHELL_SQLSERVER";

    private static final String SCHEMA = "EASYSHELL_SRC";

    private static final String TABLE = "OBJECT_TEST";

    private static SqlServerColumn column(String name, String type, int position, boolean primaryKey) {
        SqlServerColumn column = new SqlServerColumn(name);
        column.setType(type);
        column.setPosition(position);
        column.setPrimaryKey(primaryKey);
        column.setTableName(TABLE);
        column.setSchema(SCHEMA);
        return column;
    }

    private static SqlServerTable table() {
        SqlServerTable table = new SqlServerTable();
        table.setName(TABLE);
        table.setDbName(DB);
        table.setSchema(SCHEMA);
        return table;
    }

    private static SqlServerIndex clusteredIndex(String name, String method) {
        SqlServerIndex index = new SqlServerIndex();
        index.setName(name);
        index.setOriginalName(name);
        index.setMethod(method);
        index.setChanged(true);
        index.addColumn("NAME");
        return index;
    }

    private static SqlServerForeignKey selfForeignKey() {
        SqlServerForeignKey foreignKey = new SqlServerForeignKey();
        foreignKey.setName("FK_SELF");
        foreignKey.setOriginalName("FK_SELF");
        foreignKey.setChanged(true);
        foreignKey.setColumns(List.of("PARENT"));
        foreignKey.setReferencedColumns(List.of("ID"));
        foreignKey.setReferencedTable(TABLE);
        foreignKey.setReferencedDatabase(SCHEMA);
        foreignKey.setTableName(TABLE);
        foreignKey.setSchema(SCHEMA);
        return foreignKey;
    }

    private static DBTableAlertParam<SqlServerTable> alertParam(SqlServerIndex index,
                                                                SqlServerForeignKey foreignKey) {
        DBTableAlertParam<SqlServerTable> param = new DBTableAlertParam<>(table());
        param.setTable(table());
        param.setExistPrimaryKey(true);
        param.setPrimaryKeys(List.of("PK_OBJECT_TEST"));
        param.setColumns(DBColumns.of(List.of(
                column("ID", "int", 1, true), column("NAME", "nvarchar(100)", 2, false))));
        param.setIndexes(DBIndexs.of(List.of(index)));
        param.setForeignKeys(new DBForeignKeys<>(List.of(foreignKey)));
        param.setChecks(new DBChecks<>());
        param.setTriggers(new DBTriggers<>());
        return param;
    }

    /**
     * 改表：聚集索引 + 主键未被用户改动时，必须强制把主键重建为 NONCLUSTERED，
     * 否则 CREATE CLUSTERED INDEX 必撞「一张表一个聚集索引」。
     */
    @Test
    public void alertRebuildsPrimaryKeyAsNonClusteredForClusteredIndex() {
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(
                alertParam(clusteredIndex("IX_OBJECT_TEST_NAME", "CLUSTERED"), selfForeignKey()), SqlServerTableAlertSqlGenerator.class);
        String joined = String.join("\n", sqlList);
        assertTrue("应先 DROP 主键", joined.contains("DROP CONSTRAINT [PK_OBJECT_TEST]"));
        assertTrue("主键重建必须是 NONCLUSTERED", joined.contains("PRIMARY KEY NONCLUSTERED"));
        assertTrue("应保留 CREATE CLUSTERED INDEX", joined.contains("CREATE CLUSTERED INDEX"));
        int dropPk = joined.indexOf("DROP CONSTRAINT [PK_OBJECT_TEST]");
        int addPk = joined.indexOf("PRIMARY KEY NONCLUSTERED");
        int createCluster = joined.indexOf("CREATE CLUSTERED INDEX");
        assertTrue("顺序：DROP PK < ADD NONCLUSTERED PK < CREATE CLUSTERED INDEX",
                dropPk >= 0 && dropPk < addPk && addPk < createCluster);
    }

    /**
     * 改表：主键被外键引用（含自引用）时，DROP PRIMARY KEY 前必须先删外键，
     * 建好聚集索引后再按当前设计恢复，否则 DROP 报「constraint is being referenced」。
     */
    @Test
    public void alertDropsAndRestoresForeignKeysAroundPrimaryKeyRebuild() {
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(
                alertParam(clusteredIndex("IX_OBJECT_TEST_NAME", "CLUSTERED"), selfForeignKey()), SqlServerTableAlertSqlGenerator.class);
        String joined = String.join("\n", sqlList);
        int dropFk = joined.indexOf("DROP CONSTRAINT [FK_SELF]");
        int dropPk = joined.indexOf("DROP CONSTRAINT [PK_OBJECT_TEST]");
        int createCluster = joined.indexOf("CREATE CLUSTERED INDEX");
        int restoreFk = joined.lastIndexOf("ADD CONSTRAINT [FK_SELF]");
        assertTrue("应有 DROP 外键", dropFk >= 0);
        assertTrue("顺序：DROP FK < DROP PK < CREATE CLUSTERED INDEX < RESTORE FK",
                dropFk < dropPk && dropPk < createCluster && createCluster < restoreFk);
        assertEquals("自引用外键应只恢复一次", 1,
                joined.split("ADD CONSTRAINT \\[FK_SELF\\]", -1).length - 1);
    }

    /**
     * 改表：普通索引（NONCLUSTERED）不得触发主键/外键重建，保持旧行为。
     */
    @Test
    public void alertDoesNotTouchPrimaryKeyForNonClusteredIndex() {
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(
                alertParam(clusteredIndex("IX_OBJECT_TEST_NAME", "NONCLUSTERED"), selfForeignKey()), SqlServerTableAlertSqlGenerator.class);
        String joined = String.join("\n", sqlList);
        assertFalse("普通索引不应删除主键", joined.contains("DROP CONSTRAINT [PK_OBJECT_TEST]"));
        assertFalse("普通索引不应写 NONCLUSTERED 主键", joined.contains("PRIMARY KEY NONCLUSTERED"));
        assertFalse("普通索引不应删除外键", joined.contains("DROP CONSTRAINT [FK_SELF]"));
        assertTrue("普通索引仍重建自身", joined.contains("CREATE NONCLUSTERED INDEX"));
    }

    /**
     * CLUSTERED COLUMNSTORE 同为聚集索引，必须按聚集索引处理。
     */
    @Test
    public void clusteredColumnStoreAlsoForcesNonClusteredPrimaryKey() {
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(
                alertParam(clusteredIndex("IX_OBJECT_TEST_NAME", "CLUSTERED COLUMNSTORE"), selfForeignKey()), SqlServerTableAlertSqlGenerator.class);
        String joined = String.join("\n", sqlList);
        assertTrue("CLUSTERED COLUMNSTORE 必须触发主键 NONCLUSTERED",
                joined.contains("PRIMARY KEY NONCLUSTERED"));
    }

    /**
     * 建表：定义聚集索引时内联主键必须是 NONCLUSTERED，否则建表后 CREATE CLUSTERED INDEX 报错。
     */
    @Test
    public void createEmitsNonClusteredPrimaryKeyWhenClusteredIndexDefined() {
        DBTableCreateParam<SqlServerTable> param = new DBTableCreateParam<>(table());
        param.setTable(table());
        param.setColumns(DBColumns.of(List.of(
                column("ID", "int", 1, true), column("NAME", "nvarchar(100)", 2, false))));
        SqlServerIndex index = new SqlServerIndex();
        index.setName("IX_OBJECT_TEST_NAME");
        index.setMethod("CLUSTERED");
        index.setCreated(true);
        index.addColumn("NAME");
        param.setIndexes(DBIndexs.of(List.of(index)));
        param.setForeignKeys(new DBForeignKeys<>());
        param.setChecks(new DBChecks<>());
        param.setTriggers(new DBTriggers<>());

        List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, SqlServerTableCreateSqlGenerator.class);
        String joined = String.join("\n", sqlList);
        assertTrue("建表主键必须 NONCLUSTERED", joined.contains("PRIMARY KEY NONCLUSTERED"));
        assertTrue("建表仍生成聚集索引", joined.contains("CREATE CLUSTERED INDEX"));
    }

    /**
     * 建表：无聚集索引时主键保持默认 CLUSTERED，不写 NONCLUSTERED。
     */
    @Test
    public void createKeepsClusteredPrimaryKeyWithoutClusteredIndex() {
        DBTableCreateParam<SqlServerTable> param = new DBTableCreateParam<>(table());
        param.setTable(table());
        param.setColumns(DBColumns.of(List.of(column("ID", "int", 1, true))));
        param.setIndexes(DBIndexs.of(List.of()));
        param.setForeignKeys(new DBForeignKeys<>());
        param.setChecks(new DBChecks<>());
        param.setTriggers(new DBTriggers<>());

        String joined = String.join("\n", DBTableCreateSqlGenerator.generateSql(param, SqlServerTableCreateSqlGenerator.class));
        assertTrue("无聚集索引时主键为默认 CLUSTERED", joined.contains("PRIMARY KEY"));
        assertFalse("无聚集索引时不应写 NONCLUSTERED", joined.contains("NONCLUSTERED"));
    }
}
