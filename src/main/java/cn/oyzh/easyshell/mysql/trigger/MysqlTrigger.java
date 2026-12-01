package cn.oyzh.easyshell.mysql.trigger;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.object.DBObject;

/**
 * MySQL 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlTrigger extends DBObject implements DBTrigger, ObjectCopier<MysqlTrigger> {

    /**
     * 构造触发器
     */
    public MysqlTrigger() {
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public MysqlTrigger(String name) {
        this.setName(name);
    }

    @Override
    public void copy(MysqlTrigger trigger) {
        this.copyTrigger(trigger);
    }
}
