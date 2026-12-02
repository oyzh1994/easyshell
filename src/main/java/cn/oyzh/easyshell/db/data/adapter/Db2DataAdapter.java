package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.data.db2.dto.ShellDb2DataExportColumn;
import cn.oyzh.easyshell.data.db2.dto.ShellDb2DataExportTable;
import cn.oyzh.easyshell.data.db2.dto.ShellDb2DataImportFile;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataDumpHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataExportHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataImportHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataRunSqlFileHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.db.param.ShellColumnSelectParam;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.fx.db2.table.ShellDb2TableComboBox;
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
 * DB2数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class Db2DataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect dialect() {
        return DBDialect.DB2;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.dialect());
    }

    @Override
    public List<String> databases(Object client) {
        List<String> list = new ArrayList<>();
        for (Db2Schema schema : ((ShellDb2Client) client).selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellDb2Client dbClient = (ShellDb2Client) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(dbName);
            case VIEW -> dbClient.selectViews(dbName);
            case FUNCTION -> dbClient.selectFunctions(dbName);
            case PROCEDURE -> dbClient.selectProcedures(dbName);
            case TRIGGER -> dbClient.selectTriggers(dbName);
            case SEQUENCE -> dbClient.selectSequences(dbName);
            case CUSTOM_TYPE -> dbClient.selectTypes(dbName);
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        return ((ShellDb2Client) client).selectTablesSimple(dbName);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        List<ShellDb2DataExportColumn> list = new ArrayList<>();
        for (Db2Column column : ((ShellDb2Client) client).selectColumns(new ShellColumnSelectParam(dbName, objectName))) {
            ShellDb2DataExportColumn exportColumn = new ShellDb2DataExportColumn();
            exportColumn.copy(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        ShellDb2TableComboBox comboBox = new ShellDb2TableComboBox();
        comboBox.init(dbName, defaultName, (ShellDb2Client) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellDb2Client) client).selectVersion();
    }

    @Override
    public String defaultDatabase(Object client) {
        return null;
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellDb2DataDumpHandler((ShellDb2Client) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellDb2DataExportHandler((ShellDb2Client) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellDb2DataImportHandler((ShellDb2Client) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellDb2DataRunSqlFileHandler((ShellDb2Client) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellDb2DataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellDb2DataExportHandler exportHandler = (ShellDb2DataExportHandler) handler;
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
    private List<ShellDb2DataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<ShellDb2DataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof ShellDb2DataExportTable origin) {
                origin.setFilePath(table.getFilePath());
                origin.setExtension(table.getExtension());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((ShellDb2DataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            ShellDb2DataExportTable exportTable = new ShellDb2DataExportTable();
            exportTable.setName(table.getName());
            exportTable.setFilePath(table.getFilePath());
            exportTable.setExtension(table.getExtension());
            List<ShellDb2DataExportColumn> columns = new ArrayList<>();
            for (int i = 0; i < table.getColumns().size(); i++) {
                ShellDb2DataExportColumn column = (ShellDb2DataExportColumn) table.getColumns().get(i);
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
        ShellDb2DataImportHandler importHandler = (ShellDb2DataImportHandler) handler;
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
    private List<ShellDb2DataImportFile> convertFiles(List<ShellDataImportFile> files) {
        List<ShellDb2DataImportFile> list = new ArrayList<>();
        for (ShellDataImportFile file : files) {
            ShellDb2DataImportFile importFile = new ShellDb2DataImportFile();
            importFile.setSchema(file.getDbName());
            importFile.setDbClient((ShellDb2Client) file.getClient());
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
        ShellDb2DataTransportHandler transportHandler = (ShellDb2DataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellDb2Client) sourceClient);
        transportHandler.setTargetClient((ShellDb2Client) targetClient);
        transportHandler.setSourceDatabase(sourceDatabase);
        transportHandler.setTargetDatabase(targetDatabase);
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
        ShellDb2DataExportTable exportTable = (ShellDb2DataExportTable) origin;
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
