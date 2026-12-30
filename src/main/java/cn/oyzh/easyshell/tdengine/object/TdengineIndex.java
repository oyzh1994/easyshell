package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;

/**
 * TDengine 标签索引（CREATE INDEX name ON db.stable(tag_column)）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<TdengineIndex> {

    public TdengineIndex() {
        super(DBDialect.TDENGINE);
        this.setType(DBIndex.TYPE_NORMAL);
    }

    public TdengineIndex(String name) {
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
    public void copy(TdengineIndex index) {
        if (index != null) {
            this.copyIndex(index);
            this.setIndexType(index.getIndexType());
        }
    }

    /**
     * 获取索引类型
     *
     * @return 索引类型
     */
    public String getIndexType() {
        return this.getDataString("indexType");
    }

    public void setIndexType(String indexType) {
        this.putData("indexType", indexType);
    }
}
