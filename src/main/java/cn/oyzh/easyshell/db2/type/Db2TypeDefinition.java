package cn.oyzh.easyshell.db2.type;

import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2用户自定义类型定义
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTypeDefinition}，
 * 此类仅保留 Db2 名称去除首尾空白的方言处理。</p>
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class Db2TypeDefinition extends DBObject implements DBTypeDefinition {

}
