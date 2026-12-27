package cn.oyzh.easyshell.data;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;

import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.util.dameng.ShellDamengDataUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbDataUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlDataUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDataUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteDataUtil;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import dm.jdbc.driver.DmdbBFile;
import dm.jdbc.driver.DmdbBlob;
import dm.jdbc.driver.DmdbIntervalYM;
import dm.jdbc.driver.DmdbRowId;
import org.junit.Test;
import org.mariadb.jdbc.MariaDbBlob;
import org.mariadb.jdbc.MariaDbClob;
import org.mariadb.jdbc.type.Point;
import org.postgresql.geometric.PGpoint;
import org.postgresql.util.PGInterval;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.Array;
import java.sql.SQLXML;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * DatabaseValueStandardizationTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class DatabaseValueStandardizationTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.MYSQL, ShellMysqlColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.MARIADB, ShellMariadbColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 执行standardizesMysqlDriver值列表处理
     */
    @Test
    public void standardizesMysqlDriverValues() {
        byte[] bytes = {1, 2, 3};
        assertArrayEquals(bytes, (byte[]) ShellMysqlDataUtil.valueStandardization(
                new com.mysql.cj.jdbc.Blob(bytes, null)));
        assertEquals("mysql clob", ShellMysqlDataUtil.valueStandardization(
                new com.mysql.cj.jdbc.Clob("mysql clob", null)));

        // MySQL Connector/J 8 对 BIT(1) 直接返回 Boolean，规整化保持原值（transports/imports 流程同样据此期望 Boolean）
        MysqlColumn bitColumn = new MysqlColumn();
        bitColumn.setType("BIT");
        assertEquals(Boolean.TRUE, ShellMysqlDataUtil.valueStandardization(bitColumn, true));
    }

    /**
     * 执行standardizesMariadbDriver值列表处理
     */
    @Test
    public void standardizesMariadbDriverValues() {
        byte[] bytes = "mariadb blob".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(bytes, (byte[]) ShellMariadbDataUtil.valueStandardization(new MariaDbBlob(bytes)));
        assertEquals("mariadb clob", ShellMariadbDataUtil.valueStandardization(new MariaDbClob(
                "mariadb clob".getBytes(StandardCharsets.UTF_8))));

        Point point = new Point(1, 2);
        assertEquals(point.toString(), ShellMariadbDataUtil.valueStandardization(point));

        MariadbColumn bitColumn = new MariadbColumn();
        bitColumn.setType("BIT");
        assertArrayEquals(new byte[]{0},
                (byte[]) ShellMariadbDataUtil.valueStandardization(bitColumn, false));
    }

    /**
     * 执行standardizesDamengDriver值列表处理
     *
     * @throws Exception 异常
     */
    @Test
    public void standardizesDamengDriverValues() throws Exception {
        byte[] bytes = {7, 8, 9};
        assertArrayEquals(bytes, (byte[]) ShellDamengDataUtil.valueStandardization(new DmdbBlob(bytes, null)));

        DmdbIntervalYM interval = new DmdbIntervalYM("INTERVAL '2-5' YEAR TO MONTH");
        assertEquals(interval.toString(), ShellDamengDataUtil.valueStandardization(interval));

        DmdbRowId rowId = DmdbRowId.valueOf(123L);
        assertEquals(rowId.toString(), ShellDamengDataUtil.valueStandardization(rowId));

        DmdbBFile bFile = new DmdbBFile("DATA", "demo.dat");
        assertEquals(bFile.getFullName(), ShellDamengDataUtil.valueStandardization(bFile));
    }

    /**
     * 执行standardizesPostgresqlDriver值列表处理
     *
     * @throws Exception 异常
     */
    @Test
    public void standardizesPostgresqlDriverValues() throws Exception {
        PGpoint point = new PGpoint(1, 2);
        assertEquals(point.getValue(), ShellPostgresqlDataUtil.valueStandardization(point));

        PGInterval interval = new PGInterval("1 day 02:03:04");
        assertEquals(interval.getValue(), ShellPostgresqlDataUtil.valueStandardization(interval));

        UUID uuid = UUID.randomUUID();
        assertEquals(uuid.toString(), ShellPostgresqlDataUtil.valueStandardization(uuid));

        PostgresqlColumn bitColumn =
                new PostgresqlColumn();
        bitColumn.setType("BIT");
        assertArrayEquals(new byte[]{1},
                (byte[]) ShellPostgresqlDataUtil.valueStandardization(bitColumn, true));
        assertArrayEquals(new byte[]{0},
                (byte[]) ShellPostgresqlDataUtil.valueStandardization(bitColumn, false));
    }

    /**
     * 执行standardizesPostgresqlXML数组值列表处理
     */
    @Test
    public void standardizesPostgresqlXmlAndArrayValues() {
        AtomicBoolean xmlFreed = new AtomicBoolean();
        SQLXML sqlXml = (SQLXML) Proxy.newProxyInstance(
                SQLXML.class.getClassLoader(), new Class<?>[]{SQLXML.class},
                (proxy, method, args) -> {
                    if ("getString".equals(method.getName())) {
                        return "<row>1</row>";
                    }
                    if ("free".equals(method.getName())) {
                        xmlFreed.set(true);
                        return null;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        assertEquals("<row>1</row>", ShellPostgresqlDataUtil.valueStandardization(sqlXml));
        assertTrue(xmlFreed.get());

        AtomicBoolean arrayFreed = new AtomicBoolean();
        Array array = (Array) Proxy.newProxyInstance(
                Array.class.getClassLoader(), new Class<?>[]{Array.class},
                (proxy, method, args) -> {
                    if ("toString".equals(method.getName())) {
                        return "{1,NULL,3}";
                    }
                    if ("free".equals(method.getName())) {
                        arrayFreed.set(true);
                        return null;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        assertEquals("{1,NULL,3}", ShellPostgresqlDataUtil.valueStandardization(array));
        assertTrue(arrayFreed.get());
    }

    /**
     * 执行standardizesSqliteJdbc值列表处理
     */
    @Test
    public void standardizesSqliteJdbcValues() {
        assertNull(ShellSqliteDataUtil.valueStandardization(null));

        byte[] bytes = {4, 5, 6};
        assertArrayEquals(bytes, (byte[]) ShellSqliteDataUtil.valueStandardization(bytes));
        assertEquals("'quoted'", ShellSqliteDataUtil.valueStandardization("'quoted'"));
        assertEquals("sqlite clob", ShellSqliteDataUtil.valueStandardization(new MariaDbClob(
                "sqlite clob".getBytes(StandardCharsets.UTF_8))));
    }
}
