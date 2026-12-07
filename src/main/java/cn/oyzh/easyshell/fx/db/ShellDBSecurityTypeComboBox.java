package cn.oyzh.easyshell.fx.db;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 数据库安全类型下拉框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBSecurityTypeComboBox extends FXComboBox<String> {

    /**
     * 数据库方言
     */
    private DBDialect dialect;

    /**
     * 构造数据库安全类型下拉框
     */
    public ShellDBSecurityTypeComboBox() {
    }

    /**
     * 构造并初始化数据库安全类型下拉框
     *
     * @param dialect 数据库方言
     */
    public ShellDBSecurityTypeComboBox(DBDialect dialect) {
        this(dialect, true);
    }

    /**
     * 构造并初始化数据库安全类型下拉框
     *
     * @param dialect      数据库方言
     * @param includeEmpty 是否包含空选项
     */
    public ShellDBSecurityTypeComboBox(DBDialect dialect, boolean includeEmpty) {
        this.dialect = dialect;
        this.init(dialect, includeEmpty);
    }

    /**
     * 初始化安全类型下拉选项
     *
     * @param dialect 数据库方言
     */
    public void init(DBDialect dialect) {
        this.init(dialect, true);
    }

    /**
     * 初始化安全类型下拉选项
     *
     * @param dialect      数据库方言
     * @param includeEmpty 是否包含空选项
     */
    public void init(DBDialect dialect, boolean includeEmpty) {
        this.dialect = dialect;
        List<String> items = new ArrayList<>();
        if (dialect == null) {
            items.add("");
            items.add("DEFINER");
            items.add("CURRENT_USER");
        } else {
            switch (dialect) {
                // SQLServer：WITH EXECUTE AS CALLER/OWNER/SELF
                case SQLSERVER -> {
                    items.add("CALLER");
                    items.add("OWNER");
                    items.add("SELF");
                }
                // 达梦/DB2/Oracle：CURRENT_USER
                case DAMENG, DB2, ORACLE -> {
                    if (includeEmpty) {
                        items.add("");
                    }
                    items.add("DEFINER");
                    items.add("CURRENT_USER");
                }
                // MySQL/MariaDB：仅 DEFINER/INVOKER
                case MYSQL, MARIADB -> {
                    items.add("DEFINER");
                    items.add("INVOKER");
                }
                // PostgreSQL：默认 INVOKER，无未设置状态
                default -> {
                    if (includeEmpty) {
                        items.add("");
                    }
                    items.add("DEFINER");
                    items.add("INVOKER");
                }
            }
        }
        this.clearItems();
        this.addItems(items);
    }

    @Override
    public void select(String obj) {
        if (obj != null) {
            String value = obj.toUpperCase(Locale.ROOT);
            // SQLServer：INVOKER 映射为 CALLER，DEFINER 映射为 OWNER
            if (this.dialect == DBDialect.SQLSERVER) {
                if ("INVOKER".equals(value)) {
                    value = "CALLER";
                } else if ("DEFINER".equals(value)) {
                    value = "OWNER";
                }
            }
            super.select(value);
        } else {
            super.clearSelection();
        }
    }
}
