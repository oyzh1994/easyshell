package cn.oyzh.easyshell.data.hive.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.hive.ShellHiveDataSqlUtil;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.hive.generator.table.HiveTableCreateSqlGenerator;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;

import java.util.List;
import java.util.Map;

/**
 * Hive 数据库间表、视图和数据传输处理器。
 * <p>
 * 源库与目标库按各自作用域限定对象；目标端按源表结构重建（含分区、存储格式与表属性），
 * 数据按批生成 Hive INSERT 写入，视图按原始查询定义重建。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellHiveClient sourceClient;

    private ShellHiveClient targetClient;

    private String sourceScope;

    private String targetScope;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    /**
     * 构造 ShellHiveDataTransportHandler 实例
     */
    public ShellHiveDataTransportHandler() {
        super(DBDialect.HIVE);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        String sourceUrl = ShellHiveHelper.connectionUrl(
                ShellHiveHelper.connConfig(this.sourceClient.getShellConnect()));
        String targetUrl = ShellHiveHelper.connectionUrl(
                ShellHiveHelper.connConfig(this.targetClient.getShellConnect()));
        if (StringUtil.equalsIgnoreCase(sourceUrl, targetUrl) && StringUtil.equalsIgnoreCase(
                this.sourceClient.databaseName(this.sourceScope), this.targetClient.databaseName(this.targetScope))) {
            throw new IllegalArgumentException("Source and target Hive connections must be different");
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
        this.message("Transport Finished");
    }

    /**
     * 执行表传输
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void transportTable(String tableName) throws Exception {
        String sourceDb = this.sourceClient.databaseName(this.sourceScope);
        String targetDb = this.targetClient.databaseName(this.targetScope);
        List<HiveColumn> columns = this.sourceClient.selectColumns(
                new DBColumnSelectParam(sourceDb, null, tableName));
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Source Hive table does not exist: " + tableName);
        }
        DBTableSelectParam tableParam = new DBTableSelectParam(sourceDb, null);
        tableParam.setTableName(tableName);
        tableParam.setFull(true);
        HiveTable sourceTable = this.sourceClient.selectTable(tableParam);
        if (sourceTable == null) {
            throw new IllegalArgumentException("Source Hive table does not exist: " + tableName);
        }
        HiveTable targetTable = new HiveTable(tableName);
        targetTable.setDbName(targetDb);
        this.targetClient.dropTableIfExists(targetTable);
        // 不复制来源表 LOCATION，避免目标表与来源表共享同一份底层数据目录；缺省由 Hive 分配到目标库仓库目录
        sourceTable.setLocation(null);
        String createSql = HiveTableCreateSqlGenerator.createTable(targetDb, tableName, columns, sourceTable);
        this.targetClient.executeSqlSimple(targetDb, null, createSql);
        if (this.dataType != 1) {
            List<HiveColumn> insertColumns = columns.stream()
                    .filter(column -> !column.isGenerated())
                    .toList();
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = ShellHiveDataSqlUtil.selectRecordValues(
                        this.sourceClient, sourceDb, tableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.addInsert(ShellHiveDataSqlUtil.toInsertSql(targetDb, tableName, insertColumns, record));
                }
                offset += records.size();
                if (records.size() < this.selectLimit) {
                    break;
                }
            }
        }
    }

    /**
     * 执行视图传输
     *
     * @param viewName 视图名称
     * @throws Exception 异常
     */
    private void transportView(String viewName) throws Exception {
        String sourceDb = this.sourceClient.databaseName(this.sourceScope);
        String targetDb = this.targetClient.databaseName(this.targetScope);
        DBViewSelectParam selectParam = new DBViewSelectParam(sourceDb, null, viewName);
        selectParam.setFull(true);
        HiveView source = this.sourceClient.selectView(selectParam);
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Source Hive view does not exist: " + viewName);
        }
        HiveView view = new HiveView();
        view.setDbName(targetDb);
        view.setName(source.getName());
        view.setDefinition(this.rewriteViewDefinition(source.getDefinition(), sourceDb, targetDb));
        this.targetClient.dropViewIfExists(view);
        this.targetClient.createView(new DBViewCreateParam<>(view));
    }

    /**
     * 将视图定义中引用的来源数据库限定符改写为目标数据库（忽略字符串字面量）
     *
     * @param definition 原始视图定义
     * @param sourceDb   来源数据库
     * @param targetDb   目标数据库
     * @return 改写后的视图定义
     */
    private String rewriteViewDefinition(String definition, String sourceDb, String targetDb) {
        if (StringUtil.isBlank(definition) || StringUtil.equalsIgnoreCase(sourceDb, targetDb)) {
            return definition;
        }
        StringBuilder result = new StringBuilder(definition.length());
        int length = definition.length();
        boolean inString = false;
        for (int i = 0; i < length; ) {
            char ch = definition.charAt(i);
            if (ch == '\'') {
                inString = !inString;
                result.append(ch);
                i++;
                continue;
            }
            if (ch == '\\' && inString && i + 1 < length) {
                result.append(ch).append(definition.charAt(i + 1));
                i += 2;
                continue;
            }
            if (!inString && i + sourceDb.length() <= length
                    && definition.regionMatches(true, i, sourceDb, 0, sourceDb.length())
                    && (i == 0 || !isIdentifierChar(definition.charAt(i - 1)))) {
                int end = i + sourceDb.length();
                int dot = end < length && definition.charAt(end) == '`' ? end + 1 : end;
                boolean quoted = end < length && definition.charAt(end) == '`'
                        && i > 0 && definition.charAt(i - 1) == '`';
                if (dot < length && definition.charAt(dot) == '.'
                        && (!quoted || (end < length && definition.charAt(end) == '`'))) {
                    result.append(targetDb);
                    i = end;
                    continue;
                }
            }
            result.append(ch);
            i++;
        }
        return result.toString();
    }

    private static boolean isIdentifierChar(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_' || ch == '$';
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
        String targetDb = this.targetClient.databaseName(this.targetScope);
        if (this.isContinueWithErrors()) {
            for (String sql : list) {
                try {
                    int result = this.targetClient.insertBatch(targetDb, null, List.of(sql), false);
                    this.processedIncr(result);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            try {
                int result = this.targetClient.insertBatch(targetDb, null, list, false);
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
    public void setSourceClient(ShellHiveClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellHiveClient targetClient) {
        this.targetClient = targetClient;
    }

    /**
     * 设置来源作用域
     *
     * @param sourceScope 来源数据库
     */
    public void setSourceScope(String sourceScope) {
        this.sourceScope = sourceScope;
    }

    /**
     * 设置目标作用域
     *
     * @param targetScope 目标数据库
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
