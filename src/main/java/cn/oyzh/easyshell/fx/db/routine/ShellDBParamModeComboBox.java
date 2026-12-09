package cn.oyzh.easyshell.fx.db.routine;

import cn.oyzh.easyshell.util.db.ShellDBParamModeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 数据库存储过程参数模式下拉选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBParamModeComboBox extends FXComboBox<String> {

    /**
     * 是否仅支持输入参数
     */
    private final boolean inputOnly;

    /**
     * 构造存储过程参数模式下拉选择框
     */
    public ShellDBParamModeComboBox() {
        this(false);
    }

    /**
     * 构造存储过程参数模式下拉选择框
     *
     * @param inputOnly 是否仅支持输入参数
     */
    public ShellDBParamModeComboBox(boolean inputOnly) {
        this(null, inputOnly);
    }

    /**
     * 构造并初始化存储过程参数模式下拉选择框
     *
     * @param dialect 数据库方言
     */
    public ShellDBParamModeComboBox(DBDialect dialect) {
        this(dialect, false);
    }

    /**
     * 构造并初始化存储过程参数模式下拉选择框
     *
     * @param dialect   数据库方言
     * @param inputOnly 是否仅支持输入参数
     */
    public ShellDBParamModeComboBox(DBDialect dialect, boolean inputOnly) {
        this.inputOnly = inputOnly;
        this.init(dialect);
    }

    /**
     * 初始化参数模式下拉选项
     *
     * @param dialect 数据库方言
     */
    public void init(DBDialect dialect) {
        this.clearItems();
        this.addItems(ShellDBParamModeUtil.items(dialect, this.inputOnly));
    }
}
