package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.fx.db.DBDialect;

import java.util.List;

/**
 * Oracle索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 Oracle 特有的索引类型/方式解析规则。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<OracleIndex>, ObjectComparator<OracleIndex> {

    /**
     * 构造OracleIndex实例
     */
    public OracleIndex() {
        super(DBDialect.ORACLE);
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
    protected List<String> methodItems() {
        return ShellIndexHelper.oracleIndexMethodOptions(this.getMethod());
    }

    @Override
    public boolean isInvalid() {
        // 设计页不展示索引类型，类型由方言固定，不参与必填校验
        return StringUtil.isBlank(this.getName()) || !this.hasColumns();
    }

    @Override
    public void copy(OracleIndex index) {
        this.copyIndex(index);
    }

    @Override
    public boolean compare(OracleIndex index) {
        return index != null && StringUtil.equalsIgnoreCase(this.getName(), index.getName());
    }
}
