package cn.oyzh.easyshell.derby.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * Derby 表检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class DerbyCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<DerbyCheck> {

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    /**
     * 构造检查约束
     */
    public DerbyCheck() {
        super(DBDialect.DERBY);
    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public DerbyCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(DerbyCheck check) {
        this.copyCheck(check);
    }

    /**
     * 生成约束定义 SQL。
     *
     * @return 约束定义 SQL
     */
    public String toConstraintSql() {
        String sql = "CHECK (" + StringUtil.blankToDefault(this.getClause(), "").trim() + ")";
        return StringUtil.isBlank(this.getName()) ? sql
                : "CONSTRAINT " + DerbyGeneratorUtil.quote(this.getName()) + " " + sql;
    }
}
