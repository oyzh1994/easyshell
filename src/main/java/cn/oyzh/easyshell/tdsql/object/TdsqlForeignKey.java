package cn.oyzh.easyshell.tdsql.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * TDSQL 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TdsqlForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<TdsqlForeignKey> {

    /**
     * 构造外键
     */
    public TdsqlForeignKey() {
        super(DBDialect.TDSQL);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public TdsqlForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(TdsqlForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
