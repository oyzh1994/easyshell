package cn.oyzh.easyshell.postgresql;
import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDataUtil;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * PostgresqlSerialAutoIncrementTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class PostgresqlSerialAutoIncrementTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 执行infersSerialTypesFromPhysicalIntegers处理
     */
    @Test
    public void infersSerialTypesFromPhysicalIntegers() {
        assertEquals("SMALLSERIAL", ShellPostgresqlColumnUtil.serialTypeFor("SMALLINT"));
        assertEquals("SERIAL", ShellPostgresqlColumnUtil.serialTypeFor("INTEGER"));
        assertEquals("BIGSERIAL", ShellPostgresqlColumnUtil.serialTypeFor("BIGINT"));
        assertEquals("SMALLINT", ShellPostgresqlColumnUtil.serialBaseType("SMALLSERIAL"));
        assertEquals("INTEGER", ShellPostgresqlColumnUtil.serialBaseType("SERIAL"));
        assertEquals("BIGINT", ShellPostgresqlColumnUtil.serialBaseType("BIGSERIAL"));
    }

    /**
     * 执行createsSerialWithoutIdentityOr默认值Clause处理
     */
    @Test
    public void createsSerialWithoutIdentityOrDefaultClause() {
        PostgresqlColumn id = column("id", "INTEGER", true, "SERIAL");
        DBColumns<PostgresqlColumn> columns = columns(id);
        DBTableCreateParam<PostgresqlTable> param = new DBTableCreateParam<>(table());
        param.setTable(table());
        param.setColumns(columns);

        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, PostgresqlTableCreateSqlGenerator.class);

        assertTrue(sql, sql.contains("\"id\" SERIAL"));
        assertFalse(sql, sql.contains("GENERATED"));
        assertFalse(sql, sql.contains("DEFAULT nextval"));
    }

    /**
     * 执行explicit插入OnlyOverridesGeneratedAlwaysIdentity处理
     */
    @Test
    public void explicitInsertOnlyOverridesGeneratedAlwaysIdentity() {
        PostgresqlColumn serial = column("id", "INTEGER", true, "SERIAL");
        DBColumns<PostgresqlColumn> serialColumns = columns(serial);
        PostgresqlRecord serialRecord = new PostgresqlRecord(serialColumns);
        serialRecord.putValue(serial, 1L);
        String serialSql = ShellPostgresqlDataUtil.toInsertSql(serialColumns, serialRecord, true);

        assertFalse(serialSql, serialSql.contains("OVERRIDING SYSTEM VALUE"));

        PostgresqlColumn identity = column("id", "INTEGER", true, "GENERATED ALWAYS");
        DBColumns<PostgresqlColumn> identityColumns = columns(identity);
        PostgresqlRecord identityRecord = new PostgresqlRecord(identityColumns);
        identityRecord.putValue(identity, 1L);
        String identitySql = ShellPostgresqlDataUtil.toInsertSql(identityColumns, identityRecord, true);

        assertTrue(identitySql, identitySql.contains("OVERRIDING SYSTEM VALUE"));
    }

    /**
     * 将convertsOrdinary整数转换为SerialSequence默认值
     */
    @Test
    public void convertsOrdinaryIntegerToSerialWithSequenceDefault() {
        PostgresqlColumn original = column("id", "INTEGER", false, null);
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setAutoIncrement(true);
        changed.setAutoIncrementType("SERIAL");

        String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam(columns(changed)), PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("CREATE SEQUENCE IF NOT EXISTS \"demo\".\"item_id_seq\" AS INTEGER;"));
        assertTrue(sql, sql.contains("ALTER SEQUENCE \"demo\".\"item_id_seq\" OWNED BY \"demo\".\"item\".\"id\";"));
        assertTrue(sql, sql.contains("SET DEFAULT nextval('\"demo\".\"item_id_seq\"'::regclass)"));
    }

    /**
     * 执行changesSerial宽度UsingPhysical类型处理
     */
    @Test
    public void changesSerialWidthUsingPhysicalType() {
        PostgresqlColumn original = column("id", "INTEGER", true, "SERIAL");
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setAutoIncrementType("BIGSERIAL");

        String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam(columns(changed)), PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("ALTER COLUMN \"id\" TYPE BIGINT"));
        assertFalse(sql, sql.contains("TYPE BIGSERIAL"));
        assertTrue(sql, sql.contains("ALTER SEQUENCE \"demo\".\"item_id_seq\" AS BIGINT;"));
    }

    /**
     * 将convertsIdentity转换为Serial
     */
    @Test
    public void convertsIdentityToSerial() {
        PostgresqlColumn original = column("id", "INTEGER", true, "GENERATED BY DEFAULT");
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setAutoIncrementType("SERIAL");

        DBTableAlertParam<PostgresqlTable> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("DROP IDENTITY IF EXISTS;"));
        assertTrue(sql, sql.contains("CREATE SEQUENCE IF NOT EXISTS \"demo\".\"item_id_seq\""));
        assertFalse(sql, sql.contains("ADD GENERATED"));
    }

    /**
     * 将convertsSerial转换为Identity
     */
    @Test
    public void convertsSerialToIdentity() {
        PostgresqlColumn original = column("id", "INTEGER", true, "SERIAL");
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setAutoIncrementType("GENERATED ALWAYS");

        DBTableAlertParam<PostgresqlTable> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("DROP DEFAULT"));
        assertTrue(sql, sql.contains("ADD GENERATED ALWAYS AS IDENTITY"));
        assertFalse(sql, sql.contains("CREATE SEQUENCE"));
    }

    /**
     * 仅修改IDENTITY列注释时不生成DROP DEFAULT
     */
    @Test
    public void keepsIdentityWhenOnlyCommentChanged() {
        PostgresqlColumn original = column("id", "INTEGER", true, "GENERATED ALWAYS");
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setComment("新增注释");

        DBTableAlertParam<PostgresqlTable> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("COMMENT ON COLUMN"));
        assertFalse(sql, sql.contains("DROP DEFAULT"));
        assertFalse(sql, sql.contains("DROP IDENTITY"));
        assertFalse(sql, sql.contains("ADD GENERATED"));
    }

    /**
     * 仅修改SERIAL列注释时不生成DROP DEFAULT
     */
    @Test
    public void keepsSerialWhenOnlyCommentChanged() {
        PostgresqlColumn original = column("id", "INTEGER", true, "SERIAL");
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setComment("新增注释");

        DBTableAlertParam<PostgresqlTable> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("COMMENT ON COLUMN"));
        assertFalse(sql, sql.contains("DROP DEFAULT"));
        assertFalse(sql, sql.contains("DROP IDENTITY"));
        assertFalse(sql, sql.contains("CREATE SEQUENCE"));
    }

    /**
     * IDENTITY生成策略变更时删除旧IDENTITY，不再输出非法的DROP DEFAULT
     */
    @Test
    public void dropsIdentityWhenPolicyChanged() {
        PostgresqlColumn original = column("id", "INTEGER", true, "GENERATED ALWAYS");
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setAutoIncrementType("GENERATED BY DEFAULT");

        DBTableAlertParam<PostgresqlTable> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("DROP IDENTITY IF EXISTS;"));
        assertTrue(sql, sql.contains("ADD GENERATED BY DEFAULT AS IDENTITY"));
        assertFalse(sql, sql.contains("DROP DEFAULT"));
    }

    /**
     * 取消IDENTITY后设置普通默认值
     */
    @Test
    public void setsDefaultAfterIdentityRemoved() {
        PostgresqlColumn original = column("id", "INTEGER", true, "GENERATED ALWAYS");
        PostgresqlColumn changed = ShellDBModelUtil.copyOf(original);
        changed.setAutoIncrement(false);
        changed.setAutoIncrementType(null);
        changed.setDefaultValue(5);

        DBTableAlertParam<PostgresqlTable> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);

        assertTrue(sql, sql.contains("DROP IDENTITY IF EXISTS;"));
        assertTrue(sql, sql.contains("SET DEFAULT 5"));
        assertFalse(sql, sql.contains("DROP DEFAULT"));
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @param autoIncrement autoIncrement
     * @param autoIncrementType autoIncrement类型
     * @return 处理结果
     */
    private static PostgresqlColumn column(String name, String type, boolean autoIncrement,
                                           String autoIncrementType) {
        PostgresqlColumn column = new PostgresqlColumn();
        column.setName(name);
        column.setType(type);
        column.setSchema("demo");
        column.setTableName("item");
        column.setPosition(1);
        column.setNullable(false);
        column.setAutoIncrement(autoIncrement);
        column.setAutoIncrementType(autoIncrementType);
        return column;
    }

    /**
     * 获取columns
     *
     * @param column 列
     * @return 处理结果
     */
    private static DBColumns<PostgresqlColumn> columns(PostgresqlColumn column) {
        return new DBColumns<>(List.of(column));
    }

    /**
     * 获取表
     *
     * @return 处理结果
     */
    private static PostgresqlTable table() {
        PostgresqlTable table = new PostgresqlTable();
        table.setSchema("demo");
        table.setName("item");
        return table;
    }

    /**
     * 获取alert参数
     *
     * @param columns 参数
     * @return 处理结果
     */
    private static DBTableAlertParam<PostgresqlTable> alertParam(DBColumns<PostgresqlColumn> columns) {
        DBTableAlertParam<PostgresqlTable> param = new DBTableAlertParam<>(table());
        param.setTable(table());
        param.setColumns(columns);
        return param;
    }
}
