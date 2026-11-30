package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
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
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;
import java.util.Map;

/**
 * 数据工作流 Provider 适配器
 * <p>
 * 每个数据库一个实现，负责把公共页面收集的参数翻译成本数据库的处理器调用，
 * 并提供元数据查询、库下拉框、对象下拉框等差异能力。
 * <p>
 * 公共页面不出现数据库名称判断，也不使用反射。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public interface ShellDataAdapter {

    /**
     * 获取方言
     *
     * @return 方言
     */
    DBDialect dialect();

    /**
     * 获取能力
     *
     * @return 能力
     */
    ShellDataCapabilities capabilities();

    // ===== 元数据 =====

    /**
     * 查询数据库/模式名称列表
     *
     * @param client 客户端
     * @return 名称列表
     */
    List<String> databases(Object client);

    /**
     * 查询指定类型的对象
     *
     * @param client 客户端
     * @param dbName 数据库/模式名称
     * @param type   对象类型
     * @return 对象列表
     */
    List<? extends DBName> objects(Object client, String dbName, ShellDataObjectType type);

    /**
     * 查询导出页可选的对象，关系型库通常为表，H2/SQLite 为表加视图
     *
     * @param client 客户端
     * @param dbName 数据库/模式名称
     * @return 对象列表
     */
    List<? extends DBName> exportObjects(Object client, String dbName);

    /**
     * 查询对象字段
     *
     * @param client     客户端
     * @param dbName     数据库/模式名称
     * @param objectName 对象名称
     * @return 字段列表
     */
    List<? extends DBColumn> columns(Object client, String dbName, String objectName);

    /**
     * 创建对象下拉框
     *
     * @param client      客户端
     * @param dbName      数据库/模式名称
     * @param defaultName 默认选中名称
     * @return 下拉框
     */
    FXComboBox<String> createObjectComboBox(Object client, String dbName, String defaultName);

    /**
     * 查询服务版本
     *
     * @param client 客户端
     * @return 版本
     */
    String version(Object client);

    /**
     * 获取默认数据库
     *
     * @param client 客户端
     * @return 默认数据库
     */
    String defaultDatabase(Object client);

    // ===== 处理器 =====

    /**
     * 创建转储处理器
     *
     * @param client 客户端
     * @param dbName 数据库/模式名称
     * @return 处理器
     */
    DataDumpHandler createDumpHandler(Object client, String dbName);

    /**
     * 创建导出处理器
     *
     * @param client 客户端
     * @param dbName 数据库/模式名称
     * @return 处理器
     */
    DataExportHandler createExportHandler(Object client, String dbName);

    /**
     * 创建导入处理器
     *
     * @param client 客户端
     * @param dbName 数据库/模式名称
     * @return 处理器
     */
    DataImportHandler createImportHandler(Object client, String dbName);

    /**
     * 创建运行文件处理器
     *
     * @param client 客户端
     * @param dbName 数据库/模式名称
     * @return 处理器
     */
    DataRunFileHandler createRunFileHandler(Object client, String dbName);

    /**
     * 创建传输处理器
     *
     * @return 处理器
     */
    DataTransportHandler createTransportHandler();

    /**
     * 回填导出参数
     *
     * @param handler 处理器
     * @param tables  导出对象
     * @param options 导出参数
     */
    void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options);

    /**
     * 回填导入参数
     *
     * @param handler 处理器
     * @param files   导入文件
     * @param options 导入参数
     */
    void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options);

    /**
     * 回填传输参数
     *
     * @param handler        处理器
     * @param sourceClient   来源客户端
     * @param targetClient   目标客户端
     * @param sourceDatabase 来源库
     * @param targetDatabase 目标库
     * @param dataType       数据类型
     * @param objects        对象列表
     */
    void applyTransportHandler(DataTransportHandler handler,
                               Object sourceClient,
                               Object targetClient,
                               String sourceDatabase,
                               String targetDatabase,
                               int dataType,
                               Map<ShellDataObjectType, List<DBDataTransportObject>> objects);

    /**
     * 包装查询导出的旧Provider导出对象
     *
     * @param origin 旧Provider导出对象
     * @return 通用导出对象
     */
    ShellDataExportTable wrapExportTable(Object origin);

    /**
     * 创建导入文件对象
     *
     * @param client 客户端
     * @param dbName 数据库/模式名称
     * @return 导入文件对象
     */
    ShellDataImportFile createImportFile(Object client, String dbName);
}
