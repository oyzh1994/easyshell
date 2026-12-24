package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * OpenGauss 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<OpenGaussCheck> {

    /**
     * 构造检查约束
     */
    public OpenGaussCheck() {
        super(DBDialect.OPENGAUSS);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public OpenGaussCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(OpenGaussCheck check) {
        this.copyCheck(check);
    }
}
