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

    /**
     * Oracle 索引方式可选清单。
     * <p>
     * 通用下拉框把 Oracle 与 DB2 归为一组给出 BTREE/BITMAP/FUNCTION，但当前表设计
     * 生成器没有函数索引的表达式列支持，选择 FUNCTION 实际只会创建成普通 B-tree 索引，
     * 保存刷新后回显 BTREE。这里按真实 DDL 能力裁剪选项；若当前索引从数据字典回读
     * 到已有 FUNCTION（真实函数索引），则补入该项保证回显真实值。
     *
     * @return Oracle 可创建的索引方式选项
     */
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
