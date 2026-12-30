package cn.oyzh.easyshell.iris.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * Iris 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<IrisCheck> {

    /**
     * 构造检查约束
     */
    public IrisCheck() {
        super(DBDialect.IRIS);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public IrisCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(IrisCheck check) {
        this.copyCheck(check);
    }
}
