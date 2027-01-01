package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataDumpHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataExportHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataImportHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataTransportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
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
 * Hive 数据工作流适配器。
 * <p>
 * Hive 以 database 为作用域：导出/导入/转储的对象解析与处理器均按所选数据库限定对象。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.HIVE;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(DBDialect.HIVE);
    }

    @Override
    public List<String> scopes(Object client) {
        return ((ShellHiveClient) client).databaseNames();
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellHiveClient hiveClient = (ShellHiveClient) client;
        String database = hiveClient.databaseName(dbName);
        return switch (type) {
            case TABLE -> hiveClient.<HiveTable>selectTables(new DBTableSelectParam(database, null));
            case VIEW -> hiveClient.<HiveView>selectViews(new DBViewSelectParam(database, null, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        ShellHiveClient hiveClient = (ShellHiveClient) client;
        String database = hiveClient.databaseName(dbName);
        List<DBName> list = new ArrayList<>();
        list.addAll(hiveClient.<HiveTable>selectTables(new DBTableSelectParam(database, null)));
        list.addAll(hiveClient.<HiveView>selectViews(new DBViewSelectParam(database, null, null)));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        ShellHiveClient hiveClient = (ShellHiveClient) client;
        return hiveClient.selectColumns(new DBColumnSelectParam(hiveClient.databaseName(dbName), null, objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        if (client instanceof ShellHiveClient hiveClient) {
            String database = hiveClient.databaseName(dbName);
            for (HiveTable table : hiveClient.<HiveTable>selectTables(new DBTableSelectParam(database, null))) {
                comboBox.addItem(table.getName());
            }
        }
        comboBox.selectFirstIfNull(defaultName);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellHiveClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        return ((ShellHiveClient) client).databaseName(null);
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellHiveDataDumpHandler((ShellHiveClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellHiveDataExportHandler((ShellHiveClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellHiveDataImportHandler((ShellHiveClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellHiveDataRunSqlFileHandler((ShellHiveClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellHiveDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables,
                                   ShellDataExportOptions options) {
        ShellHiveDataExportHandler exportHandler = (ShellHiveDataExportHandler) handler;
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
        ShellHiveDataImportHandler importHandler = (ShellHiveDataImportHandler) handler;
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
        ShellHiveDataTransportHandler transportHandler = (ShellHiveDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellHiveClient) sourceClient);
        transportHandler.setTargetClient((ShellHiveClient) targetClient);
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
    public ShellDataImportFile createImportFile(Object client, String dbName) {
        ShellDataImportFile file = new ShellDataImportFile();
        file.setAdapter(this);
        file.setClient(client);
        file.setScope(dbName);
        return file;
    }
}
