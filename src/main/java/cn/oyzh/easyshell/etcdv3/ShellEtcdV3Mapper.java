package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdPermission;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.KeyValue;
import io.etcd.jetcd.Response;
import io.etcd.jetcd.auth.AuthRoleGetResponse;
import io.etcd.jetcd.auth.AuthUserGetResponse;
import io.etcd.jetcd.auth.Permission;
import io.etcd.jetcd.cluster.Member;
import io.etcd.jetcd.lease.LeaseGrantResponse;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.lease.LeaseTimeToLiveResponse;
import io.etcd.jetcd.maintenance.AlarmMember;
import io.etcd.jetcd.maintenance.StatusResponse;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * etcd v3 jetcd 响应到公共 DTO 的转换工具
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ShellEtcdV3Mapper {

    /**
     * 私有构造，禁止实例化
     */
    private ShellEtcdV3Mapper() {
    }

    /**
     * 转换键值
     *
     * @param kv jetcd键值
     * @return 键值
     */
    public static ShellEtcdKV kv(KeyValue kv) {
        if (kv == null) {
            return null;
        }
        byte[] key = kv.getKey() == null ? new byte[0] : kv.getKey().getBytes();
        byte[] value = kv.getValue() == null ? new byte[0] : kv.getValue().getBytes();
        String lease = kv.getLease() == 0 ? null : Long.toUnsignedString(kv.getLease());
        return ShellEtcdKV.of(key, value, kv.getCreateRevision(), kv.getModRevision(),
                kv.getVersion(), lease);
    }

    /**
     * 转换响应头
     *
     * @param header jetcd响应头
     * @return 响应头
     */
    public static ShellEtcdHeader header(Response.Header header) {
        if (header == null) {
            return null;
        }
        return ShellEtcdHeader.of(Long.toUnsignedString(header.getClusterId()),
                Long.toUnsignedString(header.getMemberId()), header.getRevision(), header.getRaftTerm());
    }

    /**
     * 转换集群成员
     *
     * @param source jetcd成员
     * @return 集群成员
     */
    public static ShellEtcdMember member(Member source) {
        if (source == null) {
            return null;
        }
        List<String> peerURLs = new ArrayList<>();
        if (source.getPeerURIs() != null) {
            for (URI uri : source.getPeerURIs()) {
                if (uri != null) {
                    peerURLs.add(uri.toString());
                }
            }
        }
        List<String> clientURLs = new ArrayList<>();
        if (source.getClientURIs() != null) {
            for (URI uri : source.getClientURIs()) {
                if (uri != null) {
                    clientURLs.add(uri.toString());
                }
            }
        }
        return ShellEtcdMember.of(Long.toUnsignedString(source.getId()), source.getName(),
                peerURLs, clientURLs, source.isLearner());
    }

    /**
     * 转换版本信息
     *
     * @param status jetcd端点状态
     * @return 版本信息
     */
    public static ShellEtcdVersion version(StatusResponse status) {
        return ShellEtcdVersion.of(status == null ? null : status.getVersion(), null);
    }

    /**
     * 转换端点状态
     *
     * @param status jetcd端点状态
     * @return 端点状态
     */
    public static ShellEtcdStatus status(StatusResponse status) {
        if (status == null) {
            return ShellEtcdStatus.of(null, null, 0, 0, null, 0, 0, 0, false);
        }
        return ShellEtcdStatus.of(header(status.getHeader()), status.getVersion(), status.getDbSize(),
                status.getDbSizeInUse(), Long.toUnsignedString(status.getLeader()), status.getRaftIndex(),
                status.getRaftTerm(), status.getRaftAppliedIndex(), status.isLearner());
    }

    /**
     * 转换告警
     *
     * @param member jetcd告警成员
     * @return 告警
     */
    public static ShellEtcdAlarm alarm(AlarmMember member) {
        if (member == null) {
            return null;
        }
        return ShellEtcdAlarm.of(Long.toUnsignedString(member.getMemberId()),
                member.getAlarmType() == null ? null : member.getAlarmType().name());
    }

    /**
     * 转换权限
     *
     * @param permission jetcd权限
     * @return 权限
     */
    public static ShellEtcdPermission permission(Permission permission) {
        if (permission == null) {
            return null;
        }
        Permission.Type type = permission.getPermType();
        String permType = type == null ? ShellEtcdPermission.READ : type.name();
        return ShellEtcdPermission.of(permType, bytes(permission.getKey()), bytes(permission.getRangeEnd()));
    }

    /**
     * 转换角色
     *
     * @param name     角色名
     * @param response 角色查询响应
     * @return 角色
     */
    public static ShellEtcdRole role(String name, AuthRoleGetResponse response) {
        List<ShellEtcdPermission> permissions = new ArrayList<>();
        if (response != null && response.getPermissions() != null) {
            for (Permission permission : response.getPermissions()) {
                ShellEtcdPermission item = permission(permission);
                if (item != null) {
                    permissions.add(item);
                }
            }
        }
        return ShellEtcdRole.of(name, permissions);
    }

    /**
     * 转换用户
     *
     * @param name     用户名
     * @param response 用户查询响应
     * @return 用户
     */
    public static ShellEtcdUser user(String name, AuthUserGetResponse response) {
        List<String> roles = new ArrayList<>();
        if (response != null && response.getRoles() != null) {
            roles.addAll(response.getRoles());
        }
        return ShellEtcdUser.of(name, roles);
    }

    /**
     * 转换租约授予结果
     *
     * @param response 租约授予响应
     * @return 租约
     */
    public static ShellEtcdLease leaseGrant(LeaseGrantResponse response) {
        if (response == null) {
            return ShellEtcdLease.of(null, 0, 0, null);
        }
        long ttl = response.getTTL();
        return ShellEtcdLease.of(Long.toUnsignedString(response.getID()), ttl, ttl, null);
    }

    /**
     * 转换租约续期结果
     *
     * @param response 租约续期响应
     * @return 租约
     */
    public static ShellEtcdLease leaseKeepAlive(LeaseKeepAliveResponse response) {
        if (response == null) {
            return null;
        }
        long ttl = response.getTTL();
        return ShellEtcdLease.of(Long.toUnsignedString(response.getID()), ttl, ttl, null);
    }

    /**
     * 转换租约存活时间结果
     *
     * @param response 租约存活时间响应
     * @return 租约
     */
    public static ShellEtcdLease leaseTimeToLive(LeaseTimeToLiveResponse response) {
        if (response == null) {
            return ShellEtcdLease.of(null, 0, 0, null);
        }
        List<String> keys = new ArrayList<>();
        List<ByteSequence> sequences = response.getKeys();
        if (sequences != null) {
            for (ByteSequence key : sequences) {
                if (key != null) {
                    keys.add(key.toString(StandardCharsets.UTF_8));
                }
            }
        }
        return ShellEtcdLease.of(Long.toUnsignedString(response.getID()), response.getTTL(),
                response.getGrantedTTL(), keys);
    }

    /**
     * 字节序列转字节
     *
     * @param sequence 字节序列
     * @return 字节
     */
    private static byte[] bytes(ByteSequence sequence) {
        return sequence == null ? new byte[0] : sequence.getBytes();
    }
}