package cn.oyzh.easyshell.kvrocks.key;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksCacheUtil;
import redis.clients.jedis.StreamEntryID;
import redis.clients.jedis.resps.StreamEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * redis的stream值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksStreamValue implements ShellKVRocksKeyValue<List<ShellKVRocksStreamValue.KVRocksStreamRow>> {

    /**
     * 值
     */
    private List<KVRocksStreamRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public KVRocksStreamRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(KVRocksStreamRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<KVRocksStreamRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<KVRocksStreamRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private KVRocksStreamRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellKVRocksStreamValue(List<KVRocksStreamRow> value) {
        this.value = value;
    }

    /**
     * 创建stream值
     *
     * @param value 流条目集合
     * @return stream值
     */
    public static ShellKVRocksStreamValue valueOf(List<StreamEntry> value) {
        List<KVRocksStreamRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (StreamEntry entry : value) {
                rows.add(new KVRocksStreamRow(entry));
            }
        }
        return new ShellKVRocksStreamValue(rows);
    }

    @Override
    public boolean hasValue() {
        return CollectionUtil.isNotEmpty(this.value);
    }

    @Override
    public Object getUnSavedValue() {
        return this.unSavedRow;
    }

    @Override
    public void clearUnSavedValue() {
        if (this.unSavedRow != null) {
            this.unSavedRow.setValue(null);
            this.unSavedRow = null;
        }
    }

    @Override
    public boolean hasUnSavedValue() {
        return this.unSavedRow != null && this.unSavedRow.getValue() != null;
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        if (unSavedValue instanceof KVRocksStreamRow) {
            this.unSavedRow = (KVRocksStreamRow) unSavedValue;
        }
    }

    /**
     * redis的stream行
     */
    public static class KVRocksStreamRow implements ShellKVRocksKeyRow {

        /**
         * 构造方法
         *
         * @param entry 流条目
         */
        public KVRocksStreamRow(StreamEntry entry) {
            this.setId(entry.getID().toString());
            this.setValue(JSONUtil.toJson(entry.getFields()));
        }

        /**
         * 设置id
         *
         * @param id id
         */
        public void setId(String id) {
            ShellKVRocksCacheUtil.cacheValue(this.hashCode(), id, "id");
        }

        /**
         * 获取id
         *
         * @return id
         */
        public String getId() {
            return (String) ShellKVRocksCacheUtil.loadValue(this.hashCode(), "id");
        }

        /**
         * 获取值
         *
         * @return 值
         */
        public String getValue() {
            return (String) ShellKVRocksCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public void setValue(String value) {
            ShellKVRocksCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        /**
         * 获取流id
         *
         * @return 流id
         */
        public StreamEntryID getStreamId() {
            return new StreamEntryID(this.getId());
        }

        /**
         * 获取字段映射
         *
         * @return 字段映射
         */
        public Map<String, String> getFields() {
            return JSONUtil.parseObject(this.getValue()).toJavaObject(Map.class);
        }
    }
}
