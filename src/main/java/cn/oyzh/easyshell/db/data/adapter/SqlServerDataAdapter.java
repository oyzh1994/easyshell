package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.sqlserver.handler.ShellSqlServerDataDumpHandler;
import cn.oyzh.easyshell.data.sqlserver.handler.ShellSqlServerDataExportHandler;
import cn.oyzh.easyshell.data.sqlserver.handler.ShellSqlServerDataImportHandler;
import cn.oyzh.easyshell.data.sqlserver.handler.ShellSqlServerDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.sqlserver.handler.ShellSqlServerDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerDatabase;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataDumpHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * SQLServer数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class SqlServerDataAdapter implements ShellDataAdapter {

    /**
     * 库与模式的分隔符
     * <p>
     * SQL Server 一个连接只对应一个库，跨库操作必须显式指定库名，
     * 数据工作流的界面只有一个「数据库」下拉框，因此以 {@code 库.模式} 的字符串形式在界面与适配器之间传递。
     */
    public static final String SCOPE_SEPARATOR = ".";

    /**
     * 系统模式，不参与作用域展示
     */
    private static final List<String> SYSTEM_SCHEMAS = List.of("sys", "INFORMATION_SCHEMA", "guest");

    /**
     * 组合库与模式名称
     *
     * @param database 库名称，可为空
     * @param schema   模式名称
     * @return 作用域名称
     */
    public static String scopeName(String database, String schema) {
        return StringUtil.isBlank(database) ? schema : database + SCOPE_SEPARATOR + schema;
    }

    /**
     * 解析作用域中的库名称
     *
     * @param scope 作用域名称
     * @return 库名称，无库维度时返回 null
     */
    public static String scopeDatabase(String scope) {
        int index = scope == null ? -1 : scope.indexOf(SCOPE_SEPARATOR);
        return index > 0 ? scope.substring(0, index) : null;
    }

    /**
     * 解析作用域中的模式名称
     *
     * @param scope 作用域名称
     * @return 模式名称
     */
    public static String scopeSchema(String scope) {
        int index = scope == null ? -1 : scope.indexOf(SCOPE_SEPARATOR);
        return index > 0 ? scope.substring(index + 1) : scope;
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLSERVER;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        ShellSqlServerClient dbClient = (ShellSqlServerClient) client;
        List<String> list = new ArrayList<>();
        List<SqlServerDatabase> databases;
        try {
            databases = dbClient.selectDatabases();
        } catch (Exception ex) {
            databases = List.of();
        }
        // 库 → 模式，展开为「库.模式」形式
        for (SqlServerDatabase database : databases) {
            List<SqlServerSchema> schemas;
            try {
                schemas = dbClient.selectSchemas(database.getName());
            } catch (Exception ex) {
                // 单个库无法连接时忽略（离线库、无权限库），避免拖垮整个下拉框
                continue;
            }
            for (SqlServerSchema schema : schemas) {
                if (SYSTEM_SCHEMAS.contains(schema.getName())) {
                    continue;
                }
                list.add(scopeName(database.getName(), schema.getName()));
            }
        }
        // 兜底：无法列出库时，沿用当前连接的模式列表
        if (list.isEmpty()) {
            for (SqlServerSchema schema : dbClient.<SqlServerSchema>selectSchemas()) {
                if (SYSTEM_SCHEMAS.contains(schema.getName())) {
                    continue;
                }
                list.add(schema.getName());
            }
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String scope, ShellDataObjectType type) {
        ShellSqlServerClient dbClient = (ShellSqlServerClient) client;
        String database = scopeDatabase(scope);
        String schema = scopeSchema(scope);
        return switch (type) {
            case TABLE -> dbClient.selectTables(database, schema);
            case VIEW -> dbClient.selectViews(database, schema);
            case FUNCTION -> dbClient.selectFunctions(database, schema);
            case PROCEDURE -> dbClient.selectProcedures(database, schema);
            case TRIGGER -> dbClient.selectTriggers(DBTriggerSelectParam.of(database, schema, null));
            case SEQUENCE -> dbClient.selectSequences(new DBSequenceSelectParam(database, schema, null));
            case CUSTOM_TYPE -> dbClient.selectTypes(new DBTypeSelectParam(database, schema));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String scope) {
        return ((ShellSqlServerClient) client).selectTables(scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String scope, String objectName) {
        return ((ShellSqlServerClient) client).selectColumns(
                new DBColumnSelectParam(scopeDatabase(scope), scopeSchema(scope), objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String scope, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(scopeDatabase(scope), scopeSchema(scope), defaultName, (ShellSqlServerClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellSqlServerClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellSqlServerClient dbClient = (ShellSqlServerClient) client;
        String database = dbClient.defaultDatabase();
        if (database == null) {
            return null;
        }
        return scopeName(database, this.defaultSchema(dbClient, database));
    }

    /**
     * 获取库的默认模式
     *
     * @param client   客户端
     * @param database 库名称
     * @return 模式名称
     */
    private String defaultSchema(ShellSqlServerClient client, String database) {
        try {
            // 旧实现优先 dbo 而不检查是否为空；业务表只建在自定义模式（如 demo）时，
            // 未指定作用域的工具栏入口会选中「库.dbo」导致导出/传输页对象列表为空。
            // 现 dbo 含表时保持原行为，否则优先首个含用户表的非系统模式，再兜底原顺序。
            // if (client.existSchema(database, "dbo")) {
            //     return "dbo";
            // }
            List<SqlServerSchema> schemas = client.selectSchemas(database);
            if (client.existSchema(database, "dbo") && this.schemaHasTables(client, database, "dbo")) {
                return "dbo";
            }
            for (SqlServerSchema schema : schemas) {
                String name = schema.getName();
                if (name != null && !SYSTEM_SCHEMAS.contains(name)
                        && this.schemaHasTables(client, database, name)) {
                    return name;
                }
            }
            if (client.existSchema(database, "dbo")) {
                return "dbo";
            }
            for (SqlServerSchema schema : schemas) {
                String name = schema.getName();
                if (name != null && !SYSTEM_SCHEMAS.contains(name)) {
                    return name;
                }
            }
        } catch (Exception ex) {
            // 忽略异常，返回空由界面兜底
        }
        return "dbo";
    }

    /**
     * 模式是否包含普通表
     *
     * @param client   客户端
     * @param database 库名称
     * @param schema   模式名称
     * @return 含表返回 true
     */
    private boolean schemaHasTables(ShellSqlServerClient client, String database, String schema) {
        try {
            return !client.selectTables(database, schema).isEmpty();
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String scope) {
        return new ShellSqlServerDataDumpHandler((ShellSqlServerClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String scope) {
        return new ShellSqlServerDataExportHandler((ShellSqlServerClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String scope) {
        return new ShellSqlServerDataImportHandler((ShellSqlServerClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String scope) {
        return new ShellSqlServerDataRunSqlFileHandler((ShellSqlServerClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellSqlServerDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellSqlServerDataExportHandler exportHandler = (ShellSqlServerDataExportHandler) handler;
        exportHandler.setFileType(options.getFileType());
        exportHandler.setTables(this.convertTables(tables));
        exportHandler.dateFormat(options.getDateFormat());
        exportHandler.fieldToAttr(options.isFieldToAttr());
        exportHandler.earlyVersion(options.isEarlyVersion());
        exportHandler.fieldSeparator(options.getFieldSeparator());
        exportHandler.recordSeparator(options.getRecordSeparator());
        exportHandler.includeTitle(options.isIncludeTitle());
        exportHandler.txtIdentifier(options.getTxtIdentifier());
        exportHandler.continueWithError(options.isContinueWithError());
    }

    /**
     * 转换导出对象
     *
     * @param tables 通用导出对象
     * @return Provider导出对象
     */
    private List<ShellDBDataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<ShellDBDataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table instanceof ShellDBDataExportTable exportTable) {
                list.add(exportTable);
            }
        }
        return list;
    }

    @Override
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options) {
        ShellSqlServerDataImportHandler importHandler = (ShellSqlServerDataImportHandler) handler;
        importHandler.setFileType(options.getFileType());
        importHandler.setFiles(this.convertFiles(files));
        importHandler.fieldSeparator(options.getFieldSeparator());
        importHandler.recordSeparator(options.getRecordSeparator());
        importHandler.txtIdentifier(options.getTxtIdentifier());
        importHandler.dateFormat(options.getDateFormat());
        importHandler.attrToColumn(options.isAttrToColumn());
        importHandler.setContinueWithErrors(options.isContinueWithErrors());
        importHandler.importMode(options.getImportMode());
        importHandler.columnIndex(options.getColumnIndex());
        importHandler.dataRowStarts(options.getDataRowStarts());
        importHandler.recordLabel(options.getRecordLabel());
    }

    /**
     * 转换导入文件
     *
     * @param files 通用导入文件
     * @return Provider导入文件
     */
    private List<ShellDataImportFile> convertFiles(List<ShellDataImportFile> files) {
        // 统一导入文件对象直接透传
        return files;
    }

    @Override
    public void applyTransportHandler(DataTransportHandler handler,
                                      Object sourceClient,
                                      Object targetClient,
                                      String sourceScope,
                                      String targetScope,
                                      int dataType,
                                      Map<ShellDataObjectType, List<DBDataTransportObject>> objects) {
        ShellSqlServerDataTransportHandler transportHandler = (ShellSqlServerDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellSqlServerClient) sourceClient);
        transportHandler.setTargetClient((ShellSqlServerClient) targetClient);
        // 界面的来源/目标以「库.模式」形式传递，此处拆分为库与模式
        transportHandler.setSourceDbName(scopeDatabase(sourceScope));
        transportHandler.setSourceSchema(scopeSchema(sourceScope));
        transportHandler.setTargetDbName(scopeDatabase(targetScope));
        transportHandler.setTargetSchema(scopeSchema(targetScope));
        transportHandler.setTypes(objects.get(ShellDataObjectType.CUSTOM_TYPE));
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
        transportHandler.setFunctions(objects.get(ShellDataObjectType.FUNCTION));
        transportHandler.setProcedures(objects.get(ShellDataObjectType.PROCEDURE));
        transportHandler.setTriggers(objects.get(ShellDataObjectType.TRIGGER));
        transportHandler.setSequences(objects.get(ShellDataObjectType.SEQUENCE));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        // 统一导出对象本身就是通用导出对象子类，无需包装
        return (ShellDataExportTable) origin;
    }

    @Override
    public ShellDataImportFile createImportFile(Object client, String scope) {
        ShellDataImportFile file = new ShellDataImportFile();
        file.setAdapter(this);
        file.setClient(client);
        file.setScope(scope);
        return file;
    }
}
