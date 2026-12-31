package cn.oyzh.easyshell.db.index;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.util.List;

/**
 * 索引设计目标（模式节点或数据库节点）
 * <p>
 * 各数据库只需在模式/数据库树节点上实现本接口，即可复用索引树节点与索引设计页面。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public interface ShellIndexTarget extends DBDialectObject {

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
     * 获取索引所属范围（模式名称或数据库名称）
     *
     * @return 范围名称
     */
    String indexScope();

    /**
     * 查询索引列表（包含所属表名称）
     *
     * @return 索引列表
     */
    List<? extends DBIndex> selectIndexes();

    /**
     * 查询索引定义
     *
     * @param index 索引
     * @return 索引定义
     */
    String selectIndexDefinition(DBIndex index);

    /**
     * 执行索引相关SQL
     *
     * @param sqlList SQL列表
     */
    void executeIndexSql(List<String> sqlList);

    /**
     * 判断索引是否存在
     *
     * @param indexName 索引名称
     * @return 是否存在
     */
    boolean existIndex(String indexName);

    /**
     * 删除索引
     *
     * @param index 索引
     */
    void dropIndex(DBIndex index);

    /**
     * 创建一个新的索引对象
     *
     * @return 索引对象
     */
    DBIndex newIndex();

    /**
     * 把当前作用域写入索引对象
     * <p>
     * {@code selectIndexes} 只回填索引名称与所属表，库/模式字段是空的；而删除、重命名、
     * 索引设计页保存都要按索引对象自身的库与模式拼 SQL，缺失时会拼出
     * {@code DROP INDEX `idx` ON null.`t1`} 这种非法语句。这里按方言的作用域层级补齐，
     * 只填空值，不覆盖方言已经填好的字段。
     *
     * @param index 索引
     */
    default void applyIndexScope(DBIndex index) {
        if (index == null) {
            return;
        }
        String scope = this.indexScope();
        if (StringUtil.isBlank(scope)) {
            return;
        }
        DBScopeLevel level = this.getDialect().scopeLevel();
        if (StringUtil.isBlank(index.getDbName())) {
            index.setDbName(level.database(scope));
        }
        if (StringUtil.isBlank(index.getSchema())) {
            index.setSchema(level.schema(scope));
        }
    }

    /**
     * 刷新索引树节点
     */
    void reloadIndexes();

    /**
     * 重命名索引
     * <p>
     * 复用索引定义完成重命名：先以新名称执行定义，成功后再删除原索引。
     * 顺序不能反过来——创建失败（例如唯一索引遇上重复数据）时原索引必须还在。
     *
     * @param index   索引
     * @param newName 新索引名称
     */
    default void renameIndex(DBIndex index, String newName) {
        // 查询定义前先补全作用域，避免按空库/模式回查元数据。
        this.applyIndexScope(index);
        String definition = this.selectIndexDefinition(index);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Index definition not found: " + index.getName());
        }
        String newDefinition = ShellIndexHelper.renameDefinition(definition, newName);
        // DDL 编排统一委托给客户端：先建后删 + 失败补偿，改名时 oldName != newName
        this.client().rebuildIndex(index, newName, newDefinition);
    }

    /**
     * 克隆索引
     *
     * @param index   索引
     * @param newName 新索引名称
     */
    default void cloneIndex(DBIndex index, String newName) {
        // 树节点通常已补全作用域，直接调用目标接口的链路仍可能传入未补全对象。
        this.applyIndexScope(index);
        String definition = this.selectIndexDefinition(index);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Index definition not found: " + index.getName());
        }
        // 达梦聚集索引每表仅一个，改成新名称再建会替换原聚集索引或被数据库拒绝。
        // 必须在执行前明确提示，避免 CREATE OR REPLACE 原地替换造成"克隆成功"的假象。
        String clusterMessage = ShellIndexHelper.damengClusterCloneMessage(definition, this.getDialect());
        if (clusterMessage != null) {
            throw new ShellException(clusterMessage);
        }
        if (this.getDialect() == DBDialect.TDENGINE) {
            // TDengine 同一标签列只允许一个索引，原索引与同列副本无法并存；
            // 克隆必须保留原索引，把定义落到同一超级表的其他空闲标签列上。
            DBColumnSelectParam columnParam = new DBColumnSelectParam(index.getDbName(), index.getSchema(), index.getTableName());
            List<DBColumn> columns = this.client().selectColumns(columnParam);
            String cloneDefinition = ShellIndexHelper.tdengineCloneDefinition(index, newName, this.selectIndexes(), columns);
            this.executeIndexSql(ShellIndexHelper.parseSqlList(cloneDefinition, this.getDialect()));
            return;
        }
        String newDefinition = ShellIndexHelper.renameDefinition(definition, newName);
        this.executeIndexSql(ShellIndexHelper.parseSqlList(newDefinition, this.getDialect()));
    }
}
