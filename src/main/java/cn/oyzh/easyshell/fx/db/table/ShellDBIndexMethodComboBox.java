package cn.oyzh.easyshell.fx.db.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;

/**
 * 数据库索引方法下拉选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBIndexMethodComboBox extends FXComboBox<String> {

    /**
     * 构造索引方法下拉选择框
     */
    public ShellDBIndexMethodComboBox() {
    }

    /**
     * 构造并初始化索引方法下拉选择框
     *
     * @param dialect 数据库方言
     */
    public ShellDBIndexMethodComboBox(DBDialect dialect) {
        this.init(dialect);
    }

    /**
     * 初始化索引方法下拉选项
     *
     * @param dialect 数据库方言
     */
    public void init(DBDialect dialect) {
        List<String> items;
        if (dialect == null) {
            items = List.of("");
        } else {
            items = switch (dialect) {
                // MySQL/MariaDB：BTREE、HASH
                case MYSQL, MARIADB -> List.of("", "BTREE", "HASH");
                // Oracle/DB2：BTREE、位图、函数索引
                case ORACLE, DB2 -> List.of("", "BTREE", "BITMAP", "FUNCTION");
                // PostgreSQL：BTREE、HASH、GIN、GIST、BRIN、SPGIST
                case POSTGRESQL -> List.of("", "BTREE", "HASH", "GIN", "GIST", "BRIN", "SPGIST");
                // SQLServer：聚集、非聚集、列存储等
                case SQLSERVER -> List.of("", "CLUSTERED", "NONCLUSTERED", "COLUMNSTORE", "CLUSTERED COLUMNSTORE", "NONCLUSTERED COLUMNSTORE");
                // 达梦：BTREE、HASH、位图、聚集、全文、空间、函数
                case DAMENG -> List.of("", "BTREE", "HASH", "BITMAP", "CLUSTER", "FULLTEXT", "SPATIAL", "FUNCTION");
                // H2/SQLite：仅 BTREE
                default -> List.of("BTREE");
            };
        }
        this.clearItems();
        this.addItems(items);
    }
}
