package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.column.OracleSelectColumnParam;
import cn.oyzh.easyshell.oracle.schema.OracleSchema;
import cn.oyzh.easyshell.fx.oracle.table.ShellOracleTableComboBox;
import cn.oyzh.easyshell.data.oracle.dto.ShellOracleDataExportTable;
import cn.oyzh.easyshell.data.oracle.dto.ShellOracleDataExportColumn;
import cn.oyzh.easyshell.data.oracle.dto.ShellOracleDataImportFile;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataDumpHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataExportHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataImportHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataTransportHandler;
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
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Oracle数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class OracleDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect dialect() {
        return DBDialect.ORACLE;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.dialect());
    }

    @Override
    public List<String> databases(Object client) {
        List<String> list = new ArrayList<>();
        for (OracleSchema schema : ((ShellOracleClient) client).selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellOracleClient dbClient = (ShellOracleClient) client;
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
        return ((ShellOracleClient) client).selectTables(dbName);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        List<ShellOracleDataExportColumn> list = new ArrayList<>();
        for (OracleColumn column : ((ShellOracleClient) client).selectColumns(new OracleSelectColumnParam(dbName, objectName))) {
            ShellOracleDataExportColumn exportColumn = new ShellOracleDataExportColumn();
            exportColumn.copy(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        ShellOracleTableComboBox comboBox = new ShellOracleTableComboBox();
        comboBox.init(dbName, defaultName, (ShellOracleClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellOracleClient) client).selectVersion();
    }

    @Override
    public String defaultDatabase(Object client) {
        return null;
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellOracleDataDumpHandler((ShellOracleClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellOracleDataExportHandler((ShellOracleClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellOracleDataImportHandler((ShellOracleClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellOracleDataRunSqlFileHandler((ShellOracleClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellOracleDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellOracleDataExportHandler exportHandler = (ShellOracleDataExportHandler) handler;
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
    private List<ShellOracleDataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<ShellOracleDataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof ShellOracleDataExportTable origin) {
                origin.setFilePath(table.getFilePath());
                origin.setExtension(table.getExtension());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((ShellOracleDataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            ShellOracleDataExportTable exportTable = new ShellOracleDataExportTable();
            exportTable.setName(table.getName());
            exportTable.setFilePath(table.getFilePath());
            exportTable.setExtension(table.getExtension());
            List<ShellOracleDataExportColumn> columns = new ArrayList<>();
            for (int i = 0; i < table.getColumns().size(); i++) {
                ShellOracleDataExportColumn column = (ShellOracleDataExportColumn) table.getColumns().get(i);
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
        ShellOracleDataImportHandler importHandler = (ShellOracleDataImportHandler) handler;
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
    private List<ShellOracleDataImportFile> convertFiles(List<ShellDataImportFile> files) {
        List<ShellOracleDataImportFile> list = new ArrayList<>();
        for (ShellDataImportFile file : files) {
            ShellOracleDataImportFile importFile = new ShellOracleDataImportFile();
            importFile.setSchema(file.getDbName());
            importFile.setDbClient((ShellOracleClient) file.getClient());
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
        ShellOracleDataTransportHandler transportHandler = (ShellOracleDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellOracleClient) sourceClient);
        transportHandler.setTargetClient((ShellOracleClient) targetClient);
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
        ShellOracleDataExportTable exportTable = (ShellOracleDataExportTable) origin;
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
