package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussDataUtil;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenGauss记录
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussRecord extends DBObject implements DBRecord, ObjectCopier<OpenGaussRecord> {

    /**
     * 是否只读
     */
    private final boolean readonly;

    /**
     * 是否可编辑
     */
    private boolean editable;

    /**
     * 字段列表
     */
    private DBColumns<OpenGaussColumn> columns;

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public OpenGaussRecord(DBColumns<OpenGaussColumn> columns) {
        this(columns, false);
    }

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public OpenGaussRecord(List<OpenGaussColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public OpenGaussRecord(List<OpenGaussColumn> columns, boolean readonly) {
        this(new DBColumns<>(columns), readonly);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public OpenGaussRecord(DBColumns<OpenGaussColumn> columns, boolean readonly) {
        this.columns = columns;
        this.readonly = readonly;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public DBColumns<OpenGaussColumn> getColumns() {
        return columns;
    }

    /**
     * 记录属性集合
     */
    private HashMap<String, OpenGaussRecordProperty> properties = new HashMap<>();

    /**
     * 添加数据
     *
     * @param column 字段名
     * @param value  值
     * @return 数据属性
     */
    public OpenGaussRecordProperty putValue(String column, Object value) {
        OpenGaussRecordProperty property = (OpenGaussRecordProperty) this.getProperty(column);
        if (property == null) {
            // 优先复用记录自带的字段元数据：新增行时若只按列名造空列，类型信息会丢失，
            // 单元格会一律按字符串渲染（整数、枚举等列也变成字符串输入框）。
            OpenGaussColumn dbColumn = this.columns == null ? null : this.columns.column(column);
            property = this.putValue(dbColumn == null ? new OpenGaussColumn(column) : dbColumn, value);
        } else {
            property.setValue(value);
        }
        return property;
    }

    /**
     * 添加数据
     *
     * @param column 字段
     * @param value  值
     * @return 数据属性
     */
    public OpenGaussRecordProperty putValue(OpenGaussColumn column, Object value) {
        value = ShellOpenGaussDataUtil.valueStandardization(column, value);
        OpenGaussRecordProperty property = (OpenGaussRecordProperty) this.getProperty(column.getName());
        if (property == null) {
            property = new OpenGaussRecordProperty(this, column, value, this.readonly);
            property.changedProperty().addListener((observable, oldValue, newValue) -> this.updateStatus());
            this.properties.put(column.getName(), property);
        } else {
            property.setValue(value);
        }
        return property;
    }

    /**
     * 更新数据
     *
     * @param rowData 新数据
     */
    public void update(Map<String, Object> rowData) {
        if (rowData != null) {
            for (Map.Entry<String, Object> entry : rowData.entrySet()) {
                this.putValue(entry.getKey(), entry.getValue());
            }
        }
    }

    @Override
    public boolean isChanged() {
        if (super.isChanged()) {
            return true;
        }
        for (OpenGaussRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

//    @Override
//    public void clearStatus() {
//        try {
//            for (OpenGaussRecordProperty property : this.properties.values()) {
//                property.updateOriginal();
//                property.setChanged(false);
//            }
//        } finally {
//            super.clearStatus();
//        }
//    }

    @Override
    public void discard() throws Exception {
        for (OpenGaussRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(OpenGaussRecord record) {
        if (record != null) {
            for (String column : record.columns()) {
                Object value = record.getValue(column);
                if (value != null) {
                    this.putValue(column, value);
                }
            }
        }
    }

    @Override
    public DBRecordData getRecordData() {
        DBRecordData recordData = new DBRecordData();
        for (OpenGaussColumn column : this.getColumns()) {
            if (column.isGenerated()) {
                continue;
            }
            OpenGaussRecordProperty property = (OpenGaussRecordProperty) this.getProperty(column.getName());
            if (property == null) {
                continue;
            }
            Object value = property.get();
            // 仅在未赋值时交给数据库生成；显式输入的 identity/serial 值必须参与 INSERT。
            // GENERATED ALWAYS AS IDENTITY 的非法显式值由数据库拒绝，不能在此静默丢弃。
            if (value == null && (column.isAutoIncrement() || column.isDefaultValueSequence())) {
                continue;
            }
            //if (value == null) {
            //    continue;
            //}
            // 时间戳默认表达式由数据库生成，避免作为普通字符串写入。
            if (value != null && column.supportTimestamp()
                    && StringUtil.equalsAnyIgnoreCase(value.toString(), "CURRENT_TIMESTAMP()", "CURRENT_TIMESTAMP", "NOW()")) {
                continue;
            }
            recordData.put(property.getColumn(), value);
        }
        return recordData;
    }

    /**
     * 转换为map集合
     *
     * @return map集合
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        for (Map.Entry<String, OpenGaussRecordProperty> value : this.properties.entrySet()) {
            map.put(value.getKey(), value.getValue().get());
        }
        return map;
    }

    @Override
    public boolean isEditable() {
        return editable;
    }

    @Override
    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    @Override
    public HashMap<String, ? extends DBRecordProperty> getProperties() {
        return this.properties;
    }

    @Override
    public void destroy() {
        if (this.properties != null) {
            this.columns = null;
            for (OpenGaussRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
