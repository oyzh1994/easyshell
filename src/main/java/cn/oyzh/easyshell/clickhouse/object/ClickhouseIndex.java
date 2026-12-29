package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;

/**
 * ClickHouse 数据跳过索引（INDEX name expr TYPE type GRANULARITY n）。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<ClickhouseIndex> {

    /**
     * 构造 ClickhouseIndex 实例
     */
    public ClickhouseIndex() {
        super(DBDialect.CLICKHOUSE);
        this.setType(DBIndex.TYPE_NORMAL);
    }

    /**
     * 构造 ClickhouseIndex 实例
     *
     * @param name 名称
     */
    public ClickhouseIndex(String name) {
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
    public void copy(ClickhouseIndex index) {
        if (index != null) {
            this.copyIndex(index);
            this.setIndexType(index.getIndexType());
            this.setGranularity(index.getGranularity());
        }
    }

    /**
     * 获取跳过索引类型
     *
     * @return 索引类型
     */
    public String getIndexType() {
        return this.getDataString("indexType");
    }

    public void setIndexType(String indexType) {
        this.putData("indexType", indexType);
    }

    /**
     * 获取粒度
     *
     * @return 粒度
     */
    public int getGranularity() {
        Integer value = this.getDataInteger("granularity");
        return value == null ? 1 : value;
    }

    public void setGranularity(int granularity) {
        this.putData("granularity", granularity);
    }
}
