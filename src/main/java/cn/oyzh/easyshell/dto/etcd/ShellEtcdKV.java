package cn.oyzh.easyshell.dto.etcd;

import java.nio.charset.StandardCharsets;

/**
 * etcd键值对
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdKV {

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
     * 创建键值对
     *
     * @param key            键
     * @param value          值
     * @param createRevision 创建版本
     * @param modRevision    修改版本
     * @param version        版本号
     * @param lease          租约id
     * @return 键值对
     */
    public static ShellEtcdKV of(byte[] key, byte[] value, long createRevision, long modRevision,
                                 long version, String lease) {
        ShellEtcdKV item = new ShellEtcdKV();
        item.key = key == null ? new byte[0] : key;
        item.value = value == null ? new byte[0] : value;
        item.createRevision = createRevision;
        item.modRevision = modRevision;
        item.version = version;
        item.lease = lease;
        return item;
    }

    // 已由 from(KeyValue) 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析键值对
    //  *
    //  * @param json 响应json
    //  * @return 键值对
    //  */
    // public static ShellEtcdKV parse(JSONObject json) {
    //     if (json == null) {
    //         return null;
    //     }
    //     ShellEtcdKV kv = new ShellEtcdKV();
    //     kv.key = ShellEtcdUtil.decode(json.getString("key"));
    //     kv.value = ShellEtcdUtil.decode(json.getString("value"));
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