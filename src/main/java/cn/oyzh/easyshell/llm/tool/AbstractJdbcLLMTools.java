package cn.oyzh.easyshell.llm.tool;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.db.query.DBQueryResults;

import java.util.ArrayList;
import java.util.List;

/**
 * JDBC 数据库 LLM 工具的公共基类。
 *
 * <p>封装所有数据库工具共享的校验、执行、结果格式化与异常包装逻辑。
 * 各数据库子类只需声明 {@code @Tool} 方法并委托到 {@code toolXxx} 模板方法，
 * 通过覆写少量钩子表达 database / schema / file 三种形态的差异。</p>
 *
 * <p>langchain4j 通过 {@code Utils.allConcreteMethods} 扫描继承链上的具体方法，
 * 子类重写的注解方法会覆盖基类同签名方法，因此 {@code @Tool} 注解必须声明在子类上。</p>
 *
 * @param <C> 具体数据库客户端类型
 */
public abstract class AbstractJdbcLLMTools<C extends DBClient> implements LLMTools {

    /**
     * 客户端不可用文案
     */
    protected static final String UNAVAILABLE = "Database client is unavailable.";

    /**
     * 绑定的客户端
     */
    protected C client;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(C client) {
        this.client = client;
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    protected C client() {
        return this.client;
    }

    /**
     * 作用域描述，database 存数据库名，schema 存模式名，file 的 display 为空。
     *
     * @param database 数据库名
     * @param schema 模式名
     * @param display 展示名
     */
    public record Scope(String database, String schema, String display) {
    }

    // ====== 子类必须提供的元信息 ======

    /**
     * 工具提示词文件
     *
     * @return 提示词文件名
     */
    protected abstract String toolText();

    // ====== 形态差异钩子（均带默认实现，按需覆写） ======

    /**
     * 作用域名称，用于校验文案
     *
     * @return 作用域名称
     */
    protected String scopeLabel() {
        return "database";
    }

    /**
     * 校验文案中的作用域名称（首字母大写）
     *
     * @return 作用域展示名称
     */
    protected String scopeLabelDisplay() {
        return "Database";
    }

    /**
     * 作用域是否必填。文件型单库连接可为空，使用默认库
     *
     * @return 是否必填
     */
    protected boolean scopeRequired() {
        return true;
    }

    /**
     * 解析作用域
     *
     * @param raw 原始作用域参数
     * @return 作用域
     */
    protected Scope scope(String raw) {
        String value = trimToNull(raw);
        return new Scope(value, null, value);
    }

    /**
     * 列出作用域名称
     *
     * @return 名称列表
     */
    protected List<String> scopeNames() {
        return new ArrayList<>(this.client.databaseNames());
    }

    /**
     * 带作用域执行 SQL
     *
     * @param scope 作用域
     * @param sql SQL
     * @return 查询结果
     */
    protected DBQueryResults<?> execSqlInScope(Scope scope, String sql) {
        return this.client.executeSql(scope.database(), scope.schema(), sql);
    }

    /**
     * 使用默认作用域执行 SQL
     *
     * @param sql SQL
     * @return 查询结果
     */
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        return this.client.executeSql(sql);
    }

    /**
     * 带作用域执行原始 SQL
     *
     * @param scope 作用域
     * @param sql SQL
     * @return 原始结果集
     * @throws Exception 执行异常
     */
    protected DBRawQueryResults execSqlRawInScope(Scope scope, String sql) throws Exception {
        return this.client.executeSqlRaw(scope.display(), sql);
    }

    /**
     * 使用默认作用域执行原始 SQL
     *
     * @param sql SQL
     * @return 原始结果集
     * @throws Exception 执行异常
     */
    protected DBRawQueryResults execSqlRawWithoutScope(String sql) throws Exception {
        return this.client.executeSqlRaw(sql);
    }

    /**
     * 列出表
     *
     * @param scope 作用域
     * @return 表列表
     */
    protected List<? extends DBTable> selectTables(Scope scope) {
        return this.client.selectTablesSimple(scope.database(), scope.schema());
    }

    /**
     * 列出视图
     *
     * @param scope 作用域
     * @return 视图列表
     */
    protected List<? extends DBView> selectViews(Scope scope) {
        return this.client.selectViewsSimple(scope.database(), scope.schema());
    }

    /**
     * 构造表对象
     *
     * @param scope 作用域
     * @param name 表名
     * @return 表对象
     */
    protected DBTable tableTarget(Scope scope, String name) {
        DBTable target = new DBTableBase(this.client.getDialect());
        target.setDbName(scope.database());
        target.setSchema(scope.schema());
        target.setName(name);
        return target;
    }

    /**
     * 构造视图对象
     *
     * @param scope 作用域
     * @param name 视图名
     * @return 视图对象
     */
    protected DBView viewTarget(Scope scope, String name) {
        DBView target = new DBViewBase(this.client.getDialect());
        target.setDbName(scope.database());
        target.setSchema(scope.schema());
        target.setName(name);
        return target;
    }

