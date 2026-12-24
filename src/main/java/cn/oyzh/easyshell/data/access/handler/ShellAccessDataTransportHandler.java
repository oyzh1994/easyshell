package cn.oyzh.easyshell.data.access.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.AccessSqlUtil;
import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.data.access.ShellAccessDataSqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Access 数据库间表、视图和数据传输处理器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellAccessClient sourceClient;

    private ShellAccessClient targetClient;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    private final List<String> tablesWithDependencies = new ArrayList<>();

    /**
     * 构造 ShellAccessDataTransportHandler 实例
     */
    public ShellAccessDataTransportHandler() {
        super(DBDialect.ACCESS);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        Path sourcePath = Path.of(this.sourceClient.getShellConnect().getHost()).toAbsolutePath().normalize();
        Path targetPath = Path.of(this.targetClient.getShellConnect().getHost()).toAbsolutePath().normalize();
        if (sourcePath.equals(targetPath)) {
            throw new IllegalArgumentException("Source and target Access files must be different");
        }
        this.tablesWithDependencies.clear();
        if (this.tables != null) {
            List<String> names = new ArrayList<>();
            for (DBDataTransportObject table : this.tables) {
                names.add(table.getName());
            }
            // 目标端建表含外键约束，被引用表需先创建
            for (String tableName : ShellAccessDataSqlUtil.sortByForeignKey(this.sourceClient, names)) {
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
        List<AccessColumn> columns = this.sourceClient.selectColumns(
                new DBColumnSelectParam(null, null, tableName));
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Source Access table does not exist: " + tableName);
        }
        this.targetClient.dropTableIfExists(this.targetClient.table(null, null, tableName));
        this.targetClient.executeSqlSimple(null, null, ShellAccessDataSqlUtil.tableCreateSql(this.sourceClient, tableName));
        if (this.dataType != 1) {
            List<AccessColumn> insertColumns = columns.stream()
                    .filter(column -> !column.isGenerated())
                    .toList();
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = ShellAccessDataSqlUtil.selectRecordValues(
                        this.sourceClient, tableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.addInsert(ShellAccessDataSqlUtil.toInsertSql(tableName, insertColumns, record));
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
        for (String definition : ShellAccessDataSqlUtil.plainIndexDefinitions(this.sourceClient, tableName)) {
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
        AccessView source = this.sourceClient.selectView(this.sourceClient.viewParam(null, null, viewName));
        String definition = null;
        if (source != null) {
            definition = source.getDefinition();
            if (StringUtil.isBlank(definition) && StringUtil.isNotBlank(source.getCreateDefinition())) {
                // 与转储视图保持一致：仅提供 CREATE VIEW 定义时提取 SELECT 主体
                AccessSqlUtil.CreateViewStatement createView =
                        AccessSqlUtil.parseCreateView(source.getCreateDefinition());
                if (createView != null) {
                    definition = createView.definition();
                } else if (source.getCreateDefinition().trim().toUpperCase(java.util.Locale.ROOT)
                        .startsWith("SELECT ")) {
                    definition = source.getCreateDefinition();
                }
            }
        }
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Source Access view does not exist: " + viewName);
        }
        AccessView view = new AccessView();
        view.setName(source.getName());
        view.setDefinition(definition);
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
    public void setSourceClient(ShellAccessClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellAccessClient targetClient) {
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
