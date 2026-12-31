package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.tdengine.handler.ShellTdengineDataDumpHandler;
import cn.oyzh.easyshell.data.tdengine.handler.ShellTdengineDataExportHandler;
import cn.oyzh.easyshell.data.tdengine.handler.ShellTdengineDataImportHandler;
import cn.oyzh.easyshell.data.tdengine.handler.ShellTdengineDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.tdengine.handler.ShellTdengineDataTransportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBDatabase;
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
 * TDengine数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.TDENGINE;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (DBDatabase database : ((ShellTdengineClient) client).selectDatabases()) {
            String name = database.getName();
            if (StringUtil.isNotBlank(name) && !isSystemDatabase(name)) {
                list.add(name);
            }
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellTdengineClient dbClient = (ShellTdengineClient) client;
        return switch (type) {
            case TABLE -> this.allObjects(dbClient, dbName);
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        return this.allObjects((ShellTdengineClient) client, dbName);
    }

    /**
     * 获取库下的表与超级表
     *
     * @param client 客户端
     * @param dbName 数据库名称
     * @return 对象列表
     */
    private List<DBName> allObjects(ShellTdengineClient client, String dbName) {
        List<DBName> objects = new ArrayList<>();
        List<? extends DBName> tables = client.selectTables(dbName, null);
        if (tables != null) {
            objects.addAll(tables);
        }
        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
        List<? extends DBName> stables = client.selectStables(param);
        if (stables != null) {
            objects.addAll(stables);
        }
        return objects;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        return ((ShellTdengineClient) client).selectColumns(new DBColumnSelectParam(dbName, null, objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(dbName, defaultName, (ShellTdengineClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellTdengineClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        ShellTdengineClient dbClient = (ShellTdengineClient) client;
        String database = dbClient.getShellConnect() == null ? null : dbClient.getShellConnect().getDatabase();
        if (StringUtil.isNotBlank(database)) {
            return database;
        }
        // 未配置默认库时跳过系统库，避免回退选中 information_schema 等系统库后表列表为空
        try {
            for (DBDatabase item : dbClient.selectDatabases()) {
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
     * 是否为Tdengine系统库
     *
     * @param name 库名称
     * @return 是否系统库
     */
    private static boolean isSystemDatabase(String name) {
        return "information_schema".equalsIgnoreCase(name) || "performance_schema".equalsIgnoreCase(name);
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellTdengineDataDumpHandler((ShellTdengineClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellTdengineDataExportHandler((ShellTdengineClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellTdengineDataImportHandler((ShellTdengineClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellTdengineDataRunSqlFileHandler((ShellTdengineClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellTdengineDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellTdengineDataExportHandler exportHandler = (ShellTdengineDataExportHandler) handler;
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
        ShellTdengineDataImportHandler importHandler = (ShellTdengineDataImportHandler) handler;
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
        ShellTdengineDataTransportHandler transportHandler = (ShellTdengineDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellTdengineClient) sourceClient);
        transportHandler.setTargetClient((ShellTdengineClient) targetClient);
        transportHandler.setSourceDatabase(sourceScope);
        transportHandler.setTargetDatabase(targetScope);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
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
