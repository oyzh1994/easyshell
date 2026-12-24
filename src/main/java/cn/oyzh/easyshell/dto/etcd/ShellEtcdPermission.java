package cn.oyzh.easyshell.dto.etcd;

import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.auth.Permission;

import java.util.Arrays;

/**
 * etcd角色权限（角色对单个键或键范围的读/写权限）
 *
 * @author oyzh
 * @since 2026-12-25
 * @see io.etcd.jetcd.auth.Permission
 */
public class ShellEtcdPermission {

    /**
     * 只读
     */
    public static final String READ = "READ";

    /**
     * 只写
     */
    public static final String WRITE = "WRITE";

    /**
     * 读写
     */
    public static final String READWRITE = "READWRITE";

    /**
     * 全部权限类型
     */
    private static final String[] TYPES = {READWRITE, READ, WRITE};

    /**
     * 键类型：所有键
     */
    public static final String KEY_ALL = "ALL";

    /**
     * 键类型：前缀
     */
    public static final String KEY_PREFIX = "PREFIX";

    /**
     * 键类型：精确键
     */
    public static final String KEY_EXACT = "EXACT";

    /**
     * 全部键类型（顺序与界面下拉一致）
     */
    private static final String[] KEY_TYPES = {KEY_ALL, KEY_PREFIX, KEY_EXACT};

    /**
     * 权限类型（READ / WRITE / READWRITE）
     */
    private String permType;

    /**
     * 键（原始字节）
     */
    private byte[] key;

    /**
     * 键范围结束值（原始字节，空表示单个键）
     */
    private byte[] rangeEnd;

    /**
     * 由jetcd权限转换
     *
     * @param permission jetcd权限
     * @return 权限
     */
    public static ShellEtcdPermission from(Permission permission) {
        if (permission == null) {
            return null;
        }
        ShellEtcdPermission item = new ShellEtcdPermission();
        Permission.Type type = permission.getPermType();
        item.permType = type == null ? READ : type.name();
        item.key = bytes(permission.getKey());
        item.rangeEnd = bytes(permission.getRangeEnd());
        return item;
    }

    /**
     * 内置root角色的全部键读写权限
     *
     * <p>etcd的root角色是隐式的，不对应存储中的角色记录，拥有 [\0, \0) 全部键的读写权限。</p>
     *
     * @return 权限
     */
    public static ShellEtcdPermission all() {
        ShellEtcdPermission item = new ShellEtcdPermission();
        item.permType = READWRITE;
        item.key = new byte[]{0};
        item.rangeEnd = new byte[]{0};
        return item;
    }

    /**
     * 获取全部权限类型
     *
     * @return 权限类型数组
     */
    public static String[] types() {
        return TYPES.clone();
    }

    /**
     * 获取全部键类型
     *
     * @return 键类型数组
     */
    public static String[] keyTypes() {
        return KEY_TYPES.clone();
    }

    /**
     * 获取键类型下拉展示文案
     *
     * @return 键类型展示文案数组
     */
    public static String[] keyTypeLabels() {
        String[] labels = new String[KEY_TYPES.length];
        for (int i = 0; i < KEY_TYPES.length; i++) {
            labels[i] = keyTypeLabel(KEY_TYPES[i]);
        }
        return labels;
    }

    /**
     * 获取键类型展示文案
     *
     * @param keyType 键类型
     * @return 展示文案
     */
    public static String keyTypeLabel(String keyType) {
        if (KEY_ALL.equals(keyType)) {
            return ShellI18nHelper.etcdPermKeyTypeAll();
        }
        if (KEY_PREFIX.equals(keyType)) {
            return ShellI18nHelper.etcdPermKeyTypePrefix();
        }
        return ShellI18nHelper.etcdPermKeyTypeExact();
    }

