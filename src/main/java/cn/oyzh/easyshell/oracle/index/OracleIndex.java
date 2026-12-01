package cn.oyzh.easyshell.oracle.index;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Oracle索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 Oracle 特有的索引类型/方式解析规则。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleIndex extends DBObject implements DBIndex, ObjectCopier<OracleIndex>, ObjectComparator<OracleIndex> {

    public OracleIndex() {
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
        if (StringUtil.equalsIgnoreCase(type, "BITMAP")) {
            this.setMethod("BITMAP");
        } else if (StringUtil.containsIgnoreCase(type, "FUNCTION")) {
            this.setMethod("FUNCTION");
        } else {
            this.setMethod("BTREE");
        }
    }

    @Override
    public void copy(OracleIndex index) {
        this.copyIndex(index);
    }

    /**
     * 比较是否为同一个索引
     *
     * @param index 索引
     * @return 结果
     */
    @Override
    public boolean compare(OracleIndex index) {
        return index != null && StringUtil.equalsIgnoreCase(this.getName(), index.getName());
    }
}
