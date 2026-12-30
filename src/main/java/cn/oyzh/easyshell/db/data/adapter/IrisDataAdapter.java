package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.iris.handler.ShellIrisDataDumpHandler;
import cn.oyzh.easyshell.data.iris.handler.ShellIrisDataExportHandler;
import cn.oyzh.easyshell.data.iris.handler.ShellIrisDataImportHandler;
import cn.oyzh.easyshell.data.iris.handler.ShellIrisDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.iris.handler.ShellIrisDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisDatabase;
import cn.oyzh.easyshell.iris.object.IrisSchema;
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
 * InterSystems IRIS数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisDataAdapter implements ShellDataAdapter {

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
    private static final List<String> SYSTEM_SCHEMAS = List.of("INFORMATION_SCHEMA", "%SYS");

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
        return DBDialect.IRIS;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        ShellIrisClient dbClient = (ShellIrisClient) client;
        List<String> list = new ArrayList<>();
        List<IrisDatabase> databases;
        try {
            databases = dbClient.selectDatabases();
        } catch (Exception ex) {
            databases = List.of();
        }
        for (IrisDatabase database : databases) {
            List<IrisSchema> schemas;
            try {
                schemas = dbClient.selectSchemas(database.getName());
            } catch (Exception ex) {
                continue;
            }
            for (IrisSchema schema : schemas) {
                if ((SYSTEM_SCHEMAS.contains(schema.getName()) || schema.getName().startsWith("%"))) {
                    continue;
                }
                list.add(scopeName(database.getName(), schema.getName()));
            }
        }
        if (list.isEmpty()) {
            for (IrisSchema schema : dbClient.<IrisSchema>selectSchemas()) {
                if ((SYSTEM_SCHEMAS.contains(schema.getName()) || schema.getName().startsWith("%"))) {
                    continue;
                }
                list.add(schema.getName());
            }
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String scope, ShellDataObjectType type) {
        ShellIrisClient dbClient = (ShellIrisClient) client;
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
        return ((ShellIrisClient) client).selectTables(scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String scope, String objectName) {
        return ((ShellIrisClient) client).selectColumns(
                new DBColumnSelectParam(scopeDatabase(scope), scopeSchema(scope), objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String scope, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(scopeDatabase(scope), scopeSchema(scope), defaultName, (ShellIrisClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellIrisClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellIrisClient dbClient = (ShellIrisClient) client;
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
    private String defaultSchema(ShellIrisClient client, String database) {
        try {
            List<IrisSchema> schemas = client.selectSchemas(database);
            if (client.existSchema(database, "SQLUser") && this.schemaHasTables(client, database, "SQLUser")) {
                return "SQLUser";
            }
            for (IrisSchema schema : schemas) {
                String name = schema.getName();
                if (name != null && !SYSTEM_SCHEMAS.contains(name)
                        && this.schemaHasTables(client, database, name)) {
                    return name;
                }
            }
            if (client.existSchema(database, "SQLUser")) {
                return "SQLUser";
            }
            for (IrisSchema schema : schemas) {
                String name = schema.getName();
                if (name != null && !SYSTEM_SCHEMAS.contains(name)) {
                    return name;
                }
            }
        } catch (Exception ex) {
        }
        return "SQLUser";
    }

    /**
     * 模式是否包含普通表
     *
     * @param client   客户端
     * @param database 库名称
     * @param schema   模式名称
     * @return 含表返回 true
     */
    private boolean schemaHasTables(ShellIrisClient client, String database, String schema) {
        try {
            return !client.selectTables(database, schema).isEmpty();
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String scope) {
        return new ShellIrisDataDumpHandler((ShellIrisClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String scope) {
        return new ShellIrisDataExportHandler((ShellIrisClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String scope) {
        return new ShellIrisDataImportHandler((ShellIrisClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String scope) {
        return new ShellIrisDataRunSqlFileHandler((ShellIrisClient) client, scopeDatabase(scope), scopeSchema(scope));
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellIrisDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellIrisDataExportHandler exportHandler = (ShellIrisDataExportHandler) handler;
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
        ShellIrisDataImportHandler importHandler = (ShellIrisDataImportHandler) handler;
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
        ShellIrisDataTransportHandler transportHandler = (ShellIrisDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellIrisClient) sourceClient);
        transportHandler.setTargetClient((ShellIrisClient) targetClient);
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
