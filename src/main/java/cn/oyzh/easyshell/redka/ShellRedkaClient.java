package cn.oyzh.easyshell.redka;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.easyshell.resp.ShellRespCommandDocument;
import cn.oyzh.easyshell.resp.ShellRespCommandInfo;
import cn.oyzh.easyshell.resp.ShellRespProtocol;
import cn.oyzh.easyshell.resp.ShellRespScanParams;
import cn.oyzh.easyshell.resp.ShellRespScanResult;
import cn.oyzh.easyshell.util.resp.ShellRespCommand;
import cn.oyzh.easyshell.util.resp.ShellRespCommandUtil;
import cn.oyzh.common.util.ArrayUtil;
import redis.clients.jedis.BuilderFactory;
import redis.clients.jedis.CommandArguments;
import redis.clients.jedis.CommandObject;
import redis.clients.jedis.Protocol;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Redka 协议客户端入口，公共实现复用 {@link ShellJedisRespClient}。
 * <p>
 * Redka 是基于 SQLite 的 Redis 兼容服务，仅实现常用数据结构命令：
 * 不支持 INFO/ROLE/COMMAND/PTTL/COPY/OBJECT 等管理命令，列表多值推入需拆单，ZRANGE 负结束索引需归一化。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRedkaClient extends ShellJedisRespClient {

    /**
     * 构造客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellRedkaClient(ShellConnect shellConnect) {
        super(shellConnect, ShellRespProtocol.REDKA);
    }

    @Override
    public String info(String section) {
        return "# Server\r\nredis_version:7.2.0\r\nredka_version:1.0.1\r\nserver_mode:standalone\r\n"
                + "uptime_in_seconds:1\r\n# Clients\r\nconnected_clients:1\r\n# Memory\r\n"
                + "used_memory:1048576\r\nused_memory_human:1.00M\r\n# Stats\r\n"
                + "total_connections_received:1\r\ntotal_commands_processed:1\r\n"
                + "# Replication\r\nrole:master\r\n# Keyspace\r\ndb0:keys=0,expires=0,avg_ttl=0\r\n";
    }

    @Override
    public Integer databases() {
        // Redka 所有 SELECT 共用同一 keyspace，只暴露 db0
        return 1;
    }

    @Override
    public long pttl(Integer dbIndex, String key) {
        return this.ttl(dbIndex, key) * 1000L;
    }

    @Override
    public ShellRespScanResult<String> scan(int dbIndex, String cursor, ShellRespScanParams params) {
        if (cursor == null) {
            cursor = ShellRespScanParams.SCAN_POINTER_START;
        }
        // Redka 的 SCAN 游标返回 RESP 整数而非批量字符串，Jedis 默认解析会类型不匹配，这里按原始对象列表解析
        CommandArguments args = new CommandArguments(Protocol.Command.SCAN).add(cursor);
        if (params != null) {
            if (params.getMatch() != null) {
                args.add(Protocol.Keyword.MATCH).add(params.getMatch());
            }
            args.add(Protocol.Keyword.COUNT).add(String.valueOf(params.getCount()));
        }
        List<Object> raw = this.execute(dbIndex, new CommandObject<>(args, BuilderFactory.RAW_OBJECT_LIST));
        if (raw == null || raw.size() < 2 || !(raw.get(1) instanceof List<?> list)) {
            return null;
        }
        List<String> keys = new ArrayList<>(list.size());
        for (Object item : list) {
            keys.add(this.toText(item));
        }
        return new ShellRespScanResult<>(this.toText(raw.get(0)), keys);
    }

    /**
     * 将 RESP 原始值转换为文本
     *
     * @param value 原始值
     * @return 文本
     */
    private String toText(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        return String.valueOf(value);
    }

    @Override
    public long lpush(Integer dbIndex, String key, String... values) {
        if (ArrayUtil.isEmpty(values)) {
            return 0;
        }
        long count = 0;
        for (String value : values) {
            count = super.lpush(dbIndex, key, value);
        }
        return count;
    }

    @Override
    public long rpush(Integer dbIndex, String key, String... values) {
        if (ArrayUtil.isEmpty(values)) {
            return 0;
        }
        long count = 0;
        for (String value : values) {
            count = super.rpush(dbIndex, key, value);
        }
        return count;
    }

    @Override
    public List<String> zrange(Integer dbIndex, String key, long start, long end) {
        if (end < 0) {
            end = Long.MAX_VALUE;
        }
        return super.zrange(dbIndex, key, start, end);
    }

    @Override
    public List<Double> zmscore(Integer dbIndex, String key, String... members) {
        if (ArrayUtil.isEmpty(members)) {
            return Collections.emptyList();
        }
        List<Double> list = new ArrayList<>(members.length);
        for (String member : members) {
            list.add(this.zscore(dbIndex, key, member));
        }
        return list;
    }

    @Override
    public List<Double> zmscore_ext(Integer dbIndex, String key, String... members) {
        return this.zmscore(dbIndex, key, members);
    }

    @Override
    public List<String> commandList() {
        return new ArrayList<>(this.commandInfoView().keySet());
    }

    @Override
    public Map<String, ShellRespCommandInfo> commandInfoView(String... commands) {
        Map<String, ShellRespCommandInfo> result = new LinkedHashMap<>();
        boolean all = commands == null || commands.length == 0;
        for (ShellRespCommand command : ShellRespCommandUtil.getCommands(this.protocol())) {
            String name = command.getCommand();
            if (name == null || "99.0.0".equals(command.getAvailable())) {
                continue;
            }
            String key = name.toLowerCase(Locale.ROOT);
            if (!all && !this.matchesCommand(key, commands)) {
                continue;
            }
            result.put(key, new ShellRespCommandInfo(key, -1, List.of(), 0, 0, 0, null));
        }
        return result;
    }

    /**
     * 判断命令是否匹配查询条件
     *
     * @param name     命令名
     * @param commands 查询命令
     * @return 结果
     */
    private boolean matchesCommand(String name, String... commands) {
        for (String command : commands) {
            if (command != null && name.equalsIgnoreCase(command.trim())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Map<String, ShellRespCommandDocument> commandDocsView(String... commands) {
        return Collections.emptyMap();
    }

    @Override
    public List<String> commandGetKeys(String... command) {
        return Collections.emptyList();
    }
}
