package cn.oyzh.easyshell.terminal.etcdv3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * etcdv3 命令执行器，供查询标签页与终端共用
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3CommandExecutor {

    /**
     * 执行命令
     *
     * @param client etcdv3客户端
     * @param args   命令参数
     * @return 命令输出
     * @throws Exception 执行失败
     */
    public String execute(ShellEtcdV3Client client, List<String> args) throws Exception {
        return this.executeResult(client, args).getOutput();
    }

    /**
     * 执行命令并返回结构化结果
     *
     * @param client etcdv3客户端
     * @param args   命令参数
     * @return 命令结果
     * @throws Exception 执行失败
     */
    public EtcdV3CommandResult executeResult(ShellEtcdV3Client client, List<String> args) throws Exception {
        if (client == null) {
            throw new IllegalStateException("etcdv3 client is not connected");
        }
        if (CollectionUtil.isEmpty(args)) {
            throw new IllegalArgumentException("No command entered");
        }
        String command = EtcdV3CommandRegistry.canonical(args.get(0));
        List<String> rest = args.subList(1, args.size());
        EtcdV3CommandResult result = new EtcdV3CommandResult();
        result.setCommand(command);
        switch (command) {
            case "get" -> this.get(client, rest, result);
            case "put" -> this.put(client, rest, result);
            case "del" -> this.delete(client, rest, result);
            case "ls" -> this.list(client, rest, result);
            case "status" -> this.status(client, rest, result);
            case "member" -> this.member(client, rest, result);
            case "version" -> this.version(client, result);
            case "lease" -> this.lease(client, rest, result);
            case "alarm" -> this.alarm(client, rest, result);
            case "help" -> result.setOutput(this.help(rest));
            case "clear" -> result.setOutput("");
            default -> throw new IllegalArgumentException("Unknown command: " + args.get(0));
        }
        return result;
    }

    /**
     * 查询键值
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void get(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        String key = null;
        boolean prefix = false;
        boolean keysOnly = false;
        int limit = 0;
        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            if ("--prefix".equalsIgnoreCase(arg) || "-p".equalsIgnoreCase(arg)) {
                prefix = true;
            } else if ("--keys-only".equalsIgnoreCase(arg) || "-k".equalsIgnoreCase(arg)) {
                keysOnly = true;
            } else if ("--limit".equalsIgnoreCase(arg)) {
                if (++i >= args.size()) {
                    throw new IllegalArgumentException("Missing value for --limit");
                }
                limit = this.parsePositiveInt(args.get(i), "--limit");
            } else if (arg.toLowerCase(Locale.ROOT).startsWith("--limit=")) {
                limit = this.parsePositiveInt(arg.substring("--limit=".length()), "--limit");
            } else if (arg.startsWith("-")) {
                throw new IllegalArgumentException("Unknown option: " + arg);
            } else if (key == null) {
                key = arg;
            } else {
                throw new IllegalArgumentException("Unexpected argument: " + arg);
            }
        }
        if (StringUtil.isEmpty(key)) {
            throw new IllegalArgumentException("Usage: " + this.usage("get"));
        }
        result.setTarget(key);
        result.setKeysOnly(keysOnly);
        if (prefix) {
            if (keysOnly) {
                List<ShellEtcdV3KV> kvs = client.keys(key);
                List<ShellEtcdV3KV> limited = this.limitKvs(kvs, limit);
                result.setKvs(limited);
                result.setValuesLoaded(false);
                result.setOutput(this.formatKeys(kvs, limit));
            } else {
                List<ShellEtcdV3KV> kvs = client.entries(key, limit);
                result.setKvs(kvs);
                result.setValuesLoaded(true);
                result.setOutput(this.formatKvs(kvs, limit));
            }
            return;
        }
        ShellEtcdV3KV kv = client.get(key);
        result.setKv(kv);
        if (kv == null) {
            result.setOutput("Key not found: " + key);
            return;
        }
        if (kv.hasLease()) {
            try {
                ShellEtcdV3Lease lease = client.timeToLive(kv.getLease(), false);
                if (lease != null) {
                    result.setLeaseTtl(lease.getTtl());
                }
            } catch (Exception ex) {
                JulLog.warn("etcdv3 query load lease ttl error", ex);
            }
        }
        if (keysOnly) {
            result.setValuesLoaded(false);
            result.setOutput(kv.keyText());
            return;
        }
        result.setValuesLoaded(true);
        result.setOutput(this.formatSingleKv(kv));
    }

    /**
     * 写入键值
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void put(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        List<String> positionals = new ArrayList<>();
        long ttl = 0;
        String leaseId = null;
        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            if ("--ttl".equalsIgnoreCase(arg) || "-t".equalsIgnoreCase(arg)) {
                if (++i >= args.size()) {
                    throw new IllegalArgumentException("Missing value for --ttl");
                }
                ttl = this.parseLong(args.get(i), "--ttl");
                if (ttl < 0) {
                    throw new IllegalArgumentException("--ttl must be a non-negative integer");
                }
            } else if (arg.toLowerCase(Locale.ROOT).startsWith("--ttl=")) {
                ttl = this.parseLong(arg.substring("--ttl=".length()), "--ttl");
                if (ttl < 0) {
                    throw new IllegalArgumentException("--ttl must be a non-negative integer");
                }
            } else if ("--lease".equalsIgnoreCase(arg)) {
                if (++i >= args.size()) {
                    throw new IllegalArgumentException("Missing value for --lease");
                }
                leaseId = args.get(i);
            } else if (arg.toLowerCase(Locale.ROOT).startsWith("--lease=")) {
                leaseId = arg.substring("--lease=".length());
            } else if (arg.startsWith("--")) {
                throw new IllegalArgumentException("Unknown option: " + arg);
            } else {
                positionals.add(arg);
            }
        }
        if (positionals.size() < 2) {
            throw new IllegalArgumentException("Usage: " + this.usage("put"));
        }
        String key = positionals.get(0);
        String value = positionals.get(1);
        if (StringUtil.isBlank(leaseId) && ttl > 0) {
            ShellEtcdV3Lease lease = client.grantLease(ttl);
            leaseId = lease.getId();
        }
        client.put(key, ShellEtcdV3Util.bytes(value), leaseId);
        result.setTarget(key);
        result.setOutput("OK");
    }

    /**
     * 删除键或前缀
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void delete(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        String key = null;
        boolean prefix = false;
        for (String arg : args) {
            if ("--prefix".equalsIgnoreCase(arg) || "-p".equalsIgnoreCase(arg)) {
                prefix = true;
            } else if (arg.startsWith("-")) {
                throw new IllegalArgumentException("Unknown option: " + arg);
            } else if (key == null) {
                key = arg;
            } else {
                throw new IllegalArgumentException("Unexpected argument: " + arg);
            }
        }
        if (StringUtil.isEmpty(key)) {
            throw new IllegalArgumentException("Usage: " + this.usage("del"));
        }
        long deleted = prefix ? client.deletePrefix(key) : client.delete(key);
        result.setTarget(key);
        result.setOutput("Deleted keys: " + deleted);
    }

    /**
     * 列出前缀下的键
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void list(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        if (args.size() > 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("ls"));
        }
        String prefix = args.isEmpty() ? "" : args.get(0);
        List<ShellEtcdV3KV> kvs = client.keys(prefix);
        result.setTarget(prefix);
        result.setKeysOnly(true);
        result.setValuesLoaded(false);
        result.setKvs(kvs);
        if (kvs.isEmpty()) {
            result.setOutput("No keys found");
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (ShellEtcdV3KV kv : kvs) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(kv.keyText());
        }
        result.setOutput(builder.toString());
    }

    /**
     * 查询端点状态
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void status(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        if (!args.isEmpty()) {
            throw new IllegalArgumentException("Usage: " + this.usage("status"));
        }
        ShellEtcdV3Status status = client.status();
        result.setStatus(status);
        result.setTarget(client.endpoint());
        StringBuilder builder = new StringBuilder();
        builder.append("endpoint: ").append(StringUtil.blankToDefault(client.endpoint(), "")).append('\n');
        builder.append("version: ").append(status.getVersion()).append('\n');
        builder.append("dbSize: ").append(status.getDbSize()).append('\n');
        builder.append("dbSizeInUse: ").append(status.getDbSizeInUse()).append('\n');
        builder.append("leader: ").append(status.getLeader()).append('\n');
        builder.append("raftIndex: ").append(status.getRaftIndex()).append('\n');
        builder.append("raftTerm: ").append(status.getRaftTerm()).append('\n');
        builder.append("raftAppliedIndex: ").append(status.getRaftAppliedIndex()).append('\n');
        builder.append("isLearner: ").append(status.isLearner());
        result.setOutput(builder.toString());
    }

    /**
     * 查询成员列表
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void member(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        if (!args.isEmpty() && !"list".equalsIgnoreCase(args.get(0))) {
            throw new IllegalArgumentException("Usage: " + this.usage("member"));
        }
        if (args.size() > 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("member"));
        }
        List<ShellEtcdV3Member> members = client.members();
        result.setMembers(members);
        if (members.isEmpty()) {
            result.setOutput("No members found");
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (ShellEtcdV3Member member : members) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append("id=").append(member.getId())
                    .append(" name=").append(StringUtil.blankToDefault(member.getName(), ""))
                    .append(" peerURLs=").append(String.join(",", member.getPeerURLs()))
                    .append(" clientURLs=").append(String.join(",", member.getClientURLs()))
                    .append(" learner=").append(member.isLearner());
        }
        result.setOutput(builder.toString());
    }

    /**
     * 查询版本
     *
     * @param client etcdv3客户端
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void version(ShellEtcdV3Client client, EtcdV3CommandResult result) throws Exception {
        ShellEtcdV3Version version = client.version();
        result.setVersion(version);
        result.setOutput("server: " + version.getServerVersion() + "\ncluster: " + version.getClusterVersion());
    }

    /**
     * 租约操作
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void lease(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        if (args.isEmpty()) {
            throw new IllegalArgumentException("Usage: " + this.usage("lease"));
        }
        String action = args.get(0).toLowerCase(Locale.ROOT);
        if ("grant".equals(action)) {
            if (args.size() != 2) {
                throw new IllegalArgumentException("Usage: lease grant <ttl>");
            }
            long ttl = this.parseLong(args.get(1), "ttl");
            if (ttl <= 0) {
                throw new IllegalArgumentException("ttl must be a positive integer");
            }
            ShellEtcdV3Lease lease = client.grantLease(ttl);
            result.setLease(lease);
            result.setTarget(lease.getId());
            result.setOutput("lease " + lease.getId() + " granted with TTL(" + ttl + "s)");
            return;
        }
        if ("revoke".equals(action)) {
            if (args.size() != 2) {
                throw new IllegalArgumentException("Usage: lease revoke <id>");
            }
            client.revokeLease(args.get(1));
            result.setTarget(args.get(1));
            result.setOutput("lease " + args.get(1) + " revoked");
            return;
        }
        if ("timetolive".equals(action) || "ttl".equals(action)) {
            if (args.size() != 2) {
                throw new IllegalArgumentException("Usage: lease timetolive <id>");
            }
            ShellEtcdV3Lease lease = client.timeToLive(args.get(1), true);
            result.setLease(lease);
            result.setTarget(lease.getId());
            StringBuilder builder = new StringBuilder();
            builder.append("leaseID: ").append(lease.getId()).append('\n');
            builder.append("ttl: ").append(lease.getTtl()).append('\n');
            builder.append("grantedTTL: ").append(lease.getGrantedTtl()).append('\n');
            builder.append("keys: ").append(String.join(",", lease.getKeys()));
            result.setOutput(builder.toString());
            return;
        }
        throw new IllegalArgumentException("Unknown lease action: " + args.get(0));
    }

    /**
     * 告警操作
     *
     * @param client etcdv3客户端
     * @param args   参数
     * @param result 命令结果
     * @throws Exception 异常
     */
    private void alarm(ShellEtcdV3Client client, List<String> args, EtcdV3CommandResult result) throws Exception {
        if (!args.isEmpty() && !"list".equalsIgnoreCase(args.get(0))) {
            throw new IllegalArgumentException("Usage: " + this.usage("alarm"));
        }
        if (args.size() > 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("alarm"));
        }
        List<ShellEtcdV3Alarm> alarms = client.alarms();
        result.setAlarms(alarms);
        if (alarms.isEmpty()) {
            result.setOutput("No alarms found");
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (ShellEtcdV3Alarm alarm : alarms) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append("memberId=").append(alarm.getMemberId()).append(" alarm=").append(alarm.getAlarm());
        }
        result.setOutput(builder.toString());
    }

    /**
     * 命令帮助
     *
     * @param args 参数
     * @return 输出
     */
    private String help(List<String> args) {
        if (args.isEmpty()) {
            StringBuilder builder = new StringBuilder();
            for (EtcdV3CommandDescriptor descriptor : EtcdV3CommandRegistry.commands()) {
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(descriptor.usage()).append(" - ").append(descriptor.description());
            }
            return builder.toString();
        }
        EtcdV3CommandDescriptor descriptor = EtcdV3CommandRegistry.find(args.get(0)).orElse(null);
        if (descriptor == null) {
            return "Unknown command: " + args.get(0);
        }
        return descriptor.usage() + " - " + descriptor.description();
    }

    /**
     * 获取命令用法
     *
     * @param command 命令名
     * @return 用法
     */
    private String usage(String command) {
        return EtcdV3CommandRegistry.find(command).map(EtcdV3CommandDescriptor::usage).orElse(command);
    }

    /**
     * 截取数量限制内的键值列表
     *
     * @param kvs   键值列表
     * @param limit 数量限制
     * @return 截取后的键值列表
     */
    private List<ShellEtcdV3KV> limitKvs(List<ShellEtcdV3KV> kvs, int limit) {
        if (kvs == null || limit <= 0 || kvs.size() <= limit) {
            return kvs;
        }
        return new ArrayList<>(kvs.subList(0, limit));
    }

    /**
     * 格式化单个键值
     *
     * @param kv 键值
     * @return 文本
     */
    private String formatSingleKv(ShellEtcdV3KV kv) {
        return kv.keyText() + "\n" + kv.valueText();
    }

    /**
     * 格式化键值列表
     *
     * @param kvs   键值列表
     * @param limit 数量限制
     * @return 文本
     */
    private String formatKvs(List<ShellEtcdV3KV> kvs, int limit) {
        if (kvs == null || kvs.isEmpty()) {
            return "Key not found";
        }
        int size = limit > 0 ? Math.min(limit, kvs.size()) : kvs.size();
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                builder.append("\n\n");
            }
            builder.append(this.formatSingleKv(kvs.get(i)));
        }
        return builder.toString();
    }

    /**
     * 格式化键列表
     *
     * @param kvs   键列表
     * @param limit 数量限制
     * @return 文本
     */
    private String formatKeys(List<ShellEtcdV3KV> kvs, int limit) {
        if (kvs == null || kvs.isEmpty()) {
            return "No keys found";
        }
        int size = limit > 0 ? Math.min(limit, kvs.size()) : kvs.size();
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                builder.append('\n');
            }
            builder.append(kvs.get(i).keyText());
        }
        return builder.toString();
    }

    /**
     * 解析整数
     *
     * @param value 文本
     * @param name  参数名
     * @return 整数
     */
    private int parsePositiveInt(String value, String name) {
        try {
            int result = Integer.parseInt(value);
            if (result <= 0) {
                throw new IllegalArgumentException(name + " must be a positive integer");
            }
            return result;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(name + " must be a positive integer");
        }
    }

    /**
     * 解析长整数
     *
     * @param value 文本
     * @param name  参数名
     * @return 长整数
     */
    private long parseLong(String value, String name) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(name + " must be an integer");
        }
    }
}