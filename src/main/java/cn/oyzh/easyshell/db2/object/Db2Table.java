package cn.oyzh.easyshell.db2.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2表
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTable}，
 * 此类仅保留 Db2 特有的表空间与名称去除首尾空白的方言处理。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2Table extends DBObject implements DBTable, ObjectCopier<Db2Table>, ObjectComparator<Db2Table> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DB2;
    }

    @Override
    public void copy(Db2Table table) {
        this.copyTable(table);
    }

    @Override
    public boolean compare(Db2Table table) {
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
