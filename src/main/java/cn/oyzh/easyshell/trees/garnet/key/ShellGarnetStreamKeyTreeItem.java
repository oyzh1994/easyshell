package cn.oyzh.easyshell.trees.garnet.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.garnet.key.ShellGarnetKey;
import cn.oyzh.easyshell.garnet.key.ShellGarnetStreamValue;

import cn.oyzh.fx.plus.information.MessageBox;
import redis.clients.jedis.resps.StreamEntry;

import java.util.List;

/**
 * garnet stream类型键节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetStreamKeyTreeItem extends ShellGarnetRowKeyTreeItem<ShellGarnetStreamValue.GarnetStreamRow> {

    /**
     * 构造stream类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellGarnetStreamKeyTreeItem(ShellGarnetKey value, ShellGarnetKeysTreeItem keysItem) {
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
        List<StreamEntry> value = this.client().xrange(this.dbIndex(), this.key());
        this.value.valueOfStream(value);
        this.clearData();
    }

    @Override
    public ShellGarnetStreamValue.GarnetStreamRow rawValue() {
        return this.currentRow;
    }
}
