package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 达梦浮点类型识别测试。
 * <p>
 * 记录页单元格按列类型选编辑器和背景色：{@code supportDigits()} 为 true 时是浮点
 * （浅蓝背景 + 小数输入框），为 false 时落到默认的字符类型（粉红背景 + 普通文本框）。
 * FLOAT/DOUBLE/DOUBLE PRECISION 必须识别为浮点，长度标记保持关闭。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengFloatTypeTest {

    @BeforeClass
    public static void initFields() {
        ShellDamengColumnUtil.init();
    }

    private static void assertFloatingType(String type) {
        assertTrue(type + " 应识别为浮点类型（supportDigits）",
                DBColumnFieldManager.supportDigits(DBDialect.DAMENG, type));
        assertFalse(type + " 不应带长度（supportSize）",
                DBColumnFieldManager.supportSize(DBDialect.DAMENG, type));
    }

    /**
     * FLOAT 识别为浮点。
     */
    @Test
    public void floatIsDigitsType() {
        this.assertFloatingType("FLOAT");
    }

    /**
     * DOUBLE 识别为浮点。
     */
    @Test
    public void doubleIsDigitsType() {
        this.assertFloatingType("DOUBLE");
    }

    /**
     * DOUBLE PRECISION 识别为浮点。
     */
    @Test
    public void doublePrecisionIsDigitsType() {
        this.assertFloatingType("DOUBLE PRECISION");
    }
}
