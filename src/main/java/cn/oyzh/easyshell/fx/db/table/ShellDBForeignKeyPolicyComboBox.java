package cn.oyzh.easyshell.fx.db.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;

/**
 * 数据库外键删除策略下拉选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBForeignKeyPolicyComboBox extends FXComboBox<String> {

    /**
     * 构造外键删除策略下拉选择框
     */
    public ShellDBForeignKeyPolicyComboBox() {
    }

    /**
     * 构造并初始化外键删除策略下拉选择框
     *
     * @param dialect 数据库方言
     */
    public ShellDBForeignKeyPolicyComboBox(DBDialect dialect) {
        this.init(dialect);
    }

    /**
     * 初始化外键删除策略下拉选项
     *
     * @param dialect 数据库方言
     */
    public void init(DBDialect dialect) {
        List<String> items;
        if (dialect == null) {
            items = List.of("CASCADE");
        } else {
            items = switch (dialect) {
                // DB2/Oracle：不支持 RESTRICT
                case DB2, ORACLE -> List.of("CASCADE", "NO ACTION", "SET NULL");
                // PostgreSQL：支持 SET DEFAULT
                case POSTGRESQL -> List.of("CASCADE", "NO ACTION", "RESTRICT", "SET NULL", "SET DEFAULT");
                // SQLServer：支持 SET DEFAULT，不支持 RESTRICT
                case SQLSERVER -> List.of("CASCADE", "NO ACTION", "SET NULL", "SET DEFAULT");
                // 达梦/MySQL/MariaDB 等常规数据库
                default -> List.of("CASCADE", "NO ACTION", "RESTRICT", "SET NULL");
            };
        }
        this.clearItems();
        this.addItems(items);
    }
}
