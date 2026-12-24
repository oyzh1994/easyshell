package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.oceanbase.handler.ShellOceanbaseDataDumpHandler;
import cn.oyzh.easyshell.data.oceanbase.handler.ShellOceanbaseDataExportHandler;
import cn.oyzh.easyshell.data.oceanbase.handler.ShellOceanbaseDataImportHandler;
import cn.oyzh.easyshell.data.oceanbase.handler.ShellOceanbaseDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.oceanbase.handler.ShellOceanbaseDataTransportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseDatabase;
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
 * OceanBase数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class OceanbaseDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.OCEANBASE;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (OceanbaseDatabase database : ((ShellOceanbaseClient) client).selectDatabases()) {
            list.add(database.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellOceanbaseClient dbClient = (ShellOceanbaseClient) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(dbName, null);
            case VIEW -> dbClient.selectViews(dbName, null);
            case FUNCTION -> dbClient.selectFunctions(dbName, null);
            case PROCEDURE -> dbClient.selectProcedures(dbName, null);
            case TRIGGER -> dbClient.selectTriggers(DBTriggerSelectParam.of(dbName, null, null));
            case EVENT -> dbClient.selectEvents(dbName, null);
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        return ((ShellOceanbaseClient) client).selectTables(dbName, null);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        return ((ShellOceanbaseClient) client).selectColumns(new DBColumnSelectParam(dbName, dbName, objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(dbName, defaultName, (ShellOceanbaseClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellOceanbaseClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellOceanbaseClient dbClient = (ShellOceanbaseClient) client;
        String database = dbClient.getShellConnect() == null ? null : dbClient.getShellConnect().getDatabase();
        if (StringUtil.isNotBlank(database)) {
            return database;
        }
        // 未配置默认库时跳过系统库，避免回退选中 information_schema 等系统库后表列表为空
        try {
            for (OceanbaseDatabase item : dbClient.selectDatabases()) {
                String name = item.getName();
                if (StringUtil.isNotBlank(name) && !isSystemDatabase(name)) {
                    return name;
                }
            }
        } catch (Exception ex) {
            // 无法列库时返回 null 由页面兜底
        }
        return null;
    }

    /**
     * 是否为OceanBase系统库
     *
     * @param name 库名称
     * @return 是否系统库
     */
    private static boolean isSystemDatabase(String name) {
        return "information_schema".equalsIgnoreCase(name)
                || "mysql".equalsIgnoreCase(name)
                || "performance_schema".equalsIgnoreCase(name)
                || "sys".equalsIgnoreCase(name);
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellOceanbaseDataDumpHandler((ShellOceanbaseClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellOceanbaseDataExportHandler((ShellOceanbaseClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellOceanbaseDataImportHandler((ShellOceanbaseClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellOceanbaseDataRunSqlFileHandler((ShellOceanbaseClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellOceanbaseDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellOceanbaseDataExportHandler exportHandler = (ShellOceanbaseDataExportHandler) handler;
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
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options) {
        ShellOceanbaseDataImportHandler importHandler = (ShellOceanbaseDataImportHandler) handler;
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
    private List<ShellDataImportFile> convertFiles(List<ShellDataImportFile> files) {
        // 统一导入文件对象直接透传
        return files;
    }

    @Override
    public void applyTransportHandler(DataTransportHandler handler,
                                      Object sourceClient,
                                      Object targetClient,
                                      String sourceScope,
                                      String targetScope,
                                      int dataType,
                                      Map<ShellDataObjectType, List<DBDataTransportObject>> objects) {
        ShellOceanbaseDataTransportHandler transportHandler = (ShellOceanbaseDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellOceanbaseClient) sourceClient);
        transportHandler.setTargetClient((ShellOceanbaseClient) targetClient);
        transportHandler.setSourceDatabase(sourceScope);
        transportHandler.setTargetDatabase(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
        transportHandler.setFunctions(objects.get(ShellDataObjectType.FUNCTION));
        transportHandler.setProcedures(objects.get(ShellDataObjectType.PROCEDURE));
        transportHandler.setTriggers(objects.get(ShellDataObjectType.TRIGGER));
        transportHandler.setEvents(objects.get(ShellDataObjectType.EVENT));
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
