package cn.oyzh.easyshell.oracle.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Oracle 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<OracleForeignKey> {

    /**
     * 构造外键
     */
    public OracleForeignKey() {
        super(DBDialect.ORACLE);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public OracleForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(OracleForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
