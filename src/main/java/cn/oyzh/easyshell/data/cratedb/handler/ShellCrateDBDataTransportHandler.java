package cn.oyzh.easyshell.data.cratedb.handler;

import java.util.Locale;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.CrateDBSqlUtil;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.ShellCrateDBHelper;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.data.cratedb.ShellCrateDBDataSqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CrateDB 数据库间表、视图和数据传输处理器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellCrateDBClient sourceClient;

    private ShellCrateDBClient targetClient;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    private final List<String> tablesWithDependencies = new ArrayList<>();

    private String sourceSchema;

    private String targetSchema;

    private String sourceScope;

    private String targetScope;

    /**
     * 构造 ShellCrateDBDataTransportHandler 实例
     */
    public ShellCrateDBDataTransportHandler() {
        super(DBDialect.CRATEDB);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        this.sourceSchema = StringUtil.isBlank(this.sourceScope)
                ? this.sourceClient.schema()
                : this.sourceClient.schemaName(null, this.sourceScope);
        this.targetSchema = StringUtil.isBlank(this.targetScope)
                ? this.targetClient.schema()
                : this.targetClient.schemaName(null, this.targetScope);
        if (this.isSameDatabase() && StringUtil.equalsIgnoreCase(this.sourceSchema, this.targetSchema)) {
            throw new IllegalArgumentException("Source and target CrateDB schemas must be different in the same database");
        }
        this.tablesWithDependencies.clear();
        if (this.tables != null) {
            List<String> names = new ArrayList<>();
            for (DBDataTransportObject table : this.tables) {
                names.add(table.getName());
            }
            // 目标端建表含外键约束，被引用表需先创建
            for (String tableName : ShellCrateDBDataSqlUtil.sortByForeignKey(this.sourceClient, this.sourceSchema, names)) {
                this.checkInterrupt();
                try {
                    this.transportTable(tableName);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        this.doBatchInsert();
        if (this.views != null) {
            for (DBDataTransportObject view : this.views) {
                this.checkInterrupt();
                try {
                    this.transportView(view.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        for (String tableName : this.tablesWithDependencies) {
            this.checkInterrupt();
            try {
                this.transportTableIndexes(tableName);
            } catch (Exception ex) {
                this.handleTransportError(ex);
            }
        }
        this.message("Transport Finished");
    }

    /**
     * 执行transport表处理
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void transportTable(String tableName) throws Exception {
        List<CrateDBColumn> columns = this.sourceClient.selectColumns(
                new DBColumnSelectParam(null, this.sourceSchema, tableName));
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Source CrateDB table does not exist: " + tableName);
        }
        this.targetClient.dropTableIfExists(this.targetClient.table(null, this.targetSchema, tableName));
        String createSql = ShellCrateDBDataSqlUtil.tableCreateSql(this.sourceClient, this.sourceSchema, tableName);
        createSql = CrateDBSqlUtil.replaceSchema(createSql, this.sourceSchema, this.targetSchema);
        this.targetClient.executeSqlSimple(null, this.targetSchema, createSql);
        if (this.dataType != 1) {
            List<CrateDBColumn> insertColumns = columns.stream()
                    .filter(column -> !column.isGenerated())
                    .toList();
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = ShellCrateDBDataSqlUtil.selectRecordValues(
                        this.sourceClient, this.sourceSchema, tableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.addInsert(ShellCrateDBDataSqlUtil.toInsertSql(tableName, insertColumns, record));
                }
                offset += records.size();
                if (records.size() < this.selectLimit) {
                    break;
                }
            }
            for (String sql : ShellCrateDBDataSqlUtil.autoIncrementSequenceSyncSqls(tableName, insertColumns)) {
                this.targetClient.executeSqlSimple(null, this.targetSchema, sql);
            }
        }
        this.tablesWithDependencies.add(tableName);
    }

    /**
     * 传输表普通索引
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void transportTableIndexes(String tableName) throws Exception {
        for (String definition : ShellCrateDBDataSqlUtil.plainIndexDefinitions(this.sourceClient, this.sourceSchema, tableName)) {
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            String targetDefinition = CrateDBSqlUtil.replaceSchema(
                    definition, this.sourceSchema, this.targetSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, targetDefinition);
        }
    }

    /**
     * 执行transport视图处理
     *
     * @param viewName 视图名称
     * @throws Exception 异常
     */
    private void transportView(String viewName) throws Exception {
        CrateDBView source = this.sourceClient.selectView(
                this.sourceClient.viewParam(null, this.sourceSchema, viewName));
        String definition = null;
        if (source != null) {
            definition = source.getDefinition();
            if (StringUtil.isBlank(definition) && StringUtil.isNotBlank(source.getCreateDefinition())) {
                // 与转储视图保持一致：仅提供 CREATE VIEW 定义时提取 SELECT 主体
                CrateDBSqlUtil.CreateViewStatement createView =
                        CrateDBSqlUtil.parseCreateView(source.getCreateDefinition());
                if (createView != null) {
                    definition = createView.definition();
                } else if (source.getCreateDefinition().trim().toUpperCase(Locale.ROOT)
                        .startsWith("SELECT ")) {
                    definition = source.getCreateDefinition();
                }
            }
        }
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Source CrateDB view does not exist: " + viewName);
        }
        definition = CrateDBSqlUtil.qualifyRelations(definition, this.sourceSchema);
        definition = CrateDBSqlUtil.replaceSchema(definition, this.sourceSchema, this.targetSchema);
        CrateDBView view = new CrateDBView();
        view.setName(source.getName());
        view.setSchema(this.targetSchema);
        view.setDefinition(definition);
        this.targetClient.dropViewIfExists(this.targetClient.view(null, this.targetSchema, viewName));
        this.targetClient.createView(new DBViewCreateParam<>(view));
    }

    /**
     * 处理传输错误
     *
     * @param ex 异常
     * @throws Exception 异常
     */
    private void handleTransportError(Exception ex) throws Exception {
        this.handleFailure(ex, this.isContinueWithErrors());
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        if (this.isContinueWithErrors()) {
            for (String sql : list) {
                try {
                    int result = this.targetClient.insertBatch(null, this.targetSchema, List.of(sql), false);
                    this.processedIncr(result);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            try {
                int result = this.targetClient.insertBatch(null, this.targetSchema, list, false);
                this.processedIncr(result);
            } catch (Exception ex) {
                this.handleFailure(ex, false);
            }
        }
    }

    @Override
    public boolean enableParallel() {
        return false;
    }

    private boolean isSameDatabase() {
        if (this.sourceClient == this.targetClient) {
            return true;
        }
        if (this.sourceClient == null || this.targetClient == null) {
            return false;
        }
        String sourcePath = ShellCrateDBHelper.jdbcUrl(this.sourceClient.getShellConnect());
        String targetPath = ShellCrateDBHelper.jdbcUrl(this.targetClient.getShellConnect());
        return StringUtil.isNotBlank(sourcePath) && StringUtil.equals(sourcePath, targetPath);
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellCrateDBClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellCrateDBClient targetClient) {
        this.targetClient = targetClient;
    }

    /**
     * 设置来源模式作用域
     *
     * @param sourceScope 来源 schema
     */
    public void setSourceScope(String sourceScope) {
        this.sourceScope = sourceScope;
    }

    /**
     * 设置目标模式作用域
     *
     * @param targetScope 目标 schema
     */
    public void setTargetScope(String targetScope) {
        this.targetScope = targetScope;
    }

    /**
     * 设置Tables
     *
     * @param tables 参数
     */
    public void setTables(List<DBDataTransportObject> tables) {
        this.tables = tables;
    }

    /**
     * 设置Views
     *
     * @param views 参数
     */
    public void setViews(List<DBDataTransportObject> views) {
        this.views = views;
    }
}
