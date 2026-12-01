package cn.oyzh.easyshell.dameng.check;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.object.DBObject;

/**
 * 达梦数据库检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengCheck extends DBObject implements DBCheck, ObjectCopier<DamengCheck> {

    /**
     * 构造达梦数据库检查约束
     */
    public DamengCheck() {

    }

    /**
     * 构造达梦数据库检查约束
     *
     * @param name 名称
     */
    public DamengCheck(String name) {
        this.setName(name);
    }

    @Override
    public void copy(DamengCheck check) {
        this.copyCheck(check);
    }
}
