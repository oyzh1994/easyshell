package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.influxdb.handler.ShellInfluxdbDataDumpHandler;
import cn.oyzh.easyshell.data.influxdb.handler.ShellInfluxdbDataExportHandler;
import cn.oyzh.easyshell.data.influxdb.handler.ShellInfluxdbDataImportHandler;
import cn.oyzh.easyshell.data.influxdb.handler.ShellInfluxdbDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.influxdb.handler.ShellInfluxdbDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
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
 * InfluxDB 数据工作流适配器。
 * <p>
 * InfluxDB 的作用域是数据库（database），数据库下只有 measurement（表），
 * 不支持视图、索引、外键、触发器与例程；数据迁移统一使用行协议文本。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.INFLUXDB;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(DBDialect.INFLUXDB);
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (DBName database : ((ShellInfluxdbClient) client).selectDatabases()) {
            String name = database.getName();
            if (StringUtil.isNotBlank(name) && !isSystemDatabase(name)) {
                list.add(name);
            }
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        if (type != ShellDataObjectType.TABLE) {
            return List.of();
        }
        ShellInfluxdbClient dbClient = (ShellInfluxdbClient) client;
        return dbClient.<InfluxdbTable>selectTables(dbClient.tableParam(dbName, null, null, false));
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        return this.objects(client, dbName, ShellDataObjectType.TABLE);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        return ((ShellInfluxdbClient) client).selectColumns(new DBColumnSelectParam(dbName, null, objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        if (client instanceof ShellInfluxdbClient dbClient) {
            for (InfluxdbTable table : dbClient.<InfluxdbTable>selectTables(
                    dbClient.tableParam(dbName, null, null, false))) {
                comboBox.addItem(table.getName());
            }
        }
        comboBox.selectFirstIfNull(defaultName);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellInfluxdbClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellInfluxdbClient dbClient = (ShellInfluxdbClient) client;
        String database = dbClient.getShellConnect() == null ? null : dbClient.getShellConnect().getDatabase();
        if (StringUtil.isNotBlank(database)) {
            return dbClient.databaseName(database);
        }
        try {
            for (DBName item : dbClient.selectDatabases()) {
                String name = item.getName();
                if (StringUtil.isNotBlank(name) && !isSystemDatabase(name)) {
                    return name;
                }
            }
        } catch (Exception ex) {
            // 无法列库时返回 null 由页面兜底
        }
        return dbClient.databaseName(null);
    }

    /**
     * 是否为系统数据库
     *
     * @param name 数据库名称
     * @return 是否系统数据库
     */
    private static boolean isSystemDatabase(String name) {
        return "_internal".equalsIgnoreCase(name);
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellInfluxdbDataDumpHandler((ShellInfluxdbClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellInfluxdbDataExportHandler((ShellInfluxdbClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellInfluxdbDataImportHandler((ShellInfluxdbClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellInfluxdbDataRunSqlFileHandler((ShellInfluxdbClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellInfluxdbDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables,
                                   ShellDataExportOptions options) {
        ShellInfluxdbDataExportHandler exportHandler = (ShellInfluxdbDataExportHandler) handler;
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
     * @return InfluxDB 导出对象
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
        ShellInfluxdbDataImportHandler importHandler = (ShellInfluxdbDataImportHandler) handler;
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
        ShellInfluxdbDataTransportHandler transportHandler = (ShellInfluxdbDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellInfluxdbClient) sourceClient);
        transportHandler.setTargetClient((ShellInfluxdbClient) targetClient);
        transportHandler.setSourceDatabase(sourceScope);
        transportHandler.setTargetDatabase(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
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
