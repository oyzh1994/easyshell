package cn.oyzh.easyshell.domain;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.ssh.domain.SSHTunneling;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * shell隧道配置
 *
 * @author oyzh
 * @since 2025-03-15
 */
@Table("t_tunneling_config")
public class ShellTunnelingConfig extends SSHTunneling implements Serializable {

    /**
     * id
     */
    @Column
    @PrimaryKey
    private String id;

    /**
     * 连接id
     *
     * @see ShellConnect
     */
    @Column
    private String iid;

    /**
     * 是否启用
     */
    @Column
    private Boolean enabled;

    /**
     * 获取连接id
     */
    public String getIid() {
        return iid;
    }

    /**
     * 设置连接id
     *
     * @param iid 参数
     */
    public void setIid(String iid) {
        this.iid = iid;
    }

    /**
     * 获取id
     */
    public String getId() {
        return id;
    }

    /**
     * 设置id
     *
     * @param id 标识
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 设置是否启用
     *
     * @param enabled 参数
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 是否启用
     */
    public boolean isEnabled() {
        return this.enabled == null || this.enabled;
    }

    /**
     * 获取启用状态开关
     *
     * @return 启用状态开关
     */
    @JSONField(serialize = false, deserialize = false)
    public FXToggleSwitch getEnabledStatus() {
        FXToggleSwitch toggleSwitch = new FXToggleSwitch();
        toggleSwitch.setSelected(this.isEnabled());
        toggleSwitch.selectedChanged((observable, oldValue, newValue) -> {
            this.setEnabled(newValue);
        });
        return toggleSwitch;
    }

    /**
     * 获取类型名称
     *
     * @return 类型名称
     */
    @JSONField(serialize = false, deserialize = false)
    public String getTypeName() {
        if (this.isLocalType()) {
            return I18nHelper.local();
        }
        if (this.isRemoteType()) {
            return I18nHelper.remote();
        }
        return I18nHelper.dynamic();
    }

    @Override
    public void copy(SSHTunneling t1) {
        super.copy(t1);
        if (t1 instanceof ShellTunnelingConfig config) {
            this.enabled = config.enabled;
        }
    }

    /**
     * 克隆配置
     *
     * @param configs 配置
     * @return 结果
     */
    public static List<ShellTunnelingConfig> clone(List<ShellTunnelingConfig> configs) {
        if (CollectionUtil.isEmpty(configs)) {
            return Collections.emptyList();
        }
        List<ShellTunnelingConfig> list = new ArrayList<>();
        for (ShellTunnelingConfig config : configs) {
            ShellTunnelingConfig tunnelingConfig = new ShellTunnelingConfig();
            tunnelingConfig.copy(config);
            list.add(tunnelingConfig);
        }
        return list;
    }
}
