package cn.oyzh.easyshell.data.valkey.handler;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.xml.XmlUtil;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.valkey.ShellValkeyKeyUtil;
import cn.oyzh.easyshell.valkey.key.ShellValkeyKey;
import cn.oyzh.easyshell.util.valkey.ShellValkeyUtil;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.store.file.FileColumns;
import cn.oyzh.store.file.FileHelper;
import cn.oyzh.store.file.FileRecord;
import cn.oyzh.store.file.FileWriteConfig;
import cn.oyzh.store.file.TypeFileWriter;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * redis数据导出处理器
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellValkeyDataExportHandler extends DataExportHandler {

    /**
     * 构造函数
     */
    public ShellValkeyDataExportHandler() {
        super(null);
    }

    /**
     * 文件格式
     */
    private String fileType;

    /**
     * 获取文件格式
     *
     * @return 文件格式
     */
    public String getFileType() {
        return fileType;
    }

    /**
     * 设置文件格式
     *
     * @param fileType 文件格式
     */
    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellValkeyClient getClient() {
        return client;
    }

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellValkeyClient client) {
        this.client = client;
    }

    /**
     * 获取数据库
     *
     * @return 数据库
     */
    public Integer getDatabase() {
        return database;
    }

    /**
     * 设置数据库
     *
     * @param database 数据库
     */
    public void setDatabase(Integer database) {
        this.database = database;
    }

    // public List<ValkeyFilter> getFilters() {
    //     return filters;
    // }
    //
    // public void setFilters(List<ValkeyFilter> filters) {
    //     this.filters = filters;
    // }

    /**
     * 获取键类型
     *
     * @return 键类型
     */
    public List<String> getKeyTypes() {
        return keyTypes;
    }

    /**
     * 设置键类型
     *
     * @param keyTypes 键类型
     */
    public void setKeyTypes(List<String> keyTypes) {
        this.keyTypes = keyTypes;
    }

    /**
     * 是否保留ttl
     *
     * @return 结果
     */
    public boolean isRetainTTL() {
        return retainTTL;
    }

    /**
     * 设置是否保留ttl
     *
     * @param retainTTL 是否保留ttl
     */
    public void setRetainTTL(boolean retainTTL) {
        this.retainTTL = retainTTL;
    }

    /**
     * 获取查询模式
     *
     * @return 查询模式
     */
    public String getPattern() {
        return pattern;
    }

    /**
     * 设置查询模式
     *
     * @param pattern 查询模式
     */
    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    /**
     * 获取批量处理大小
     *
     * @return 批量处理大小
     */
    public int getBatchSize() {
        return batchSize;
    }

    /**
     * 设置批量处理大小
     *
     * @param batchSize 批量处理大小
     */
    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    /**
     * 获取导出配置
     *
     * @return 导出配置
     */
    public FileWriteConfig getConfig() {
        return config;
    }

    /**
     * 设置导出配置
     *
     * @param config 导出配置
     */
    public void setConfig(FileWriteConfig config) {
        this.config = config;
    }

    /**
     * 客户端
     */
    private ShellValkeyClient client;

    /**
     * 数据库
     * null 全部
     * 其他 指定库
     */
    private Integer database;

    // /**
    //  * 过滤内容列表
    //  */
    // private List<ValkeyFilter> filters;

    /**
     * 键类型
     */
    private List<String> keyTypes;

    /**
     * 保留ttl
     */
    private boolean retainTTL;

    /**
     * 查询模式
     */
    private String pattern = "*";

    /**
     * 批量处理大小
     */
    private int batchSize = 10;

    /**
     * 导出配置
     */
    private FileWriteConfig config = new FileWriteConfig();

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        FileColumns columns = new FileColumns();
        columns.addColumn("key", I18nHelper.key());
        columns.addColumn("value", I18nHelper.value());
        columns.addColumn("dbIndex", I18nHelper.database());
        columns.addColumn("type", I18nHelper.type());
        columns.addColumn("ttl", I18nHelper.ttl());
        // 获取写入器
        TypeFileWriter<FileRecord> writer = FileHelper.initWriter(this.fileType, this.config, columns);
        if (writer != null) {
            // 批量记录
            List<FileRecord> batchList = new ArrayList<>(this.batchSize);
            // 批量写入函数
            Runnable writeBatch = () -> {
                try {
                    writer.writeRecords(batchList);
                    for (FileRecord record : batchList) {
                        this.message("export key[" + record.get(0) + "] success");
                    }
                    this.processedIncr(batchList.size());
                    batchList.clear();
                } catch (Exception ex) {
                    this.message("write data failed");
                    this.processedDecr();
                }
            };
            try {
                // 写入头
                writer.writeHeader();
                // 节点过滤
                BiPredicate<String, ShellValkeyKey> filter = (key, redisKey) -> {
                    if (redisKey == null) {
                        this.message("key[" + key + "] don't exist");
                        this.processedDecr();
                        return false;
                    }
                    if (ShellValkeyUtil.isExclude(this.keyTypes, redisKey)) {
                        this.message("key[" + key + "] is exclude, skip it");
                        this.processedSkip();
                        return false;
                    }
                    // if (ShellValkeyKeyUtil.isFiltered(key, this.filters)) {
                    //     this.message("key[" + key + "] is filtered, skip it");
                    //     this.processedSkip();
                    //     return false;
                    // }
                    return true;
                };
                // 获取节点成功
                Consumer<ShellValkeyKey> success = redisKey -> {
                    try {
                        this.checkInterrupt();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    String key = redisKey.getKey();
                    // 记录
                    FileRecord record = new FileRecord();
                    // 序列化键值
                    String value = ShellValkeyKeyUtil.serializeNode(redisKey);
                    // XML 格式需对字段值转义，否则含 & < > 等字符的键/值会破坏 XML 文档，
                    // 导入时 StAX 解析失败（与 Redis 导出处理器保持一致）。
                    record.put(0, this.escaped(key));
                    record.put(1, this.escaped(value));
                    record.put(2, redisKey.getDbIndex());
                    record.put(3, this.escaped(redisKey.typeName()));
                    if (redisKey.getTtl() != null) {
                        record.put(4, redisKey.getTtl());
                    }
                    // 添加到集合
                    batchList.add(record);

                    // 批量写入
                    if (batchList.size() >= this.batchSize) {
                        writeBatch.run();
                    }
                };
                // 获取节点失败
                BiConsumer<String, Exception> error = (key, ex) -> {
                    if (ex instanceof RuntimeException) {
                        ex = (Exception) ex.getCause();
                    } else {
                        JulLog.error("Exception caught", ex);
                    }
                    // 针对中断异常不处理
                    if (ex instanceof InterruptedException) {
                        return;
                    }
                    this.message("export key[" + key + "] failed");
                    this.processedDecr();
                };
                this.doExport(success, error, filter);
            } finally {
                // 写入尾
                writeBatch.run();
                writer.writeTrial();
                writer.close();
                this.message("Exported To -> " + this.config.filePath());
            }
        } else {
            JulLog.error("No available writer found for file type: {}", this.fileType);
        }
        this.message("Export Finished");
    }

    /**
     * 执行导出
     *
     * @param success 成功操作
     * @param error   异常操作
     * @param filter  过滤操作
     */
    private void doExport(Consumer<ShellValkeyKey> success, BiConsumer<String, Exception> error, BiPredicate<String, ShellValkeyKey> filter) {
        // 导出业务处理
        BiConsumer<Integer, Set<String>> export = (dbIndex, keys) -> {
            for (String key : keys) {
                try {
                    // 获取键
                    ShellValkeyKey redisKey = ShellValkeyKeyUtil.getKey(dbIndex, key, this.retainTTL, true, this.client);
                    // 执行过滤
                    if (filter.test(key, redisKey)) {
                        // 查询对象编码
                        if (redisKey.isStringKey()) {
                            redisKey.setObjectedEncoding(this.client.objectEncoding(dbIndex, key));
                        }
                        success.accept(redisKey);
                    }
                } catch (Exception ex) {
                    error.accept(key, ex);
                }
            }
        };
        // 所有库
        if (this.database == null) {
            int dbCount = this.client.databases();
            for (int i = 0; i < dbCount; i++) {
                Set<String> keys = this.client.allKeys(i, this.pattern);
                export.accept(i, keys);
            }
        } else {// 指定库
            Set<String> keys = this.client.allKeys(this.database, this.pattern);
            export.accept(this.database, keys);
        }
    }

    /**
     * 设置前缀
     *
     * @param prefix 前缀
     */
    public void prefix(String prefix) {
        if (prefix.isBlank()) {
            this.config.prefix(null);
        } else {
            this.config.prefix(prefix + " ");
        }
    }

    /**
     * 设置字符集
     *
     * @param charset 字符集
     */
    public void charset(String charset) {
        if (StringUtil.isBlank(charset)) {
            this.config.charset(StandardCharsets.UTF_8.name());
        } else {
            this.config.charset(charset);
        }
    }

    /**
     * 设置文件路径
     *
     * @param filePath 文件路径
     */
    public void filePath(String filePath) {
        this.config.filePath(filePath);
    }

    /**
     * 设置文本标识符
     *
     * @param txtIdentifier 文本标识符
     */
    public void txtIdentifier(String txtIdentifier) {
        this.config.setTxtIdentifier(txtIdentifier);
    }

    /**
     * 设置是否包含标题
     *
     * @param includeTitle 是否包含标题
     */
    public void includeTitle(boolean includeTitle) {
        this.config.includeTitle(includeTitle);
    }

    /**
     * 设置是否压缩
     *
     * @param compress 是否压缩
     */
    public void compress(boolean compress) {
        this.config.compress(compress);
    }

    /**
     * XML 格式需要对字段值转义，其它格式原样返回。
     * 先转义 &amp;，再转义 &lt; &gt;；并剔除 XML 1.0 禁止的控制字符，
     * 避免导出文件无法被 StAX 解析。与 Redis 导出处理器 escaped 一致。
     *
     * @param value 原始值
     * @return 写入文件的值
     */
    private String escaped(String value) {
        if (value == null || !"xml".equalsIgnoreCase(this.fileType)) {
            return value;
        }
        StringBuilder safe = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == 0x9 || c == 0xA || c == 0xD) {
                safe.append(c);
            } else if (c >= 0x20 && c != 0xFFFE && c != 0xFFFF) {
                // 保留合法字符，含 UTF-16 代理对（如 emoji 😀），不能按单 char 排除
                safe.append(c);
            }
            // 其余非法控制字符（XML 1.0 禁止）丢弃，避免生成无法解析的 XML
        }
        return XmlUtil.escape(safe.toString());
    }
}
