package cn.oyzh.easyshell.pika;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.easyshell.resp.ShellRespCommandDocument;
import cn.oyzh.easyshell.resp.ShellRespCommandInfo;
import cn.oyzh.easyshell.resp.ShellRespProtocol;
import cn.oyzh.easyshell.util.resp.ShellRespCommand;
import cn.oyzh.easyshell.util.resp.ShellRespCommandUtil;
import cn.oyzh.common.util.ArrayUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pika 协议客户端入口，公共实现复用 {@link ShellJedisRespClient}。
 * <p>
 * 处理 Pika 与 Redis 的少量差异：HSET 仅支持单字段、ZMSCORE 不可用、COMMAND/ROLE/OBJECT/COPY/RENAME 等命令缺失。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellPikaClient extends ShellJedisRespClient {

    /**
     * 构造客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellPikaClient(ShellConnect shellConnect) {
        super(shellConnect, ShellRespProtocol.PIKA);
    }

    @Override
    public long hset(Integer dbIndex, String key, Map<String, String> hash) {
        if (hash == null || hash.isEmpty()) {
            return 0;
        }
        long count = 0;
        for (Map.Entry<String, String> entry : hash.entrySet()) {
            count += this.hset(dbIndex, key, entry.getKey(), entry.getValue());
        }
        return count;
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
