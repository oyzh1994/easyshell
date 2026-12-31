package cn.oyzh.easyshell.tabs.cratedb.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * CrateDB 表选项面板。
 * <p>
 * 维护 CREATE TABLE 尾部内联表选项：CLUSTERED BY、PARTITIONED BY、分片数、副本数、列策略。
 * 现有表修改这些选项时由临时表重建流程落地；表注释 CrateDB 不支持，由表设计页隐藏注释页签。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXTextField clusteredBy;

    @FXML
    private FXTextField partitionedBy;

    @FXML
    private FXTextField numberOfShards;

    @FXML
    private FXTextField numberOfReplicas;

    @FXML
    private FXTextField columnPolicy;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        if (table instanceof CrateDBTable crateTable) {
            if (!newData && StringUtil.isNotBlank(crateTable.getDefinition())) {
                crateTable.loadTableOptions(crateTable.getDefinition());
            }
            this.clusteredBy.text(StringUtil.blankToDefault(crateTable.getClusteredBy(), ""));
            this.partitionedBy.text(StringUtil.blankToDefault(crateTable.getPartitionedBy(), ""));
            this.numberOfShards.text(StringUtil.blankToDefault(crateTable.getNumberOfShards(), ""));
            this.numberOfReplicas.text(StringUtil.blankToDefault(crateTable.getNumberOfReplicas(), ""));
            this.columnPolicy.text(StringUtil.blankToDefault(crateTable.getColumnPolicy(), newData ? "dynamic" : ""));
        } else {
            this.clusteredBy.text("");
            this.partitionedBy.text("");
            this.numberOfShards.text("");
            this.numberOfReplicas.text("");
            this.columnPolicy.text(newData ? "dynamic" : "");
        }
    }

    @Override
    public void apply(DBTable table) {
        if (!(table instanceof CrateDBTable crateTable)) {
            return;
        }
        String clusterValue = StringUtil.blankToDefault(this.clusteredBy.getTextTrim(), null);
        if (!Objects.equals(clusterValue, crateTable.getClusteredBy())) {
            crateTable.setClusteredBy(clusterValue);
        }
        String partitionValue = StringUtil.blankToDefault(this.partitionedBy.getTextTrim(), null);
        if (!Objects.equals(partitionValue, crateTable.getPartitionedBy())) {
            crateTable.setPartitionedBy(partitionValue);
        }
        String shardsValue = StringUtil.blankToDefault(this.numberOfShards.getTextTrim(), null);
        if (!Objects.equals(shardsValue, crateTable.getNumberOfShards())) {
            crateTable.setNumberOfShards(shardsValue);
        }
        String replicasValue = StringUtil.blankToDefault(this.numberOfReplicas.getTextTrim(), null);
        if (!Objects.equals(replicasValue, crateTable.getNumberOfReplicas())) {
            crateTable.setNumberOfReplicas(replicasValue);
        }
        String policyValue = StringUtil.blankToDefault(this.columnPolicy.getTextTrim(), null);
        if (!Objects.equals(policyValue, crateTable.getColumnPolicy())) {
            crateTable.setColumnPolicy(policyValue);
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.clusteredBy, listener);
        DBStatusListenerManager.bindListener(this.partitionedBy, listener);
        DBStatusListenerManager.bindListener(this.numberOfShards, listener);
        DBStatusListenerManager.bindListener(this.numberOfReplicas, listener);
        DBStatusListenerManager.bindListener(this.columnPolicy, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.clusteredBy, listener);
        DBStatusListenerManager.unbindListener(this.partitionedBy, listener);
        DBStatusListenerManager.unbindListener(this.numberOfShards, listener);
        DBStatusListenerManager.unbindListener(this.numberOfReplicas, listener);
        DBStatusListenerManager.unbindListener(this.columnPolicy, listener);
    }
}
