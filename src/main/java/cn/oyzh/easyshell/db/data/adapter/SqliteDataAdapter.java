package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataExportColumn;
import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataExportTable;
import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataImportFile;
import cn.oyzh.easyshell.data.sqlite.handler.SQLiteDataDumpHandler;
import cn.oyzh.easyshell.data.sqlite.handler.SQLiteDataExportHandler;
import cn.oyzh.easyshell.data.sqlite.handler.SQLiteDataImportHandler;
import cn.oyzh.easyshell.data.sqlite.handler.SQLiteDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.sqlite.handler.SQLiteDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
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
 * SQLite数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class SqliteDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLITE;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        return new ArrayList<>(((ShellSqliteClient) client).databaseNames());
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellSqliteClient dbClient = (ShellSqliteClient) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(dbName, null);
            case VIEW -> dbClient.selectViews(dbName, null);
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        List<DBName> list = new ArrayList<>();
        list.addAll(((ShellSqliteClient) client).<SQLiteTable>selectTables(dbName, null));
        list.addAll(((ShellSqliteClient) client).<SQLiteView>selectViews(dbName, null));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        List<SQLiteDataExportColumn> list = new ArrayList<>();
        for (SQLiteColumn column : ((ShellSqliteClient) client).selectColumns(new DBColumnSelectParam(dbName, null, objectName))) {
            SQLiteDataExportColumn exportColumn = new SQLiteDataExportColumn();
            exportColumn.copy(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(defaultName, (ShellSqliteClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellSqliteClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        return "main";
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new SQLiteDataDumpHandler((ShellSqliteClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new SQLiteDataExportHandler((ShellSqliteClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new SQLiteDataImportHandler((ShellSqliteClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new SQLiteDataRunSqlFileHandler((ShellSqliteClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new SQLiteDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        SQLiteDataExportHandler exportHandler = (SQLiteDataExportHandler) handler;
        exportHandler.setFileType(options.getFileType());
        exportHandler.setTables(this.convertTables(tables));
        exportHandler.dateFormat(options.getDateFormat());
        exportHandler.fieldToAttr(options.isFieldToAttr());
        exportHandler.earlyVersion(options.isEarlyVersion());
        exportHandler.fieldSeparator(options.getFieldSeparator());
        exportHandler.recordSeparator(options.getRecordSeparator());
        exportHandler.includeTitle(options.isIncludeTitle());
        exportHandler.txtIdentifier(options.getTxtIdentifier());
        exportHandler.getConfig().setContinueWithError(options.isContinueWithError());
    }

    /**
     * 转换导出对象
     *
     * @param tables 通用导出对象
     * @return Provider导出对象
     */
    private List<SQLiteDataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<SQLiteDataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof SQLiteDataExportTable origin) {
                // 先设扩展名再设路径：扩展名监听器会用「桌面 + 对象名」重置路径，反序会丢掉页面选定的文件
                origin.setExtension(table.getExtension());
                origin.setFilePath(table.getFilePath());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((SQLiteDataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            SQLiteDataExportTable exportTable = new SQLiteDataExportTable();
            exportTable.setName(table.getName());
            exportTable.setExtension(table.getExtension());
            exportTable.setFilePath(table.getFilePath());
            List<SQLiteDataExportColumn> columns = new ArrayList<>();
            for (DBColumn column : table.getColumns()) {
                columns.add((SQLiteDataExportColumn) column);
            }
            exportTable.columns(columns);
            List<SQLiteDataExportColumn> copiedColumns = exportTable.getColumns();
            for (int i = 0; i < copiedColumns.size(); i++) {
                copiedColumns.get(i).setSelected(table.getColumnSelected().get(i));
            }
            list.add(exportTable);
        }
        return list;
    }

    @Override
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options) {
        SQLiteDataImportHandler importHandler = (SQLiteDataImportHandler) handler;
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
    private List<SQLiteDataImportFile> convertFiles(List<ShellDataImportFile> files) {
        List<SQLiteDataImportFile> list = new ArrayList<>();
        for (ShellDataImportFile file : files) {
            SQLiteDataImportFile importFile = new SQLiteDataImportFile();
            importFile.setClient((ShellSqliteClient) file.getClient());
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
                                      String sourceScope,
                                      String targetScope,
                                      int dataType,
                                      Map<ShellDataObjectType, List<DBDataTransportObject>> objects) {
        SQLiteDataTransportHandler transportHandler = (SQLiteDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellSqliteClient) sourceClient);
        transportHandler.setTargetClient((ShellSqliteClient) targetClient);
        transportHandler.setSourceDatabase(sourceScope);
        transportHandler.setTargetDatabase(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        SQLiteDataExportTable exportTable = (SQLiteDataExportTable) origin;
        ShellDataExportTable table = new ShellDataExportTable();
        table.setOrigin(exportTable);
        table.setName(exportTable.getName());
        table.setFilePath(exportTable.getFilePath());
        table.setExtension(exportTable.getExtension());
        table.setRecords(exportTable.getRecords());
        table.columns(exportTable.getColumns());
        // 查询导出时源对象已预选，公共对象需同步选中状态，否则导出页第二步默认不勾选查询结果
        table.setSelected(exportTable.isSelected());
        return table;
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
