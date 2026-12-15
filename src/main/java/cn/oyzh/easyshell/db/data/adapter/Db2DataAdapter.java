package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataDumpHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataExportHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataImportHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataRunSqlFileHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataTransportHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.fx.db.table.DBTableComboBox;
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
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * DB2数据工作流适配器
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class Db2DataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DB2;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        List<String> list = new ArrayList<>();
        for (Db2Schema schema : ((ShellDb2Client) client).<Db2Schema>selectSchemas()) {
            list.add(schema.getName());
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String schema, ShellDataObjectType type) {
        ShellDb2Client dbClient = (ShellDb2Client) client;
        return switch (type) {
            case TABLE -> dbClient.selectTables(null, schema);
            case VIEW -> dbClient.selectViews(null, schema);
            case FUNCTION -> dbClient.selectFunctions(null, schema);
            case PROCEDURE -> dbClient.selectProcedures(null, schema);
            case TRIGGER -> dbClient.selectTriggers(DBTriggerSelectParam.of(null, schema, null));
            case SEQUENCE -> dbClient.selectSequencesSimple(null, schema);
            case CUSTOM_TYPE -> dbClient.selectTypes(new DBTypeSelectParam(null, schema));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String schema) {
        return ((ShellDb2Client) client).selectTablesSimple(null, schema);
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String schema, String objectName) {
        return ((ShellDb2Client) client).selectColumns(new DBColumnSelectParam(schema, schema, objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String schema, String defaultName) {
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(schema, defaultName, (ShellDb2Client) client);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellDb2Client) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        // DB2 模式通常与登录用户同名；此前返回 null 会回退选中 SYSCAT 等系统模式导致导出页表列表为空
        ShellConnect connect = ((ShellDb2Client) client).getShellConnect();
        String user = connect == null ? null : connect.getUser();
        return StringUtil.isBlank(user) ? null : user;
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String schema) {
        return new ShellDb2DataDumpHandler((ShellDb2Client) client, schema);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String schema) {
        return new ShellDb2DataExportHandler((ShellDb2Client) client, schema);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String schema) {
        return new ShellDb2DataImportHandler((ShellDb2Client) client, schema);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String schema) {
        return new ShellDb2DataRunSqlFileHandler((ShellDb2Client) client, schema);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellDb2DataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellDb2DataExportHandler exportHandler = (ShellDb2DataExportHandler) handler;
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
        ShellDb2DataImportHandler importHandler = (ShellDb2DataImportHandler) handler;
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
        ShellDb2DataTransportHandler transportHandler = (ShellDb2DataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellDb2Client) sourceClient);
        transportHandler.setTargetClient((ShellDb2Client) targetClient);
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
