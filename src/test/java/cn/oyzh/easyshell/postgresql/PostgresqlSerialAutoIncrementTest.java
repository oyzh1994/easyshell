package cn.oyzh.easyshell.postgresql;
import cn.oyzh.easyshell.postgresql.check.PostgresqlCheck;
import cn.oyzh.easyshell.postgresql.foreignKey.PostgresqlForeignKey;
import cn.oyzh.easyshell.postgresql.index.PostgresqlIndex;
import cn.oyzh.easyshell.postgresql.trigger.PostgresqlTrigger;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumnControl;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.record.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.table.PostgresqlTable;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDataUtil;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PostgresqlSerialAutoIncrementTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    @Test
    public void infersSerialTypesFromPhysicalIntegers() {
        assertEquals("SMALLSERIAL", ShellPostgresqlColumnUtil.serialTypeFor("SMALLINT"));
        assertEquals("SERIAL", ShellPostgresqlColumnUtil.serialTypeFor("INTEGER"));
        assertEquals("BIGSERIAL", ShellPostgresqlColumnUtil.serialTypeFor("BIGINT"));
        assertEquals("SMALLINT", ShellPostgresqlColumnUtil.serialBaseType("SMALLSERIAL"));
        assertEquals("INTEGER", ShellPostgresqlColumnUtil.serialBaseType("SERIAL"));
        assertEquals("BIGINT", ShellPostgresqlColumnUtil.serialBaseType("BIGSERIAL"));
    }

    @Test
    public void createsSerialWithoutIdentityOrDefaultClause() {
        PostgresqlColumn id = column("id", "INTEGER", true, "SERIAL");
        DBColumns<PostgresqlColumn> columns = columns(id);
        ShellTableCreateParam<PostgresqlTable, PostgresqlColumn, PostgresqlCheck, PostgresqlIndex, PostgresqlTrigger, PostgresqlForeignKey> param = new ShellTableCreateParam<>(table());
        param.setTable(table());
        param.setColumns(columns);

        String sql = PostgresqlTableCreateSqlGenerator.generateSqlSingle(param);

        assertTrue(sql, sql.contains("\"id\" SERIAL"));
        assertFalse(sql, sql.contains("GENERATED"));
        assertFalse(sql, sql.contains("DEFAULT nextval"));
    }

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

    @Test
    public void convertsOrdinaryIntegerToSerialWithSequenceDefault() {
        PostgresqlColumn original = column("id", "INTEGER", false, null);
        PostgresqlColumn changed = PostgresqlColumnControl.of(original);
        changed.setAutoIncrement(true);
        changed.setAutoIncrementType("SERIAL");

        String sql = PostgresqlTableAlertSqlGenerator.generateSqlSingle(alertParam(columns(changed)));

        assertTrue(sql, sql.contains("CREATE SEQUENCE IF NOT EXISTS \"demo\".\"item_id_seq\" AS INTEGER;"));
        assertTrue(sql, sql.contains("ALTER SEQUENCE \"demo\".\"item_id_seq\" OWNED BY \"demo\".\"item\".\"id\";"));
        assertTrue(sql, sql.contains("SET DEFAULT nextval('\"demo\".\"item_id_seq\"'::regclass)"));
    }

    @Test
    public void changesSerialWidthUsingPhysicalType() {
        PostgresqlColumn original = column("id", "INTEGER", true, "SERIAL");
        PostgresqlColumn changed = PostgresqlColumnControl.of(original);
        changed.setAutoIncrementType("BIGSERIAL");

        String sql = PostgresqlTableAlertSqlGenerator.generateSqlSingle(alertParam(columns(changed)));

        assertTrue(sql, sql.contains("ALTER COLUMN \"id\" TYPE BIGINT"));
        assertFalse(sql, sql.contains("TYPE BIGSERIAL"));
        assertTrue(sql, sql.contains("ALTER SEQUENCE \"demo\".\"item_id_seq\" AS BIGINT;"));
    }

    @Test
    public void convertsIdentityToSerial() {
        PostgresqlColumn original = column("id", "INTEGER", true, "GENERATED BY DEFAULT");
        PostgresqlColumn changed = PostgresqlColumnControl.of(original);
        changed.setAutoIncrementType("SERIAL");

        ShellTableAlertParam<PostgresqlTable, PostgresqlColumn, PostgresqlCheck, PostgresqlIndex, PostgresqlTrigger, PostgresqlForeignKey> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = PostgresqlTableAlertSqlGenerator.generateSqlSingle(param);

        assertTrue(sql, sql.contains("DROP IDENTITY IF EXISTS;"));
        assertTrue(sql, sql.contains("CREATE SEQUENCE IF NOT EXISTS \"demo\".\"item_id_seq\""));
        assertFalse(sql, sql.contains("ADD GENERATED"));
    }

    @Test
    public void convertsSerialToIdentity() {
        PostgresqlColumn original = column("id", "INTEGER", true, "SERIAL");
        PostgresqlColumn changed = PostgresqlColumnControl.of(original);
        changed.setAutoIncrementType("GENERATED ALWAYS");

        ShellTableAlertParam<PostgresqlTable, PostgresqlColumn, PostgresqlCheck, PostgresqlIndex, PostgresqlTrigger, PostgresqlForeignKey> param = alertParam(columns(changed));
        param.setExistAutoIncrement(true);
        String sql = PostgresqlTableAlertSqlGenerator.generateSqlSingle(param);

        assertTrue(sql, sql.contains("DROP DEFAULT"));
        assertTrue(sql, sql.contains("ADD GENERATED ALWAYS AS IDENTITY"));
        assertFalse(sql, sql.contains("CREATE SEQUENCE"));
    }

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

    private static DBColumns<PostgresqlColumn> columns(PostgresqlColumn column) {
        return new DBColumns<>(List.of(column));
    }

    private static PostgresqlTable table() {
        PostgresqlTable table = new PostgresqlTable();
        table.setSchema("demo");
        table.setName("item");
        return table;
    }

    private static ShellTableAlertParam<PostgresqlTable, PostgresqlColumn, PostgresqlCheck, PostgresqlIndex, PostgresqlTrigger, PostgresqlForeignKey> alertParam(DBColumns<PostgresqlColumn> columns) {
        ShellTableAlertParam<PostgresqlTable, PostgresqlColumn, PostgresqlCheck, PostgresqlIndex, PostgresqlTrigger, PostgresqlForeignKey> param = new ShellTableAlertParam<>(table());
        param.setTable(table());
        param.setColumns(columns);
        return param;
    }
}
