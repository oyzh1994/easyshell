package cn.oyzh.easyshell.trees.resp.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.resp.key.ShellRespKey;
import cn.oyzh.easyshell.resp.key.ShellRespStreamValue;

import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.easyshell.resp.ShellRespStreamEntry;

import java.util.List;

/**
 * resp stream类型键节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespStreamKeyTreeItem extends ShellRespRowKeyTreeItem<ShellRespStreamValue.RespStreamRow> {

    /**
     * 构造stream类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellRespStreamKeyTreeItem(ShellRespKey value, ShellRespKeysTreeItem keysItem) {
        super(value, keysItem);
    }

    @Override
    public boolean deleteRow() {
        try {
            long count = this.client().xdel(this.dbIndex(), this.key(), this.currentRow.getStreamId());
            if (count > 0) {
                this.rows().remove(this.currentRow);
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
        List<ShellRespStreamEntry> value = this.client().xrange(this.dbIndex(), this.key());
        this.value.valueOfStream(value);
        this.clearData();
    }

    @Override
    public ShellRespStreamValue.RespStreamRow rawValue() {
        return this.currentRow;
    }
}
