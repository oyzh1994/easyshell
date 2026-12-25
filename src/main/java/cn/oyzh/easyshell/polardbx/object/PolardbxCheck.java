package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * PolarDB-X 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<PolardbxCheck> {

    /**
     * 构造检查约束
     */
    public PolardbxCheck() {
        super(DBDialect.POLARDBX);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public PolardbxCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(PolardbxCheck check) {
        this.copyCheck(check);
    }
}
