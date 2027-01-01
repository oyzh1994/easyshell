package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * CockroachDB 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<CockroachDBForeignKey> {

    /**
     * 构造外键
     */
    public CockroachDBForeignKey() {
        super(DBDialect.COCKROACHDB);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public CockroachDBForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(CockroachDBForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
