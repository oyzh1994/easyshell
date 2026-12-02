package cn.oyzh.easyshell.fx.db.routine;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;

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
        List<String> items = new ArrayList<>();
        items.add("IN");
        if (dialect == null) {
            items.add("OUT");
            items.add("IN/OUT");
        } else {
            switch (dialect) {
                // MySQL/MariaDB/PostgreSQL：INOUT
                case MYSQL, MARIADB, POSTGRESQL -> items.add("INOUT");
                // SQLServer：OUT，函数参数仅支持 IN
                case SQLSERVER -> {
                    if (!this.inputOnly) {
                        items.add("OUT");
                    }
                }
                // 达梦/DB2/Oracle：IN/OUT
                default -> {
                    items.add("OUT");
                    items.add("IN/OUT");
                }
            }
        }
        this.clearItems();
        this.addItems(items);
    }
}
