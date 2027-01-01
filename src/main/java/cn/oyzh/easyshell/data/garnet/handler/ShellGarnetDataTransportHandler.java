package cn.oyzh.easyshell.data.garnet.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.garnet.ShellGarnetKeyUtil;
import cn.oyzh.easyshell.garnet.key.ShellGarnetKey;
import cn.oyzh.easyshell.util.garnet.ShellGarnetUtil;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;

import java.util.List;
import java.util.Set;

/**
 * redis数据传输处理器
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetDataTransportHandler extends DataTransportHandler {

    /**
     * 构造函数
     */
    public ShellGarnetDataTransportHandler() {
        super(null);
    }

    /**
     * 获取来源客户端
     *
     * @return 来源客户端
     */
    public ShellGarnetClient getSourceClient() {
        return sourceClient;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellGarnetClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 获取目标客户端
     *
     * @return 目标客户端
     */
    public ShellGarnetClient getTargetClient() {
        return targetClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellGarnetClient targetClient) {
        this.targetClient = targetClient;
    }

    /**
     * 获取存在时处理策略
     *
     * @return 存在时处理策略
     */
    public String getExistsPolicy() {
        return existsPolicy;
    }

    /**
     * 设置存在时处理策略
     *
     * @param existsPolicy 存在时处理策略
     */
    public void setExistsPolicy(String existsPolicy) {
        this.existsPolicy = existsPolicy;
    }

    /**
     * 获取来源数据库索引
     *
     * @return 来源数据库索引
     */
    public int getSourceDatabase() {
        return sourceDatabase;
    }

    /**
     * 设置来源数据库索引
     *
     * @param sourceDatabase 来源数据库索引
     */
    public void setSourceDatabase(int sourceDatabase) {
        this.sourceDatabase = sourceDatabase;
    }

    /**
     * 获取目标数据库索引
     *
     * @return 目标数据库索引
     */
    public int getTargetDatabase() {
        return targetDatabase;
    }

    /**
     * 设置目标数据库索引
     *
     * @param targetDatabase 目标数据库索引
     */
    public void setTargetDatabase(int targetDatabase) {
        this.targetDatabase = targetDatabase;
    }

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
     * 来源客户端
     */
    protected ShellGarnetClient sourceClient;

    /**
     * 目标客户端
     */
    protected ShellGarnetClient targetClient;

    /**
     * 节点存在时处理策略
     * 0 跳过
     * 1 更新
     */
    private String existsPolicy;

    /**
     * 来源数据库
     */
    private int sourceDatabase;

    /**
     * 目标数据库
     */
    private int targetDatabase;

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

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        Set<String> allKeys = this.sourceClient.allKeys(this.sourceDatabase, this.pattern);
        this.doTransport(this.sourceDatabase, this.targetDatabase, allKeys);
        this.message("Transport Finished");
    }

    /**
     * 执行传输
     *
     * @param fromDBIndex   来源数据库索引
     * @param targetDBIndex 目标数据库索引
     * @param keys          键列表
     * @throws InterruptedException 中断异常
     */
    private void doTransport(int fromDBIndex, int targetDBIndex, Set<String> keys) throws InterruptedException {
        for (String key : keys) {
            // 检查操作
            this.checkInterrupt();
            // // 被过滤
            // if (ShellGarnetKeyUtil.isFiltered(key, this.filters)) {
            //     this.message("key[ " + key + "] is filtered, skip it");
            //     this.processedSkip();
            //     continue;
            // }
            // 获取键
            ShellGarnetKey garnetKey = ShellGarnetKeyUtil.getKey(fromDBIndex, key, this.retainTTL, true, this.sourceClient);
            // 获取键失败
            if (garnetKey == null) {
                this.message("key[ " + key + "] does not exist");
                this.processedSkip();
                continue;
            }
            // 键被排除
            if (ShellGarnetUtil.isExclude(this.keyTypes, garnetKey)) {
                this.message("key[ " + key + "] is exclude, skip it");
                this.processedSkip();
                continue;
            }
            // 键不存在，创建
            if (!this.targetClient.exists(targetDBIndex, key)) {
                this.createKey(garnetKey, targetDBIndex);
                this.processedIncr();
                this.message("key[ " + key + "] is not exists, create it");
                continue;
            }
            // 键存在，跳过
            if (StringUtil.equals(this.existsPolicy, "0")) {
                this.processedSkip();
                this.message("key[ " + key + "] is exists, skip it");
                continue;
            }
            // 键存在，更新
            this.targetClient.del(targetDBIndex, key);
            this.createKey(garnetKey, targetDBIndex);
            this.processedIncr();
            this.message("key[ " + key + "] is exists, update it");
        }
    }

    /**
     * 创建键
     *
     * @param garnetKey      redis键
     * @param targetDBIndex 目标数据库索引
     */
    private void createKey(ShellGarnetKey garnetKey, int targetDBIndex) {
        if (garnetKey != null) {
            ShellGarnetKeyUtil.createKey(garnetKey, targetDBIndex, this.targetClient);
            String key = garnetKey.getKey();
            Long ttl = garnetKey.getTtl();
            if (ttl != null && this.retainTTL) {
                if (ttl == -1) {
                    this.targetClient.persist(targetDBIndex, key);
                } else if (ttl > 0) {
                    this.targetClient.expire(targetDBIndex, key, ttl, null);
                }
            }
        }
    }
}
