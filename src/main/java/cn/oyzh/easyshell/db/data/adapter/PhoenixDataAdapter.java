package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.phoenix.object.PhoenixView;
import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.easyshell.data.phoenix.handler.ShellPhoenixDataDumpHandler;
import cn.oyzh.easyshell.data.phoenix.handler.ShellPhoenixDataImportHandler;
import cn.oyzh.easyshell.data.phoenix.handler.ShellPhoenixDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.phoenix.handler.ShellPhoenixDataTransportHandler;
import cn.oyzh.easyshell.data.phoenix.handler.ShellPhoenixDataExportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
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
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Phoenix 数据工作流适配器。
 * <p>
 * Phoenix 为单 catalog 多 schema 结构，作用域名称即 schema 名
 * （{@link ShellPhoenixClient#scopeName()}）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class PhoenixDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.PHOENIX;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(DBDialect.PHOENIX);
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (PhoenixSchema schema : ((ShellPhoenixClient) client).<PhoenixSchema>selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellPhoenixClient dbClient = (ShellPhoenixClient) client;
        return switch (type) {
            case TABLE -> dbClient.<PhoenixTable>selectTables(dbClient.tableParam(null, dbName, null, false));
            case VIEW -> dbClient.<PhoenixView>selectViews(dbClient.viewParam(null, dbName, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        ShellPhoenixClient dbClient = (ShellPhoenixClient) client;
        List<DBName> list = new ArrayList<>();
        list.addAll(dbClient.<PhoenixTable>selectTables(dbClient.tableParam(null, dbName, null, false)));
        list.addAll(dbClient.<PhoenixView>selectViews(dbClient.viewParam(null, dbName, null)));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        ShellPhoenixClient dbClient = (ShellPhoenixClient) client;
        DBColumnSelectParam param = new DBColumnSelectParam(null, dbName, objectName);
        return dbClient.selectColumns(param);
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        if (client instanceof ShellPhoenixClient dbClient) {
            for (PhoenixTable table : dbClient.<PhoenixTable>selectTables(
                    dbClient.tableParam(null, dbName, null, false))) {
                comboBox.addItem(table.getName());
            }
        }
        comboBox.selectFirstIfNull(defaultName);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellPhoenixClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellPhoenixClient dbClient = (ShellPhoenixClient) client;
        String preferred = dbClient.schema();
        try {
            if (!this.exportObjects(dbClient, preferred).isEmpty()) {
                return preferred;
            }
            for (String scope : this.scopes(client)) {
                if (!scope.equalsIgnoreCase(preferred) && !this.exportObjects(dbClient, scope).isEmpty()) {
                    return scope;
                }
            }
        } catch (Exception ex) {
            // keep preferred scope when metadata read fails
        }
        return preferred;
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellPhoenixDataDumpHandler((ShellPhoenixClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellPhoenixDataExportHandler((ShellPhoenixClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellPhoenixDataImportHandler((ShellPhoenixClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellPhoenixDataRunSqlFileHandler((ShellPhoenixClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellPhoenixDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables,
                                   ShellDataExportOptions options) {
        ShellPhoenixDataExportHandler exportHandler = (ShellPhoenixDataExportHandler) handler;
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
     * @return Phoenix 导出对象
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
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files,
                                   ShellDataImportOptions options) {
        ShellPhoenixDataImportHandler importHandler = (ShellPhoenixDataImportHandler) handler;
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
        ShellPhoenixDataTransportHandler transportHandler = (ShellPhoenixDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellPhoenixClient) sourceClient);
        transportHandler.setTargetClient((ShellPhoenixClient) targetClient);
        transportHandler.setSourceScope(sourceScope);
        transportHandler.setTargetScope(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        // 统一导出对象本身就是通用导出对象子类，无需包装
        return (ShellDataExportTable) origin;
    }

    @Override
    public ShellDataImportFile createImportFile(Object client, String dbName) {
        ShellDataImportFile file = new ShellDataImportFile();
        file.setAdapter(this);
        file.setClient(client);
        file.setScope(dbName);
        return file;
    }
}
