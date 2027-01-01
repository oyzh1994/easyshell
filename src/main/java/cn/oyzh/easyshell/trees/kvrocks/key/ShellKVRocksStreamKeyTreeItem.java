package cn.oyzh.easyshell.trees.kvrocks.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksKey;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksStreamValue;

import cn.oyzh.fx.plus.information.MessageBox;
import redis.clients.jedis.resps.StreamEntry;

import java.util.List;

/**
 * kvrocks stream类型键节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksStreamKeyTreeItem extends ShellKVRocksRowKeyTreeItem<ShellKVRocksStreamValue.KVRocksStreamRow> {

    /**
     * 构造stream类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellKVRocksStreamKeyTreeItem(ShellKVRocksKey value, ShellKVRocksKeysTreeItem keysItem) {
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
    public ShellKVRocksStreamValue.KVRocksStreamRow rawValue() {
        return this.currentRow;
    }
}
