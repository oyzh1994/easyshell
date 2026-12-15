package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataDumpHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataExportHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataImportHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataTransportHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleSchema;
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
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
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
    public DBDialect getDialect() {
        return DBDialect.ORACLE;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (OracleSchema schema : ((ShellOracleClient) client).<OracleSchema>selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String schema, ShellDataObjectType type) {
        ShellOracleClient dbClient = (ShellOracleClient) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(null, schema);
            case VIEW -> dbClient.selectViews(null, schema);
            case FUNCTION -> dbClient.selectFunctions(null, schema);
            case PROCEDURE -> dbClient.selectProcedures(null, schema);
            case TRIGGER -> dbClient.selectTriggers(DBTriggerSelectParam.of(null, schema, null));
            case SEQUENCE -> {
                DBSequenceSelectParam param = new DBSequenceSelectParam(null, schema, null);
                param.setFull(true);
                yield dbClient.selectSequences(param);
            }
            case CUSTOM_TYPE -> dbClient.selectTypes(new DBTypeSelectParam(null, schema));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String schema) {
        return ((ShellOracleClient) client).selectTables(null, schema);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String schema, String objectName) {
        return ((ShellOracleClient) client).selectColumns(new DBColumnSelectParam(schema, schema, objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String schema, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(schema, defaultName, (ShellOracleClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellOracleClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        // Oracle 模式即登录用户同名 schema；此前返回 null 会让页面回退选中 ALL_USERS 排序首个系统用户（如 ANONYMOUS），
        // 导致导出页表列表为空
        ShellConnect connect = ((ShellOracleClient) client).getShellConnect();
        String user = connect == null ? null : connect.getUser();
        // 配置用户名可能是大小写敏感的引号标识符（如 "demo2"），也可能是未加引号的登录名（Oracle 折叠为大写）。
        // 直接回传原值会与 ALL_USERS.USERNAME 不一致：引号形式会被 useSchema 拒绝、查询 OWNER 也匹配不到；
        // 未大写的登录名在转储等直接使用 defaultScope 的入口同样查不到对象。统一还原为 Oracle 实际模式名。
        // return StringUtil.isBlank(user) ? null : user;
        if (StringUtil.isBlank(user)) {
            return null;
        }
        return normalizeUserSchema(user);
    }

    /**
     * 将登录用户名还原为 Oracle 实际存储的模式名。
     * <p>
     * 带双引号的标识符去引号并反转义（Oracle 原样保存），未加引号的标识符按 Oracle 规则折叠为大写。
     *
     * @param user 登录用户名
     * @return 实际模式名
     */
    static String normalizeUserSchema(String user) {
        String value = user.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            String inner = value.substring(1, value.length() - 1).replace("\"\"", "\"");
            return inner.isEmpty() ? null : inner;
        }
        return value.toUpperCase(java.util.Locale.ROOT);
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String schema) {
        return new ShellOracleDataDumpHandler((ShellOracleClient) client, schema);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String schema) {
        return new ShellOracleDataExportHandler((ShellOracleClient) client, schema);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String schema) {
        return new ShellOracleDataImportHandler((ShellOracleClient) client, schema);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String schema) {
        return new ShellOracleDataRunSqlFileHandler((ShellOracleClient) client, schema);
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
        ShellOracleDataTransportHandler transportHandler = (ShellOracleDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellOracleClient) sourceClient);
        transportHandler.setTargetClient((ShellOracleClient) targetClient);
        transportHandler.setSourceSchema(sourceScope);
        transportHandler.setTargetSchema(targetScope);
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
        // 统一导出对象本身就是通用导出对象子类，无需包装
        return (ShellDataExportTable) origin;
    }

    @Override
    public ShellDataImportFile createImportFile(Object client, String schema) {
        ShellDataImportFile file = new ShellDataImportFile();
        file.setAdapter(this);
        file.setClient(client);
        file.setScope(schema);
        return file;
    }
}
