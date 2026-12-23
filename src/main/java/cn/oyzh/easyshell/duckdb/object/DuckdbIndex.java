package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;

/**
 * DuckDB 索引。
 * <p>
 * Duckdb 索引仅有普通/唯一两类，且不支持部分索引（WHERE）、索引类型与方法。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<DuckdbIndex> {

    /**
     * 构造 DuckdbIndex 实例
     */
    public DuckdbIndex() {
        super(DBDialect.DUCKDB);
        this.setType(DBIndex.TYPE_NORMAL);
    }

    /**
     * 构造 DuckdbIndex 实例
     *
     * @param name 名称
     */
    public DuckdbIndex(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || CollectionUtil.isEmpty(this.getColumns());
    }

    @Override
    public void copy(DuckdbIndex index) {
        if (index != null) {
            this.copyIndex(index);
        }
    }
}