    /**
     * 构造未找到文案
     *
     * @param scope 作用域
     * @param name 对象名
     * @return 文案
     */
    protected String notFound(Scope scope, String name) {
        return scope.display() == null ? "Not found: " + name : "Not found: " + scope.display() + "." + name;
    }

    /**
     * 列出索引
     *
     * @param scope 作用域
     * @param table 表名
     * @return 索引列表
     */
    protected List<? extends DBIndex> selectIndexes(Scope scope, String table) {
        return this.client.selectIndexes(this.client.indexesParam(scope.database(), scope.schema(), table));
    }

    /**
     * 索引是否使用详细格式
     *
     * @return 是否详细格式
     */
    protected boolean detailedIndexFormat() {
        return true;
    }

    /**
     * 格式化索引
     *
     * @param index 索引
     * @return 文案
     */
    protected String formatIndex(DBIndex index) {
        if (!this.detailedIndexFormat()) {
            return index.getName() + " | table: " + index.getTableName()
                    + " | definition: " + index.getCreateDefinition();
        }
        StringBuilder columns = new StringBuilder();
        for (var column : index.getColumns()) {
            if (!columns.isEmpty()) {
                columns.append(',');
            }
            columns.append(column.getColumnName());
        }
        return index.getName() + " | unique: " + index.isUnique()
                + " | type: " + index.getType() + " | columns: " + columns;
    }

    /**
     * 带作用域解析执行计划
     *
     * @param scope 作用域
     * @param sql SQL
     * @return 查询结果
     */
    protected DBQueryResults<?> explainInScope(Scope scope, String sql) {
        return this.client.explainSql(scope.database(), scope.schema(), sql);
    }

    /**
     * 使用默认作用域解析执行计划
     *
     * @param sql SQL
     * @return 查询结果
     */
    protected DBQueryResults<?> explainWithoutScope(String sql) {
        return this.client.explainSql(null, null, sql);
    }

    // ====== 公共模板方法，供子类 @Tool 方法委托 ======

