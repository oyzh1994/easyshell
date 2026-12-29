package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * 达梦数据库检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<FirebirdCheck> {

    /**
     * 构造达梦数据库检查约束
     */
    public FirebirdCheck() {
        super(DBDialect.FIREBIRD);

    }

    /**
     * 构造达梦数据库检查约束
     *
     * @param name 名称
     */
    public FirebirdCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(FirebirdCheck check) {
        this.copyCheck(check);
    }
}
