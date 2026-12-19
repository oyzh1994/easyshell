package cn.oyzh.easyshell.access.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;

/**
 * Microsoft Access 检查约束。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<AccessCheck> {

    /**
     * 构造 AccessCheck 实例
     */
    public AccessCheck() {
        super(DBDialect.ACCESS);
    }

    /**
     * 构造 AccessCheck 实例
     *
     * @param name 名称
     */
    public AccessCheck(String name) {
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
    public void copy(AccessCheck check) {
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
                : "CONSTRAINT " + AccessDdlUtil.quote(this.getName()) + " " + sql;
    }
}
