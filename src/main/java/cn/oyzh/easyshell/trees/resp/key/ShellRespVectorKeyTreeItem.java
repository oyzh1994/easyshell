package cn.oyzh.easyshell.trees.resp.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.resp.key.ShellRespKey;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSetValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.resp.ShellRespVectorUtil;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;
import java.util.Objects;

/**
 * resp 向量集合键树节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespVectorKeyTreeItem extends ShellRespRowKeyTreeItem<ShellRespVectorSetValue.RespVectorRow> {

    /**
     * 构造向量集合键节点
     *
     * @param value    键对象
     * @param keysItem 键列表节点
     */
    public ShellRespVectorKeyTreeItem(ShellRespKey value, ShellRespKeysTreeItem keysItem) {
        super(value, keysItem);
    }

    @Override
    public ShellRespVectorSetValue.RespVectorRow data() {
        return (ShellRespVectorSetValue.RespVectorRow) super.data();
    }

    @Override
    public void data(Object data) {
        if (data instanceof ShellRespVectorSetValue.RespVectorRow row) {
            super.data(row.clone());
        } else {
            super.clearData();
        }
    }

    @Override
    public ShellRespVectorSetValue.RespVectorRow unsavedValue() {
        return (ShellRespVectorSetValue.RespVectorRow) super.unsavedValue();
    }

    /**
     * 获取当前向量集合值
     *
     * @return 向量集合值
     */
    public ShellRespVectorSetValue vectorValue() {
        return this.value.asVectorSetValue();
    }

    /**
     * 获取向量维度
     *
     * @return 维度
     */
    public Integer dimension() {
        return this.vectorValue().getDimension();
    }

    @Override
    public boolean checkRowExists() {
        ShellRespVectorSetValue.RespVectorRow row = this.data();
        if (row == null || this.currentRow == null) {
            return false;
        }
        String member = row.getValue();
        if (StringUtil.isBlank(member) || Objects.equals(member, this.currentRow.getValue())) {
            return false;
        }
        ShellRespClient client = this.client();
        if (client.supportsVismember()) {
            return client.vismember(this.dbIndex(), this.key(), member);
        }
        List<ShellRespVectorSetValue.RespVectorRow> rows = this.vectorValue().getValue();
        if (rows != null) {
            for (ShellRespVectorSetValue.RespVectorRow item : rows) {
                if (item != this.currentRow && Objects.equals(item.getValue(), member)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void saveKeyValue() {
        ShellRespVectorSetValue.RespVectorRow row = this.data();
        if (row == null || this.currentRow == null) {
            return;
        }
        try {
            String member = row.getValue();
            if (StringUtil.isBlank(member)) {
                MessageBox.warn(I18nHelper.contentCanNotEmpty(), this.getWindow());
                return;
            }
            float[] vector = ShellRespVectorUtil.parseVector(row.getVector());
            if (vector == null) {
                MessageBox.warn(ShellI18nHelper.vectorInvalid(), this.getWindow());
                return;
            }
            Integer dimension = this.dimension();
            if (dimension != null && dimension > 0 && vector.length != dimension) {
                MessageBox.warn(ShellI18nHelper.vectorDimMismatch(dimension, vector.length), this.getWindow());
                return;
            }
            this.setKeyValue(row);
            // 更新当前行
            this.currentRow.setValue(member);
            this.currentRow.setVector(row.getVector());
            this.currentRow.setAttributes(row.getAttributes());
            if (this.dimension() == null || this.dimension() != vector.length) {
                this.vectorValue().setDimension(vector.length);
            }
            // 清除未保存数据
            this.clearData();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void setKeyValue(Object value) {
        if (value instanceof ShellRespVectorSetValue.RespVectorRow row) {
            String member = row.getValue();
            String oldMember = this.currentRow.getValue();
            float[] vector = ShellRespVectorUtil.parseVector(row.getVector());
            if (vector == null) {
                return;
            }
            ShellRespClient client = this.client();
            // 成员重命名：先写入新成员，再删除旧成员，避免中途失败导致数据丢失
            client.vadd(this.dbIndex(), this.key(), vector, member, row.getAttributes());
            // 更新或清空属性
            client.vsetattr(this.dbIndex(), this.key(), member, row.getAttributes() == null ? "" : row.getAttributes());
            if (!Objects.equals(member, oldMember)) {
                client.vrem(this.dbIndex(), this.key(), oldMember);
            }
        }
    }

    @Override
    public boolean deleteRow() {
        try {
            if (this.currentRow == null) {
                return false;
            }
            boolean result = this.client().vrem(this.dbIndex(), this.key(), this.currentRow.getValue());
            if (result) {
                List<ShellRespVectorSetValue.RespVectorRow> rows = this.vectorValue().getValue();
                if (rows != null) {
                    rows.remove(this.currentRow);
                }
                return true;
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
        return false;
    }

    @Override
    public void refreshKeyValue() {
        try {
            this.client().throwSentinelException();
            long card = this.client().vcard(this.dbIndex(), this.key());
            int dimension = (int) this.client().vdim(this.dbIndex(), this.key());
            List<ShellRespVectorSetValue.RespVectorRow> rows = new java.util.ArrayList<>();
            if (card > 0) {
                List<String> members = this.client().vrandmember(this.dbIndex(), this.key(), (int) Math.min(card, Integer.MAX_VALUE));
                if (members != null) {
                    for (String member : members) {
                        List<Double> vector = this.client().vemb(this.dbIndex(), this.key(), member);
                        String attributes = this.client().vgetattr(this.dbIndex(), this.key(), member);
                        rows.add(new ShellRespVectorSetValue.RespVectorRow(member, ShellRespVectorUtil.formatVector(vector), attributes));
                    }
                }
            }
            this.value.valueOfVector(dimension, rows);
            // 清空未保存的数据
            this.clearData();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public ShellRespVectorSetValue.RespVectorRow rawValue() {
        return this.currentRow;
    }

    @Override
    public boolean reloadRow() {
        try {
            if (this.currentRow == null) {
                return false;
            }
            String member = this.currentRow.getValue();
            List<Double> vector = this.client().vemb(this.dbIndex(), this.key(), member);
            if (vector == null || vector.isEmpty()) {
                return false;
            }
            String attributes = this.client().vgetattr(this.dbIndex(), this.key(), member);
            this.currentRow.setVector(ShellRespVectorUtil.formatVector(vector));
            this.currentRow.setAttributes(attributes);
            return true;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
            return false;
        }
    }

    @Override
    public boolean isDataTooBig() {
        Object o = this.data();
        if (o instanceof ShellRespVectorSetValue.RespVectorRow r) {
            String s = r.getVector();
            if (s != null) {
                if (s.length() > DATA_MAX) {
                    return true;
                }
                if (s.lines().anyMatch(l -> l.length() > LINE_MAX)) {
                    return true;
                }
            }
            String attr = r.getAttributes();
            if (attr != null && (attr.length() > DATA_MAX || attr.lines().anyMatch(l -> l.length() > LINE_MAX))) {
                return true;
            }
            String member = r.getValue();
            return member != null && member.length() > DATA_MAX;
        }
        return false;
    }
}
