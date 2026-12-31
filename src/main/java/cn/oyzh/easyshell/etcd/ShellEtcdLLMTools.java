package cn.oyzh.easyshell.etcd;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryData;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryResult;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdPermission;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandExecutor;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandTokenizer;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * etcd LLM 工具。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellEtcdLLMTools implements LLMTools {

    /**
     * etcd 客户端
     */
    private ShellEtcdClient client;

    /**
     * 命令执行器
     */
    private final EtcdCommandExecutor commandExecutor = new EtcdCommandExecutor();

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellEtcdClient client) {
        this.client = client;
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    @Tool(name = "etcd_get_connection_info",
            value = "Get non-sensitive metadata for the bound etcd connection: name, endpoint, protocol version, "
                    + "state, read-only mode, auth user, and history support. Passwords are never returned.")
    public String getConnectionInfo() {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        ShellConnect connect = this.client.getShellConnect();
        ShellEtcdProtocolVersion version = ShellEtcdProtocolVersion.get(connect);
        StringBuilder result = new StringBuilder();
        result.append("name: ").append(value(connect == null ? null : connect.getName())).append('\n');
        result.append("endpoint: ").append(value(this.client.endpoint())).append('\n');
        result.append("protocolVersion: ").append(version.getLabel()).append('\n');
        result.append("state: ").append(value(this.client.stateProperty() == null ? null : this.client.stateProperty().get())).append('\n');
        result.append("readonly: ").append(connect != null && connect.isReadonly()).append('\n');
        result.append("user: ").append(value(connect == null ? null : connect.getUser())).append('\n');
        result.append("supportsHistory: ").append(this.client.supportsHistory());
        return result.toString();
    }

    /**
     * 获取服务端版本
     *
     * @return 服务端版本
     */
    @Tool(name = "etcd_get_version", value = "Get the etcd server and cluster version information.")
    public String getVersion() {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            ShellEtcdVersion version = this.client.version();
            if (version == null) {
                return "Server version information is unavailable.";
            }
            return "serverVersion: " + value(version.getServerVersion())
                    + "\nclusterVersion: " + value(version.getClusterVersion());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取端点状态
     *
     * @return 端点状态
     */
    @Tool(name = "etcd_get_status",
            value = "Get read-only endpoint status: server version, database size, leader id, raft index/term, "
                    + "applied index, and learner flag.")
    public String getStatus() {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            ShellEtcdStatus status = this.client.status();
            if (status == null) {
                return "Endpoint status is unavailable.";
            }
            StringBuilder result = new StringBuilder();
            result.append("endpoint: ").append(value(this.client.endpoint())).append('\n');
            result.append("version: ").append(value(status.getVersion())).append('\n');
            result.append("dbSize: ").append(status.getDbSize()).append('\n');
            result.append("dbSizeInUse: ").append(status.getDbSizeInUse()).append('\n');
            result.append("leader: ").append(value(status.getLeader())).append('\n');
            result.append("raftIndex: ").append(status.getRaftIndex()).append('\n');
            result.append("raftTerm: ").append(status.getRaftTerm()).append('\n');
            result.append("raftAppliedIndex: ").append(status.getRaftAppliedIndex()).append('\n');
            result.append("isLearner: ").append(status.isLearner());
            return result.toString();
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取集群成员列表
     *
     * @return 集群成员列表
     */
    @Tool(name = "etcd_list_members", value = "List etcd cluster members with member id, name, peer URLs, client URLs, and learner flag.")
    public String listMembers() {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            List<ShellEtcdMember> members = this.client.members();
            if (CollectionUtil.isEmpty(members)) {
                return "No members found.";
            }
            StringBuilder result = new StringBuilder();
            for (ShellEtcdMember member : members) {
                if (!result.isEmpty()) {
                    result.append('\n');
                }
                result.append("id: ").append(value(member.getId()))
                        .append(" | name: ").append(value(member.getName()))
                        .append(" | peerURLs: ").append(String.join(",", safeList(member.getPeerURLs())))
                        .append(" | clientURLs: ").append(String.join(",", safeList(member.getClientURLs())))
                        .append(" | learner: ").append(member.isLearner());
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取告警列表
     *
     * @return 告警列表
     */
    @Tool(name = "etcd_list_alarms", value = "List active etcd alarms with member id and alarm type.")
    public String listAlarms() {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            List<ShellEtcdAlarm> alarms = this.client.alarms();
            if (CollectionUtil.isEmpty(alarms)) {
                return "No alarms found.";
            }
            StringBuilder result = new StringBuilder();
            for (ShellEtcdAlarm alarm : alarms) {
                if (!result.isEmpty()) {
                    result.append('\n');
                }
                result.append("memberId: ").append(value(alarm.getMemberId()))
                        .append(" | alarm: ").append(value(alarm.getAlarm()));
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 列出键
     *
     * @param prefix     前缀
     * @param filter     过滤
     * @param maxResults 最大数量
     * @return 键列表
     */
    @Tool(name = "etcd_list_keys",
            value = "List etcd keys under a prefix without values. Results can be filtered by a case-insensitive key substring; "
                    + "maxResults defaults to 200 when <= 0 and is capped at 1000.")
    public String listKeys(
            @P(name = "prefix", value = "Key prefix; empty lists all keys") String prefix,
            @P(name = "filter", value = "Optional case-insensitive key substring filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            List<ShellEtcdKV> kvs = this.client.keys(prefix == null ? "" : prefix.trim());
            List<String> keys = new ArrayList<>();
            if (kvs != null) {
                for (ShellEtcdKV kv : kvs) {
                    if (kv != null) {
                        keys.add(kv.keyText());
                    }
                }
            }
            return this.truncate(LLMDBToolsUtil.formatList("key", keys, filter, maxResults));
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取键值
     *
     * @param key 键
     * @return 键值
     */
    @Tool(name = "etcd_get_key",
            value = "Read one etcd key with value and metadata: create/modify revision, version, lease id, and remaining TTL.")
    public String getKey(
            @P(name = "key", value = "etcd key") String key) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(key)) {
            return "Key is required.";
        }
        try {
            ShellEtcdKV kv = this.client.get(key.trim());
            if (kv == null) {
                return "Key not found: " + key.trim();
            }
            String ttl = "-";
            if (kv.hasLease()) {
                try {
                    ShellEtcdLease lease = this.client.timeToLive(kv.getLease(), false);
                    if (lease != null) {
                        ttl = String.valueOf(lease.getTtl());
                    }
                } catch (Exception ignore) {
                    // 租约详情失败不影响键值读取
                }
            }
            StringBuilder result = new StringBuilder();
            result.append("key: ").append(kv.keyText()).append('\n');
            result.append("valueSize: ").append(kv.valueSize()).append('\n');
            result.append("createRevision: ").append(kv.getCreateRevision()).append('\n');
            result.append("modRevision: ").append(kv.getModRevision()).append('\n');
            result.append("version: ").append(kv.getVersion()).append('\n');
            result.append("lease: ").append(kv.hasLease() ? value(kv.getLease()) : "-").append('\n');
            result.append("ttl: ").append(ttl).append('\n');
            result.append("value:\n").append(kv.valueText());
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取前缀下的键值列表
     *
     * @param prefix     前缀
     * @param filter     过滤
     * @param maxResults 最大数量
     * @return 键值列表
     */
    @Tool(name = "etcd_get_entries",
            value = "Read keys with values under a prefix. Results can be filtered by a case-insensitive key substring; "
                    + "maxResults defaults to 50 when <= 0 and is capped at 200. Large values are truncated.")
    public String getEntries(
            @P(name = "prefix", value = "Key prefix; empty scans all keys") String prefix,
            @P(name = "filter", value = "Optional case-insensitive key substring filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 50 and capped at 200") int maxResults) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            List<ShellEtcdKV> kvs = this.client.entries(prefix == null ? "" : prefix.trim(), 0);
            if (CollectionUtil.isEmpty(kvs)) {
                return "No keys found.";
            }
            String query = filter == null ? "" : filter.trim().toLowerCase(Locale.ROOT);
            List<ShellEtcdKV> matched = new ArrayList<>();
            for (ShellEtcdKV kv : kvs) {
                if (kv == null) {
                    continue;
                }
                if (query.isBlank() || kv.keyText().toLowerCase(Locale.ROOT).contains(query)) {
                    matched.add(kv);
                }
            }
            matched.sort(Comparator.comparing(ShellEtcdKV::keyText));
            int limit = maxResults <= 0 ? 50 : Math.min(maxResults, 200);
            int shown = Math.min(matched.size(), limit);
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(matched.size()).append('\n');
            result.append("shown: ").append(shown).append('\n');
            for (int index = 0; index < shown; index++) {
                ShellEtcdKV kv = matched.get(index);
                if (index > 0) {
                    result.append('\n');
                }
                result.append("key: ").append(kv.keyText()).append('\n');
                result.append("createRevision: ").append(kv.getCreateRevision())
                        .append(" | modRevision: ").append(kv.getModRevision())
                        .append(" | version: ").append(kv.getVersion())
                        .append(" | lease: ").append(kv.hasLease() ? value(kv.getLease()) : "-")
                        .append(" | valueSize: ").append(kv.valueSize()).append('\n');
                result.append("value: ").append(this.truncateCell(kv.valueText()));
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取键历史版本
     *
     * @param key        键
     * @param maxResults 最大数量
     * @return 历史版本
     */
    @Tool(name = "etcd_get_key_history",
            value = "Read MVCC history for one etcd key (etcd v3 only): revision, event type, create revision, version, lease, and value. "
                    + "maxResults defaults to 20 when <= 0 and is capped at 100.")
    public String getKeyHistory(
            @P(name = "key", value = "etcd key") String key,
            @P(name = "maxResults", value = "Maximum history entries, default 20 and capped at 100") int maxResults) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(key)) {
            return "Key is required.";
        }
        if (!this.client.supportsHistory()) {
            return "Key history is not supported by this etcd protocol version.";
        }
        try {
            ShellEtcdHistoryResult history = this.client.keyHistory(key.trim());
            if (history == null || CollectionUtil.isEmpty(history.getHistories())) {
                return "No history found for key: " + key.trim();
            }
            List<ShellEtcdHistoryData> histories = new ArrayList<>(history.getHistories());
            histories.sort(Comparator.comparingLong(ShellEtcdHistoryData::getRevision).reversed());
            int limit = maxResults <= 0 ? 20 : Math.min(maxResults, 100);
            int shown = Math.min(histories.size(), limit);
            StringBuilder result = new StringBuilder();
            result.append("key: ").append(key.trim()).append('\n');
            result.append("compacted: ").append(history.isCompacted()).append('\n');
            result.append("compactedRevision: ").append(history.getCompactedRevision()).append('\n');
            result.append("count: ").append(histories.size()).append('\n');
            result.append("shown: ").append(shown).append('\n');
            for (int index = 0; index < shown; index++) {
                ShellEtcdHistoryData item = histories.get(index);
                result.append("--- revision: ").append(item.getRevision())
                        .append(" | event: ").append(item.getEventType())
                        .append(" | createRevision: ").append(item.getCreateRevision())
                        .append(" | version: ").append(item.getVersion())
                        .append(" | lease: ").append(value(item.getLease()))
                        .append(" | dataSize: ").append(item.getDataLength()).append('\n');
                result.append("value: ").append(this.truncateCell(ShellEtcdUtil.text(item.getData())));
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 列出用户
     *
     * @param filter     过滤
     * @param maxResults 最大数量
     * @return 用户名列表
     */
    @Tool(name = "etcd_list_users",
            value = "List etcd auth user names without passwords. maxResults defaults to 200 when <= 0 and is capped at 1000.")
    public String listUsers(
            @P(name = "filter", value = "Optional case-insensitive user name substring filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            return this.truncate(LLMDBToolsUtil.formatList("user", this.client.userNames(), filter, maxResults));
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取用户
     *
     * @param name 用户名
     * @return 用户信息
     */
    @Tool(name = "etcd_get_user", value = "Get one etcd auth user's name and granted roles. Passwords are never returned.")
    public String getUser(
            @P(name = "name", value = "etcd user name") String name) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(name)) {
            return "User name is required.";
        }
        try {
            ShellEtcdUser user = this.client.user(name.trim());
            if (user == null) {
                return "User not found: " + name.trim();
            }
            List<String> roles = user.getRoles();
            return "name: " + value(user.getName()) + "\nroles: " + (CollectionUtil.isEmpty(roles) ? "-" : String.join(", ", roles));
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 列出角色
     *
     * @param filter     过滤
     * @param maxResults 最大数量
     * @return 角色名列表
     */
    @Tool(name = "etcd_list_roles",
            value = "List etcd auth role names. maxResults defaults to 200 when <= 0 and is capped at 1000.")
    public String listRoles(
            @P(name = "filter", value = "Optional case-insensitive role name substring filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        try {
            return this.truncate(LLMDBToolsUtil.formatList("role", this.client.roleNames(), filter, maxResults));
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取角色
     *
     * @param name 角色名
     * @return 角色信息
     */
    @Tool(name = "etcd_get_role", value = "Get one etcd auth role with its permission entries.")
    public String getRole(
            @P(name = "name", value = "etcd role name") String name) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(name)) {
            return "Role name is required.";
        }
        try {
            ShellEtcdRole role = this.client.role(name.trim());
            if (role == null) {
                return "Role not found: " + name.trim();
            }
            StringBuilder result = new StringBuilder();
            result.append("name: ").append(value(role.getName())).append('\n');
            result.append("builtin: ").append(role.isBuiltin()).append('\n');
            List<ShellEtcdPermission> permissions = role.getPermissions();
            if (CollectionUtil.isEmpty(permissions)) {
                result.append("permissions: -");
            } else {
                result.append("permissions:\n");
                for (ShellEtcdPermission permission : permissions) {
                    if (permission == null) {
                        continue;
                    }
                    result.append("- ").append(value(permission.getPermType()))
                            .append(" | key: ").append(value(permission.getKeyText()))
                            .append(" | range: ").append(value(permission.getRangeText()))
                            .append('\n');
                }
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 写入键值
     *
     * @param key        键
     * @param value      值
     * @param ttlSeconds 存活时间（秒）
     * @param leaseId    租约id
     * @return 结果
     */
    @Tool(name = "etcd_put_key",
            value = "Write one etcd key. ttlSeconds > 0 creates a new lease unless leaseId is provided; use 0 and empty string for no lease. "
                    + "HIGH RISK: may overwrite existing data and is blocked on read-only connections.")
    public String putKey(
            @P(name = "key", value = "etcd key") String key,
            @P(name = "value", value = "Value text, UTF-8") String value,
            @P(name = "ttlSeconds", value = "Lease TTL in seconds; 0 means no TTL") long ttlSeconds,
            @P(name = "leaseId", value = "Existing lease id; empty string means none") String leaseId) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(key)) {
            return "Key is required.";
        }
        if (ttlSeconds < 0) {
            return "ttlSeconds must be non-negative.";
        }
        try {
            String targetLease = StringUtil.isBlank(leaseId) ? null : leaseId.trim();
            if (targetLease == null && ttlSeconds > 0) {
                ShellEtcdLease lease = this.client.grantLease(ttlSeconds);
                targetLease = lease == null ? null : lease.getId();
            }
            ShellEtcdHeader header = this.client.put(key.trim(), ShellEtcdUtil.bytes(value), targetLease);
            StringBuilder result = new StringBuilder();
            result.append("key: ").append(key.trim()).append('\n');
            result.append("valueSize: ").append(value == null ? 0 : value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length).append('\n');
            result.append("lease: ").append(value(targetLease)).append('\n');
            if (header != null) {
                result.append("revision: ").append(header.getRevision()).append('\n');
                result.append("raftTerm: ").append(header.getRaftTerm());
            } else {
                result.append("revision: -");
            }
            return result.toString();
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 删除键
     *
     * @param key    键
     * @param prefix 是否前缀
     * @return 结果
     */
    @Tool(name = "etcd_delete_key",
            value = "Delete one etcd key, or all keys under a prefix when prefix is true. HIGH RISK: permanent deletion, "
                    + "blocked on read-only connections.")
    public String deleteKey(
            @P(name = "key", value = "etcd key or prefix") String key,
            @P(name = "prefix", value = "true deletes all keys under the prefix; false deletes the exact key") boolean prefix) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(key)) {
            return "Key is required.";
        }
        try {
            long deleted = prefix ? this.client.deletePrefix(key.trim()) : this.client.delete(key.trim());
            return "target: " + key.trim() + "\ndeletedKeys: " + deleted;
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 授予租约
     *
     * @param ttlSeconds 存活时间（秒）
     * @return 租约信息
     */
    @Tool(name = "etcd_grant_lease", value = "Create an etcd lease with the given TTL in seconds. HIGH RISK: creates a lease.")
    public String grantLease(
            @P(name = "ttlSeconds", value = "Lease TTL in seconds, must be greater than 0") long ttlSeconds) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (ttlSeconds <= 0) {
            return "ttlSeconds must be greater than 0.";
        }
        try {
            ShellEtcdLease lease = this.client.grantLease(ttlSeconds);
            if (lease == null) {
                return "Grant lease returned no result.";
            }
            return "leaseId: " + value(lease.getId())
                    + "\nttl: " + lease.getTtl()
                    + "\ngrantedTtl: " + lease.getGrantedTtl();
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 查询租约
     *
     * @param leaseId 租约id
     * @return 租约信息
     */
    @Tool(name = "etcd_get_lease", value = "Get lease TTL and attached keys for one etcd lease id.")
    public String getLease(
            @P(name = "leaseId", value = "etcd lease id") String leaseId) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(leaseId)) {
            return "Lease id is required.";
        }
        try {
            ShellEtcdLease lease = this.client.timeToLive(leaseId.trim(), true);
            if (lease == null) {
                return "Lease not found: " + leaseId.trim();
            }
            return this.formatLease(lease);
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 续期租约
     *
     * @param leaseId 租约id
     * @return 租约信息
     */
    @Tool(name = "etcd_keep_alive_lease", value = "Refresh one etcd lease to extend its TTL. HIGH RISK: modifies lease state.")
    public String keepAliveLease(
            @P(name = "leaseId", value = "etcd lease id") String leaseId) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(leaseId)) {
            return "Lease id is required.";
        }
        try {
            ShellEtcdLease lease = this.client.keepAlive(leaseId.trim());
            if (lease == null) {
                return "Keep alive returned no result.";
            }
            return this.formatLease(lease);
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 撤销租约
     *
     * @param leaseId 租约id
     * @return 结果
     */
    @Tool(name = "etcd_revoke_lease",
            value = "Revoke one etcd lease; keys attached to the lease are deleted. HIGH RISK: modifies key data.")
    public String revokeLease(
            @P(name = "leaseId", value = "etcd lease id") String leaseId) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(leaseId)) {
            return "Lease id is required.";
        }
        try {
            this.client.revokeLease(leaseId.trim());
            return "leaseId: " + leaseId.trim() + "\nrevoked: true";
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @return 结果
     */
    @Tool(name = "etcd_execute_command",
            value = "Execute one etcd terminal command on the bound connection. Supported commands: "
                    + "get <key> [--prefix] [--keys-only] [--limit N], put <key> <value> [--ttl seconds] [--lease id], "
                    + "del <key> [--prefix], ls [prefix], status, member list, version, "
                    + "lease grant <ttl> | revoke <id> | timetolive <id>, alarm list, help [command].")
    public String executeCommand(
            @P(name = "command", value = "etcd command without shell prompt") String command) {
        if (this.client == null) {
            return "etcd client is unavailable.";
        }
        if (StringUtil.isBlank(command)) {
            return "Command is required.";
        }
        try {
            String input = command.strip();
            if (input.endsWith(";")) {
                input = input.substring(0, input.length() - 1).stripTrailing();
            }
            List<String> args = EtcdCommandTokenizer.tokenize(input);
            if (args.isEmpty()) {
                return "Command is required.";
            }
            String result = this.commandExecutor.execute(this.client, args);
            return StringUtil.isBlank(result) ? "OK" : this.truncate(result);
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 格式化租约
     *
     * @param lease 租约
     * @return 文本
     */
    private String formatLease(ShellEtcdLease lease) {
        List<String> keys = lease.getKeys();
        return "leaseId: " + value(lease.getId())
                + "\nttl: " + lease.getTtl()
                + "\ngrantedTtl: " + lease.getGrantedTtl()
                + "\nkeys: " + (CollectionUtil.isEmpty(keys) ? "-" : String.join(", ", keys));
    }

    /**
     * 获取安全列表
     *
     * @param values 列表
     * @return 列表
     */
    private List<String> safeList(List<String> values) {
        return values == null ? new ArrayList<>() : values;
    }

    /**
     * 获取值文本
     *
     * @param value 值
     * @return 文本
     */
    private String value(Object value) {
        if (value == null) {
            return "-";
        }
        String text = String.valueOf(value);
        return StringUtil.isBlank(text) ? "-" : text;
    }

    /**
     * 截断单元格文本
     *
     * @param value 文本
     * @return 结果
     */
    private String truncateCell(String value) {
        if (value == null) {
            return "";
        }
        int maxCellChars = 4096;
        return value.length() <= maxCellChars ? value : value.substring(0, maxCellChars) + "\n... value truncated";
    }

    /**
     * 截断输出
     *
     * @param value 文本
     * @return 结果
     */
    private String truncate(String value) {
        if (value == null) {
            return "";
        }
        int maxChars = 64 * 1024;
        return value.length() <= maxChars ? value : value.substring(0, maxChars) + "\n... output truncated";
    }

    /**
     * 格式化异常
     *
     * @param ex 异常
     * @return 结果
     */
    private String failure(Exception ex) {
        String message = ex == null ? null : ex.getMessage();
        return "Execution failed: " + (StringUtil.isBlank(message)
                ? (ex == null ? "Unknown error" : ex.getClass().getSimpleName()) : message);
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("etcd_tool.txt");
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
