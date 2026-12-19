package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessTable;
import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.data.access.dto.AccessDataExportColumn;
import cn.oyzh.easyshell.data.access.dto.AccessDataExportTable;
import cn.oyzh.easyshell.data.access.handler.AccessDataDumpHandler;
import cn.oyzh.easyshell.data.access.handler.AccessDataExportHandler;
import cn.oyzh.easyshell.data.access.handler.AccessDataImportHandler;
import cn.oyzh.easyshell.data.access.handler.AccessDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.access.handler.AccessDataTransportHandler;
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
 * Access 数据工作流适配器。
 * <p>
 * Access 为单文件库，没有库/模式层级，作用域名称统一使用连接作用域
 * （{@link ShellAccessClient#scopeName()}）。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.ACCESS;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(DBDialect.ACCESS);
    }

    @Override
    public List<String> scopes(Object client) {
        return List.of(((ShellAccessClient) client).scopeName());
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellAccessClient dbClient = (ShellAccessClient) client;
        return switch (type) {
            case TABLE -> dbClient.<AccessTable>selectTables(dbClient.tableParam(null, null, null, false));
            case VIEW -> dbClient.<AccessView>selectViews(dbClient.viewParam(null, null, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        ShellAccessClient dbClient = (ShellAccessClient) client;
        List<DBName> list = new ArrayList<>();
        list.addAll(dbClient.<AccessTable>selectTables(dbClient.tableParam(null, null, null, false)));
        list.addAll(dbClient.<AccessView>selectViewsSimple(null, null));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        ShellAccessClient dbClient = (ShellAccessClient) client;
        DBColumnSelectParam param = new DBColumnSelectParam(null, null, objectName);
        List<? extends DBColumn> source = dbClient.selectColumns(param);
        if (source.isEmpty()) {
            // Access 查询（视图）的字段需回退到结果集元数据
            source = dbClient.viewColumns(param);
        }
        List<AccessDataExportColumn> list = new ArrayList<>();
        for (DBColumn column : source) {
            AccessDataExportColumn exportColumn = new AccessDataExportColumn();
            exportColumn.copyColumn(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        if (client instanceof ShellAccessClient dbClient) {
            for (AccessTable table : dbClient.<AccessTable>selectTables(
                    dbClient.tableParam(null, null, null, false))) {
                comboBox.addItem(table.getName());
            }
        }
        comboBox.selectFirstIfNull(defaultName);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellAccessClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        return ((ShellAccessClient) client).scopeName();
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new AccessDataDumpHandler((ShellAccessClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new AccessDataExportHandler((ShellAccessClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new AccessDataImportHandler((ShellAccessClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new AccessDataRunSqlFileHandler((ShellAccessClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new AccessDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables,
                                   ShellDataExportOptions options) {
        AccessDataExportHandler exportHandler = (AccessDataExportHandler) handler;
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
     * @return Access 导出对象
     */
    private List<AccessDataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<AccessDataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof AccessDataExportTable origin) {
                // 先设扩展名再设路径：扩展名监听器会用「桌面 + 对象名」重置路径，反序会丢掉页面选定的文件
                origin.setExtension(table.getExtension());
                origin.setFilePath(table.getFilePath());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((AccessDataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            AccessDataExportTable exportTable = new AccessDataExportTable();
            exportTable.setName(table.getName());
            exportTable.setExtension(table.getExtension());
            exportTable.setFilePath(table.getFilePath());
            exportTable.columns(table.getColumns());
            List<AccessDataExportColumn> copiedColumns = exportTable.getColumns();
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
        AccessDataImportHandler importHandler = (AccessDataImportHandler) handler;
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
        AccessDataTransportHandler transportHandler = (AccessDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellAccessClient) sourceClient);
        transportHandler.setTargetClient((ShellAccessClient) targetClient);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        AccessDataExportTable exportTable = (AccessDataExportTable) origin;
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
