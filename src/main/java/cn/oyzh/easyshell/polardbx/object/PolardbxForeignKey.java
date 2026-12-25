package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * PolarDB-X 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<PolardbxForeignKey> {

    /**
     * 构造外键
     */
    public PolardbxForeignKey() {
        super(DBDialect.POLARDBX);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public PolardbxForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(PolardbxForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
