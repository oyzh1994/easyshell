package cn.oyzh.easyshell.dto.etcdv3;

import io.etcd.jetcd.KeyValue;

import java.nio.charset.StandardCharsets;

/**
 * etcdv3键值对
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3KV {

    /**
     * 键（原始字节）
     */
    private byte[] key;

    /**
     * 值（原始字节）
     */
    private byte[] value;

    /**
     * 创建版本
     */
    private long createRevision;

    /**
     * 修改版本
     */
    private long modRevision;

    /**
     * 版本号
     */
    private long version;

    /**
     * 租约id
     */
    private String lease;

    /**
     * 由gRPC键值转换
     *
     * @param kv 键值
     * @return 键值对
     */
    public static ShellEtcdV3KV from(KeyValue kv) {
        if (kv == null) {
            return null;
        }
        ShellEtcdV3KV item = new ShellEtcdV3KV();
        item.key = kv.getKey() == null ? new byte[0] : kv.getKey().getBytes();
        item.value = kv.getValue() == null ? new byte[0] : kv.getValue().getBytes();
        item.createRevision = kv.getCreateRevision();
        item.modRevision = kv.getModRevision();
        item.version = kv.getVersion();
        item.lease = kv.getLease() == 0 ? null : Long.toUnsignedString(kv.getLease());
        return item;
    }

    // 已由 from(KeyValue) 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析键值对
    //  *
    //  * @param json 响应json
    //  * @return 键值对
    //  */
    // public static ShellEtcdV3KV parse(JSONObject json) {
    //     if (json == null) {
    //         return null;
    //     }
    //     ShellEtcdV3KV kv = new ShellEtcdV3KV();
    //     kv.key = ShellEtcdV3Util.decode(json.getString("key"));
    //     kv.value = ShellEtcdV3Util.decode(json.getString("value"));
    //     kv.createRevision = json.getLongValue("create_revision");
    //     kv.modRevision = json.getLongValue("mod_revision");
    //     kv.version = json.getLongValue("version");
    //     kv.lease = json.getString("lease");
    //     return kv;
    // }
    //
    /**
     * 获取键（原始字节）
     *
     * @return 键
     */
    public byte[] getKey() {
        return key;
    }

    /**
     * 获取键文本
     *
     * @return 键文本
     */
    public String keyText() {
        return this.key == null ? "" : new String(this.key, StandardCharsets.UTF_8);
    }

    /**
     * 获取值（原始字节）
     *
     * @return 值
     */
    public byte[] getValue() {
        return value;
    }

    /**
     * 获取值文本
     *
     * @return 值文本
     */
    public String valueText() {
        return this.value == null ? "" : new String(this.value, StandardCharsets.UTF_8);
    }

    /**
     * 获取值大小
     *
     * @return 值大小
     */
    public int valueSize() {
        return this.value == null ? 0 : this.value.length;
    }

    /**
     * 获取创建版本
     *
     * @return 创建版本
     */
    public long getCreateRevision() {
        return createRevision;
    }

    /**
     * 获取修改版本
     *
     * @return 修改版本
     */
    public long getModRevision() {
        return modRevision;
    }

    /**
     * 获取版本号
     *
     * @return 版本号
     */
    public long getVersion() {
        return version;
    }

    /**
     * 获取租约id
     *
     * @return 租约id
     */
    public String getLease() {
        return lease;
    }

    /**
     * 是否存在租约
     *
     * @return 是否存在租约
     */
    public boolean hasLease() {
        return lease != null && !lease.isEmpty() && !"0".equals(lease);
    }
}