    /**
     * 获取权限类型下拉展示文案（顺序与types一致）
     *
     * @return 权限类型展示文案数组
     */
    public static String[] typeLabels() {
        String[] labels = new String[TYPES.length];
        for (int i = 0; i < TYPES.length; i++) {
            labels[i] = typeLabel(TYPES[i]);
        }
        return labels;
    }

    /**
     * 获取权限类型展示文案
     *
     * @param permType 权限类型
     * @return 展示文案
     */
    public static String typeLabel(String permType) {
        if (READ.equals(permType)) {
            return ShellI18nHelper.etcdPermTypeRead();
        }
        if (WRITE.equals(permType)) {
            return ShellI18nHelper.etcdPermTypeWrite();
        }
        return ShellI18nHelper.etcdPermTypeReadWrite();
    }

    /**
     * 转换权限类型
     *
     * @param type 权限类型文本
     * @return 权限类型，非法返回null
     */
    public static String normalizeType(String type) {
        if (type == null) {
            return null;
        }
        String value = type.trim().toUpperCase();
        for (String item : TYPES) {
            if (item.equals(value)) {
                return item;
            }
        }
        return null;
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

    /**
     * 获取权限类型
     *
     * @return 权限类型
     */
    public String getPermType() {
        return permType;
    }

    /**
     * 设置权限类型
     *
     * @param permType 权限类型
     */
    public void setPermType(String permType) {
        this.permType = permType;
    }

    /**
     * 获取键（原始字节）
     *
     * @return 键
     */
    public byte[] getKeyBytes() {
        return key;
    }

    /**
     * 设置键（原始字节）
     *
     * @param key 键
     */
    public void setKey(byte[] key) {
        this.key = key;
    }

    /**
     * 获取键范围结束值（原始字节）
     *
     * @return 键范围结束值
     */
    public byte[] getRangeEndBytes() {
        return rangeEnd;
    }

    /**
     * 设置键范围结束值（原始字节）
     *
     * @param rangeEnd 键范围结束值
     */
    public void setRangeEnd(byte[] rangeEnd) {
        this.rangeEnd = rangeEnd;
    }

    /**
     * 是否为全部键权限（内置root角色）
     *
     * @return 结果
     */
    public boolean isAllRange() {
        return this.key != null && this.rangeEnd != null
                && this.key.length == 1 && this.key[0] == 0
                && this.rangeEnd.length == 1 && this.rangeEnd[0] == 0;
    }

    /**
     * 是否为单键权限
     *
     * @return 结果
     */
    public boolean isSingleKey() {
        return this.rangeEnd == null || this.rangeEnd.length == 0;
    }

    /**
     * 是否与前缀权限匹配（key为前缀，rangeEnd为前缀结束值）
     *
     * @return 结果
     */
    public boolean isPrefix() {
        if (this.isAllRange() || this.isSingleKey() || this.key == null || this.key.length == 0) {
            return false;
        }
        return Arrays.equals(ShellEtcdUtil.prefixEnd(this.key), this.rangeEnd);
    }

    /**
     * 获取键展示文本
     *
     * @return 键展示文本
     */
    public String getKeyText() {
        return ShellEtcdUtil.display(this.key);
    }

    /**
     * 获取键范围展示文本
     *
     * @return 键范围展示文本
     */
    public String getRangeText() {
        if (this.isAllRange()) {
            return ShellI18nHelper.etcdPermAllKeys();
        }
        if (this.isSingleKey()) {
            return ShellI18nHelper.etcdPermSingleKey();
        }
        if (this.isPrefix()) {
            return ShellI18nHelper.etcdPermPrefix(ShellEtcdUtil.display(this.key));
        }
        return ShellI18nHelper.etcdPermRange(ShellEtcdUtil.display(this.key), ShellEtcdUtil.display(this.rangeEnd));
    }

    /**
     * 获取权限描述文本（用于确认提示）
     *
     * @return 描述文本
     */
    public String summary() {
        return this.permType + " · " + this.getKeyText() + " · " + this.getRangeText();
    }
}