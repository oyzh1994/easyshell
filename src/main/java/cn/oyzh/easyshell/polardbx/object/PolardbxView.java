package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * PolarDB-X视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 PolarDB-X 特有的定义者、算法、检查选项。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxView extends DBObject implements DBView, ObjectCopier<PolardbxView>, ObjectComparator<PolardbxView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.POLARDBX;
    }

    /**
     * 获取定义者
     *
     * @return 定义者
     */
    public String getDefiner() {
        return this.getDataString("definer");
    }

    /**
     * 设置定义者
     *
     * @param definer 定义者
     */
    public void setDefiner(String definer) {
        this.putData("definer", definer);
    }

    /**
     * 获取算法
     *
     * @return 算法
     */
    public String getAlgorithm() {
        return this.getDataString("algorithm");
    }

    /**
     * 设置算法
     *
     * @param algorithm 算法
     */
    public void setAlgorithm(String algorithm) {
        this.putData("algorithm", algorithm);
    }

    /**
     * 获取检查选项
     *
     * @return 检查选项
     */
    public String getCheckOption() {
        return this.getDataString("checkOption");
    }

    /**
     * 设置检查选项
     *
     * @param checkOption 检查选项
     */
    public void setCheckOption(String checkOption) {
        this.putData("checkOption", checkOption);
    }

    /**
     * 是否包含检查选项
     *
     * @return 结果
     */
    public boolean hasCheckOption() {
        String checkOption = this.getCheckOption();
        return StringUtil.isNotBlank(checkOption) && !StringUtil.equalsIgnoreCase(checkOption, "NONE");
    }

    @Override
    public DBColumns<PolardbxColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(PolardbxView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        this.setDefiner(view.getDefiner());
        this.setAlgorithm(view.getAlgorithm());
        this.setCheckOption(view.getCheckOption());
    }

    @Override
    public boolean compare(PolardbxView view) {
        if (view == null) {
            return false;
        }
        if (view == this) {
            return true;
        }
        if (!StringUtil.equals(this.getName(), view.getName())) {
            return false;
        }
        return StringUtil.equals(this.getDbName(), view.getDbName());
    }
}
