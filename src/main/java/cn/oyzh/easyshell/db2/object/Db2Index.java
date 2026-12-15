package cn.oyzh.easyshell.db2.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Db2索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 Db2 特有的索引类型解析规则。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Index extends ShellDBIndexBase implements DBIndex, ObjectCopier<Db2Index>, ObjectComparator<Db2Index> {

    /**
     * 构造Db2Index实例
     */
    public Db2Index() {
        super(DBDialect.DB2);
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
        // selectIndexes 的 SQL 把 CLUS 映射为 CLUSTERED 返回，DDL 兜底路径则直接传 CLUS，两者都要识别
        if (StringUtil.equalsAnyIgnoreCase(type, "CLUS", "CLUSTER", "CLUSTERED")) {
            this.setMethod("CLUS");
        } else if (StringUtil.equalsIgnoreCase(type, "BLOK")) {
            this.setMethod("BLOK");
        } else {
            this.setMethod("BTREE");
        }
    }

    /**
     * DB2 LUW 的 CREATE INDEX 只支持普通索引与 CLUSTER 聚簇索引；
     * 块索引（INDEXTYPE=BLOK）由建表时的 ORGANIZE BY DIMENSIONS 自动生成，
     * 不能手动 CREATE，也没有 BITMAP/FUNCTION 索引。
     * 通用 {@link cn.oyzh.fx.db.index.DBIndexMethodComboBox} 却把 DB2 与 Oracle
     * 归为一组给出 BTREE/BITMAP/FUNCTION，选后 DDL 生成会被忽略、重载又映射回 BTREE。
     * 这里覆写为可手动创建的真实选项，避免 UI 提供无效选择。
     *
     * @return DB2 可创建的索引方式选项
     */
    @Override
    protected java.util.List<String> methodItems() {
        return java.util.List.of("", "BTREE", "CLUS");
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || CollectionUtil.isEmpty(this.getColumns());
    }

    @Override
    public void copy(Db2Index index) {
        this.copyIndex(index);
    }

    @Override
    public boolean compare(Db2Index index) {
        return index != null && StringUtil.equalsIgnoreCase(this.getName(), index.getName());
    }
}
