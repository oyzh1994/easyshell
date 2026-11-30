package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.data.mysql.dto.ShellMysqlDataExportColumn;
import cn.oyzh.easyshell.data.mysql.dto.ShellMysqlDataExportTable;
import cn.oyzh.easyshell.data.mysql.dto.ShellMysqlDataImportFile;
import cn.oyzh.easyshell.data.mysql.handler.ShellMysqlDataDumpHandler;
import cn.oyzh.easyshell.data.mysql.handler.ShellMysqlDataExportHandler;
import cn.oyzh.easyshell.data.mysql.handler.ShellMysqlDataImportHandler;
import cn.oyzh.easyshell.data.mysql.handler.ShellMysqlDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.mysql.handler.ShellMysqlDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.fx.mysql.table.ShellMysqlTableComboBox;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.column.MysqlSelectColumnParam;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataDumpHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MySQL数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class MysqlDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect dialect() {
        return DBDialect.MYSQL;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.dialect());
    }

    @Override
    public List<String> databases(Object client) {
        List<String> list = new ArrayList<>();
        for (MysqlDatabase database : ((ShellMysqlClient) client).databases()) {
            list.add(database.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellMysqlClient dbClient = (ShellMysqlClient) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(dbName);
            case VIEW -> dbClient.selectViews(dbName);
            case FUNCTION -> dbClient.selectFunctions(dbName);
            case PROCEDURE -> dbClient.selectProcedures(dbName);
            case TRIGGER -> dbClient.selectTriggers(dbName);
            case EVENT -> dbClient.selectEvents(dbName);
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        return ((ShellMysqlClient) client).selectTables(dbName);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        List<ShellMysqlDataExportColumn> list = new ArrayList<>();
        for (MysqlColumn column : ((ShellMysqlClient) client).selectColumns(new MysqlSelectColumnParam(dbName, objectName))) {
            ShellMysqlDataExportColumn exportColumn = new ShellMysqlDataExportColumn();
            exportColumn.copy(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        ShellMysqlTableComboBox comboBox = new ShellMysqlTableComboBox();
        comboBox.init(dbName, defaultName, (ShellMysqlClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellMysqlClient) client).selectVersion();
    }

    @Override
    public String defaultDatabase(Object client) {
        return null;
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellMysqlDataDumpHandler((ShellMysqlClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellMysqlDataExportHandler((ShellMysqlClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellMysqlDataImportHandler((ShellMysqlClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellMysqlDataRunSqlFileHandler((ShellMysqlClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellMysqlDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellMysqlDataExportHandler exportHandler = (ShellMysqlDataExportHandler) handler;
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
    private List<ShellMysqlDataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<ShellMysqlDataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof ShellMysqlDataExportTable origin) {
                origin.setFilePath(table.getFilePath());
                origin.setExtension(table.getExtension());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((ShellMysqlDataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            ShellMysqlDataExportTable exportTable = new ShellMysqlDataExportTable();
            exportTable.setName(table.getName());
            exportTable.setFilePath(table.getFilePath());
            exportTable.setExtension(table.getExtension());
            List<ShellMysqlDataExportColumn> columns = new ArrayList<>();
            for (int i = 0; i < table.getColumns().size(); i++) {
                ShellMysqlDataExportColumn column = (ShellMysqlDataExportColumn) table.getColumns().get(i);
                column.setSelected(table.getColumnSelected().get(i));
                columns.add(column);
            }
            exportTable.setColumns(columns);
            list.add(exportTable);
        }
        return list;
    }

    @Override
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options) {
        ShellMysqlDataImportHandler importHandler = (ShellMysqlDataImportHandler) handler;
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
    private List<ShellMysqlDataImportFile> convertFiles(List<ShellDataImportFile> files) {
        List<ShellMysqlDataImportFile> list = new ArrayList<>();
        for (ShellDataImportFile file : files) {
            ShellMysqlDataImportFile importFile = new ShellMysqlDataImportFile();
            importFile.setDbName(file.getDbName());
            importFile.setDbClient((ShellMysqlClient) file.getClient());
            importFile.setFile(file.getFile());
            importFile.setTargetTableName(file.getTargetTableName());
            list.add(importFile);
        }
        return list;
    }

    @Override
    public void applyTransportHandler(DataTransportHandler handler,
                                      Object sourceClient,
                                      Object targetClient,
                                      String sourceDatabase,
                                      String targetDatabase,
                                      int dataType,
                                      Map<ShellDataObjectType, List<DBDataTransportObject>> objects) {
        ShellMysqlDataTransportHandler transportHandler = (ShellMysqlDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellMysqlClient) sourceClient);
        transportHandler.setTargetClient((ShellMysqlClient) targetClient);
        transportHandler.setSourceDatabase(sourceDatabase);
        transportHandler.setTargetDatabase(targetDatabase);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
        transportHandler.setFunctions(objects.get(ShellDataObjectType.FUNCTION));
        transportHandler.setProcedures(objects.get(ShellDataObjectType.PROCEDURE));
        transportHandler.setTriggers(objects.get(ShellDataObjectType.TRIGGER));
        transportHandler.setEvents(objects.get(ShellDataObjectType.EVENT));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        ShellMysqlDataExportTable exportTable = (ShellMysqlDataExportTable) origin;
        ShellDataExportTable table = new ShellDataExportTable();
        table.setOrigin(exportTable);
        table.setName(exportTable.getName());
        table.setFilePath(exportTable.getFilePath());
        table.setExtension(exportTable.getExtension());
        table.setRecords(exportTable.getRecords());
        table.columns(exportTable.getColumns());
        return table;
    }

    @Override
    public ShellDataImportFile createImportFile(Object client, String dbName) {
        ShellDataImportFile file = new ShellDataImportFile();
        file.setAdapter(this);
        file.setClient(client);
        file.setDbName(dbName);
        return file;
    }
}