    /**
     * 获取服务端版本
     *
     * @return 结果字符串
     */
    protected String toolGetServerVersion() {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        try {
            return LLMDBToolsUtil.formatServerVersion(this.client.connection().getMetaData());
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 带作用域执行 SQL
     *
     * @param rawScope 作用域参数
     * @param sql SQL
     * @return 结果字符串
     */
    protected String toolExecuteSql(String rawScope, String sql) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        if (this.scopeRequired() && StringUtil.isBlank(rawScope)) {
            return this.scopeLabelDisplay() + " is required.";
        }
        if (StringUtil.isBlank(sql)) {
            return "SQL is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.execSqlInScope(this.scope(rawScope), sql));
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 使用默认作用域执行 SQL
     *
     * @param sql SQL
     * @return 结果字符串
     */
    protected String toolExecuteSqlDefault(String sql) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        if (StringUtil.isBlank(sql)) {
            return "SQL is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.execSqlWithoutScope(sql));
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 带作用域执行原始 SQL
     *
     * @param rawScope 作用域参数
     * @param sql SQL
     * @return 结果字符串
     */
    protected String toolExecuteSqlRaw(String rawScope, String sql) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        String missing = this.missing(this.scopeRequired() ? this.scopeLabelDisplay() : null, "SQL", rawScope, sql, true);
        if (missing != null) {
            return missing;
        }
        try (DBRawQueryResults results = this.execSqlRawInScope(this.scope(rawScope), sql)) {
            return LLMDBToolsUtil.formatRaw(results);
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 使用默认作用域执行原始 SQL
     *
     * @param sql SQL
     * @return 结果字符串
     */
    protected String toolExecuteSqlRawDefault(String sql) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        if (StringUtil.isBlank(sql)) {
            return "SQL is required.";
        }
        try (DBRawQueryResults results = this.execSqlRawWithoutScope(sql)) {
            return LLMDBToolsUtil.formatRaw(results);
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 列出作用域
     *
     * @param filter 过滤
     * @param maxResults 最大数量
     * @return 结果字符串
     */
    protected String toolListScope(String filter, int maxResults) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        try {
            return LLMDBToolsUtil.formatList(this.scopeLabel(), this.scopeNames(), filter, maxResults);
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 列出表
     *
     * @param rawScope 作用域参数
     * @param filter 过滤
     * @param maxResults 最大数量
     * @return 结果字符串
     */
    protected String toolListTables(String rawScope, String filter, int maxResults) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        if (this.scopeRequired() && StringUtil.isBlank(rawScope)) {
            return this.scopeLabelDisplay() + " is required.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (var table : this.selectTables(this.scope(rawScope))) {
                names.add(table.getName());
            }
            return LLMDBToolsUtil.formatList("table", names, filter, maxResults);
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 列出视图
     *
     * @param rawScope 作用域参数
     * @param filter 过滤
     * @param maxResults 最大数量
     * @return 结果字符串
     */
    protected String toolListViews(String rawScope, String filter, int maxResults) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        if (this.scopeRequired() && StringUtil.isBlank(rawScope)) {
            return this.scopeLabelDisplay() + " is required.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (var view : this.selectViews(this.scope(rawScope))) {
                names.add(view.getName());
            }
            return LLMDBToolsUtil.formatList("view", names, filter, maxResults);
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 获取建表语句
     *
     * @param rawScope 作用域参数
     * @param name 表名
     * @return 结果字符串
     */
    protected String toolShowCreateTable(String rawScope, String name) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        String missing = this.missing(this.scopeRequired() ? this.scopeLabelDisplay() : null, "table", rawScope, name, true);
        if (missing != null) {
            return missing;
        }
        try {
            Scope scope = this.scope(rawScope);
            String result = this.client.showCreateTable(this.tableTarget(scope, name));
            if (StringUtil.isBlank(result)) {
                return "Not found: " + (scope.display() == null ? name : scope.display() + "." + name);
            }
            return result;
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 获取建视图语句
     *
     * @param rawScope 作用域参数
     * @param name 视图名
     * @return 结果字符串
     */
    protected String toolShowCreateView(String rawScope, String name) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        String missing = this.missing(this.scopeRequired() ? this.scopeLabelDisplay() : null, "view", rawScope, name, true);
        if (missing != null) {
            return missing;
        }
        try {
            Scope scope = this.scope(rawScope);
            String result = this.client.showCreateView(this.viewTarget(scope, name));
            if (StringUtil.isBlank(result)) {
                return "Not found: " + (scope.display() == null ? name : scope.display() + "." + name);
            }
            return result;
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 列出索引
     *
     * @param rawScope 作用域参数
     * @param table 表名
     * @return 结果字符串
     */
    protected String toolListIndexes(String rawScope, String table) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        String missing = this.missing(this.scopeRequired() ? this.scopeLabelDisplay() : null, "table", rawScope, table, true);
        if (missing != null) {
            return missing;
        }
        try {
            List<String> indexes = new ArrayList<>();
            for (var index : this.selectIndexes(this.scope(rawScope), table)) {
                indexes.add(this.formatIndex(index));
            }
            return LLMDBToolsUtil.formatList("index", indexes, null, 500);
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 带作用域解析执行计划
     *
     * @param rawScope 作用域参数
     * @param sql SQL
     * @return 结果字符串
     */
    protected String toolExplainSql(String rawScope, String sql) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        String missing = this.missing(this.scopeRequired() ? this.scopeLabelDisplay() : null, "SQL", rawScope, sql, true);
        if (missing != null) {
            return missing;
        }
        try {
            return LLMDBToolsUtil.format(this.explainInScope(this.scope(rawScope), sql));
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 使用默认作用域解析执行计划
     *
     * @param sql SQL
     * @return 结果字符串
     */
    protected String toolExplainSqlDefault(String sql) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        if (StringUtil.isBlank(sql)) {
            return "SQL is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.explainWithoutScope(sql));
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * 构造参数缺失文案
     *
     * @param scopeLabel 作用域名称，为空表示不校验作用域
     * @param other 另一参数名称
     * @param rawScope 作用域参数
     * @param otherValue 另一参数值
     * @param combined   是否使用组合文案：database/schema 型原始以 "a || b" 判断，缺任一即返回 "X and Y are required."
     * @return 缺失文案，参数齐全时返回 null
     */
    private String missing(String scopeLabel, String other, String rawScope, String otherValue, boolean combined) {
        boolean scopeMissing = scopeLabel != null && StringUtil.isBlank(rawScope);
        boolean otherMissing = StringUtil.isBlank(otherValue);
        if (!scopeMissing && !otherMissing) {
            return null;
        }
        if (combined && scopeLabel != null) {
            return scopeLabel + " and " + other + " are required.";
        }
        if (scopeMissing) {
            return scopeLabel + " is required.";
        }
        // 文件型无作用域，other 单独出现时首字母大写（如 "Table is required."）
        return capitalize(other) + " is required.";
    }

    /**
     * 首字母大写
     *
     * @param value 原始字符串
     * @return 首字母大写后的字符串
     */
    private static String capitalize(String value) {
        if (StringUtil.isBlank(value)) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    /**
     * 异常文案
     *
     * @param ex 异常
     * @return 文案
     */
    protected static String failure(Exception ex) {
        return "Execution failed: " + ex.getMessage();
    }

    /**
     * 去空白，空白返回 null
     *
     * @param value 原始值
     * @return 处理后的值
     */
    protected static String trimToNull(String value) {
        return StringUtil.isBlank(value) ? null : value.trim();
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText(this.toolText());
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
