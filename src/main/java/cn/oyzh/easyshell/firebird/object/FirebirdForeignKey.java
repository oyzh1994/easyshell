package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Firebird外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<FirebirdForeignKey> {

    /**
     * 构造外键
     */
    public FirebirdForeignKey() {
        super(DBDialect.FIREBIRD);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public FirebirdForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(FirebirdForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
