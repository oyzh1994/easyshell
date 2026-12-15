package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataExportCollection;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataExportColumn;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataImportFile;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataDumpHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataExportHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataImportHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataTransportHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoRunScriptFileHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.fx.mongo.ShellMongoCollectionComboBox;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.database.MongoDatabase;
import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataDumpHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MongoDB数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class MongoDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.MONGODB;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (MongoDatabase database : ((ShellMongoClient) client).listDatabases()) {
            list.add(database.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellMongoClient dbClient = (ShellMongoClient) client;
        return switch (type) {
            case TABLE -> dbClient.listCollections(dbName);
            case VIEW -> dbClient.listViews(dbName);
            case FUNCTION -> dbClient.listFunctions(dbName);
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        return ((ShellMongoClient) client).listCollections(dbName);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        List<ShellMongoDataExportColumn> list = new ArrayList<>();
        try {
            DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param = new DBRecordSelectParam<>(dbName, null);
            param.setTableName(objectName);
            for (MongoColumn column : ((ShellMongoClient) client).selectColumns(param)) {
                ShellMongoDataExportColumn exportColumn = new ShellMongoDataExportColumn();
                exportColumn.copy(column);
                list.add(exportColumn);
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        ShellMongoCollectionComboBox comboBox = new ShellMongoCollectionComboBox();
        comboBox.init(dbName, defaultName, (ShellMongoClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellMongoClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        // 此前返回 null 会回退选中 listDatabases 排序首个系统库（admin/config/local），集合列表为空
        try {
            List<MongoDatabase> databases = ((ShellMongoClient) client).listDatabases();
            for (MongoDatabase database : databases) {
                String name = database.getName();
                if (StringUtil.isNotBlank(name) && !"admin".equals(name) && !"config".equals(name) && !"local".equals(name)) {
                    return name;
                }
            }
            // 仅存在系统库时退回首个库，保持与下拉框候选项一致
            return databases.isEmpty() ? null : databases.get(0).getName();
        } catch (Exception ex) {
            // 无法列库时返回 null 由页面兜底
            return null;
        }
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellMongoDataDumpHandler((ShellMongoClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellMongoDataExportHandler((ShellMongoClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellMongoDataImportHandler((ShellMongoClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellMongoRunScriptFileHandler((ShellMongoClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellMongoDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellMongoDataExportHandler exportHandler = (ShellMongoDataExportHandler) handler;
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
    private List<ShellMongoDataExportCollection> convertTables(List<ShellDataExportTable> tables) {
        List<ShellMongoDataExportCollection> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof ShellMongoDataExportCollection origin) {
                origin.setFilePath(table.getFilePath());
                origin.setExtension(table.getExtension());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((ShellMongoDataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            ShellMongoDataExportCollection exportTable = new ShellMongoDataExportCollection();
            exportTable.setName(table.getName());
            exportTable.setFilePath(table.getFilePath());
            exportTable.setExtension(table.getExtension());
            List<ShellMongoDataExportColumn> columns = new ArrayList<>();
            for (int i = 0; i < table.getColumns().size(); i++) {
                ShellMongoDataExportColumn column = (ShellMongoDataExportColumn) table.getColumns().get(i);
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
        ShellMongoDataImportHandler importHandler = (ShellMongoDataImportHandler) handler;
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
    private List<ShellMongoDataImportFile> convertFiles(List<ShellDataImportFile> files) {
        List<ShellMongoDataImportFile> list = new ArrayList<>();
        for (ShellDataImportFile file : files) {
            ShellMongoDataImportFile importFile = new ShellMongoDataImportFile();
            importFile.setDbName(file.getScope());
            importFile.setDbClient((ShellMongoClient) file.getClient());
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
        ShellMongoDataTransportHandler transportHandler = (ShellMongoDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellMongoClient) sourceClient);
        transportHandler.setTargetClient((ShellMongoClient) targetClient);
        transportHandler.setSourceDatabase(sourceScope);
        transportHandler.setTargetDatabase(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setFunctions(objects.get(ShellDataObjectType.FUNCTION));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        ShellMongoDataExportCollection exportTable = (ShellMongoDataExportCollection) origin;
        ShellDataExportTable table = new ShellDataExportTable();
        table.setOrigin(exportTable);
        table.setName(exportTable.getName());
        table.setFilePath(exportTable.getFilePath());
        table.setExtension(exportTable.getExtension());
        table.setRecords(exportTable.getRecords());
        table.columns(exportTable.getColumns());
        // 源对象已预选时公共对象需同步选中状态，否则导出页第二步默认不勾选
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
