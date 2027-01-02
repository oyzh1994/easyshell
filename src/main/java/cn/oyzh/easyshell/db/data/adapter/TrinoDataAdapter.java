package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataDumpHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataExportHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataImportHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.object.TrinoSchema;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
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
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Trino 数据工作流适配器。
 * <p>
 * Trino 数据对象位于 catalog.schema 两级作用域，数据工作流以 {@code catalog/schema} 作为作用域名称
 * （如 {@code memory/default}）；对象解析、字段读取与导入导出处理器均按该作用域定位。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoDataAdapter implements ShellDataAdapter {

    /**
     * 作用域分隔符
     */
    public static final String SCOPE_SEPARATOR = "/";

    @Override
    public DBDialect getDialect() {
        return DBDialect.TRINO;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(DBDialect.TRINO);
    }

    /**
     * 构造 catalog/schema 作用域名称
     *
     * @param database catalog
     * @param schema   schema
     * @return 作用域名称
     */
    public static String scopeName(String database, String schema) {
        if (StringUtil.isBlank(database)) {
            return schema;
        }
        if (StringUtil.isBlank(schema)) {
            return database;
        }
        return database + SCOPE_SEPARATOR + schema;
    }

    /**
     * 解析作用域中的 catalog
     *
     * @param scope 作用域
     * @return catalog
     */
    public static String scopeDatabase(String scope) {
        if (StringUtil.isBlank(scope)) {
            return null;
        }
        int index = scope.indexOf(SCOPE_SEPARATOR);
        if (index < 0) {
            return scope;
        }
        return index == 0 ? null : scope.substring(0, index);
    }

    /**
     * 解析作用域中的 schema
     *
     * @param scope 作用域
     * @return schema，未指定返回 null
     */
    public static String scopeSchema(String scope) {
        if (StringUtil.isBlank(scope)) {
            return null;
        }
        int index = scope.indexOf(SCOPE_SEPARATOR);
        if (index < 0 || index == scope.length() - 1) {
            return null;
        }
        return scope.substring(index + 1);
    }

    @Override
    public List<String> scopes(Object client) {
        ShellTrinoClient trinoClient = (ShellTrinoClient) client;
        List<String> scopes = new ArrayList<>();
        for (String catalog : trinoClient.databaseNames()) {
            if (ShellTrinoHelper.isSystemDatabase(catalog)) {
                continue;
            }
            for (TrinoSchema schema : trinoClient.<TrinoSchema>selectSchemas(catalog)) {
                scopes.add(scopeName(catalog, schema.getName()));
            }
        }
        return scopes;
    }

    @Override
    public List<? extends DBName> objects(Object client, String scope, ShellDataObjectType type) {
        ShellTrinoClient trinoClient = (ShellTrinoClient) client;
        String catalog = trinoClient.databaseName(scope);
        String schema = trinoClient.schemaName(scope, null);
        return switch (type) {
            case TABLE -> trinoClient.<TrinoTable>selectTables(new DBTableSelectParam(catalog, schema));
            case VIEW -> trinoClient.<TrinoView>selectViews(new DBViewSelectParam(catalog, schema, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String scope) {
        ShellTrinoClient trinoClient = (ShellTrinoClient) client;
        String catalog = trinoClient.databaseName(scope);
        String schema = trinoClient.schemaName(scope, null);
        List<DBName> list = new ArrayList<>();
        list.addAll(trinoClient.<TrinoTable>selectTables(new DBTableSelectParam(catalog, schema)));
        list.addAll(trinoClient.<TrinoView>selectViews(new DBViewSelectParam(catalog, schema, null)));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String scope, String objectName) {
        ShellTrinoClient trinoClient = (ShellTrinoClient) client;
        return trinoClient.selectColumns(new DBColumnSelectParam(
                trinoClient.databaseName(scope), trinoClient.schemaName(scope, null), objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String scope, String defaultName) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        if (client instanceof ShellTrinoClient trinoClient) {
            String catalog = trinoClient.databaseName(scope);
            String schema = trinoClient.schemaName(scope, null);
            for (TrinoTable table : trinoClient.<TrinoTable>selectTables(new DBTableSelectParam(catalog, schema))) {
                comboBox.addItem(table.getName());
            }
        }
        comboBox.selectFirstIfNull(defaultName);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellTrinoClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellTrinoClient trinoClient = (ShellTrinoClient) client;
        return scopeName(trinoClient.currentDatabase(), trinoClient.currentSchema());
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String scope) {
        return new ShellTrinoDataDumpHandler((ShellTrinoClient) client, scope);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String scope) {
        return new ShellTrinoDataExportHandler((ShellTrinoClient) client, scope);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String scope) {
        return new ShellTrinoDataImportHandler((ShellTrinoClient) client, scope);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String scope) {
        return new ShellTrinoDataRunSqlFileHandler((ShellTrinoClient) client, scope);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellTrinoDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables,
                                   ShellDataExportOptions options) {
        ShellTrinoDataExportHandler exportHandler = (ShellTrinoDataExportHandler) handler;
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
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files,
                                   ShellDataImportOptions options) {
        ShellTrinoDataImportHandler importHandler = (ShellTrinoDataImportHandler) handler;
        importHandler.setFileType(options.getFileType());
        importHandler.setFiles(files);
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

    @Override
    public void applyTransportHandler(DataTransportHandler handler,
                                      Object sourceClient,
                                      Object targetClient,
                                      String sourceScope,
                                      String targetScope,
                                      int dataType,
                                      Map<ShellDataObjectType, List<DBDataTransportObject>> objects) {
        ShellTrinoDataTransportHandler transportHandler = (ShellTrinoDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellTrinoClient) sourceClient);
        transportHandler.setTargetClient((ShellTrinoClient) targetClient);
        transportHandler.setSourceScope(sourceScope);
        transportHandler.setTargetScope(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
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
