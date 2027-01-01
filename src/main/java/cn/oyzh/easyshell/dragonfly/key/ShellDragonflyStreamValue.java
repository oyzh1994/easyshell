package cn.oyzh.easyshell.dragonfly.key;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyCacheUtil;
import redis.clients.jedis.StreamEntryID;
import redis.clients.jedis.resps.StreamEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * dragonfly的stream值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyStreamValue implements ShellDragonflyKeyValue<List<ShellDragonflyStreamValue.DragonflyStreamRow>> {

    /**
     * 值
     */
    private List<DragonflyStreamRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public DragonflyStreamRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(DragonflyStreamRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<DragonflyStreamRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<DragonflyStreamRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private DragonflyStreamRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellDragonflyStreamValue(List<DragonflyStreamRow> value) {
        this.value = value;
    }

    /**
     * 创建stream值
     *
     * @param value 流条目集合
     * @return stream值
     */
    public static ShellDragonflyStreamValue valueOf(List<StreamEntry> value) {
        List<DragonflyStreamRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (StreamEntry entry : value) {
                rows.add(new DragonflyStreamRow(entry));
            }
        }
        return new ShellDragonflyStreamValue(rows);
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
        if (unSavedValue instanceof DragonflyStreamRow) {
            this.unSavedRow = (DragonflyStreamRow) unSavedValue;
        }
    }

    /**
     * dragonfly的stream行
     */
    public static class DragonflyStreamRow implements ShellDragonflyKeyRow {

        /**
         * 构造方法
         *
         * @param entry 流条目
         */
        public DragonflyStreamRow(StreamEntry entry) {
            this.setId(entry.getID().toString());
            this.setValue(JSONUtil.toJson(entry.getFields()));
        }

        /**
         * 设置id
         *
         * @param id id
         */
        public void setId(String id) {
            ShellDragonflyCacheUtil.cacheValue(this.hashCode(), id, "id");
        }

        /**
         * 获取id
         *
         * @return id
         */
        public String getId() {
            return (String) ShellDragonflyCacheUtil.loadValue(this.hashCode(), "id");
        }

        /**
         * 获取值
         *
         * @return 值
         */
        public String getValue() {
            return (String) ShellDragonflyCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public void setValue(String value) {
            ShellDragonflyCacheUtil.cacheValue(this.hashCode(), value, "value");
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
