package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * PostgreSQL 字段类型解析测试。
 * <p>
 * FORMAT_TYPE 会把内部单字节类型 {@code "char"} 原样带引号输出，直接大写会变成 {@code "CHAR"}，
 * 既不在字段类型候选列表里，也不该把引号展示给用户；解析时应归一为标准写法 {@code CHARACTER(1)}。
 */
public class PostgresqlColumnTypeParseTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 内部类型 "char" 归一为 CHARACTER(1)
     */
    @Test
    public void normalizesInternalCharType() {
        PostgresqlColumn column = parse("\"char\"");
        assertEquals("CHARACTER", column.getType());
        assertEquals(Integer.valueOf(1), column.getSize());
        assertNull(column.getDigits());
    }

    /**
     * 内部类型两侧空白不影响归一
     */
    @Test
    public void normalizesInternalCharTypeWithSpaces() {
        PostgresqlColumn column = parse("  \"char\" ");
        assertEquals("CHARACTER", column.getType());
        assertEquals(Integer.valueOf(1), column.getSize());
    }

    /**
     * 常规字符类型解析不受影响
     */
    @Test
    public void keepsCharacterTypes() {
        PostgresqlColumn charColumn = parse("character(4)");
        assertEquals("CHARACTER", charColumn.getType());
        assertEquals(Integer.valueOf(4), charColumn.getSize());

        PostgresqlColumn varyingColumn = parse("character varying(30)");
        assertEquals("CHARACTER VARYING", varyingColumn.getType());
        assertEquals(Integer.valueOf(30), varyingColumn.getSize());

        PostgresqlColumn textColumn = parse("text");
        assertEquals("TEXT", textColumn.getType());
        assertNull(textColumn.getSize());
    }

    /**
     * 数值类型的小数位解析不受影响
     */
    @Test
    public void keepsNumericDigits() {
        PostgresqlColumn column = parse("numeric(10,2)");
        assertEquals("NUMERIC", column.getType());
        assertEquals(Integer.valueOf(10), column.getSize());
        assertEquals(Integer.valueOf(2), column.getDigits());
    }

    /**
     * 走真实解析入口
     *
     * @param rawType FORMAT_TYPE 输出的类型
     * @return 解析后的字段
     */
    private static PostgresqlColumn parse(String rawType) {
        try {
            ShellPostgresqlClient client = new ShellPostgresqlClient(new ShellConnect());
            PostgresqlColumn column = new PostgresqlColumn();
            Method method = ShellPostgresqlClient.class.getDeclaredMethod("parseColumnType",
                    PostgresqlColumn.class, String.class);
            method.setAccessible(true);
            method.invoke(client, column, rawType);
            return column;
        } catch (Exception ex) {
            throw new AssertionError("解析字段类型失败：" + rawType, ex);
        }
    }
}
