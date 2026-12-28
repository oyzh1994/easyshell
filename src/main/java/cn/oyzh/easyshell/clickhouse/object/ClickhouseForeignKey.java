package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;

/**
 * ClickHouse 外键模型（ClickHouse 不支持外键约束，保留模型以兼容设计页）。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<ClickhouseForeignKey> {

    public ClickhouseForeignKey() {
        super(DBDialect.CLICKHOUSE);
    }

    public ClickhouseForeignKey(String name) {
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
    public void copy(ClickhouseForeignKey foreignKey) {
        if (foreignKey != null) {
            this.copyForeignKey(foreignKey);
        }
    }
}