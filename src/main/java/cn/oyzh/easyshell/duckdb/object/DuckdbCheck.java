package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.control.Tooltip;

/**
 * DuckDB 检查约束。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<DuckdbCheck> {

    /**
     * 构造 DuckdbCheck 实例
     */
    public DuckdbCheck() {
        super(DBDialect.DUCKDB);
    }

    /**
     * 构造 DuckdbCheck 实例
     *
     * @param name 名称
     */
    public DuckdbCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        // 控件初始化 setText 时不能无条件打 changed 标记；是否变化由原始快照和属性监听器判断。
        return false;
    }

    @Override
    public ClearableTextField getNameControl() {
        ClearableTextField nameControl = super.getNameControl();
        if (nameControl != null) {
            // DuckDB 2.0.1 会忽略 CREATE CONSTRAINT 中的 CHECK 名称，也不支持 RENAME/DROP CONSTRAINT。
            // 与外键名称一样整体禁用，避免清除按钮仍可操作造成“看起来能改名/清空”。
            nameControl.setDisable(true);
            nameControl.setFocusTraversable(false);
            Tooltip tooltip = new Tooltip(ShellI18nHelper.duckdbCheckNameTooltip());
            Tooltip.install(nameControl, tooltip);
        }
        return nameControl;
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getClause());
    }

    @Override
    public void copy(DuckdbCheck check) {
        if (check != null) {
            this.copyCheck(check);
        }
    }

    /**
     * 生成约束定义 SQL
     *
     * @return 约束定义 SQL
     */
    public String toConstraintSql() {
        String sql = "CHECK (" + StringUtil.blankToDefault(this.getClause(), "").trim() + ")";
        return StringUtil.isBlank(this.getName()) ? sql
                : "CONSTRAINT " + DuckdbDdlUtil.quote(this.getName()) + " " + sql;
    }
}
