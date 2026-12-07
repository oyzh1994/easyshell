package cn.oyzh.easyshell.dameng.object;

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
 * @since 2025-11-06
 */
public class DamengCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<DamengCheck> {

    /**
     * 构造达梦数据库检查约束
     */
    public DamengCheck() {
        super(DBDialect.DAMENG);

    }

    /**
     * 构造达梦数据库检查约束
     *
     * @param name 名称
     */
    public DamengCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(DamengCheck check) {
        this.copyCheck(check);
    }
}
