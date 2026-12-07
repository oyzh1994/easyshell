package cn.oyzh.easyshell.dameng.object;

import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;

/**
 * 达梦用户自定义类型定义
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBType}，此类不再保留重复字段。</p>
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class DamengTypeDefinition extends DBTypeBase implements DBType {

    /**
     * 构造类型定义实例
     */
    public DamengTypeDefinition() {
        super(DBDialect.DAMENG);
    }
}
