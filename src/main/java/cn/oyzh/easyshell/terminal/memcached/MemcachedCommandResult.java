package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;

import java.util.List;
import java.util.Map;

/**
 * memcached 命令执行结果（包含文本输出与结构化数据，供查询结果页使用）
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedCommandResult {

    /**
     * 规范命令名
     */
    private String command;

    /**
     * 目标（键名等）
     */
    private String target;

    /**
     * 文本输出
     */
    private String output = "";

    /**
     * 键值查询结果
     */
    private List<ShellMemcachedValue> values;

    /**
     * 统计数据
     */
    private Map<String, String> stats;

    /**
     * 统计分类（general/settings/items/slabs/sizes 或自定义）
     */
    private String statsType;

    /**
     * 键列表
     */
    private List<ShellMemcachedKeyItem> keys;

    /**
     * 服务端版本
     */
    private String version;

    /**
     * 获取规范命令名
     *
     * @return 命令名
     */
    public String getCommand() {
        return command;
    }

    /**
     * 设置规范命令名
     *
     * @param command 命令名
     */
    public void setCommand(String command) {
        this.command = command;
    }

    /**
     * 获取目标
     *
     * @return 目标
     */
    public String getTarget() {
        return target;
    }

    /**
     * 设置目标
     *
     * @param target 目标
     */
    public void setTarget(String target) {
        this.target = target;
    }

    /**
     * 获取文本输出
     *
     * @return 文本输出
     */
    public String getOutput() {
        return output;
    }

    /**
     * 设置文本输出
     *
     * @param output 文本输出
     */
    public void setOutput(String output) {
        this.output = output == null ? "" : output;
    }

    /**
     * 获取键值查询结果
     *
     * @return 键值查询结果
     */
    public List<ShellMemcachedValue> getValues() {
        return values;
    }

    /**
     * 设置键值查询结果
     *
     * @param values 键值查询结果
     */
    public void setValues(List<ShellMemcachedValue> values) {
        this.values = values;
    }

    /**
     * 获取统计数据
     *
     * @return 统计数据
     */
    public Map<String, String> getStats() {
        return stats;
    }

    /**
     * 设置统计数据
     *
     * @param stats 统计数据
     */
    public void setStats(Map<String, String> stats) {
        this.stats = stats;
    }

    /**
     * 获取统计分类
     *
     * @return 统计分类
     */
    public String getStatsType() {
        return statsType;
    }

    /**
     * 设置统计分类
     *
     * @param statsType 统计分类
     */
    public void setStatsType(String statsType) {
        this.statsType = statsType;
    }

    /**
     * 获取键列表
     *
     * @return 键列表
     */
    public List<ShellMemcachedKeyItem> getKeys() {
        return keys;
    }

    /**
     * 设置键列表
     *
     * @param keys 键列表
     */
    public void setKeys(List<ShellMemcachedKeyItem> keys) {
        this.keys = keys;
    }

    /**
     * 获取服务端版本
     *
     * @return 服务端版本
     */
    public String getVersion() {
        return version;
    }

    /**
     * 设置服务端版本
     *
     * @param version 服务端版本
     */
    public void setVersion(String version) {
        this.version = version;
    }
}
