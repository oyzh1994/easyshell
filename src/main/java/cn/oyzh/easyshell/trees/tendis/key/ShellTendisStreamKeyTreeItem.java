package cn.oyzh.easyshell.trees.tendis.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.tendis.key.ShellTendisKey;
import cn.oyzh.easyshell.tendis.key.ShellTendisStreamValue;

import cn.oyzh.fx.plus.information.MessageBox;
import redis.clients.jedis.resps.StreamEntry;

import java.util.List;

/**
 * tendis stream类型键节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisStreamKeyTreeItem extends ShellTendisRowKeyTreeItem<ShellTendisStreamValue.TendisStreamRow> {

    /**
     * 构造stream类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellTendisStreamKeyTreeItem(ShellTendisKey value, ShellTendisKeysTreeItem keysItem) {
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
    public ShellTendisStreamValue.TendisStreamRow rawValue() {
        return this.currentRow;
    }
}
