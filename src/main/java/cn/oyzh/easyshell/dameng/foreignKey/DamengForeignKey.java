package cn.oyzh.easyshell.dameng.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * 达梦外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<DamengForeignKey> {

    /**
     * 构造外键
     */
    public DamengForeignKey() {
        super(DBDialect.DAMENG);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public DamengForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(DamengForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
