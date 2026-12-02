package cn.oyzh.easyshell.sqlite.check;

import cn.oyzh.easyshell.db.ShellDBCheckControlHelper;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * SQLite 表检查设计组件。
 *
 * @since 2026-11-02
 */
public class SQLiteCheckControl extends SQLiteCheck {

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBCheckControlHelper.nameControl(this, true);
    }

    /**
     * 创建子语句编辑控件
     *
     * @return 子语句编辑控件
     */
    public ClearableTextField getClauseControl() {
        return ShellDBCheckControlHelper.clauseControl(this, I18nHelper.pleaseInputContent(), true);
    }

    /**
     * 将检查约束转换为检查约束编辑控件
     *
     * @param check 检查约束
     * @return 检查约束编辑控件
     */
    public static SQLiteCheckControl of(SQLiteCheck check) {
        return ShellDBCheckControlHelper.of(check, SQLiteCheckControl::new);
    }

    /**
     * 将检查约束列表转换为检查约束编辑控件列表
     *
     * @param checks 检查约束列表
     * @return 检查约束编辑控件列表
     */
    public static List<SQLiteCheckControl> of(List<SQLiteCheck> checks) {
        return ShellDBCheckControlHelper.of(checks, SQLiteCheckControl::new);
    }
}
