package cn.oyzh.easyshell.query.postgresql;

import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.sql.SQLXML;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * PostgresqlQueryResultValueTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-24
 */
public class PostgresqlQueryResultValueTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 执行keepsBytea值AsBinary处理
     *
     * @throws Exception 异常
     */
    @Test
    public void keepsByteaValueAsBinary() throws Exception {
        PostgresqlColumn column = new PostgresqlColumn("c_bytea");
        column.setType("BYTEA");
        assertTrue(column.supportBinary());
        byte[] bytes = {0x01, 0x23, 0x45, 0x67};

        Object parsed = new TestQueryResult().parse(column, bytes);

        assertSame(bytes, parsed);

        PostgresqlRecord record = new PostgresqlRecord(
                new DBColumns<>(List.of(column)), true);
        record.putValue(column, parsed);
        assertSame(bytes, record.getProperty(column.getName()).get());
    }

    /**
     * 执行keepsBit值AsBinaryBits处理
     *
     * @throws Exception 异常
     */
    @Test
    public void keepsBitValueAsBinaryBits() throws Exception {
        PostgresqlColumn column = new PostgresqlColumn("c_bit");
        column.setType("BIT");
        assertTrue(column.supportBit());

        Object parsed = new TestQueryResult().parse(column, true);

        assertArrayEquals(new byte[]{1}, (byte[]) parsed);
    }

    /**
     * 执行readsXML值As文本处理
     *
     * @throws Exception 异常
     */
    @Test
    public void readsXmlValueAsText() throws Exception {
        PostgresqlColumn column = new PostgresqlColumn("c_xml");
        column.setType("XML");
        String xml = "<row><id>1</id><val>10</val></row>";
        AtomicBoolean freed = new AtomicBoolean();
        SQLXML sqlXml = (SQLXML) Proxy.newProxyInstance(
                SQLXML.class.getClassLoader(), new Class<?>[]{SQLXML.class},
                (proxy, method, args) -> {
                    if ("getString".equals(method.getName())) {
                        return xml;
                    }
                    if ("free".equals(method.getName())) {
                        freed.set(true);
                        return null;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });

        Object parsed = new TestQueryResult().parse(column, sqlXml);

        assertEquals(xml, parsed);
        assertTrue(freed.get());
    }

    private static final class TestQueryResult extends ShellPostgresqlQueryResult {

        /**
         * 解析
         *
         * @param column 列
         * @param value 值
         * @return 处理结果
         * @throws Exception 异常
         */
        private Object parse(PostgresqlColumn column, Object value) throws Exception {
            return this.parseValue(column, value);
        }
    }
}
