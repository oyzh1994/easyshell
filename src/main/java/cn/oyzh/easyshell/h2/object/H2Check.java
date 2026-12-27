package cn.oyzh.easyshell.h2.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * H2 表检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class H2Check extends ShellDBCheckBase implements DBCheck, ObjectCopier<H2Check> {

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    /**
     * 构造检查约束
     */
    public H2Check() {
        super(DBDialect.H2);
    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public H2Check(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(H2Check check) {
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
                : "CONSTRAINT " + H2GeneratorUtil.quote(this.getName()) + " " + sql;
    }
}
