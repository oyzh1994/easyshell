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
 * 类型名保持数据库给出的原始大小写：FORMAT_TYPE 对内部单字节类型输出带引号的 {@code "char"}，
 * 对定长字符串输出 {@code character(n)}。上层不能大写归一，否则 {@code "char"} 会变成不存在的 {@code "CHAR"}。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class PostgresqlColumnTypeParseTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 内部类型 "char" 保持原样
     */
    @Test
    public void keepsInternalCharType() {
        PostgresqlColumn column = parse("\"char\"");
        assertEquals("\"char\"", column.getType());
        assertNull(column.getSize());
        assertNull(column.getDigits());
    }

    /**
     * 内部类型两侧空白不影响结果
     */
    @Test
    public void keepsInternalCharTypeWithSpaces() {
        PostgresqlColumn column = parse("  \"char\" ");
        assertEquals("\"char\"", column.getType());
    }

    /**
     * 字符类型保留原始大小写，长度拆分不受影响
     */
    @Test
    public void keepsCharacterTypes() {
        PostgresqlColumn charColumn = parse("character(4)");
        assertEquals("character", charColumn.getType());
        assertEquals(Integer.valueOf(4), charColumn.getSize());

        PostgresqlColumn varyingColumn = parse("character varying(30)");
        assertEquals("character varying", varyingColumn.getType());
        assertEquals(Integer.valueOf(30), varyingColumn.getSize());

        PostgresqlColumn textColumn = parse("text");
        assertEquals("text", textColumn.getType());
        assertNull(textColumn.getSize());
    }

    /**
     * 数值类型的小数位解析不受影响
     */
    @Test
    public void keepsNumericDigits() {
        PostgresqlColumn column = parse("numeric(10,2)");
        assertEquals("numeric", column.getType());
        assertEquals(Integer.valueOf(10), column.getSize());
        assertEquals(Integer.valueOf(2), column.getDigits());
    }

    /**
     * 设置类型不再做大写归一
     */
    @Test
    public void doesNotUpperCaseType() {
        PostgresqlColumn column = new PostgresqlColumn();
        column.setType("  Integer ");
        assertEquals("Integer", column.getType());
        column.setType("\"char\"");
        assertEquals("\"char\"", column.getType());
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
