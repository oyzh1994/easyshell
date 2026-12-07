package cn.oyzh.easyshell.sqlserver.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * SqlServer 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<SqlServerCheck> {

    /**
     * 构造检查约束
     */
    public SqlServerCheck() {
        super(DBDialect.SQLSERVER);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public SqlServerCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(SqlServerCheck check) {
        this.copyCheck(check);
    }
}
