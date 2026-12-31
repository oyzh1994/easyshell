package cn.oyzh.easyshell.db;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 设计目标测试用的 {@link DBClient} 适配器。
 * <p>
 * 索引/触发器/类型的重建编排已下沉到客户端，测试假目标只需要通过本适配器
 * 暴露定义查询、删除与 SQL 执行动作，就能继续验证调用顺序与失败补偿语义。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellTargetTestClient implements DBClient {

    /**
     * SQL 执行钩子
     */
    public interface SqlExecutor {

        /**
         * 执行 SQL
         *
         * @param database 库名
         * @param schema   模式名
         * @param sqlList  SQL 列表
         */
        void execute(String database, String schema, List<String> sqlList);
    }

    private final DBDialect dialect;

    /**
     * 字段查询钩子
     */
    public Function<DBColumnSelectParam, List<DBColumn>> columnsSelector = param -> null;

    /**
     * 索引定义查询钩子
     */
    public Function<DBIndex, String> indexDefinition = object -> null;

    /**
     * 索引删除钩子
     */
    public Consumer<DBIndex> indexDropper = object -> {
    };

    /**
     * 触发器定义查询钩子
     */
    public Function<DBTrigger, String> triggerDefinition = object -> null;

    /**
     * 触发器删除钩子
     */
    public Consumer<DBTrigger> triggerDropper = object -> {
    };

    /**
     * 类型定义查询钩子
     */
    public Function<DBType, String> typeDefinition = object -> null;

    /**
     * 类型删除钩子
     */
    public Consumer<DBType> typeDropper = object -> {
    };

    /**
     * SQL 执行钩子
     */
    public SqlExecutor sqlExecutor = (database, schema, sqlList) -> {
    };

    /**
     * 构造测试客户端
     *
     * @param dialect 方言
     */
    public ShellTargetTestClient(DBDialect dialect) {
        this.dialect = dialect;
    }

    @Override
    public DBDialect getDialect() {
        return this.dialect;
    }

    @Override
    public DBConnManager getConnManager() {
        return null;
    }

    @Override
    public Map<String, Object> getProperties() {
        return null;
    }

    @Override
    public boolean isReadonly() {
        return false;
    }

    @Override
    public void printSql(String sql) {
    }

    @Override
    public String selectProduct() {
        return null;
    }

    @Override
    public String selectVersion() {
        return null;
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        return this.indexDefinition.apply(object);
    }

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        List<DBColumn> columns = this.columnsSelector.apply(param);
        return columns == null ? null : (List<T>) columns;
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.indexDropper.accept(index);
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        return this.triggerDefinition.apply(trigger);
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.triggerDropper.accept(trigger);
    }

    @Override
    public String showCreateType(DBType object) {
        return this.typeDefinition.apply(object);
    }

    @Override
    public void dropType(DBType type) {
        this.typeDropper.accept(type);
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        this.sqlExecutor.execute(database, schema, sqlList);
    }

    @Override
    public void executeTriggerSql(String database, String schema, List<String> sqlList) {
        this.sqlExecutor.execute(database, schema, sqlList);
    }

    @Override
    public void executeTypeSql(String database, String schema, List<String> sqlList) {
        this.sqlExecutor.execute(database, schema, sqlList);
    }
}
