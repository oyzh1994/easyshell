package cn.oyzh.easyshell.oracle.check;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Oracle 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleCheck extends DBObject implements DBCheck, ObjectCopier<OracleCheck> {

    /**
     * 构造检查约束
     */
    public OracleCheck() {

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public OracleCheck(String name) {
        this.setName(name);
    }

    @Override
    public void copy(OracleCheck check) {
        this.copyCheck(check);
    }
}
