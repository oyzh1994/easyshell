package cn.oyzh.easyshell.fx.db.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 数据库索引类型下拉选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBIndexTypeComboBox extends FXComboBox<String> implements DBDialectObject {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 构造索引类型下拉选择框
     *
     * @param dialect 数据库方言
     */
    public ShellDBIndexTypeComboBox(DBDialect dialect) {
        this.dialect = dialect;
        switch (this.dialect) {
            // MySQL/MariaDB：普通、全文、空间
            case MYSQL, MARIADB -> {
                this.addItem("NORMAL");
                this.addItem("FULLTEXT");
                this.addItem("SPATIAL");
            }
            // H2：普通、哈希、空间
            case H2 -> {
                this.addItem("NORMAL");
                this.addItem("HASH");
                this.addItem("SPATIAL");
            }
            // DB2/Oracle/PostgreSQL/SQLServer/SQLite/达梦：仅普通
            default -> this.addItem("NORMAL");
        }
    }

    @Override
    public final DBDialect getDialect() {
        return dialect;
    }

//    @Override
//    public void initNode() {
//        super.initNode();
//    }
}
