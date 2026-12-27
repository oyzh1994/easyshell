package cn.oyzh.easyshell.db.column;

import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.fx.db.column.DBColumn;
import org.junit.Test;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * JDBC 数据库列公共契约测试。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class DBColumnContractTest {

    private static final List<Supplier<DBColumn>> COLUMNS = List.of(
            DamengColumn::new,
            Db2Column::new,
            H2Column::new,
            MariadbColumn::new,
            MysqlColumn::new,
            OracleColumn::new,
            PostgresqlColumn::new,
            SQLiteColumn::new,
            SqlServerColumn::new
    );

    /**
     * 判断是否应当读取Back当前值列表Keep原始值快照
     */
    @Test
    public void shouldReadBackCurrentValuesAndKeepOriginalSnapshot() {
        for (Supplier<DBColumn> supplier : COLUMNS) {
            DBColumn column = supplier.get();
            String dialect = column.getDialect().name();

            column.setName("amount");
            column.setType("INTEGER");
            column.setTypeOwner("SYS");
            column.setTypeCode("OBJECT");
            column.setSize(10);
            column.setComment("origin");
            column.setNullable(false);
            column.initStatus();

            assertFalse(dialect, column.isChanged());
            assertEquals(dialect, Integer.valueOf(10), column.getSize());
            assertEquals(dialect, "origin", column.getComment());
            assertFalse(dialect, column.isNullable());

            column.setName("total_amount");
            column.setTypeOwner("APP");
            column.setTypeCode("COLLECTION");
            column.setSize(20);
            column.setComment("updated");
            column.setDefaultValue(0);
            column.setAutoIncrement(true);
            column.setNullable(true);

            assertEquals(dialect, "total_amount", column.getName());
            assertEquals(dialect, "amount", column.originalName());
            assertEquals(dialect, "SYS", column.originalTypeOwner());
            assertEquals(dialect, "OBJECT", column.originalTypeCode());
            assertTrue(dialect, column.isTypeOwnerChanged());
            assertTrue(dialect, column.isTypeCodeChanged());
            assertEquals(dialect, Integer.valueOf(20), column.getSize());
            assertEquals(dialect, Integer.valueOf(10), column.originalSize());
            assertEquals(dialect, "updated", column.getComment());
            assertEquals(dialect, "origin", column.originalComment());
            assertEquals(dialect, Integer.valueOf(0), column.getDefaultValue());
            assertFalse(dialect, column.originalNullable());
            assertTrue(dialect, column.isNullable());
            assertTrue(dialect, column.isAutoIncrement());
            assertTrue(dialect, column.isNameChanged());
            assertTrue(dialect, column.isSizeChanged());
            assertTrue(dialect, column.isCommentChanged());
            assertTrue(dialect, column.isDefaultValueChanged());
            assertTrue(dialect, column.isAutoIncrementChanged());
            assertTrue(dialect, column.isNullableChanged());
            assertTrue(dialect, column.isColumnChanged());
        }
    }

    /**
     * 判断是否应当UseShared类型JudgmentsAcrossDialects
     */
    @Test
    public void shouldUseSharedTypeJudgmentsAcrossDialects() {
        Db2Column db2 = new Db2Column();
        db2.setType("TIMESTAMP(6)");
        assertTrue(db2.isDateTimeType());

        MysqlColumn mysql = new MysqlColumn();
        mysql.setType("ENUM");
        mysql.setValue("'a','b'");
        assertTrue(mysql.isEnumType());
        mysql.setType("GEOMETRY");
        assertTrue(mysql.isGeometryType());

        SqlServerColumn sqlServer = new SqlServerColumn();
        sqlServer.setType("ROWVERSION");
        assertTrue(sqlServer.isRowVersion());

        PostgresqlColumn postgresql = new PostgresqlColumn();
        postgresql.setAutoIncrementType("BIGSERIAL");
        assertTrue(postgresql.isIdentityAutoIncrementType());

        OracleColumn objectColumn = new OracleColumn();
        objectColumn.setTypeCode("OBJECT");
        assertTrue(objectColumn.isObjectType());
        objectColumn.setTypeCode("COLLECTION");
        assertTrue(objectColumn.isCollectionType());
        objectColumn.setTypeCode("ANYDATA");
        assertTrue(objectColumn.isAnyDataType());

        db2.setTypeCode("OBJECT");
        assertTrue(db2.isObjectType());
        db2.setTypeCode("COLLECTION");
        assertTrue(db2.isCollectionType());
        db2.setTypeCode("ANYDATA");
        assertTrue(db2.isAnyDataType());
    }
}
