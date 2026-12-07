package cn.oyzh.easyshell.db.data;

import cn.oyzh.fx.db.DBDialect;

import java.util.List;

/**
 * 数据工作流能力描述
 * <p>
 * 只描述“页面需要知道的差异”，不包含任何数据库业务逻辑。业务逻辑由
 * {@link cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter} 的 Provider 实现承载。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellDataCapabilities {

    /**
     * 方言
     */
    private final DBDialect dialect;

    /**
     * 对象名称的 i18n key，关系型库为 tableName，MongoDB 为 collectionName
     */
    private final String objectLabelKey;

    /**
     * 导出支持的格式，第一个为默认选中项
     */
    private final List<String> exportFormats;

    /**
     * 导入支持的格式，第一个为默认选中项
     */
    private final List<String> importFormats;

    /**
     * 传输支持的对象类型，顺序决定页签顺序
     */
    private final List<ShellDataObjectType> transportObjects;

    /**
     * 转储文件后缀，sql 或 js
     */
    private final String dumpExtension;

    /**
     * 运行文件后缀，sql 或 js
     */
    private final String runFileExtension;

    /**
     * 单库模式，H2、SQLite 这类文件数据库
     */
    private final boolean fileDatabase;

    /**
     * 构造ShellDataCapabilities实例
     *
     * @param dialect 参数
     * @param objectLabelKey 对象Label键
     * @param exportFormats exportFormats
     * @param importFormats importFormats
     * @param transportObjects transportObjects
     * @param dumpExtension dumpExtension
     * @param runFileExtension run文件Extension
     * @param fileDatabase 文件数据库
     */
    public ShellDataCapabilities(DBDialect dialect,
                                 String objectLabelKey,
                                 List<String> exportFormats,
                                 List<String> importFormats,
                                 List<ShellDataObjectType> transportObjects,
                                 String dumpExtension,
                                 String runFileExtension,
                                 boolean fileDatabase) {
        this.dialect = dialect;
        this.objectLabelKey = objectLabelKey;
        this.exportFormats = List.copyOf(exportFormats);
        this.importFormats = List.copyOf(importFormats);
        this.transportObjects = List.copyOf(transportObjects);
        this.dumpExtension = dumpExtension;
        this.runFileExtension = runFileExtension;
        this.fileDatabase = fileDatabase;
    }

    /**
     * 获取方言
     *
     * @return 方言
     */
    public DBDialect getDialect() {
        return dialect;
    }

    /**
     * 获取对象名称i18n key
     *
     * @return i18n key
     */
    public String objectLabelKey() {
        return objectLabelKey;
    }

    /**
     * 获取导出格式
     *
     * @return 格式列表
     */
    public List<String> exportFormats() {
        return exportFormats;
    }

    /**
     * 获取导入格式
     *
     * @return 格式列表
     */
    public List<String> importFormats() {
        return importFormats;
    }

    /**
     * 获取传输对象类型
     *
     * @return 对象类型列表
     */
    public List<ShellDataObjectType> transportObjects() {
        return transportObjects;
    }

    /**
     * 是否支持此传输对象类型
     *
     * @param type 对象类型
     * @return 结果
     */
    public boolean supportTransportObject(ShellDataObjectType type) {
        return this.transportObjects.contains(type);
    }

    /**
     * 获取默认导出格式
     *
     * @return 格式
     */
    public String defaultExportFormat() {
        return this.exportFormats.get(0);
    }

    /**
     * 获取默认导入格式
     *
     * @return 格式
     */
    public String defaultImportFormat() {
        return this.importFormats.get(0);
    }

    /**
     * 获取转储文件后缀
     *
     * @return 后缀
     */
    public String dumpExtension() {
        return dumpExtension;
    }

    /**
     * 获取运行文件后缀
     *
     * @return 后缀
     */
    public String runFileExtension() {
        return runFileExtension;
    }

    /**
     * 是否文件数据库
     *
     * @return 结果
     */
    public boolean fileDatabase() {
        return fileDatabase;
    }

    /**
     * 是否支持此导出格式
     *
     * @param format 格式
     * @return 结果
     */
    public boolean supportExportFormat(String format) {
        return this.exportFormats.contains(format);
    }

    /**
     * 是否支持此导入格式
     *
     * @param format 格式
     * @return 结果
     */
    public boolean supportImportFormat(String format) {
        return this.importFormats.contains(format);
    }
}
