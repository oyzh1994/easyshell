package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.jdbc.handler.ShellJdbcDataExportHandler;
import cn.oyzh.easyshell.data.jdbc.handler.ShellJdbcDataImportHandler;
import cn.oyzh.easyshell.data.jdbc.handler.ShellJdbcDataRunSqlFileHandler;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataDumpHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 通用 JDBC 兼容模式数据工作流适配器。
 * <p>
 * 通用 JDBC 与具体数据库方言无关：运行 SQL 文件、数据导出（含查询结果导出）、数据导入
 * 均按标准 JDBC 元数据与参数化绑定实现通用语义；转储、传输缺少通用对象模型，仍保持不支持。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcDataAdapter implements ShellDataAdapter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.JDBC;
    }

    @Override
    public ShellDataCapabilities capabilities() {
        return ShellDataCapabilitiesRegistry.of(this.getDialect());
    }

    @Override
    public List<String> scopes(Object client) {
        ShellJdbcClient jdbc = (ShellJdbcClient) client;
        List<String> list = new ArrayList<>();
        List<String> databases = new ArrayList<>();
        if (jdbc.supportCatalogs()) {
            try {
                for (DBDatabase database : jdbc.<DBDatabase>selectDatabases()) {
                    if (database != null && StringUtil.isNotBlank(database.getName())) {
                        databases.add(database.getName());
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (jdbc.supportSchemas()) {
            if (!databases.isEmpty()) {
                for (String database : databases) {
                    try {
                        for (DBSchema schema : jdbc.selectSchemas(database)) {
                            if (schema != null && StringUtil.isNotBlank(schema.getName())) {
                                list.add(ShellJdbcHelper.scopeName(database, schema.getName()));
                            }
                        }
                    } catch (Exception ignored) {
                        // 单个库无法连接时忽略，避免拖垮整个下拉框
                    }
                }
            } else {
                try {
                    for (DBSchema schema : jdbc.selectSchemas(null)) {
                        if (schema != null && StringUtil.isNotBlank(schema.getName())) {
                            list.add(schema.getName());
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        } else {
            list.addAll(databases);
        }
        // 兜底：驱动无库/模式层级（如单文件驱动）时补一个展示用默认项，执行时按当前连接处理
        if (list.isEmpty()) {
            String current = ShellJdbcHelper.currentScope(jdbc);
            list.add(StringUtil.isNotBlank(current) ? current : ShellJdbcHelper.displayDatabase(null));
        }
        return list;
    }

    @Override
    public List<? extends DBName> objects(Object client, String scope, ShellDataObjectType type) {
        ShellJdbcClient jdbc = (ShellJdbcClient) client;
        String[] parts = ShellJdbcHelper.scopeParts(jdbc, scope);
        if (type == ShellDataObjectType.TABLE) {
            return jdbc.selectTables(new DBTableSelectParam(parts[0], parts[1]));
        }
        if (type == ShellDataObjectType.VIEW) {
            return jdbc.selectViews(new DBViewSelectParam(parts[0], parts[1], null));
        }
        return List.of();
    }

    @Override
    public List<? extends DBName> exportObjects(Object client, String scope) {
        ShellJdbcClient jdbc = (ShellJdbcClient) client;
        String[] parts = ShellJdbcHelper.scopeParts(jdbc, scope);
        return jdbc.selectTables(new DBTableSelectParam(parts[0], parts[1]));
    }

    @Override
    public List<? extends DBColumn> columns(Object client, String scope, String objectName) {
        ShellJdbcClient jdbc = (ShellJdbcClient) client;
        String[] parts = ShellJdbcHelper.scopeParts(jdbc, scope);
        return jdbc.selectColumns(new DBColumnSelectParam(parts[0], parts[1], objectName));
    }

    @Override
    public FXComboBox<String> createObjectComboBox(Object client, String scope, String defaultName) {
        ShellJdbcClient jdbc = (ShellJdbcClient) client;
        String[] parts = ShellJdbcHelper.scopeParts(jdbc, scope);
        DBTableComboBox comboBox = new DBTableComboBox();
        comboBox.init(parts[0], parts[1], defaultName, jdbc);
        return comboBox;
    }

    @Override
    public String version(Object client) {
        return ((ShellJdbcClient) client).selectVersion();
    }

    @Override
    public String defaultScope(Object client) {
        String scope = ShellJdbcHelper.currentScope((ShellJdbcClient) client);
        return StringUtil.isNotBlank(scope) ? scope : ShellJdbcHelper.displayDatabase(null);
    }

    @Override
    public DataDumpHandler createDumpHandler(Object client, String scope) {
        throw this.unsupported("dump");
    }

    @Override
    public DataExportHandler createExportHandler(Object client, String scope) {
        return new ShellJdbcDataExportHandler((ShellJdbcClient) client, scope);
    }

    @Override
    public DataImportHandler createImportHandler(Object client, String scope) {
        return new ShellJdbcDataImportHandler((ShellJdbcClient) client, scope);
    }

    @Override
    public DataRunFileHandler createRunFileHandler(Object client, String scope) {
        return new ShellJdbcDataRunSqlFileHandler((ShellJdbcClient) client, scope);
    }

    @Override
    public DataTransportHandler createTransportHandler() {
        throw this.unsupported("transfer");
    }

    @Override
    public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
        ShellJdbcDataExportHandler exportHandler = (ShellJdbcDataExportHandler) handler;
        exportHandler.setFileType(options.getFileType());
        exportHandler.setTables(tables);
        exportHandler.dateFormat(options.getDateFormat());
        exportHandler.fieldToAttr(options.isFieldToAttr());
        exportHandler.earlyVersion(options.isEarlyVersion());
        exportHandler.fieldSeparator(options.getFieldSeparator());
        exportHandler.recordSeparator(options.getRecordSeparator());
        exportHandler.includeTitle(options.isIncludeTitle());
        exportHandler.txtIdentifier(options.getTxtIdentifier());
        exportHandler.continueWithError(options.isContinueWithError());
        exportHandler.setContinueWithErrors(options.isContinueWithError());
    }

    @Override
    public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options) {
        ShellJdbcDataImportHandler importHandler = (ShellJdbcDataImportHandler) handler;
        importHandler.setFileType(options.getFileType());
        importHandler.setFiles(files);
        importHandler.setContinueWithErrors(options.isContinueWithErrors());
        importHandler.fieldSeparator(options.getFieldSeparator());
        importHandler.recordSeparator(options.getRecordSeparator());
        importHandler.txtIdentifier(options.getTxtIdentifier());
        importHandler.dateFormat(options.getDateFormat());
        importHandler.attrToColumn(options.isAttrToColumn());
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
        throw this.unsupported("transfer");
    }

    @Override
    public ShellDataExportTable wrapExportTable(Object origin) {
        if (origin instanceof ShellDataExportTable table) {
            return table;
        }
        return new ShellDataExportTable();
    }

    @Override
    public ShellDataImportFile createImportFile(Object client, String scope) {
        ShellDataImportFile file = new ShellDataImportFile();
        file.setAdapter(this);
        file.setClient(client);
        file.setScope(scope);
        return file;
    }

    /**
     * 构造不支持异常
     *
     * @param action 操作名称
     * @return 异常
     */
    private UnsupportedOperationException unsupported(String action) {
        return new UnsupportedOperationException("Generic JDBC compatibility mode does not provide " + action + " capability");
    }
}
