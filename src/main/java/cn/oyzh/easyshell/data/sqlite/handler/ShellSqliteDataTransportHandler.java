package cn.oyzh.easyshell.data.sqlite.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.generator.record.SQLiteRecordSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

/**
 * SQLite 数据库间表、视图和数据传输处理器。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class ShellSqliteDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellSqliteClient sourceClient;

    private ShellSqliteClient targetClient;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    private final List<String> tablesWithDependencies = new ArrayList<>();

    private final List<String> viewsWithTriggers = new ArrayList<>();

    /**
     * 构造SQLiteDataTransportHandler实例
     */
    public ShellSqliteDataTransportHandler() {
        super(DBDialect.SQLITE);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        Path sourcePath = Path.of(this.sourceClient.getShellConnect().getHost())
                .toAbsolutePath().normalize();
        Path targetPath = Path.of(this.targetClient.getShellConnect().getHost())
                .toAbsolutePath().normalize();
        if (sourcePath.equals(targetPath)) {
            throw new IllegalArgumentException("Source and target SQLite files must be different");
        }
        if (this.tables != null) {
            for (DBDataTransportObject table : this.tables) {
                this.checkInterrupt();
                try {
                    this.transportTable(table.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        if (this.views != null) {
            this.viewsWithTriggers.addAll(this.views.stream()
                    .map(DBDataTransportObject::getName)
                    .toList());
        }
        this.doBatchInsert();
        for (String viewName : this.viewsWithTriggers) {
            this.checkInterrupt();
            try {
                this.transportView(viewName);
                this.processedIncr();
            } catch (Exception ex) {
                this.handleTransportError(ex);
            }
        }
        this.transportDeferredDependencies();
        this.message("Transport Finished");
    }

    /**
     * 执行transport表处理
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void transportTable(String tableName) throws Exception {
        SQLiteTable source = this.sourceClient.selectTable(this.sourceClient.tableParam(null, null, tableName));
        if (source == null) {
            throw new IllegalArgumentException("Source SQLite table does not exist: " + tableName);
        }
        List<SQLiteColumn> columns = this.sourceClient.selectColumns(new DBColumnSelectParam(null, null, tableName));
        source.setColumns(columns);
        this.targetClient.dropTableIfExists(this.targetClient.table(null, null, tableName));
        if (StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Source SQLite table definition is empty: " + tableName);
        }
        this.targetClient.executeSqlSimple(null, null, source.getDefinition());
        if (this.dataType != 1) {
            List<SQLiteColumn> insertColumns = columns.stream()
                    .filter(column -> !column.isGenerated())
                    .toList();
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = this.sourceClient.selectRecords(
                        null, null, tableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.addInsert(SQLiteRecordSqlGenerator.insert(tableName,
                            insertColumns.stream().map(SQLiteColumn::getName).toList(), record));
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
     * 执行transport视图处理
     *
     * @param viewName 视图名称
     * @throws Exception 异常
     */
    private void transportView(String viewName) throws Exception {
        String definition = this.sourceClient.showCreate(viewName);
        if (definition == null) {
            throw new IllegalArgumentException("Source SQLite view does not exist: " + viewName);
        }
        this.targetClient.dropViewIfExists(this.targetClient.view(null, null, viewName));
        this.targetClient.executeSqlSimple(null, null, definition);
    }

    /**
     * 执行transportDeferredDependencies处理
     *
     * @throws Exception 异常
     */
    private void transportDeferredDependencies() throws Exception {
        for (String tableName : this.tablesWithDependencies) {
            this.checkInterrupt();
            try {
                this.transportDependencies(tableName, "index");
                this.transportDependencies(tableName, "trigger");
            } catch (Exception ex) {
                this.handleTransportError(ex);
            }
        }
        for (String viewName : this.viewsWithTriggers) {
            this.checkInterrupt();
            try {
                this.transportDependencies(viewName, "trigger");
            } catch (Exception ex) {
                this.handleTransportError(ex);
            }
        }
    }

    /**
     * 传输指定表的依赖对象（索引或触发器）
     *
     * @param objectName 表或视图名称
     * @param type       依赖类型，index 或 trigger
     */
    private void transportDependencies(String objectName, String type) throws Exception {
        if ("index".equalsIgnoreCase(type)) {
            for (SQLiteIndex index : this.sourceClient.selectIndexes(this.sourceClient.indexesParam(this.sourceDatabase, null, objectName))) {
                this.transportDependency("INDEX", index.getName(), index.getDefinition());
            }
            return;
        }
        for (SQLiteTrigger trigger : this.sourceClient.<SQLiteTrigger>selectTriggers(DBTriggerSelectParam.of(this.sourceDatabase, null, objectName))) {
            this.transportDependency("TRIGGER", trigger.getName(), trigger.getCreateDefinition());
        }
    }

    /**
     * 传输单个依赖对象
     *
     * @param type 对象类型
     * @param name 对象名称
     * @param sql  对象定义
     */
    private void transportDependency(String type, String name, String sql) throws Exception {
        if (StringUtil.isBlank(sql)) {
            return;
        }
        this.targetClient.dropObjectIfExists(new DBObjectParam(null, null, name, type, false));
        this.targetClient.executeSqlSimple(null, null, sql);
    }

    /**
     * 处理Transport错误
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
                    int result = this.targetClient.insertBatch(
                            this.targetDatabase, null, List.of(sql), false);
                    this.processedIncr(result);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            try {
                int result = this.targetClient.insertBatch(this.targetDatabase, null, list, false);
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
    public void setSourceClient(ShellSqliteClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellSqliteClient targetClient) {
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
