package cn.oyzh.easyshell.db2.index;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 Db2 特有的索引类型解析规则。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Index extends DBObject implements DBIndex, ObjectCopier<Db2Index>, ObjectComparator<Db2Index> {

    public Db2Index() {
    }

    /**
     * 根据索引类型与唯一性设置类型和方式
     *
     * @param type       索引类型
     * @param noneUnique 非唯一标识
     */
    public void type(String type, int noneUnique) {
        this.setUnique(noneUnique == 0);
        this.setType("NORMAL");
        // DB2 LUW 的索引类型来自 SYSCAT.INDEXES.INDEXTYPE：
        // REG=普通索引，CLUS=聚簇索引，BLOK=块索引；DB2 没有 BITMAP 索引。
        if (StringUtil.equalsAnyIgnoreCase(type, "CLUS", "CLUSTER")) {
            this.setMethod("CLUS");
        } else if (StringUtil.equalsIgnoreCase(type, "BLOK")) {
            this.setMethod("BLOK");
        } else {
            this.setMethod("BTREE");
        }
    }

    /**
     * 是否无效
     *
     * @return 结果
     */
    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || CollectionUtil.isEmpty(this.getColumns());
    }

    @Override
    public void copy(Db2Index index) {
        this.copyIndex(index);
    }

    /**
     * 比较是否为同一个索引
     *
     * @param index 索引
     * @return 结果
     */
    @Override
    public boolean compare(Db2Index index) {
        return index != null && StringUtil.equalsIgnoreCase(this.getName(), index.getName());
    }
}
