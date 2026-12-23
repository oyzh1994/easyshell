package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbTable;
import cn.oyzh.easyshell.duckdb.object.DuckdbView;
import cn.oyzh.easyshell.duckdb.object.DuckdbSchema;
import cn.oyzh.easyshell.data.duckdb.dto.DuckdbDataExportColumn;
import cn.oyzh.easyshell.data.duckdb.dto.DuckdbDataExportTable;
import cn.oyzh.easyshell.data.duckdb.handler.DuckdbDataDumpHandler;
import cn.oyzh.easyshell.data.duckdb.handler.DuckdbDataExportHandler;
import cn.oyzh.easyshell.data.duckdb.handler.DuckdbDataImportHandler;
import cn.oyzh.easyshell.data.duckdb.handler.DuckdbDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.duckdb.handler.DuckdbDataTransportHandler;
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
 * DuckDB 数据工作流适配器。
 * <p>
 * DuckDB 为单 catalog 多 schema 结构，作用域名称即 schema 名
 * （{@link ShellDuckdbClient#scopeName()}）。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DUCKDB;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(DBDialect.DUCKDB);
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (DuckdbSchema schema : ((ShellDuckdbClient) client).<DuckdbSchema>selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellDuckdbClient dbClient = (ShellDuckdbClient) client;
        return switch (type) {
            case TABLE -> dbClient.<DuckdbTable>selectTables(dbClient.tableParam(null, dbName, null, false));
            case VIEW -> dbClient.<DuckdbView>selectViews(dbClient.viewParam(null, dbName, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        ShellDuckdbClient dbClient = (ShellDuckdbClient) client;
        List<DBName> list = new ArrayList<>();
        list.addAll(dbClient.<DuckdbTable>selectTables(dbClient.tableParam(null, dbName, null, false)));
        list.addAll(dbClient.<DuckdbView>selectViews(dbClient.viewParam(null, dbName, null)));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        ShellDuckdbClient dbClient = (ShellDuckdbClient) client;
        DBColumnSelectParam param = new DBColumnSelectParam(null, dbName, objectName);
        List<? extends DBColumn> source = dbClient.selectColumns(param);
        List<DuckdbDataExportColumn> list = new ArrayList<>();
        for (DBColumn column : source) {
            DuckdbDataExportColumn exportColumn = new DuckdbDataExportColumn();
            exportColumn.copyColumn(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        if (client instanceof ShellDuckdbClient dbClient) {
            for (DuckdbTable table : dbClient.<DuckdbTable>selectTables(
                    dbClient.tableParam(null, dbName, null, false))) {
                comboBox.addItem(table.getName());
            }
        }
        comboBox.selectFirstIfNull(defaultName);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellDuckdbClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellDuckdbClient dbClient = (ShellDuckdbClient) client;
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
        return new DuckdbDataDumpHandler((ShellDuckdbClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new DuckdbDataExportHandler((ShellDuckdbClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new DuckdbDataImportHandler((ShellDuckdbClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new DuckdbDataRunSqlFileHandler((ShellDuckdbClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new DuckdbDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables,
                                   ShellDataExportOptions options) {
        DuckdbDataExportHandler exportHandler = (DuckdbDataExportHandler) handler;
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
     * @return DuckDB 导出对象
     */
    private List<DuckdbDataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<DuckdbDataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof DuckdbDataExportTable origin) {
                // 先设扩展名再设路径：扩展名监听器会用「桌面 + 对象名」重置路径，反序会丢掉页面选定的文件
                origin.setExtension(table.getExtension());
                origin.setFilePath(table.getFilePath());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((DuckdbDataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            DuckdbDataExportTable exportTable = new DuckdbDataExportTable();
            exportTable.setName(table.getName());
            exportTable.setExtension(table.getExtension());
            exportTable.setFilePath(table.getFilePath());
            exportTable.columns(table.getColumns());
            List<DuckdbDataExportColumn> copiedColumns = exportTable.getColumns();
            for (int i = 0; i < copiedColumns.size(); i++) {
                copiedColumns.get(i).setSelected(table.getColumnSelected().get(i));
            }
            list.add(exportTable);
        }
        return list;
    }

    @Override
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files,
                                   ShellDataImportOptions options) {
        DuckdbDataImportHandler importHandler = (DuckdbDataImportHandler) handler;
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
        DuckdbDataTransportHandler transportHandler = (DuckdbDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellDuckdbClient) sourceClient);
        transportHandler.setTargetClient((ShellDuckdbClient) targetClient);
        transportHandler.setSourceScope(sourceScope);
        transportHandler.setTargetScope(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        DuckdbDataExportTable exportTable = (DuckdbDataExportTable) origin;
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
