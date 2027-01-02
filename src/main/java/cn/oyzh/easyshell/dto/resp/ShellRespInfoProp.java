package cn.oyzh.easyshell.dto.resp;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import com.alibaba.fastjson2.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

/**
 * redis信息属性
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespInfoProp {

    /**
     * 属性列表
     */
    private Map<String, JSONObject> props;

    /**
     * 获取属性列表
     */
    public Map<String, JSONObject> getProps() {
        return props;
    }

    /**
     * 解析数据
     *
     * @param str 数据
     */
    public void parse(String str) {
        if (StringUtil.isNotBlank(str)) {
            this.props = new HashMap<>();
            Stream<String> lines = str.lines();
            AtomicReference<String> currGroup = new AtomicReference<>();
            lines.forEach(l -> {
                if (l.startsWith("#")) {
                    String group = l.replace("# ", "").toLowerCase(Locale.ROOT);
                    props.computeIfAbsent(group, k -> new JSONObject());
                    currGroup.set(group);
                } else if (l.contains(":")) {
                    int index = l.indexOf(":");
                    String propName = l.substring(0, index);
                    String propValue = l.substring(index + 1);
                    props.get(currGroup.get()).put(propName, propValue);
                }
            });
        }
    }

    /**
     * 获取属性
     *
     * @param group 分组
     * @return 属性
     */
    public JSONObject getProps(String group) {
        if (group != null && this.props != null) {
            return this.props.get(group.toLowerCase(Locale.ROOT));
        }
        return null;
    }

    /**
     * 是否存在属性
     *
     * @param group 分组
     * @return 结果
     */
    public boolean hasProps(String group) {
        if (group != null && this.props != null) {
            return this.props.containsKey(group.toLowerCase(Locale.ROOT));
        }
        return false;
    }

    /**
     * 获取单个属性
     *
     * @param group    分组
     * @param propName 属性名
     * @return 单个属性
     */
    public String getProp(String group, String propName) {
        if (propName != null) {
            JSONObject object = this.getProps(group);
            if (CollectionUtil.isNotEmpty(object)) {
                return object.getString(propName);
            }
        }
        return null;
    }

    /**
     * 获取单个int属性
     *
     * @param group    分组
     * @param propName 属性名
     * @return 单个int属性
     */
    public int getIntProp(String group, String propName) {
        if (propName != null) {
            JSONObject object = this.getProps(group);
            if (CollectionUtil.isNotEmpty(object)) {
                return object.getIntValue(propName);
            }
        }
        return -1;
    }

    /**
     * 获取单个Integer属性
     *
     * @param group    分组
     * @param propName 属性名
     * @return 单个Integer属性
     */
    public Integer getIntegerProp(String group, String propName) {
        if (propName != null) {
            JSONObject object = this.getProps(group);
            if (CollectionUtil.isNotEmpty(object)) {
                return object.getIntValue(propName);
            }
        }
        return null;
    }

    /**
     * 获取单个Long属性
     *
     * @param group    分组
     * @param propName 属性名
     * @return 单个Long属性
     */
    public long getLongProp(String group, String propName) {
        if (propName != null) {
            JSONObject object = this.getProps(group);
            if (CollectionUtil.isNotEmpty(object)) {
                Long value = object.getLong(propName);
                return value == null ? -1L : value;
            }
        }
        return -1L;
    }

    /**
     * 获取单个Double属性
     *
     * @param group    分组
     * @param propName 属性名
     * @return 单个Double属性
     */
    public Double getDoubleProp(String group, String propName) {
        if (propName != null) {
            JSONObject object = this.getProps(group);
            if (CollectionUtil.isNotEmpty(object)) {
                Double value = object.getDouble(propName);
                return value == null ? -1d : value;
            }
        }
        return -1d;
    }

    /**
     * 获取命令版本校验使用的兼容 Redis 版本号
     *
     * @return 兼容版本号
     */
    public String getRespVersion() {
        return this.getRedisVersion();
    }

    /**
     * 获取 Redis 协议兼容版本号
     *
     * @return Redis 兼容版本号
     */
    public String getRedisVersion() {
        return this.getProp("server", "redis_version");
    }

    /**
     * 获取展示给用户的实际服务版本号。
     * <p>
     * 按各 RESP 兼容协议的服务端版本字段依次回退，兼容 Redis、Valkey、Kvrocks、Garnet、Dragonfly。
     *
     * @return 实际版本号
     */
    public String getDisplayVersion() {
        String[] propNames = {"kividb_version", "pika_version", "dicedb_version", "redka_version", "valkey_version", "kvrocks_version", "garnet_version", "dragonfly_version", "version", "redis_version"};
        for (String propName : propNames) {
            String version = this.getProp("server", propName);
            if (StringUtil.isNotBlank(version)) {
                return version;
            }
        }
        return null;
    }

    /**
     * 获取首个可用的 Long 属性值
     *
     * @param group     分组
     * @param propNames 属性名列表
     * @return 属性值
     */
    private long firstLongProp(String group, String... propNames) {
        for (String propName : propNames) {
            String value = this.getProp(group, propName);
            if (StringUtil.isNotBlank(value)) {
                try {
                    return Long.parseLong(value.trim());
                } catch (Exception ignored) {
                }
            }
        }
        return -1L;
    }

    /**
     * 获取首个可用的 Double 属性值
     *
     * @param group     分组
     * @param propNames 属性名列表
     * @return 属性值
     */
    private double firstDoubleProp(String group, String... propNames) {
        for (String propName : propNames) {
            String value = this.getProp(group, propName);
            if (StringUtil.isNotBlank(value)) {
                try {
                    return Double.parseDouble(value.trim());
                } catch (Exception ignored) {
                }
            }
        }
        return -1d;
    }

    /**
     * 获取已使用内存
     *
     * @return 已使用内存
     */
    public long getUsedMemory() {
        return this.firstLongProp("memory", "used_memory", "total_main_store_size", "proc_private_memory_size", "used_memory_rss", "proc_physical_memory_size");
    }

    /**
     * 获取已使用内存，可读模式
     *
     * @return 已使用内存，可读模式
     */
    public String getUsedMemoryHuman() {
        String human = this.getProp("memory", "used_memory_human");
        if (StringUtil.isNotBlank(human)) {
            return human;
        }
        human = this.getProp("memory", "used_memory_rss_human");
        if (StringUtil.isNotBlank(human)) {
            return human;
        }
        long memory = this.getUsedMemory();
        if (memory < 0) {
            return null;
        }
        if (memory < 1024) {
            return memory + "B";
        } else if (memory < 1024 * 1024) {
            return String.format(Locale.ROOT, "%.2fK", memory / 1024.0);
        } else if (memory < 1024L * 1024 * 1024) {
            return String.format(Locale.ROOT, "%.2fM", memory / 1024.0 / 1024.0);
        }
        return String.format(Locale.ROOT, "%.2fG", memory / 1024.0 / 1024.0 / 1024.0);
    }

    /**
     * 获取已连接客户端数量
     *
     * @return 已连接客户端数量
     */
    public int getConnectedClients() {
        return this.getIntProp("clients", "connected_clients");
    }

    /**
     * 获取键命中数量
     *
     * @return 键命中数量
     */
    public long getKeyspaceHits() {
        return this.firstLongProp("stats", "keyspace_hits", "total_found");
    }

    /**
     * 获取键未命中数量
     *
     * @return 键未命中数量
     */
    public long getKeyspaceMisses() {
        return this.firstLongProp("stats", "keyspace_misses", "total_notfound");
    }

    /**
     * 获取运行时间天数
     *
     * @return 运行时间天数
     */
    public int getUptimeInDays() {
        return this.getIntProp("server", "uptime_in_days");
    }

    /**
     * 获取运行时间秒数
     *
     * @return 运行时间秒数
     */
    public long getUptimeInSeconds() {
        return this.getLongProp("server", "uptime_in_seconds");
    }

    /**
     * 获取命令处理数量
     *
     * @return 命令处理数量
     */
    public long getTotalCommandsProcessed() {
        return this.getLongProp("stats", "total_commands_processed");
    }

    /**
     * 获取总入网数据
     *
     * @return 总入网数据
     */
    public long getTotalNetInputBytes() {
        return this.getLongProp("stats", "total_net_input_bytes");
    }

    /**
     * 获取总出网数据
     *
     * @return 总出网数据
     */
    public long getTotalNetOutputBytes() {
        return this.getLongProp("stats", "total_net_output_bytes");
    }

    /**
     * 获取每秒入网数据
     *
     * @return 每秒入网数据
     */
    public Double getInstantaneousInputKbps() {
        return this.firstDoubleProp("stats", "instantaneous_input_kbps", "instantaneous_net_input_KBps");
    }

    /**
     * 获取每秒出网数据
     *
     * @return 每秒出网数据
     */
    public Double getInstantaneousOutputKbps() {
        return this.firstDoubleProp("stats", "instantaneous_output_kbps", "instantaneous_net_output_KBps");
    }

    /**
     * 获取每秒命令处理数据
     *
     * @return 每秒命令处理数据
     */
    public long getInstantaneousOpsPerSec() {
        return this.getLongProp("stats", "instantaneous_ops_per_sec");
    }

    /**
     * 获取当前副本角色
     *
     * @return 副本角色
     */
    public String getReplicationRole() {
        return this.getProp("replication", "role");
    }

    /**
     * 获取cluster开启状态
     *
     * @return cluster开启状态
     */
    public Integer getClusterEnabled() {
        return this.getIntegerProp("cluster", "cluster_enabled");
    }

    /**
     * 获取redis mode
     *
     * @return redis_mode
     */
    public String getRespMode() {
        String mode = this.getProp("server", "redis_mode");
        if (StringUtil.isBlank(mode)) {
            mode = this.getProp("server", "server_mode");
        }
        if (StringUtil.isBlank(mode)) {
            mode = this.getProp("server", "kvrocks_mode");
        }
        if (StringUtil.isBlank(mode)) {
            Integer clusterEnabled = this.getClusterEnabled();
            if (clusterEnabled != null && clusterEnabled == 1) {
                return "cluster";
            }
            if (StringUtil.isNotBlank(this.getProp("sentinel", "master0"))) {
                return "sentinel";
            }
        }
        return mode;
    }

    /**
     * 获取键数量
     *
     * @return 键数量
     */
    public Long keyCount() {
        JSONObject object = this.getProps("keyspace");
        if (object == null) {
            return null;
        }
        long count = 0;
        for (Object value : object.values()) {
            String str = (String) value;
            String[] arr = str.split(",");
            for (String s : arr) {
                if (s.startsWith("keys=")) {
                    count += Long.parseLong(s.split("=")[1]);
                }
            }
        }
        return count;
    }

    /**
     * 获取当前master名称
     *
     * @return master名称
     */
    public String masterName() {
        String master0 = this.getProp("sentinel", "master0");
        if (master0 != null) {
            String[] arr = master0.split(",");
            for (String s : arr) {
                if (StringUtil.startWithIgnoreCase(s, "name")) {
                    return s.split("=")[1];
                }
            }
        }
        return null;
    }

    /**
     * 获取分组名称
     *
     * @return 分组名称
     */
    public Set<String> groups() {
        return this.props.keySet();
    }

    /**
     * 是否为空
     *
     * @return 结果
     */
    public boolean isEmpty() {
        return CollectionUtil.isEmpty(this.props);
    }
}
