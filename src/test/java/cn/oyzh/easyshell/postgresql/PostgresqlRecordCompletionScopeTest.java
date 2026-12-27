package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordProperty;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * PostgreSQL 记录属性测试：新增行按列名放值时，必须复用记录的字段元数据。
 * <p>
 * 数据页「新增行」先 {@code newRecord()} 造一条带字段列表的空记录，再逐列
 * {@code putValue(String, value)}。若这里用不带类型的列名造一个新列，属性的类型信息
 * 全部丢失，单元格会一律按字符串渲染（整数列也变成字符串输入框）。
 *
 * @since 2026-12-09
 *
 * @author oyzh
 */
public class PostgresqlRecordCompletionScopeTest {

    /**
     * 按列名放值时必须复用 records 自带的字段元数据，而不是造一个只有名字的空列
     */
    @Test
    public void putValueByColumnNameKeepsColumnType() {
        PostgresqlColumn id = new PostgresqlColumn();
        id.setName("id");
        id.setType("integer");
        PostgresqlColumn name = new PostgresqlColumn();
        name.setName("name");
        name.setType("character varying");

        PostgresqlRecord record = new PostgresqlRecord(List.of(id, name));
        // 新增行的路径：按列名放值（接口的 putValue(DBColumn,..) 最终也会走到 putValue(String,..)）
        record.putValue("id", 1);
        record.putValue("name", "abc");

        PostgresqlRecordProperty idProp = (PostgresqlRecordProperty) record.getProperty("id");
        assertEquals("整数列必须保留 integer 类型，否则单元格会按字符串渲染",
                "integer", idProp.getColumn().getType());

        PostgresqlRecordProperty nameProp = (PostgresqlRecordProperty) record.getProperty("name");
        assertEquals("character varying", nameProp.getColumn().getType());
        assertEquals(DBDialect.POSTGRESQL, idProp.getColumn().getDialect());
    }

    /**
     * 字段列表里没有的列仍可放值，退回成只有名字的空列，不抛异常
     */
    @Test
    public void putValueByColumnNameFallsBackWhenColumnMissing() {
        PostgresqlRecord record = new PostgresqlRecord(List.of());
        record.putValue("id", 1);
        PostgresqlRecordProperty prop = (PostgresqlRecordProperty) record.getProperty("id");
        assertEquals("id", prop.getColumn().getName());
        assertEquals(1, prop.get());
    }
}
