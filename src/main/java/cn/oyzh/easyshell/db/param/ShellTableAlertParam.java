package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObjectList;

import java.util.List;

/**
 * 表修改参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellTableAlertParam<
        T extends DBTable,
        C extends DBColumn, CS extends DBColumns<C>,
        K extends DBCheck, KS extends DBObjectList<K>,
        I extends DBIndex, IS extends DBObjectList<I>,
        G extends DBTrigger, GS extends DBObjectList<G>,
        F extends DBForeignKey, FS extends DBObjectList<F>>
        extends ShellTableCreateParam<T, C, CS, K, KS, I, IS, G, GS, F, FS> {

    /**
     * 是否存在自动递增
     */
    private boolean existAutoIncrement;

    /**
     * 是否存在主键
     */
    private boolean existPrimaryKey;

    /**
     * 原主键列表
     */
    private List<String> primaryKeys;

    /**
     * 主键是否变更
     *
     * @return 结果
     */
    public boolean primaryKeyChanged() {
        if (this.hasColumns()) {
            for (C column : this.getColumns()) {
                if (column.isPrimaryKeyChanged()) {
                    return true;
                }
                if (column.isCreated() && column.isPrimaryKey()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 字段是否变更
     *
     * @return 结果
     */
    public boolean columnChanged() {
        if (this.hasColumns()) {
            for (C column : this.getColumns()) {
                if (column.isDeleted()) {
                    return true;
                }
                if (column.isCreated()) {
                    return true;
                }
                if (column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 是否存在自动递增
     *
     * @return 结果
     */
    public boolean isExistAutoIncrement() {
        return this.existAutoIncrement;
    }

    /**
     * 设置是否存在自动递增
     *
     * @param existAutoIncrement 是否存在自动递增
     */
    public void setExistAutoIncrement(boolean existAutoIncrement) {
        this.existAutoIncrement = existAutoIncrement;
    }

    /**
     * 是否存在主键
     *
     * @return 结果
     */
    public boolean isExistPrimaryKey() {
        return this.existPrimaryKey;
    }

    /**
     * 设置是否存在主键
     *
     * @param existPrimaryKey 是否存在主键
     */
    public void setExistPrimaryKey(boolean existPrimaryKey) {
        this.existPrimaryKey = existPrimaryKey;
    }

    /**
     * 获取原主键列表
     *
     * @return 原主键列表
     */
    public List<String> getPrimaryKeys() {
        return this.primaryKeys;
    }

    /**
     * 设置原主键列表
     *
     * @param primaryKeys 原主键列表
     */
    public void setPrimaryKeys(List<String> primaryKeys) {
        this.primaryKeys = primaryKeys;
    }
}
