package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.derby.handler.ShellDerbyDataDumpHandler;
import cn.oyzh.easyshell.data.derby.handler.ShellDerbyDataImportHandler;
import cn.oyzh.easyshell.data.derby.handler.ShellDerbyDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.derby.handler.ShellDerbyDataTransportHandler;
import cn.oyzh.easyshell.data.derby.handler.ShellDerbyDataExportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbySchema;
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
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Derby数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class DerbyDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DERBY;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (DerbySchema schema : ((ShellDerbyClient) client).<DerbySchema>selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellDerbyClient dbClient = (ShellDerbyClient) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(null, dbName);
            case VIEW -> dbClient.selectViews(null, dbName);
            case FUNCTION -> dbClient.selectFunctions(new DBFunctionSelectParam(null, dbName, null));
            case PROCEDURE -> dbClient.selectProcedures(new DBProcedureSelectParam(null, dbName, null));
            case TRIGGER -> dbClient.selectTriggers(new DBTriggerSelectParam(null, dbName, null));
            case SEQUENCE -> dbClient.selectSequences(new DBSequenceSelectParam(null, dbName, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        List<DBName> list = new ArrayList<>();
        list.addAll(((ShellDerbyClient) client).selectTables(null, dbName));
        list.addAll(((ShellDerbyClient) client).selectViews(null, dbName));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String scope, String objectName) {
        DBScope dbScope = DBUtil.parseScope(scope);
        return ((ShellDerbyClient) client).selectColumns(new DBColumnSelectParam(dbScope.getDbName(), dbScope.getSchema(), objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(defaultName, (ShellDerbyClient) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellDerbyClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        // 旧实现固定返回 schema()（PUBLIC）。Derby 单库多模式下业务表常建在自定义模式（如 DEMO），
        // 从连接标签页工具栏进入导出/传输页时不指定作用域会选中空 PUBLIC，对象列表为空。
        // 现优先 PUBLIC（有对象时保持原行为），为空则回退首个含用户对象的非系统模式，再兜底 PUBLIC。
        // return ((ShellDerbyClient) client).schema();
        ShellDerbyClient dbClient = (ShellDerbyClient) client;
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
        return new ShellDerbyDataDumpHandler((ShellDerbyClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellDerbyDataExportHandler((ShellDerbyClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellDerbyDataImportHandler((ShellDerbyClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellDerbyDataRunSqlFileHandler((ShellDerbyClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellDerbyDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellDerbyDataExportHandler exportHandler = (ShellDerbyDataExportHandler) handler;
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
        ShellDerbyDataImportHandler importHandler = (ShellDerbyDataImportHandler) handler;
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
        ShellDerbyDataTransportHandler transportHandler = (ShellDerbyDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellDerbyClient) sourceClient);
        transportHandler.setTargetClient((ShellDerbyClient) targetClient);
        transportHandler.setSourceDatabase(sourceScope);
        transportHandler.setTargetDatabase(targetScope);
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
    public ShellDataImportFile createImportFile(Object client, String dbName) {
        ShellDataImportFile file = new ShellDataImportFile();
        file.setAdapter(this);
        file.setClient(client);
        file.setScope(dbName);
        return file;
    }
}
