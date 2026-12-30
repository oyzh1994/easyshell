package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;

/**
 * CrateDB 检查约束。
 * <p>
 * CrateDB 检查约束以 {@code CONSTRAINT name CHECK (clause)} 内联在建表语句中，
 * 约束名称会被保留且可通过 {@code SHOW CREATE TABLE} 回读；不支持独立的 ALTER 增删约束。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<CrateDBCheck> {

    /**
     * 构造 CrateDBCheck 实例
     */
    public CrateDBCheck() {
        super(DBDialect.CRATEDB);
    }

    /**
     * 构造 CrateDBCheck 实例
     *
     * @param name 名称
     */
    public CrateDBCheck(String name) {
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
    public void copy(CrateDBCheck check) {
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
        return CrateDBDdlUtil.checkDefinition(this);
    }
}
