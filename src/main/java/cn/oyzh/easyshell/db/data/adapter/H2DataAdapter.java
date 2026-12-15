package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.h2.dto.H2DataExportColumn;
import cn.oyzh.easyshell.data.h2.dto.H2DataExportTable;
import cn.oyzh.easyshell.data.h2.dto.H2DataImportFile;
import cn.oyzh.easyshell.data.h2.handler.H2DataDumpHandler;
import cn.oyzh.easyshell.data.h2.handler.H2DataExportHandler;
import cn.oyzh.easyshell.data.h2.handler.H2DataImportHandler;
import cn.oyzh.easyshell.data.h2.handler.H2DataRunSqlFileHandler;
import cn.oyzh.easyshell.data.h2.handler.H2DataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataDumpHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * H2数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class H2DataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.H2;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (H2Schema schema : ((ShellH2Client) client).<H2Schema>selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellH2Client dbClient = (ShellH2Client) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(null, dbName);
            case VIEW -> dbClient.selectViews(null, dbName);
            case FUNCTION -> dbClient.selectFunctions(new DBFunctionSelectParam(null, dbName, null));
            case SEQUENCE -> dbClient.selectSequences(new DBSequenceSelectParam(null, dbName, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        List<DBName> list = new ArrayList<>();
        list.addAll(((ShellH2Client) client).selectTables(null, dbName));
        list.addAll(((ShellH2Client) client).selectViews(null, dbName));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String scope, String objectName) {
        List<H2DataExportColumn> list = new ArrayList<>();
        DBScope dbScope = DBUtil.parseScope(scope);
        for (H2Column column : ((ShellH2Client) client).selectColumns(new DBColumnSelectParam(dbScope.getDbName(), dbScope.getSchema(), objectName))) {
            H2DataExportColumn exportColumn = new H2DataExportColumn();
            exportColumn.copy(column);
            list.add(exportColumn);
        }
        return list;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(defaultName, (ShellH2Client) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellH2Client) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        // 旧实现固定返回 schema()（PUBLIC）。H2 单库多模式下业务表常建在自定义模式（如 DEMO），
        // 从连接标签页工具栏进入导出/传输页时不指定作用域会选中空 PUBLIC，对象列表为空。
        // 现优先 PUBLIC（有对象时保持原行为），为空则回退首个含用户对象的非系统模式，再兜底 PUBLIC。
        // return ((ShellH2Client) client).schema();
        ShellH2Client dbClient = (ShellH2Client) client;
        String preferred = dbClient.schema();
        try {
            if (!this.exportObjects(dbClient, preferred).isEmpty()) {
                return preferred;
            }
            for (String scope : this.scopes(client)) {
                if (StringUtil.equalsIgnoreCase(scope, preferred)
                        || "INFORMATION_SCHEMA".equalsIgnoreCase(scope)) {
                    continue;
                }
                if (!this.exportObjects(dbClient, scope).isEmpty()) {
                    return scope;
                }
            }
        } catch (Exception ex) {
            // 元数据读取失败时保持原有默认作用域，由页面后续流程报错
        }
        return preferred;
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new H2DataDumpHandler((ShellH2Client) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new H2DataExportHandler((ShellH2Client) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new H2DataImportHandler((ShellH2Client) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new H2DataRunSqlFileHandler((ShellH2Client) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new H2DataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        H2DataExportHandler exportHandler = (H2DataExportHandler) handler;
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
    private List<H2DataExportTable> convertTables(List<ShellDataExportTable> tables) {
        List<H2DataExportTable> list = new ArrayList<>();
        for (ShellDataExportTable table : tables) {
            if (table.getOrigin() instanceof H2DataExportTable origin) {
                // 先设扩展名再设路径：扩展名监听器会用「桌面 + 对象名」重置路径，反序会丢掉页面选定的文件
                origin.setExtension(table.getExtension());
                origin.setFilePath(table.getFilePath());
                for (int i = 0; i < table.getColumns().size(); i++) {
                    ((H2DataExportColumn) table.getColumns().get(i)).setSelected(table.getColumnSelected().get(i));
                }
                list.add(origin);
                continue;
            }
            H2DataExportTable exportTable = new H2DataExportTable();
            exportTable.setName(table.getName());
            exportTable.setExtension(table.getExtension());
            exportTable.setFilePath(table.getFilePath());
            List<H2DataExportColumn> columns = new ArrayList<>();
            for (DBColumn column : table.getColumns()) {
                columns.add((H2DataExportColumn) column);
            }
            exportTable.columns(columns);
            List<H2DataExportColumn> copiedColumns = exportTable.getColumns();
            for (int i = 0; i < copiedColumns.size(); i++) {
                copiedColumns.get(i).setSelected(table.getColumnSelected().get(i));
            }
            list.add(exportTable);
        }
        return list;
    }

    @Override
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options) {
        H2DataImportHandler importHandler = (H2DataImportHandler) handler;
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
    private List<H2DataImportFile> convertFiles(List<ShellDataImportFile> files) {
        List<H2DataImportFile> list = new ArrayList<>();
        for (ShellDataImportFile file : files) {
            H2DataImportFile importFile = new H2DataImportFile();
            importFile.setClient((ShellH2Client) file.getClient());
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
        H2DataTransportHandler transportHandler = (H2DataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellH2Client) sourceClient);
        transportHandler.setTargetClient((ShellH2Client) targetClient);
        transportHandler.setSourceDatabase(sourceScope);
        transportHandler.setTargetDatabase(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
        transportHandler.setFunctions(objects.get(ShellDataObjectType.FUNCTION));
        transportHandler.setSequences(objects.get(ShellDataObjectType.SEQUENCE));
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        H2DataExportTable exportTable = (H2DataExportTable) origin;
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
