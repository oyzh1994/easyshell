package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.object.DBObject;

/**
 * 达梦表
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTable}，
 * 此类仅保留达梦特有的表空间。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdTable extends DBObject implements DBTable, ObjectCopier<FirebirdTable>, ObjectComparator<FirebirdTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.FIREBIRD;
    }

    @Override
    public void copy(FirebirdTable table) {
        this.copyTable(table);
    }

    @Override
    public boolean compare(FirebirdTable table) {
        if (table == null) {
            return false;
        }
        if (table == this) {
            return true;
        }
        if (!StringUtil.equals(this.getName(), table.getName())) {
            return false;
        }
        return StringUtil.equals(this.getSchema(), table.getSchema());
    }
}
