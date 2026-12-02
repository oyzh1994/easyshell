package cn.oyzh.easyshell.sqlserver.check;

import cn.oyzh.easyshell.db.ShellDBCheckControlHelper;
import cn.oyzh.fx.gui.text.field.ClearableTextField;

import java.util.List;

/**
 * SqlServer数据库检查约束编辑控件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerCheckControl extends SqlServerCheck {

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBCheckControlHelper.nameControl(this);
    }

    /**
     * 创建子语句编辑控件
     *
     * @return 子语句编辑控件
     */
    public ClearableTextField getClauseControl() {
        return ShellDBCheckControlHelper.clauseControl(this);
    }

    /**
     * 将检查约束转换为检查约束编辑控件
     *
     * @param check 检查约束
     * @return 检查约束编辑控件
     */
    public static SqlServerCheckControl of(SqlServerCheck check) {
        return ShellDBCheckControlHelper.of(check, SqlServerCheckControl::new);
    }

    /**
     * 将检查约束列表转换为检查约束编辑控件列表
     *
     * @param checks 检查约束列表
     * @return 检查约束编辑控件列表
     */
    public static List<SqlServerCheckControl> of(List<SqlServerCheck> checks) {
        return ShellDBCheckControlHelper.of(checks, SqlServerCheckControl::new);
    }
}
