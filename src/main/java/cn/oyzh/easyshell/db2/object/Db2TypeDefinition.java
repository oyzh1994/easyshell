package cn.oyzh.easyshell.db2.object;

import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;

/**
 * Db2用户自定义类型定义
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBType}，
 * 此类仅保留 Db2 名称去除首尾空白的方言处理。</p>
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class Db2TypeDefinition extends DBTypeBase implements DBType {

    /**
     * 构造类型定义实例
     */
    public Db2TypeDefinition() {
        super(DBDialect.DB2);
    }

}
