package cn.oyzh.easyshell.phoenix.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;

/**
 * Phoenix 检查约束。
 * <p>
 * Phoenix 检查约束以 {@code CONSTRAINT name CHECK (clause)} 内联在建表语句中，
 * 约束名称会被保留且可通过 {@code SHOW CREATE TABLE} 回读；不支持独立的 ALTER 增删约束。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class PhoenixCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<PhoenixCheck> {

    /**
     * 构造 PhoenixCheck 实例
     */
    public PhoenixCheck() {
        super(DBDialect.PHOENIX);
    }

    /**
     * 构造 PhoenixCheck 实例
     *
     * @param name 名称
     */
    public PhoenixCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return false;
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getClause());
    }

    @Override
    public void copy(PhoenixCheck check) {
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
        return PhoenixDdlUtil.checkDefinition(this);
    }
}
