package cn.oyzh.easyshell.kingbase.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Kingbase表
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTable}，
 * 此类仅保留 Kingbase 特有的表空间。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class KingbaseTable extends DBObject implements DBTable, ObjectCopier<KingbaseTable>, ObjectComparator<KingbaseTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.KINGBASE;
    }

    @Override
    public void copy(KingbaseTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
    }

    @Override
    public boolean compare(KingbaseTable table) {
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
