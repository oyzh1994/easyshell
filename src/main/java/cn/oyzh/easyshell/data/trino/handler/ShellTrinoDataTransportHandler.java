package cn.oyzh.easyshell.data.trino.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.trino.ShellTrinoDataSqlUtil;
import cn.oyzh.easyshell.db.data.adapter.TrinoDataAdapter;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.generator.table.TrinoTableCreateSqlGenerator;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Trino 数据库间表、视图和数据传输处理器。
 * <p>
 * 源库与目标库按各自 catalog/schema 作用域限定对象；目标端按源表结构重建，
 * 数据按批生成 Trino INSERT 写入，视图按原始查询定义重建。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTrinoDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellTrinoClient sourceClient;

    private ShellTrinoClient targetClient;

    private String sourceScope;

    private String targetScope;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    /**
     * 构造 ShellTrinoDataTransportHandler 实例
     */
    public ShellTrinoDataTransportHandler() {
        super(DBDialect.TRINO);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        String sourceUrl = ShellTrinoHelper.connectionUrl(
                ShellTrinoHelper.connConfig(this.sourceClient.getShellConnect()));
        String targetUrl = ShellTrinoHelper.connectionUrl(
                ShellTrinoHelper.connConfig(this.targetClient.getShellConnect()));
        String sourceKey = TrinoDataAdapter.scopeName(this.sourceClient.databaseName(this.sourceScope),
                this.sourceClient.schemaName(this.sourceScope, null));
        String targetKey = TrinoDataAdapter.scopeName(this.targetClient.databaseName(this.targetScope),
                this.targetClient.schemaName(this.targetScope, null));
        if (StringUtil.equalsIgnoreCase(sourceUrl, targetUrl) && StringUtil.equalsIgnoreCase(sourceKey, targetKey)) {
            throw new IllegalArgumentException("Source and target Trino connections must be different");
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
        String sourceSchema = this.sourceClient.schemaName(this.sourceScope, null);
        String targetDb = this.targetClient.databaseName(this.targetScope);
        String targetSchema = this.targetClient.schemaName(this.targetScope, null);
        List<TrinoColumn> columns = this.sourceClient.selectColumns(
                new DBColumnSelectParam(sourceDb, sourceSchema, tableName));
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Source Trino table does not exist: " + tableName);
        }
        DBTableSelectParam tableParam = new DBTableSelectParam(sourceDb, sourceSchema);
        tableParam.setTableName(tableName);
        tableParam.setFull(true);
        TrinoTable sourceTable = this.sourceClient.selectTable(tableParam);
        if (sourceTable == null) {
            throw new IllegalArgumentException("Source Trino table does not exist: " + tableName);
        }
        TrinoTable targetTable = new TrinoTable(tableName);
        targetTable.setDbName(targetDb);
        targetTable.setSchema(targetSchema);
        this.targetClient.dropTableIfExists(targetTable);
        String createSql = TrinoTableCreateSqlGenerator.createTable(targetDb, targetSchema, tableName, columns, sourceTable);
        this.targetClient.executeSqlSimple(targetDb, targetSchema, createSql);
        if (this.dataType != 1) {
            List<TrinoColumn> insertColumns = columns.stream()
                    .filter(column -> !column.isGenerated())
                    .toList();
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = ShellTrinoDataSqlUtil.selectRecordValues(
                        this.sourceClient, this.sourceScope, tableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.addInsert(ShellTrinoDataSqlUtil.toInsertSql(this.targetScope, tableName, insertColumns, record));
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
        String sourceSchema = this.sourceClient.schemaName(this.sourceScope, null);
        String targetDb = this.targetClient.databaseName(this.targetScope);
        String targetSchema = this.targetClient.schemaName(this.targetScope, null);
        DBViewSelectParam selectParam = new DBViewSelectParam(sourceDb, sourceSchema, viewName);
        selectParam.setFull(true);
        TrinoView source = this.sourceClient.selectView(selectParam);
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Source Trino view does not exist: " + viewName);
        }
        TrinoView view = new TrinoView();
        view.setDbName(targetDb);
        view.setSchema(targetSchema);
        view.setName(source.getName());
        view.setDefinition(this.rewriteViewDefinition(source.getDefinition(),
                sourceDb, sourceSchema, targetDb, targetSchema));
        this.targetClient.dropViewIfExists(view);
        try {
            this.targetClient.createView(new DBViewCreateParam<>(view));
        } catch (ShellException ex) {
            // 目标 connector 不支持创建视图时仅在消息框提示，不做额外操作
            if (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("does not support creating views")) {
                this.message(ex.getMessage());
                return;
            }
            throw ex;
        }
    }

    /**
     * 将视图定义中引用的来源 catalog/schema 限定符改写为目标 catalog/schema（忽略字符串字面量）
     *
     * @param definition 原始视图定义
     * @param sourceCat  来源 catalog
     * @param sourceSch  来源 schema
     * @param targetCat  目标 catalog
     * @param targetSch  目标 schema
     * @return 改写后的视图定义
     */
    private String rewriteViewDefinition(String definition, String sourceCat, String sourceSch,
                                         String targetCat, String targetSch) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        if (StringUtil.equalsIgnoreCase(sourceCat, targetCat) && StringUtil.equalsIgnoreCase(sourceSch, targetSch)) {
            return definition;
        }
        String sourceCatPattern = "(?:\"" + Pattern.quote(sourceCat) + "\"|" + Pattern.quote(sourceCat) + ")";
        String sourceSchPattern = "(?:\"" + Pattern.quote(sourceSch) + "\"|" + Pattern.quote(sourceSch) + ")";
        String targetPrefix = ShellTrinoHelper.quote(targetCat) + "." + ShellTrinoHelper.quote(targetSch);
        Pattern fullPattern = Pattern.compile("(?i)" + sourceCatPattern + "\\s*\\.\\s*" + sourceSchPattern + "\\s*\\.");
        Pattern schemaPattern = Pattern.compile("(?i)(?<![\\w.$\"])" + sourceSchPattern + "\\s*\\.");
        String targetSchemaPrefix = ShellTrinoHelper.quote(targetSch) + ".";
        StringBuilder result = new StringBuilder(definition.length());
        StringBuilder chunk = new StringBuilder();
        int length = definition.length();
        for (int i = 0; i < length; ) {
            char ch = definition.charAt(i);
            if (ch == '\'') {
                if (chunk.length() > 0) {
                    String replaced = fullPattern.matcher(chunk).replaceAll(Matcher.quoteReplacement(targetPrefix + "."));
                    replaced = schemaPattern.matcher(replaced).replaceAll(Matcher.quoteReplacement(targetSchemaPrefix));
                    result.append(replaced);
                    chunk.setLength(0);
                }
                result.append(ch);
                i++;
                while (i < length) {
                    char c = definition.charAt(i);
                    result.append(c);
                    i++;
                    if (c == '\'') {
                        if (i < length && definition.charAt(i) == '\'') {
                            result.append(definition.charAt(i));
                            i++;
                        } else {
                            break;
                        }
                    }
                }
                continue;
            }
            chunk.append(ch);
            i++;
        }
        if (chunk.length() > 0) {
            String replaced = fullPattern.matcher(chunk).replaceAll(Matcher.quoteReplacement(targetPrefix + "."));
            replaced = schemaPattern.matcher(replaced).replaceAll(Matcher.quoteReplacement(targetSchemaPrefix));
            result.append(replaced);
        }
        return result.toString();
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
        String targetSchema = this.targetClient.schemaName(this.targetScope, null);
        if (this.isContinueWithErrors()) {
            for (String sql : list) {
                try {
                    int result = this.targetClient.insertBatch(targetDb, targetSchema, List.of(sql), false);
                    this.processedIncr(result);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            try {
                int result = this.targetClient.insertBatch(targetDb, targetSchema, list, false);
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
    public void setSourceClient(ShellTrinoClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellTrinoClient targetClient) {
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
