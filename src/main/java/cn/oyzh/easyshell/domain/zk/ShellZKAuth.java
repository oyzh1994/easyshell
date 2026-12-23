package cn.oyzh.easyshell.domain.zk;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.store.zk.ShellZKAuthStore;
import cn.oyzh.easyshell.util.zk.ShellZKAuthUtil;
import cn.oyzh.fx.plus.gui.toggle.EnabledToggleSwitch;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * zk认证信息
 *
 * @author oyzh
 * @since 2025-09-04
 */
@Table("t_zk_auth")
public class ShellZKAuth implements ObjectComparator<ShellZKAuth>, ObjectCopier<ShellZKAuth>, Serializable {

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String uid;

    /**
     * iid
     *
     * @see cn.oyzh.easyshell.domain.ShellConnect
     */
    @Column
    private String iid;

    /**
     * 用户名
     */
    @Column
    private String user;

    /**
     * 密码
     */
    @Column
    private String password;

    /**
     * 是否启用
     */
    @Column
    private Boolean enable;

    /**
     * 构造函数
     */
    public ShellZKAuth() {
    }

    /**
     * 构造函数
     *
     * @param iid      连接id
     * @param user     用户名
     * @param password 密码
     */
    public ShellZKAuth(String iid, String user, String password) {
        this.iid = iid;
        this.user = user;
        this.password = password;
    }

    /**
     * 生成摘要
     *
     * @return 摘要信息
     */
    public String digest() {
        if (StringUtil.isBlank(this.getUser()) || StringUtil.isBlank(this.getPassword())) {
            return "";
        }
        return ShellZKAuthUtil.digest(this.getUser(), this.getPassword());
    }

    @Override
    public boolean compare(ShellZKAuth auth) {
        if (auth == null) {
            return false;
        }
        if (Objects.equals(this, auth)) {
            return true;
        }
        if (!Objects.equals(auth.user, this.user)) {
            return false;
        }
        return Objects.equals(auth.password, this.password);
    }

    @Override
    public void copy(ShellZKAuth auth) {
        this.iid = auth.iid;
        this.user = auth.user;
        this.enable = auth.enable;
        this.password = auth.password;
    }

    /**
     * 是否启用
     */
    public boolean isEnable() {
        return this.enable == null || this.enable;
    }

    /**
     * 获取数据id
     */
    public String getUid() {
        return uid;
    }

    /**
     * 设置数据id
     *
     * @param uid 参数
     */
    public void setUid(String uid) {
        this.uid = uid;
    }

    /**
     * 获取iid
     */
    public String getIid() {
        return iid;
    }

    /**
     * 设置iid
     *
     * @param iid 参数
     */
    public void setIid(String iid) {
        this.iid = iid;
    }

    /**
     * 获取用户名
     */
    public String getUser() {
        return user;
    }

    /**
     * 设置用户名
     *
     * @param user 用户
     */
    public void setUser(String user) {
        this.user = user;
    }

    /**
     * 获取密码
     */
    public String getPassword() {
        return password;
    }

    /**
     * 设置密码
     *
     * @param password 密码
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * 设置是否启用
     *
     * @param enable 参数
     */
    public void setEnable(Boolean enable) {
        this.enable = enable;
    }

    /**
     * 状态控件
     *
     * @return 状态控件
     */
    @JSONField(serialize = false, deserialize = false)
    public FXToggleSwitch getStatusControl() {
        EnabledToggleSwitch toggleSwitch = new EnabledToggleSwitch();
        toggleSwitch.setFontSize(11);
        toggleSwitch.setSelected(this.isEnable());
        toggleSwitch.selectedChanged((abs, o, n) -> {
            this.setEnable(n);
            ShellZKAuthStore.INSTANCE.replace(this);
        });
        return toggleSwitch;
    }

    /**
     * 克隆认证信息列表
     *
     * @param auths 认证信息列表
     * @return 克隆后的认证信息列表
     */
    public static List<ShellZKAuth> clone(List<ShellZKAuth> auths) {
        if (CollectionUtil.isEmpty(auths)) {
            return Collections.emptyList();
        }
        List<ShellZKAuth> list = new ArrayList<>();
        for (ShellZKAuth auth : auths) {
            ShellZKAuth zkAuth = new ShellZKAuth();
            zkAuth.copy(auth);
            list.add(zkAuth);
        }
        return list;
    }
}
