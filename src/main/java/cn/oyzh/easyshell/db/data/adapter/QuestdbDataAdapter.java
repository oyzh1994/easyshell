package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.data.questdb.handler.ShellQuestdbDataDumpHandler;
import cn.oyzh.easyshell.data.questdb.handler.ShellQuestdbDataImportHandler;
import cn.oyzh.easyshell.data.questdb.handler.ShellQuestdbDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.questdb.handler.ShellQuestdbDataTransportHandler;
import cn.oyzh.easyshell.data.questdb.handler.ShellQuestdbDataExportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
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
 * QuestDB 数据工作流适配器。
 * <p>
 * QuestDB 没有库/模式层级，作用域名称统一使用连接作用域（{@link ShellQuestdbClient#scopeName()}）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.QUESTDB;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(DBDialect.QUESTDB);
    }

    @Override
    public List<String> scopes(Object client) {
        return List.of(((ShellQuestdbClient) client).scopeName());
    }

    @Override
    public List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type) {
        ShellQuestdbClient dbClient = (ShellQuestdbClient) client;
        return switch (type) {
            case TABLE -> dbClient.<QuestdbTable>selectTables(dbClient.tableParam(null, null, null, false));
            case VIEW -> dbClient.<QuestdbView>selectViews(dbClient.viewParam(null, null, null));
            default -> List.of();
        };
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String dbName) {
        ShellQuestdbClient dbClient = (ShellQuestdbClient) client;
        List<DBName> list = new ArrayList<>();
        list.addAll(dbClient.<QuestdbTable>selectTables(dbClient.tableParam(null, null, null, false)));
        list.addAll(dbClient.<QuestdbView>selectViewsSimple(null, null));
        return list;
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String dbName, String objectName) {
        ShellQuestdbClient dbClient = (ShellQuestdbClient) client;
        DBColumnSelectParam param = new DBColumnSelectParam(null, null, objectName);
        List<? extends DBColumn> source = dbClient.selectColumns(param);
        if (source.isEmpty()) {
            // 视图字段回退到表函数 table_columns
            source = dbClient.viewColumns(param);
        }
        return source;
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        if (client instanceof ShellQuestdbClient dbClient) {
            for (QuestdbTable table : dbClient.<QuestdbTable>selectTables(
                    dbClient.tableParam(null, null, null, false))) {
                comboBox.addItem(table.getName());
            }
        }
        comboBox.selectFirstIfNull(defaultName);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellQuestdbClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        return ((ShellQuestdbClient) client).scopeName();
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String dbName) {
        return new ShellQuestdbDataDumpHandler((ShellQuestdbClient) client, dbName);
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String dbName) {
        return new ShellQuestdbDataExportHandler((ShellQuestdbClient) client, dbName);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String dbName) {
        return new ShellQuestdbDataImportHandler((ShellQuestdbClient) client, dbName);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String dbName) {
        return new ShellQuestdbDataRunSqlFileHandler((ShellQuestdbClient) client, dbName);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        return new ShellQuestdbDataTransportHandler();
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables,
                                   ShellDataExportOptions options) {
        ShellQuestdbDataExportHandler exportHandler = (ShellQuestdbDataExportHandler) handler;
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
     * @return QuestDB 导出对象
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
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files,
                                   ShellDataImportOptions options) {
        ShellQuestdbDataImportHandler importHandler = (ShellQuestdbDataImportHandler) handler;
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
        ShellQuestdbDataTransportHandler transportHandler = (ShellQuestdbDataTransportHandler) handler;
        transportHandler.setDataType(dataType);
        transportHandler.setSourceClient((ShellQuestdbClient) sourceClient);
        transportHandler.setTargetClient((ShellQuestdbClient) targetClient);
        transportHandler.setTables(objects.get(ShellDataObjectType.TABLE));
        transportHandler.setViews(objects.get(ShellDataObjectType.VIEW));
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
