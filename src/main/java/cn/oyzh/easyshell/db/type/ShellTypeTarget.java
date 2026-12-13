package cn.oyzh.easyshell.db.type;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.object.DBDialectObject;

import java.util.List;

/**
 * 类型设计目标（模式节点）
 * <p>
 * 各支持自定义类型的数据库只需在模式树节点上实现本接口，即可复用类型树节点与类型设计页面。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public interface ShellTypeTarget extends DBDialectObject {

    /**
     * 获取数据库客户端
     * <p>
     * 重命名/重建等 DDL 编排统一委托给 {@link DBClient} 的对象级能力完成。
     *
     * @return 客户端
     */
    DBClient client();

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 获取类型所属范围（模式名称）
     *
     * @return 范围名称
     */
    String typeScope();

    /**
     * 获取类型所属数据库名称
     * <p>
     * SQLServer 等「库+模式」双层方言连接按库划分，{@code typeScope()} 只是模式名，
     * 不能通过 {@code DBScopeLevel.database(scope)} 反推库名；由模式树节点直接提供。
     * 单库方言（Oracle/DB2 等）实现返回 {@code null} 即可。
     *
     * @return 数据库名称
     */
    String typeDbName();

    /**
     * 查询类型列表（仅包含名称与对象类型，不查询完整定义）
     *
     * @return 类型列表
     */
    List<? extends DBType> selectTypes();

    /**
     * 查询建类型语句（已去除语句终止符，便于编辑器展示与改写）
     *
     * @param typeName 类型名称
     * @return 建类型语句
     */
    String showCreateType(String typeName);

    /**
     * 执行类型相关SQL
     *
     * @param sqlList SQL列表
     */
    void executeTypeSql(List<String> sqlList);

    /**
     * 判断类型是否存在
     *
     * @param typeName 类型名称
     * @return 是否存在
     */
    boolean existType(String typeName);

    /**
     * 删除类型
     *
     * @param typeName    类型名称
     * @param objectType  对象类型（ENUM/DOMAIN/OBJECT 等，部分方言删除语句需要）
     */
    void dropType(String typeName, String objectType);

    /**
     * 创建一个新的类型对象
     *
     * @return 类型对象
     */
    DBType newType();

    /**
     * 刷新类型树节点
     */
    void reloadTypes();

    /**
     * 重命名类型
     *
     * @param oldName    原类型名称
     * @param newName    新类型名称
     * @param objectType 对象类型
     */
    default void renameType(String oldName, String newName, String objectType) {
        String definition = this.showCreateType(oldName);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Type definition not found: " + oldName);
        }
        String newDefinition = ShellTypeHelper.renameDefinition(definition, newName);
        // 客户端按对象自带的库/模式拼 SQL，构造带完整作用域的类型对象
        DBType type = this.newType();
        String scope = this.typeScope();
        // 旧实现：用 DBScopeLevel.database(scope) 反推库名，原文注释保留待清理
        // SQLServer 的 scope 是模式名，反推会把模式当库（或留空），连接落到默认库 master，
        // 导致 CREATE TYPE 时报错「The specified schema name ... does not exist」。
        // DBScopeLevel level = this.getDialect().scopeLevel();
        // type.setDbName(level.database(scope));
        // type.setSchema(level.schema(scope));
        // 新实现：库名直接取节点所在库，模式由方言作用域层级解析
        type.setDbName(this.typeDbName());
        type.setSchema(this.getDialect().scopeLevel().schema(scope));
        type.setName(oldName);
        type.setObjectType(objectType);
        // DDL 编排统一委托给客户端：先建后删 + 失败补偿
        this.client().rebuildType(type, newName, newDefinition);
    }

    /**
     * 克隆类型
     *
     * @param oldName    原类型名称
     * @param newName    新类型名称
     * @param objectType 对象类型
     */
    default void cloneType(String oldName, String newName, String objectType) {
        String definition = this.showCreateType(oldName);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Type definition not found: " + oldName);
        }
        String newDefinition = ShellTypeHelper.renameDefinition(definition, newName);
        this.executeTypeSql(ShellIndexHelper.parseSqlList(newDefinition, this.getDialect()));
    }
}
