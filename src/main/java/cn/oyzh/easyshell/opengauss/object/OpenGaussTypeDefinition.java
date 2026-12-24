package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;

/**
 * OpenGauss用户自定义类型定义
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBType}，
 * 此类仅保留 OpenGauss 的对象类型常量。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussTypeDefinition extends DBTypeBase implements DBType {

    /**
     * 构造类型定义实例
     */
    public OpenGaussTypeDefinition() {
        super(DBDialect.OPENGAUSS);
    }

    public static final String OBJECT_TYPE_ENUM = "ENUM";

    public static final String OBJECT_TYPE_DOMAIN = "DOMAIN";

    public static final String OBJECT_TYPE_COMPOSITE = "COMPOSITE";

    public static final String OBJECT_TYPE_RANGE = "RANGE";
}
