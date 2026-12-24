package cn.oyzh.easyshell.kingbase.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Kingbase 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class KingbaseForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<KingbaseForeignKey> {

    /**
     * 构造外键
     */
    public KingbaseForeignKey() {
        super(DBDialect.KINGBASE);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public KingbaseForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(KingbaseForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
