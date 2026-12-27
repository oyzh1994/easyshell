package cn.oyzh.easyshell.data.valkey.handler;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.valkey.ShellValkeyKeyType;
import cn.oyzh.easyshell.valkey.ShellValkeyKeyUtil;
import cn.oyzh.easyshell.valkey.key.ShellValkeyHashValue;
import cn.oyzh.easyshell.valkey.key.ShellValkeyKey;
import cn.oyzh.easyshell.valkey.key.ShellValkeyListValue;
import cn.oyzh.easyshell.valkey.key.ShellValkeySetValue;
import cn.oyzh.easyshell.valkey.key.ShellValkeyStreamValue;
import cn.oyzh.easyshell.valkey.key.ShellValkeyZSetValue;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.store.file.FileColumns;
import cn.oyzh.store.file.FileHelper;
import cn.oyzh.store.file.FileReadConfig;
import cn.oyzh.store.file.FileRecord;
import cn.oyzh.store.file.TypeFileReader;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * redis数据导入处理器
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellValkeyDataImportHandler extends DataImportHandler {

    /**
     * 构造函数
     */
    public ShellValkeyDataImportHandler() {
        super(null);
    }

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
     * 是否忽略已存在
     *
     * @return 结果
     */
    public boolean isIgnoreExist() {
        return ignoreExist;
    }

    /**
     * 设置是否忽略已存在
     *
     * @param ignoreExist 是否忽略已存在
     */
    public void setIgnoreExist(boolean ignoreExist) {
        this.ignoreExist = ignoreExist;
    }

    /**
     * 获取导入配置
     *
     * @return 导入配置
     */
    public FileReadConfig getConfig() {
        return config;
    }

    /**
     * 设置导入配置
     *
     * @param config 导入配置
     */
    public void setConfig(FileReadConfig config) {
        this.config = config;
    }

    /**
     * 文件格式
     */
    private String fileType;

    /**
     * 数据库索引
     */
    private Integer dbIndex;

    /**
     * 客户端
     */
    private ShellValkeyClient client;

    /**
     * 保留ttl
     */
    private boolean retainTTL;

    /**
     * 批量处理大小
     */
    private int batchSize = 50;

    /**
     * 存在时忽略
     */
    private boolean ignoreExist;

    /**
     * 导出配置
     */
    private FileReadConfig config = new FileReadConfig();

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Import Starting");
        FileColumns columns = new FileColumns();
        columns.addColumn("key", 0);
        columns.addColumn("value", 1);
        columns.addColumn("dbIndex", 2);
        columns.addColumn("type", 3);
        columns.addColumn("ttl", 4);
        // 获取写入器
        TypeFileReader<FileRecord> reader = FileHelper.initReader(this.fileType, this.config, columns);
        if (reader != null) {
            try {
                while (true) {
                    this.checkInterrupt();
                    List<FileRecord> records = reader.readRecords(this.batchSize);
                    if (CollectionUtil.isEmpty(records)) {
                        break;
                    }
                    for (FileRecord record : records) {
                        String key = "";
                        try {
                            key = (String) record.get(0);
                            if (StringUtil.isBlank(key)) {
                                this.message("key:" + key + " is invalid");
                                this.processedSkip();
                                continue;
                            }
                            Integer dbIndex;
                            if (this.dbIndex == null) {
                                dbIndex = (Integer) record.getValue(2, Integer.class);
                            } else {
                                dbIndex = this.dbIndex;
                            }
                            if (dbIndex == null) {
                                this.message("dbIndex of key: " + key + " is invalid");
                                this.processedSkip();
                                continue;
                            }
                            // 获取数据
                            String value = (String) record.get(1);
                            String type = (String) record.get(3);
                            Number ttl = (Number) record.getValue(4, Long.class);
                            ShellValkeyKeyType keyType = ShellValkeyKeyType.valueOfType(type);
                            // 创建键
                            if (!this.client.exists(dbIndex, key)) {
                                this.createKey(key, dbIndex, keyType, value, ttl != null ? ttl.longValue() : null);
                                this.processedIncr();
                                this.message("key[ " + key + "] is not exists, create it");
                                continue;
                            }
                            // 跳过
                            if (this.ignoreExist) {
                                this.processedSkip();
                                this.message("key[ " + key + "] is exists, skip it");
                                continue;
                            }
                            // 更新
                            this.client.rename(dbIndex, key, key + "_backup");
                            this.createKey(key, dbIndex, keyType, value, ttl != null ? ttl.longValue() : null);
                            this.client.del(dbIndex, key + "_backup");
                            this.processedIncr();
                            this.message("key[ " + key + "] is exists, update it");
                        } catch (Exception ex) {
                            JulLog.error("Exception caught", ex);
                            this.processedDecr();
                            this.message("create key[" + key + "] failed");
                        }
                    }
                }
            } finally {
                reader.close();
                this.message("Imported From -> " + this.config.filePath());
            }
        } else {
            JulLog.error("No available reader found for file type: {}", this.fileType);
        }
        this.message("Import Finished");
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
     * 设置数据起始行
     *
     * @param dataRowStarts 数据起始行
     */
    public void dataRowStarts(Integer dataRowStarts) {
        this.config.dataRowStarts(dataRowStarts);
    }

    /**
     * 创建键
     *
     * @param key     键
     * @param dbIndex db索引
     * @param type    类型
     * @param value   值
     * @param ttl     到期时间
     */
    private void createKey(String key, int dbIndex, ShellValkeyKeyType type, String value, Long ttl) {
        ShellValkeyKey redisKey = ShellValkeyKeyUtil.deserializeNode(type, value);
        if (redisKey == null) {
            JulLog.warn("redisKey is null");
            return;
        }
        if (redisKey.isStringKey()) {
            Object val = redisKey.asStringValue().getValue();
            if (val instanceof String s) {
                this.client.set(dbIndex, key, s);
            } else if (val instanceof byte[] bytes) {
                this.client.set(dbIndex, key.getBytes(), bytes);
            }
        } else if (redisKey.isJsonKey()) {
            this.client.jsonSet(dbIndex, key, redisKey.asJsonValue().getValue());
        } else if (redisKey.isListKey()) {
            List<ShellValkeyListValue.ValkeyListRow> rows = redisKey.asListValue().getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> strings = rows.parallelStream().map(ShellValkeyListValue.ValkeyListRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(strings, String.class);
            }
            this.client.lpush(dbIndex, key, arr);
        } else if (redisKey.isSetKey()) {
            List<ShellValkeySetValue.ValkeySetRow> rows = redisKey.asSetValue().getValue();
            String[] arr;
            if (CollectionUtil.isEmpty(rows)) {
                arr = new String[]{""};
            } else {
                List<String> strings = rows.parallelStream().map(ShellValkeySetValue.ValkeySetRow::getValue).collect(Collectors.toList());
                arr = ArrayUtil.toArray(strings, String.class);
            }
            this.client.sadd(dbIndex, key, arr);
        } else if (redisKey.isZSetKey()) {
            List<ShellValkeyZSetValue.ValkeyZSetRow> rows = redisKey.asZSetValue().getValue();
            Map<String, Double> scoreMembers;
            if (CollectionUtil.isEmpty(rows)) {
                scoreMembers = new HashMap<>();
            } else {
                scoreMembers = new HashMap<>();
                for (ShellValkeyZSetValue.ValkeyZSetRow row : rows) {
                    scoreMembers.put(row.getValue(), row.getScore());
                }
            }
            this.client.zadd(dbIndex, key, scoreMembers);
        } else if (redisKey.isHashKey()) {
            List<ShellValkeyHashValue.ValkeyHashRow> rows = redisKey.asHashValue().getValue();
            Map<String, String> hash;
            if (CollectionUtil.isEmpty(rows)) {
                hash = new HashMap<>();
            } else {
                hash = new HashMap<>();
                for (ShellValkeyHashValue.ValkeyHashRow row : rows) {
                    hash.put(row.getField(), row.getValue());
                }
            }
            this.client.hmset(dbIndex, key, hash);
        } else if (redisKey.isStreamKey()) {
            List<ShellValkeyStreamValue.ValkeyStreamRow> rows = redisKey.asStreamValue().getValue();
            if (CollectionUtil.isNotEmpty(rows)) {
                for (ShellValkeyStreamValue.ValkeyStreamRow row : rows) {
                    this.client.xadd(dbIndex, key, row.getStreamId(), row.getFields());
                }
            }
        } else {
            JulLog.warn("redisKey:{} is not support", redisKey);
        }
        // 处理ttl
        if (ttl != null && this.retainTTL) {
            // 持久化
            if (ttl == -1) {
                this.client.persist(dbIndex, key);
            } else {// 设置ttl
                this.client.expire(dbIndex, key, ttl, null);
            }
        }
    }

    /**
     * 设置数据库索引
     *
     * @param dbIndex 数据库索引
     */
    public void dbIndex(Integer dbIndex) {
        this.dbIndex = dbIndex;
    }
}
