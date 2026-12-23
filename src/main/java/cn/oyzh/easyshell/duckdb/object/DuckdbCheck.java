package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;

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
        return true;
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
