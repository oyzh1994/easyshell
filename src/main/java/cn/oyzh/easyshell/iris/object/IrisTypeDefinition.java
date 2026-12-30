package cn.oyzh.easyshell.iris.object;

import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;

/**
 * Iris用户自定义类型定义
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBType}，
 * 此类仅保留 Iris 的对象类型常量。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisTypeDefinition extends DBTypeBase implements DBType {

    /**
     * 构造类型定义实例
     */
    public IrisTypeDefinition() {
        super(DBDialect.IRIS);
    }

    public static final String OBJECT_TYPE_ALIAS = "ALIAS";

    public static final String OBJECT_TYPE_TABLE = "TABLE";
}
