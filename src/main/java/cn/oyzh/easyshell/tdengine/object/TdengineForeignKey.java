package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;

/**
 * TDengine 外键模型（TDengine 不支持外键约束，保留模型以兼容设计页）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<TdengineForeignKey> {

    public TdengineForeignKey() {
        super(DBDialect.TDENGINE);
    }

    public TdengineForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName())
                || CollectionUtil.isEmpty(this.getColumns())
                || CollectionUtil.isEmpty(this.getReferencedColumns())
                || StringUtil.isBlank(this.getReferencedTable());
    }

    @Override
    public void copy(TdengineForeignKey foreignKey) {
        if (foreignKey != null) {
            this.copyForeignKey(foreignKey);
        }
    }
}