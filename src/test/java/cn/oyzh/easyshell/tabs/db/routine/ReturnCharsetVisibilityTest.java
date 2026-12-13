package cn.oyzh.easyshell.tabs.db.routine;

import org.junit.Assert;
import org.junit.Test;

/**
 * 函数设计页返回值「字符集」整行显隐判定回归。
 * <p>
 * 无字符集方言（Oracle/SQLServer/PG/DB2/SQLite/达梦）以及返回值类型不支持字符集时，
 * 整行（标签 + 下拉框）必须隐藏，不能只把下拉框置灰留下占位。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ReturnCharsetVisibilityTest {

    @Test
    public void dialectWithoutCharsetSupportHidesRow() {
        // Oracle 等方言 showCharsetColumns()=false，无论类型是否报告支持字符集都隐藏
        Assert.assertFalse(ShellDBFunctionDesignTabController.showReturnCharsetRow(false, true));
        Assert.assertFalse(ShellDBFunctionDesignTabController.showReturnCharsetRow(false, false));
    }

    @Test
    public void dialectWithCharsetSupportAndCharsetTypeShowsRow() {
        // MySQL/MariaDB + 字符类型：整行展示
        Assert.assertTrue(ShellDBFunctionDesignTabController.showReturnCharsetRow(true, true));
    }

    @Test
    public void dialectWithCharsetSupportButNonCharsetTypeHidesRow() {
        // MySQL/MariaDB + BIGINT 等非字符类型：字符集为空，整行隐藏
        Assert.assertFalse(ShellDBFunctionDesignTabController.showReturnCharsetRow(true, false));
    }
}
