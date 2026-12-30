package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.editor.incubator.control.JsonTextFiled;
import cn.oyzh.fx.editor.incubator.control.LongTextFiled;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.gui.text.field.BitTextField;
import cn.oyzh.fx.plus.gui.text.field.BooleanTextFiled;
import cn.oyzh.fx.plus.gui.text.field.DateTextField;
import cn.oyzh.fx.plus.gui.text.field.DateTimeTextField;
import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.fx.plus.gui.text.field.LimitTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.TimeTextField;
import cn.oyzh.fx.plus.gui.text.field.YearTextField;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.application.Platform;
import javafx.scene.Node;
import org.junit.BeforeClass;
import org.junit.Test;

import java.sql.Types;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 字段动态能力测试。
 * <p>
 * 验证字段能力按 JDBC 标准类型码（{@link Types}）动态推导，而不是依赖具体数据库的类型名枚举；
 * 记录网格据此选择正确的编辑控件，不再把所有列都识别为文本/字符串。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcColumnTypeTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 构造字段
     *
     * @param type     类型名
     * @param jdbcType JDBC 类型码
     * @return 字段
     */
    private static JdbcColumn column(String type, int jdbcType) {
        JdbcColumn column = new JdbcColumn(jdbcType);
        column.setName("c");
        column.setType(type);
        column.setSize(32);
        return column;
    }

    /**
     * 在 FX 线程执行断言
     *
     * @param action 断言
     * @throws Throwable 异常
     */
    private static void runOnFx(ThrowingRunnable action) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("test timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    @Test
    public void numericColumnUsesNumericControls() throws Throwable {
        runOnFx(() -> {
            JdbcColumn bigint = column("BIGINT", Types.BIGINT);
            assertTrue(bigint.supportInteger());
            assertFalse(bigint.supportString());
            assertFalse(bigint.supportText());
            assertFalse(bigint.supportDigits());
            assertTrue(DBNodeUtil.getNode(100L, bigint) instanceof NumberTextField);

            JdbcColumn numeric = column("NUMERIC", Types.NUMERIC);
            assertTrue(numeric.supportDigits());
            assertFalse(numeric.supportString());
            assertFalse(numeric.supportText());
            assertTrue(DBNodeUtil.getNode(100.25, numeric) instanceof DecimalTextField);

            JdbcColumn integer = column("INTEGER", Types.INTEGER);
            assertTrue(integer.supportInteger());
            assertTrue(DBNodeUtil.getNode(1, integer) instanceof NumberTextField);
        });
    }

    @Test
    public void stringAndTextColumnsUseCorrectControls() throws Throwable {
        runOnFx(() -> {
            JdbcColumn varchar = column("VARCHAR", Types.VARCHAR);
            assertTrue(varchar.supportString());
            assertTrue(varchar.supportSize());
            assertFalse(varchar.supportText());
            assertTrue(DBNodeUtil.getNode("abc", varchar) instanceof LimitTextField);

            JdbcColumn clob = column("CLOB", Types.CLOB);
            assertTrue(clob.supportText());
            assertTrue(clob.supportString());
            assertFalse(clob.supportSize());
            assertTrue(DBNodeUtil.getNode("abc", clob) instanceof LongTextFiled);
        });
    }

    @Test
    public void temporalBooleanBinaryColumnsUseCorrectControls() throws Throwable {
        runOnFx(() -> {
            assertTrue(DBNodeUtil.getNode("2026-12-18", column("DATE", Types.DATE)) instanceof DateTextField);
            assertTrue(DBNodeUtil.getNode("12:00:00", column("TIME", Types.TIME)) instanceof TimeTextField);
            JdbcColumn timestamp = column("TIMESTAMP", Types.TIMESTAMP);
            assertTrue(timestamp.supportTimestamp());
            assertTrue(timestamp.isDateTimeType());
            assertTrue(DBNodeUtil.getNode("2026-12-18 12:00:00", timestamp) instanceof DateTimeTextField);

            JdbcColumn bool = column("BOOLEAN", Types.BOOLEAN);
            assertTrue(bool.supportBoolean());
            assertTrue(DBNodeUtil.getNode(true, bool) instanceof BooleanTextFiled);
            // BooleanTextFiled默认仍保持true/false风格，避免影响其它依赖方
            BooleanTextFiled defaultField = new BooleanTextFiled();
            assertFalse(defaultField.isNumberStyle());
            defaultField.setValue(true);
            assertEquals("true", defaultField.getText());
            assertEquals(Boolean.TRUE, defaultField.getValue());
            defaultField.setValue(false);
            assertEquals("false", defaultField.getText());
            assertEquals(Boolean.FALSE, defaultField.getValue());
            assertEquals("true", BooleanTextFiled.format(true));
            // 需要数字风格的调用方可显式开启1/0模式
            BooleanTextFiled numberField = new BooleanTextFiled(true);
            assertTrue(numberField.isNumberStyle());
            numberField.setValue(true);
            assertEquals("1", numberField.getText());
            assertEquals(Boolean.TRUE, numberField.getValue());
            numberField.setValue(false);
            assertEquals("0", numberField.getText());
            assertEquals(Boolean.FALSE, numberField.getValue());
            assertEquals("1", BooleanTextFiled.format(true, true));
            // 驱动把布尔报成 Types.BIT 且类型名为 BOOL 时仍按布尔处理
            JdbcColumn bitBool = column("BOOL", Types.BIT);
            assertTrue(bitBool.supportBoolean());
            assertFalse(bitBool.supportBit());

            JdbcColumn bit = column("BIT", Types.BIT);
            assertTrue(bit.supportBit());
            assertTrue(DBNodeUtil.getNode("1", bit) instanceof BitTextField);

            JdbcColumn binary = column("VARBINARY", Types.VARBINARY);
            assertTrue(binary.supportBinary());
            assertTrue(DBNodeUtil.getNode(new byte[]{1}, binary) instanceof BinaryTextFiled);
        });
    }

    @Test
    public void yearColumnUsesYearControl() throws Throwable {
        runOnFx(() -> {
            // MySQL/MariaDB 的 YEAR：驱动报 Types.DATE，但字段类型真实为 YEAR，不能当日期列处理
            JdbcColumn year = column("YEAR", Types.DATE);
            assertTrue(year.isYearType());
            assertFalse(year.isDateType());
            assertFalse(year.isDateTimeType());
            assertFalse(year.isTimeType());
            assertFalse(year.supportInteger());
            assertFalse(year.supportString());

            // 驱动读取值为 java.sql.Date（2026-01-01），必须按年份回显
            Node node = DBNodeUtil.getNode(java.sql.Date.valueOf("2026-01-01"), year);
            assertTrue("YEAR 列应使用年份输入框", node instanceof YearTextField);
            YearTextField field = (YearTextField) node;
            assertEquals("2026", field.getText());
            assertEquals("2026", String.valueOf(field.getValue()));

            // 带长度的声明与其它类型名归类相同
            JdbcColumn year4 = column("YEAR(4)", Types.DATE);
            assertTrue(year4.isYearType());
            assertTrue(DBNodeUtil.getNode("1999", year4) instanceof YearTextField);
        });
    }

    @Test
    public void otherTypeCodesFallbackToTypeNameClassification() throws Throwable {
        runOnFx(() -> {
            // 很多驱动用 Types.OTHER 返回 jsonb，按类型名识别为 JSON
            JdbcColumn jsonb = column("JSONB", Types.OTHER);
            assertTrue(jsonb.supportJson());
            assertFalse(jsonb.supportText());
            assertTrue(DBNodeUtil.getNode("{}", jsonb) instanceof JsonTextFiled);

            // Kingbase/PostgreSQL 的 int8 不枚举方言类型名，同样按关键词归类为整数
            JdbcColumn int8 = column("int8", Types.OTHER);
            assertTrue(int8.supportInteger());
            assertTrue(DBNodeUtil.getNode(1L, int8) instanceof NumberTextField);

            // 无类型码时也能按类型名兜底
            JdbcColumn noCode = new JdbcColumn();
            noCode.setType("NUMERIC(10,2)");
            assertTrue(noCode.supportDigits());
            assertTrue(DBNodeUtil.getNode(1.5, noCode) instanceof DecimalTextField);

            // 未知类型不冒充文本/字符串控件
            JdbcColumn unknown = column("CUSTOM_TYPE", Types.OTHER);
            assertFalse(unknown.supportText());
            assertFalse(unknown.supportString());
            assertFalse(unknown.supportInteger());
            assertTrue(DBNodeUtil.getNode("x", unknown) instanceof FXTextField);
            assertFalse(DBNodeUtil.getNode("x", unknown) instanceof LimitTextField);
        });
    }

    @Test
    public void jsonColumnToleratesInvalidJsonText() throws Throwable {
        runOnFx(() -> {
            JdbcColumn jsonb = column("JSONB", Types.OTHER);
            for (String text : List.of("{a,b,中文}", "{1,2,3}", "{x}", "}")) {
                Node node = DBNodeUtil.getNode(text, jsonb);
                assertTrue("JSON 列应使用 JSON 输入框: " + text, node instanceof JsonTextFiled);
                JsonTextFiled field = (JsonTextFiled) node;
                assertEquals("非法 JSON 渲染应保留原文", text, field.getText());
                assertEquals("非法 JSON 读取应回退原文", text, field.getValue());
            }
            // 合法 JSON 仍能被解析为对象，静态格式化保持美化输出
            assertTrue("合法 JSON 应美化输出", JsonTextFiled.format("{\"a\":1}").contains("\n"));
            JsonTextFiled valid = (JsonTextFiled) DBNodeUtil.getNode("{\"a\":1}", jsonb);
            assertEquals("{\"a\":1}", valid.getText());
            assertFalse("合法 JSON 读取应解析为对象", valid.getValue() instanceof String);
        });
    }

    @Test
    public void staticStandardTypesDoNotAllClaimTextSupport() {
        ShellJdbcColumnUtil.init();
        assertTrue(DBColumnFieldManager.supportInteger(DBDialect.JDBC, "BIGINT"));
        assertFalse(DBColumnFieldManager.supportText(DBDialect.JDBC, "BIGINT"));
        assertFalse(DBColumnFieldManager.supportString(DBDialect.JDBC, "BIGINT"));
        assertTrue(DBColumnFieldManager.supportDigits(DBDialect.JDBC, "NUMERIC"));
        assertFalse(DBColumnFieldManager.supportText(DBDialect.JDBC, "NUMERIC"));
        assertTrue(DBColumnFieldManager.supportString(DBDialect.JDBC, "VARCHAR"));
        assertFalse(DBColumnFieldManager.supportText(DBDialect.JDBC, "VARCHAR"));
        assertTrue(DBColumnFieldManager.supportText(DBDialect.JDBC, "TEXT"));
        assertFalse(DBColumnFieldManager.supportTimestamp(DBDialect.JDBC, "DATE"));
        assertTrue(DBColumnFieldManager.supportTimestamp(DBDialect.JDBC, "TIMESTAMP"));
        assertTrue(DBColumnFieldManager.supportJson(DBDialect.JDBC, "JSON"));
        assertFalse(DBColumnFieldManager.supportText(DBDialect.JDBC, "JSON"));
    }

    /**
     * 可抛异常的 Runnable
     */
    @FunctionalInterface
    private interface ThrowingRunnable {
        /**
         * 执行
         *
         * @throws Throwable 异常
         */
        void run() throws Throwable;
    }
}
