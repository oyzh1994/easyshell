package cn.oyzh.easyshell.fx.connect;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import cn.oyzh.fx.plus.converter.SimpleStringConverter;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;
import java.util.ArrayList;

/**
 * 连接输入框，可搜索
 *
 * @author oyzh
 * @since 2025-06-06
 */
public class ShellConnectTextField extends SelectTextFiled<ShellConnect> {

//    {
//        // 覆盖默认菜单
//        this.setContextMenu(FXContextMenu.EMPTY);
//        this.setTipText(I18nHelper.pleaseSelectConnect());
//    }

    /**
     * 连接列表
     */
    private List<ShellConnect> connects;

    // @Override
    // public ShellConnectTextFieldSkin skin() {
    //     return (ShellConnectTextFieldSkin) super.skin();
    // }
    //
    // @Override
    // protected ShellConnectTextFieldSkin createDefaultSkin() {
    //     if (this.getSkin() != null) {
    //         return (ShellConnectTextFieldSkin) this.getSkin();
    //     }
    //     return new ShellConnectTextFieldSkin(this);
    // }

    @Override
    protected boolean onTextChanged(String newValue) {
        if (!super.onTextChanged(newValue)) {
            return false;
        }
        // 隐藏弹窗
        if (StringUtil.isBlank(newValue)) {
            this.setItemList(this.connects);
            this.skin().showPopup();
            return false;
        }
        // 过滤内容
        List<ShellConnect> newList = this.connects.stream()
                .filter(t -> StringUtil.containsIgnoreCase(t.getName(), newValue))
                .toList();
        // 设置内容
        this.setItemList(newList);
        // 内容为空，隐藏弹窗
        if (newList.isEmpty()) {
            this.skin().hidePopup();
        } else {
            this.skin().showPopup();
        }
        return true;
    }

    /**
     * 移除内容
     *
     * @param connect 连接
     */
    public void removeItem(ShellConnect connect) {
        this.connects.removeIf(c -> StringUtil.equals(c.getId(), connect.getId()));
        this.skin().setItemList(this.connects);
    }

    /**
     * 过滤模式
     * ssh ssh连接
     * file ssh、sftp、ftp连接
     * term ssh、local、串口、telnet、rlogin、rsh连接
     * zk zk连接
     * mysql mysql连接
     * redis redis连接
     * mongo mongo连接
     * dameng dameng连接
     * postgresql postgresql连接
     * oracle oracle连接
     * sqlite sqlite
     * ipmi ipmi连接
     * wsl wsl连接
     * all 全部连接
     */
    private String filterMode = "ssh";

    /**
     * 获取过滤模式
     *
     * @return 过滤模式
     */
    public String getFilterMode() {
        return filterMode;
    }

    /**
     * 设置过滤模式
     *
     * @param filterMode 过滤模式
     */
    public void setFilterMode(String filterMode) {
        this.filterMode = filterMode;
        if (this.connects != null) {
            this.loadConnects();
        }
    }

    /**
     * 加载连接
     */
    protected void loadConnects() {
        ShellConnectStore store = ShellConnectStore.INSTANCE;
        if (ShellPrototype.SSH.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadSSHType();
        } else if ("file".equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadFileType();
        } else if ("term".equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadTermType();
        } else if ("resp".equalsIgnoreCase(this.filterMode)) {
            this.connects = new ArrayList<>();
            this.connects.addAll(store.loadRedisType());
            this.connects.addAll(store.loadValkeyType());
            this.connects.addAll(store.loadTendisType());
            this.connects.addAll(store.loadGarnetType());
            this.connects.addAll(store.loadKVRocksType());
            this.connects.addAll(store.loadDiceDBType());
            this.connects.addAll(store.loadDragonflyType());
        } else if (ShellPrototype.REDIS.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadRedisType();
        } else if (ShellPrototype.VALKEY.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadValkeyType();
        } else if (ShellPrototype.TENDIS.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadTendisType();
        } else if (ShellPrototype.GARNET.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadGarnetType();
        } else if (ShellPrototype.KVROCKS.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadKVRocksType();
        } else if (ShellPrototype.DICEDB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadDiceDBType();
        } else if (ShellPrototype.DRAGONFLY.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadDragonflyType();
        } else if (ShellPrototype.ZOOKEEPER.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadZKType();
        } else if (ShellPrototype.MYSQL.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadMysqlType();
        } else if (ShellPrototype.MARIADB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadMariadbType();
        } else if (ShellPrototype.TIDB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadTidbType();
        } else if (ShellPrototype.DOLT.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadDoltType();
        } else if (ShellPrototype.GREATSQL.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadGreatsqlType();
        } else if (ShellPrototype.OCEANBASE.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadOceanbaseType();
        } else if (ShellPrototype.POLARDBX.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadPolardbxType();
        } else if (ShellPrototype.SQLITE.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadSqliteType();
        } else if (ShellPrototype.ACCESS.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadAccessType();
        } else if (ShellPrototype.DUCKDB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadDuckdbType();
        } else if (ShellPrototype.CLICKHOUSE.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadClickhouseType();
        } else if (ShellPrototype.TDENGINE.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadTdengineType();
        } else if (ShellPrototype.CRATEDB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadCrateDBType();
        } else if (ShellPrototype.JDBC.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadJdbcType();
        } else if (ShellPrototype.H2.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadH2Type();
        } else if (ShellPrototype.HSQLDB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadHsqldbType();
        } else if (ShellPrototype.DERBY.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadDerbyType();
        } else if (ShellPrototype.MONGO.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadMongoType();
        } else if (ShellPrototype.DAMENG.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadDamengType();
        } else if (ShellPrototype.FIREBIRD.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadFirebirdType();
        } else if (ShellPrototype.QUESTDB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadQuestdbType();
        } else if (ShellPrototype.PHOENIX.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadPhoenixType();
        } else if (ShellPrototype.HIVE.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadHiveType();
        } else if (ShellPrototype.IRIS.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadIrisType();
        } else if (ShellPrototype.POSTGRESQL.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadPostgresqlType();
        } else if (ShellPrototype.OPENGAUSS.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadOpenGaussType();
        } else if (ShellPrototype.KINGBASE.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadKingbaseType();
        } else if (ShellPrototype.COCKROACHDB.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadCockroachDBType();
        } else if (ShellPrototype.SQLSERVER.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadSqlServerType();
        } else if (ShellPrototype.ORACLE.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadOracleType();
        } else if (ShellPrototype.DB2.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadDb2Type();
        } else if (ShellPrototype.IPMI.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadIpmiType();
        } else if (ShellPrototype.WSL.equalsIgnoreCase(this.filterMode)) {
            this.connects = store.loadWslType();
        } else {
            this.connects = store.load();
        }
        this.setItemList(this.connects);
    }

    @Override
    public void initNode() {
        this.loadConnects();
        this.tipText(I18nHelper.pleaseSelectConnect());
        this.skin().setConverter(new SimpleStringConverter<>() {
            @Override
            public String toString(ShellConnect o) {
                if (o == null) {
                    return "";
                }
                return o.getName();
            }
        });
        super.initNode();
    }
}
