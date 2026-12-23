package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * OceanBase 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<OceanbaseCheck> {

    /**
     * 构造检查约束
     */
    public OceanbaseCheck() {
        super(DBDialect.OCEANBASE);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public OceanbaseCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(OceanbaseCheck check) {
        this.copyCheck(check);
    }
}
