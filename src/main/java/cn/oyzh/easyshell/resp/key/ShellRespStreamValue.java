package cn.oyzh.easyshell.resp.key;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.resp.ShellRespCacheUtil;
import cn.oyzh.easyshell.resp.ShellRespStreamEntryId;
import cn.oyzh.easyshell.resp.ShellRespStreamEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * redis的stream值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespStreamValue implements ShellRespKeyValue<List<ShellRespStreamValue.RespStreamRow>> {

    /**
     * 值
     */
    private List<RespStreamRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public RespStreamRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(RespStreamRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<RespStreamRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<RespStreamRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private RespStreamRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellRespStreamValue(List<RespStreamRow> value) {
        this.value = value;
    }

    /**
     * 创建stream值
     *
     * @param value 流条目集合
     * @return stream值
     */
    public static ShellRespStreamValue valueOf(List<ShellRespStreamEntry> value) {
        List<RespStreamRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (ShellRespStreamEntry entry : value) {
                rows.add(new RespStreamRow(entry));
            }
        }
        return new ShellRespStreamValue(rows);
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
        if (unSavedValue instanceof RespStreamRow) {
            this.unSavedRow = (RespStreamRow) unSavedValue;
        }
    }

    /**
     * redis的stream行
     */
    public static class RespStreamRow implements ShellRespKeyRow {

        /**
         * 构造方法
         *
         * @param entry 流条目
         */
        public RespStreamRow(ShellRespStreamEntry entry) {
            this.setId(entry.getID().toString());
            this.setValue(JSONUtil.toJson(entry.getFields()));
        }

        /**
         * 设置id
         *
         * @param id id
         */
        public void setId(String id) {
            ShellRespCacheUtil.cacheValue(this.hashCode(), id, "id");
        }

        /**
         * 获取id
         *
         * @return id
         */
        public String getId() {
            return (String) ShellRespCacheUtil.loadValue(this.hashCode(), "id");
        }

        /**
         * 获取值
         *
         * @return 值
         */
        public String getValue() {
            return (String) ShellRespCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public void setValue(String value) {
            ShellRespCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        /**
         * 获取流id
         *
         * @return 流id
         */
        public ShellRespStreamEntryId getStreamId() {
            return new ShellRespStreamEntryId(this.getId());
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
