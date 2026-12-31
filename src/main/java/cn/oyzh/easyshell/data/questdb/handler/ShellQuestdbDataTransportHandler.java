package cn.oyzh.easyshell.data.questdb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.QuestdbSqlUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbHelper;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.data.questdb.ShellQuestdbDataSqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * QuestDB 数据库间表、视图和数据传输处理器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellQuestdbClient sourceClient;

    private ShellQuestdbClient targetClient;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    private final List<String> tablesWithDependencies = new ArrayList<>();

    /**
     * 构造 ShellQuestdbDataTransportHandler 实例
     */
    public ShellQuestdbDataTransportHandler() {
        super(DBDialect.QUESTDB);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        String sourceUrl = ShellQuestdbHelper.connectionUrl(
                ShellQuestdbHelper.connConfig(this.sourceClient.getShellConnect()));
        String targetUrl = ShellQuestdbHelper.connectionUrl(
                ShellQuestdbHelper.connConfig(this.targetClient.getShellConnect()));
        if (StringUtil.equalsIgnoreCase(sourceUrl, targetUrl)) {
            throw new IllegalArgumentException("Source and target QuestDB connections must be different");
        }
        this.tablesWithDependencies.clear();
        if (this.tables != null) {
            List<String> names = new ArrayList<>();
            for (DBDataTransportObject table : this.tables) {
                names.add(table.getName());
            }
            // 目标端建表含外键约束，被引用表需先创建
            for (String tableName : ShellQuestdbDataSqlUtil.sortByForeignKey(this.sourceClient, names)) {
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
        List<QuestdbColumn> columns = this.sourceClient.selectColumns(
                new DBColumnSelectParam(null, null, tableName));
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Source QuestDB table does not exist: " + tableName);
        }
        this.targetClient.dropTableIfExists(this.targetClient.table(null, null, tableName));
        this.targetClient.executeSqlSimple(null, null, ShellQuestdbDataSqlUtil.tableCreateSql(this.sourceClient, tableName));
        if (this.dataType != 1) {
            List<QuestdbColumn> insertColumns = columns.stream()
                    .filter(column -> !column.isGenerated())
                    .toList();
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = ShellQuestdbDataSqlUtil.selectRecordValues(
                        this.sourceClient, tableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.addInsert(ShellQuestdbDataSqlUtil.toInsertSql(tableName, insertColumns, record));
                }
                offset += records.size();
                if (records.size() < this.selectLimit) {
                    break;
                }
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
        for (String definition : ShellQuestdbDataSqlUtil.plainIndexDefinitions(this.sourceClient, tableName)) {
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            this.targetClient.executeSqlSimple(null, null, definition);
        }
    }

    /**
     * 执行transport视图处理
     *
     * @param viewName 视图名称
     * @throws Exception 异常
     */
    private void transportView(String viewName) throws Exception {
        QuestdbView source = this.sourceClient.selectView(this.sourceClient.viewParam(null, null, viewName));
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Source QuestDB view does not exist: " + viewName);
        }
        QuestdbView view = new QuestdbView();
        view.setName(source.getName());
        view.setDefinition(source.getDefinition());
        this.targetClient.dropViewIfExists(this.targetClient.view(null, null, viewName));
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
                    int result = this.targetClient.insertBatch(null, null, List.of(sql), false);
                    this.processedIncr(result);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            try {
                int result = this.targetClient.insertBatch(null, null, list, false);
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

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellQuestdbClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellQuestdbClient targetClient) {
        this.targetClient = targetClient;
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
