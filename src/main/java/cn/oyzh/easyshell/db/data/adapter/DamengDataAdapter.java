package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.column.DamengSelectColumnParam;
import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.fx.dameng.table.ShellDamengTableComboBox;
import cn.oyzh.easyshell.data.dameng.dto.ShellDamengDataExportTable;
import cn.oyzh.easyshell.data.dameng.dto.ShellDamengDataExportColumn;
import cn.oyzh.easyshell.data.dameng.dto.ShellDamengDataImportFile;
import cn.oyzh.easyshell.data.dameng.handler.ShellDamengDataDumpHandler;
import cn.oyzh.easyshell.data.dameng.handler.ShellDamengDataExportHandler;
import cn.oyzh.easyshell.data.dameng.handler.ShellDamengDataImportHandler;
import cn.oyzh.easyshell.data.dameng.handler.ShellDamengDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.dameng.handler.ShellDamengDataTransportHandler;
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
 * Dameng数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class DamengDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect dialect() {
        return DBDialect.DAMENG;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.dialect());
    }

    @Override
    public List<String> databases(Object client) {
        List<String> list = new ArrayList<>();
        for (DamengSchema schema : ((ShellDamengClient) client).selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellDamengClient dbClient = (ShellDamengClient) client;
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
        return ((ShellDamengClient) client).selectTables(dbName);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        List<ShellDamengDataExportColumn> list = new ArrayList<>();
        for (DamengColumn column : ((ShellDamengClient) client).selectColumns(new DamengSelectColumnParam(dbName, objectName))) {
            ShellDamengDataExportColumn exportColumn = new ShellDamengDataExportColumn();
            exportColumn.copy(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        ShellDamengTableComboBox comboBox = new ShellDamengTableComboBox();
        comboBox.init(dbName, defaultName, (ShellDamengClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellDamengClient) client).selectVersion();
    }

    @Override
    public String defaultDatabase(Object client) {
        return null;
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellDamengDataDumpHandler((ShellDamengClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellDamengDataExportHandler((ShellDamengClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellDamengDataImportHandler((ShellDamengClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellDamengDataRunSqlFileHandler((ShellDamengClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellDamengDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellDamengDataExportHandler exportHandler = (ShellDamengDataExportHandler) handler;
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
    private List<ShellDamengDataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<ShellDamengDataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof ShellDamengDataExportTable origin) {
                origin.setFilePath(table.getFilePath());
                origin.setExtension(table.getExtension());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((ShellDamengDataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            ShellDamengDataExportTable exportTable = new ShellDamengDataExportTable();
            exportTable.setName(table.getName());
            exportTable.setFilePath(table.getFilePath());
            exportTable.setExtension(table.getExtension());
            List<ShellDamengDataExportColumn> columns = new ArrayList<>();
            for (int i = 0; i < table.getColumns().size(); i++) {
                ShellDamengDataExportColumn column = (ShellDamengDataExportColumn) table.getColumns().get(i);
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
        ShellDamengDataImportHandler importHandler = (ShellDamengDataImportHandler) handler;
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
    private List<ShellDamengDataImportFile> convertFiles(List<ShellDataImportFile> files) {
        List<ShellDamengDataImportFile> list = new ArrayList<>();
        for (ShellDataImportFile file : files) {
            ShellDamengDataImportFile importFile = new ShellDamengDataImportFile();
            importFile.setSchema(file.getDbName());
            importFile.setDbClient((ShellDamengClient) file.getClient());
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
        ShellDamengDataTransportHandler transportHandler = (ShellDamengDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellDamengClient) sourceClient);
        transportHandler.setTargetClient((ShellDamengClient) targetClient);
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
        ShellDamengDataExportTable exportTable = (ShellDamengDataExportTable) origin;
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
