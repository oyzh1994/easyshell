package cn.oyzh.easyshell.trees.connect;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdViewFactory;
import cn.oyzh.easyshell.util.iris.ShellIrisViewFactory;
import cn.oyzh.easyshell.util.dameng.ShellDamengViewFactory;
import cn.oyzh.easyshell.util.db2.ShellDb2ViewFactory;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbViewFactory;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseViewFactory;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxViewFactory;
import cn.oyzh.easyshell.util.mongo.ShellMongoViewFactory;
import cn.oyzh.easyshell.util.mysql.ShellMysqlViewFactory;
import cn.oyzh.easyshell.util.tidb.ShellTidbViewFactory;
import cn.oyzh.easyshell.util.dolt.ShellDoltViewFactory;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlViewFactory;
import cn.oyzh.easyshell.util.oracle.ShellOracleViewFactory;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlViewFactory;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussViewFactory;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseViewFactory;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBViewFactory;
import cn.oyzh.easyshell.util.redis.ShellRedisViewFactory;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteViewFactory;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseViewFactory;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineViewFactory;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBViewFactory;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbViewFactory;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbViewFactory;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbViewFactory;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixViewFactory;
import cn.oyzh.easyshell.util.hive.ShellHiveViewFactory;
import cn.oyzh.easyshell.util.trino.ShellTrinoViewFactory;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbViewFactory;
import cn.oyzh.easyshell.util.derby.ShellDerbyViewFactory;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerViewFactory;
import cn.oyzh.easyshell.util.valkey.ShellValkeyViewFactory;
import cn.oyzh.easyshell.util.tendis.ShellTendisViewFactory;
import cn.oyzh.easyshell.util.garnet.ShellGarnetViewFactory;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksViewFactory;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyViewFactory;
import cn.oyzh.easyshell.util.zk.ShellZKViewFactory;
import cn.oyzh.easyshell.wsl.ShellWslOptions;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.MoveSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * shell连接节点
 *
 * @author oyzh
 * @since 2025-02-14
 */
public class ShellConnectTreeItem extends RichTreeItem<ShellConnectTreeItemValue> {

    /**
     * shell信息
     */
    private ShellConnect value;

    /**
     * 获取shell信息
     *
     * @return shell信息
     */
    public ShellConnect value() {
        return value;
    }

    /**
     * shell连接存储
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * 构造连接节点
     *
     * @param value    连接信息
     * @param treeView 树视图
     */
    public ShellConnectTreeItem(ShellConnect value, RichTreeView treeView) {
        super(treeView);
        this.value(value);
    }

    @Override
    public ShellConnectTreeView getTreeView() {
        return (ShellConnectTreeView) super.getTreeView();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem openConnect = MenuItemHelper.openConnect(this::onPrimaryDoubleClick);
        items.add(openConnect);
        if (this.isSSHType()) {
            FXMenuItem openSFTP = MenuItemHelper.openSFTP(this::openSFTP);
            items.add(openSFTP);
        }
        FXMenuItem editConnect = MenuItemHelper.editConnect(this::editConnect);
        items.add(editConnect);
        FXMenuItem renameConnect = MenuItemHelper.renameConnect(this::rename);
        items.add(renameConnect);
        FXMenuItem copyInfo = MenuItemHelper.copyInfo(this::copyInfo);
        items.add(copyInfo);
        FXMenuItem cloneConnect = MenuItemHelper.cloneConnect(this::cloneConnect);
        items.add(cloneConnect);
        FXMenuItem deleteConnect = MenuItemHelper.deleteConnect(this::delete);
        items.add(deleteConnect);
        items.add(MenuItemHelper.separator());
        if (this.value.isFileType()) {
            FXMenuItem transportFile = MenuItemHelper.transportFile(() -> {
                ShellViewFactory.fileTransport(this.value);
            });
            items.add(transportFile);
        } else if (this.isValkeyType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellValkeyViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
            FXMenuItem importData = MenuItemHelper.importData(() -> {
                ShellValkeyViewFactory.importData(this.value, null);
            });
            items.add(importData);
            FXMenuItem exportData = MenuItemHelper.exportData(() -> {
                ShellValkeyViewFactory.exportData(this.value, null);
            });
            items.add(exportData);
        } else if (this.isTendisType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellTendisViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
            FXMenuItem importData = MenuItemHelper.importData(() -> {
                ShellTendisViewFactory.importData(this.value, null);
            });
            items.add(importData);
            FXMenuItem exportData = MenuItemHelper.exportData(() -> {
                ShellTendisViewFactory.exportData(this.value, null);
            });
            items.add(exportData);
        } else if (this.isGarnetType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellGarnetViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
            FXMenuItem importData = MenuItemHelper.importData(() -> {
                ShellGarnetViewFactory.importData(this.value, null);
            });
            items.add(importData);
            FXMenuItem exportData = MenuItemHelper.exportData(() -> {
                ShellGarnetViewFactory.exportData(this.value, null);
            });
            items.add(exportData);
        } else if (this.isKVRocksType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellKVRocksViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
            FXMenuItem importData = MenuItemHelper.importData(() -> {
                ShellKVRocksViewFactory.importData(this.value, null);
            });
            items.add(importData);
            FXMenuItem exportData = MenuItemHelper.exportData(() -> {
                ShellKVRocksViewFactory.exportData(this.value, null);
            });
            items.add(exportData);
        } else if (this.isDragonflyType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellDragonflyViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
            FXMenuItem importData = MenuItemHelper.importData(() -> {
                ShellDragonflyViewFactory.importData(this.value, null);
            });
            items.add(importData);
            FXMenuItem exportData = MenuItemHelper.exportData(() -> {
                ShellDragonflyViewFactory.exportData(this.value, null);
            });
            items.add(exportData);
        } else if (this.isRedisType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellRedisViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
            FXMenuItem importData = MenuItemHelper.importData(() -> {
                ShellRedisViewFactory.importData(this.value, null);
            });
            items.add(importData);
            FXMenuItem exportData = MenuItemHelper.exportData(() -> {
                ShellRedisViewFactory.exportData(this.value, null);
            });
            items.add(exportData);
        } else if (this.isZKType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellZKViewFactory.transportData(this.value);
            });
            items.add(transportData);
            FXMenuItem importData = MenuItemHelper.importData(() -> {
                ShellZKViewFactory.importData(this.value);
            });
            items.add(importData);
            FXMenuItem exportData = MenuItemHelper.exportData(() -> {
                ShellZKViewFactory.exportData(this.value, null);
            });
            items.add(exportData);
        } else if (this.isMysqlType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellMysqlViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isMariadbType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellMariadbViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isTidbType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellTidbViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isDoltType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellDoltViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isGreatsqlType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellGreatsqlViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isOceanbaseType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellOceanbaseViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isPolardbxType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellPolardbxViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isMongoType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellMongoViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isFirebirdType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellFirebirdViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.value.isIrisType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellIrisViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isDamengType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellDamengViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isPostgresqlType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellPostgresqlViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isOpenGaussType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellOpenGaussViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isKingbaseType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellKingbaseViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isCockroachDBType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellCockroachDBViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isSqlServerType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellSqlServerViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isOracleType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellOracleViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isDb2Type()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellDb2ViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isSqliteType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellSqliteViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isH2Type()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellH2ViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isHsqldbType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellHsqldbViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isDerbyType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellDerbyViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isDuckdbType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellDuckdbViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isClickhouseType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellClickhouseViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isTdengineType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellTdengineViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isCrateDBType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellCrateDBViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isQuestdbType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellQuestdbViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isInfluxdbType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellInfluxdbViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isPhoenixType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellPhoenixViewFactory.transportData(this.value);
            });
            items.add(transportData);
        } else if (this.isHiveType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellHiveViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        } else if (this.isTrinoType()) {
            FXMenuItem transportData = MenuItemHelper.transportData(() -> {
                ShellTrinoViewFactory.transportData(this.value, null);
            });
            items.add(transportData);
        }
        // 处理分组移动
        List<ShellConnectGroupTreeItem> groupItems = this.getTreeView().getGroupItems();
        Menu moveTo = MenuItemHelper.menu(I18nHelper.moveTo(), new MoveSVGGlyph());
        if (CollectionUtil.isNotEmpty(groupItems)) {
            // for (ShellConnectGroupTreeItem item : groupItems) {
            //     MenuItem menuItem = MenuItemHelper.menuItem(item.getGroupName(), () -> this.moveTo(item));
            //     if (StringUtil.equals(this.getGroupId(), item.getGroupId())) {
            //         menuItem.setDisable(true);
            //     }
            //     moveTo.getItems().add(menuItem);
            // }
            ShellConnectManager manager = this.getTreeView().root();
            this.buildMoveToMenuItems(moveTo, manager);
            MenuItem rootItem = MenuItemHelper.menuItem(I18nHelper.hostList(), null, () -> this.moveTo(manager));
            moveTo.getItems().add(rootItem);
        } else {
            moveTo.setDisable(true);
        }
        items.add(moveTo);
        items.add(this.tagMenu());
        items.add(MenuItemHelper.separator());
        items.addAll(this.getTreeView().getMenuItems());
        return items;
    }

    /**
     * 标签菜单
     */
    private Menu tagMenu() {
        return ShellConnectTagMenu.create(this.value.getTags(), tags -> {
            String oldTags = this.value.getTags();
            this.value.setTags(tags);
            if (this.connectStore.update(this.value)) {
                this.refresh();
                return true;
            }
            this.value.setTags(oldTags);
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            return false;
        });
    }

    /**
     * 构建移动到菜单
     *
     * @param moveTo  移动到图标
     * @param manager 连接管理器
     */
    private void buildMoveToMenuItems(Menu moveTo, ShellConnectManager manager) {
        List<ShellConnectGroupTreeItem> groupItems = manager.getGroupItems();
        if (CollectionUtil.isEmpty(groupItems)) {
            return;
        }
        List<MenuItem> items = new ArrayList<>();
        for (ShellConnectGroupTreeItem item : groupItems) {
            List<ShellConnectGroupTreeItem> list = item.getGroupItems();
            if (CollectionUtil.isEmpty(list)) {
                MenuItem subMoveTo = MenuItemHelper.menuItem(item.getGroupName(), null, () -> this.moveTo(item));
                if (StringUtil.equals(this.getGroupId(), item.getGroupId())) {
                    subMoveTo.setDisable(true);
                }
                items.add(subMoveTo);
            } else {
                Menu subMoveTo = MenuItemHelper.menu(item.getGroupName(), null, () -> this.moveTo(item));
                if (StringUtil.equals(this.getGroupId(), item.getGroupId())) {
                    subMoveTo.setDisable(true);
                }
                items.add(subMoveTo);
                this.buildMoveToMenuItems(subMoveTo, item);
            }
        }
        moveTo.getItems().setAll(items);
    }

    /**
     * 移动到分组
     *
     * @param manager 连接管理器
     */
    private void moveTo(ShellConnectManager manager) {
        this.remove();
        manager.addConnectItem(this);
    }

    /**
     * 是否SSH类型
     *
     * @return 结果
     */
    public boolean isSSHType() {
        return value.isSSHType();
    }

    /**
     * 是否SFTP类型
     *
     * @return 结果
     */
    public boolean isSFTPType() {
        return value.isSFTPType();
    }

    /**
     * 是否FTP类型
     *
     * @return 结果
     */
    public boolean isFTPType() {
        return value.isFTPType();
    }

    /**
     * 是否本地类型
     *
     * @return 结果
     */
    public boolean isLocalType() {
        return value.isLocalType();
    }

    /**
     * 是否WSL类型
     *
     * @return 结果
     */
    public boolean isWslType() {
        return value.isWslType();
    }

    /**
     * 是否串口类型
     *
     * @return 结果
     */
    public boolean isSerialType() {
        return value.isSerialType();
    }

    /**
     * 是否Telnet类型
     *
     * @return 结果
     */
    public boolean isTelnetType() {
        return value.isTelnetType();
    }

    /**
     * 是否S3类型
     *
     * @return 结果
     */
    public boolean isS3Type() {
        return value.isS3Type();
    }

    /**
     * 是否SMB类型
     *
     * @return 结果
     */
    public boolean isSMBType() {
        return value.isSMBType();
    }

    /**
     * 是否RDP类型
     *
     * @return 结果
     */
    public boolean isRDPType() {
        return value.isRDPType();
    }

    /**
     * 是否VNC类型
     *
     * @return 结果
     */
    public boolean isVNCType() {
        return value.isVNCType();
    }

    /**
     * 是否Webdav类型
     *
     * @return 结果
     */
    public boolean isWebdavType() {
        return value.isWebdavType();
    }

    /**
     * 是否IPMI类型
     *
     * @return 结果
     */
    public boolean isIpmiType() {
        return value.isIpmiType();
    }

    /**
     * 是否Redis类型
     *
     * @return 结果
     */
    public boolean isRedisType() {
        return value.isRedisType();
    }

    /**
     * 是否Valkey类型
     *
     * @return 结果
     */
    public boolean isValkeyType() {
        return value.isValkeyType();
    }

    /**
     * 是否Tendis类型
     *
     * @return 结果
     */
    public boolean isTendisType() {
        return value.isTendisType();
    }

    /**
     * 是否Garnet类型
     *
     * @return 结果
     */
    public boolean isGarnetType() {
        return value.isGarnetType();
    }

    /**
     * 是否KVRocks类型
     *
     * @return 结果
     */
    public boolean isKVRocksType() {
        return value.isKVRocksType();
    }

    /**
     * 是否Dragonfly类型
     *
     * @return 结果
     */
    public boolean isDragonflyType() {
        return value.isDragonflyType();
    }

    /**
     * 是否Mysql类型
     *
     * @return 结果
     */
    public boolean isMysqlType() {
        return value.isMysqlType();
    }

    /**
     * 是否SQLite类型
     *
     * @return 结果
     */
    public boolean isSqliteType() {
        return value.isSqliteType();
    }

    /**
     * 是否通用 JDBC 类型
     *
     * @return 结果
     */
    public boolean isJdbcType() {
        return value.isJdbcType();
    }

    /**
     * 是否 Microsoft Access 类型
     *
     * @return 结果
     */
    public boolean isAccessType() {
        return value.isAccessType();
    }

    /**
     * 是否H2类型
     *
     * @return 结果
     */
    public boolean isH2Type() {
        return value.isH2Type();
    }

    /**
     * 是否HSQLDB类型
     *
     * @return 是否
     */
    public boolean isHsqldbType() {
        return value.isHsqldbType();
     }

    /**
     * 是否Apache Derby类型
     *
     * @return 结果
     */
    public boolean isDerbyType() {
        return value.isDerbyType();
    }

    /**
     * DuckDB type
     *
     * @return result
     */
    public boolean isDuckdbType() {
        return value.isDuckdbType();
    }

    /**
     * ClickHouse type
     *
     * @return result
     */
    public boolean isClickhouseType() {
        return value.isClickhouseType();
    }

    /**
     * 是否 TDengine 类型
     *
     * @return 结果
     */
    public boolean isTdengineType() {
        return value.isTdengineType();
    }

    /**
     * CockroachDB 类型
     *
     * @return 结果
     */
    public boolean isCockroachDBType() {
        return value.isCockroachDBType();
    }

    /**
     * CrateDB 类型
     *
     * @return 结果
     */
    public boolean isCrateDBType() {
        return value.isCrateDBType();
    }

    /**
     * QuestDB 类型
     *
     * @return 结果
     */
    public boolean isQuestdbType() {
        return value.isQuestdbType();
    }

    /**
     * 是否 InfluxDB 类型
     *
     * @return 结果
     */
    public boolean isInfluxdbType() {
        return value.isInfluxdbType();
    }

    /**
     * 是否 Phoenix 类型
     *
     * @return 结果
     */
    public boolean isPhoenixType() {
        return value.isPhoenixType();
    }

    /**
     * Hive 类型
     *
     * @return 结果
     */
    public boolean isHiveType() {
        return value.isHiveType();
    }

    /**
     * Trino 类型
     *
     * @return 结果
     */
    public boolean isTrinoType() {
        return value.isTrinoType();
    }

    /**
     * 是否MariaDB类型
     *
     * @return 结果
     */
    public boolean isMariadbType() {
        return value.isMariadbType();
    }

    /**
     * 是否TiDB类型
     *
     * @return 结果
     */
    public boolean isTidbType() {
        return value.isTidbType();
    }

    /**
     * 是否Dolt类型
     *
     * @return 结果
     */
    public boolean isDoltType() {
        return value.isDoltType();
    }

    /**
     * 是否GreatSQL类型
     *
     * @return 结果
     */
    public boolean isGreatsqlType() {
        return value.isGreatsqlType();
    }

    /**
     * 是否OceanBase类型
     *
     * @return 结果
     */
    public boolean isOceanbaseType() {
        return value.isOceanbaseType();
    }

    /**
     * 是否PolarDB-X类型
     *
     * @return 结果
     */
    public boolean isPolardbxType() {
        return value.isPolardbxType();
    }

    /**
     * 是否达梦类型
     *
     * @return 结果
     */
    public boolean isDamengType() {
        return value.isDamengType();
    }

    /**
     * 是否Firebird类型
     *
     * @return 结果
     */
    public boolean isFirebirdType() {
        return value.isFirebirdType();
    }

    public boolean isIrisType() {
        return value.isIrisType();
    }

    /**
     * 是否Oracle类型
     *
     * @return 结果
     */
    public boolean isOracleType() {
        return value.isOracleType();
    }

    /**
     * 是否DB2类型
     *
     * @return 结果
     */
    public boolean isDb2Type() {
        return value.isDb2Type();
    }

    /**
     * 是否PostgreSQL类型
     *
     * @return 结果
     */
    public boolean isPostgresqlType() {
        return value.isPostgresqlType();
    }

    /**
     * 是否OpenGauss类型
     *
     * @return 结果
     */
    public boolean isOpenGaussType() {
        return value.isOpenGaussType();
    }

    /**
     * 是否Kingbase类型
     *
     * @return 结果
     */
    public boolean isKingbaseType() {
        return value.isKingbaseType();
    }

    /**
     * 是否SQL Server类型
     *
     * @return 结果
     */
    public boolean isSqlServerType() {
        return value.isSqlServerType();
    }

    /**
     * 是否Mongo类型
     *
     * @return 结果
     */
    public boolean isMongoType() {
        return value.isMongoType();
    }

    /**
     * 是否Mosh类型
     *
     * @return 结果
     */
    public boolean isMoshType() {
        return value.isMoshType();
    }

    /**
     * 是否ZK类型
     *
     * @return 结果
     */
    public boolean isZKType() {
        return value.isZKType();
    }

    /**
     * 是否Rlogin类型
     *
     * @return 结果
     */
    public boolean isRloginType() {
        return value.isRloginType();
    }

    /**
     * 是否Rsh类型
     *
     * @return 结果
     */
    public boolean isRshType() {
        return value.isRshType();
    }

    @Override
    public void loadChild() {
        ShellEventUtil.connectionOpened(this.value);
        super.loadChild();
    }

    /**
     * 编辑连接
     */
    private void editConnect() {
        if (this.isSSHType()) {
            ShellViewFactory.updateSSHConnect(this.value);
        } else if (this.isLocalType()) {
            ShellViewFactory.updateLocalConnect(this.value);
        } else if (this.isWslType()) {
            ShellViewFactory.updateWslConnect(this.value);
        } else if (this.isTelnetType()) {
            ShellViewFactory.updateTelnetConnect(this.value);
        } else if (this.isSFTPType()) {
            ShellViewFactory.updateSFTPConnect(this.value);
        } else if (this.isFTPType()) {
            ShellViewFactory.updateFTPConnect(this.value);
        } else if (this.isS3Type()) {
            ShellViewFactory.updateS3Connect(this.value);
        } else if (this.isSerialType()) {
            ShellViewFactory.updateSerialConnect(this.value);
        } else if (this.isVNCType()) {
            ShellViewFactory.updateVNCConnect(this.value);
        } else if (this.isRloginType()) {
            ShellViewFactory.updateRLoginConnect(this.value);
        } else if (this.isRshType()) {
            ShellViewFactory.updateRshConnect(this.value);
        } else if (this.isSMBType()) {
            ShellViewFactory.updateSMBConnect(this.value);
        } else if (this.isValkeyType()) {
            ShellViewFactory.updateValkeyConnect(this.value);
        } else if (this.isTendisType()) {
            ShellViewFactory.updateTendisConnect(this.value);
        } else if (this.isGarnetType()) {
            ShellViewFactory.updateGarnetConnect(this.value);
        } else if (this.isKVRocksType()) {
            ShellViewFactory.updateKVRocksConnect(this.value);
        } else if (this.isDragonflyType()) {
            ShellViewFactory.updateDragonflyConnect(this.value);
        } else if (this.isRedisType()) {
            ShellViewFactory.updateRedisConnect(this.value);
        } else if (this.isZKType()) {
            ShellViewFactory.updateZKConnect(this.value);
        } else if (this.isRDPType()) {
            ShellViewFactory.updateRDPConnect(this.value);
        } else if (this.isWebdavType()) {
            ShellViewFactory.updateWebdavConnect(this.value);
        } else if (this.isIpmiType()) {
            ShellViewFactory.updateIpmiConnect(this.value);
        } else if (this.isMysqlType()) {
            ShellViewFactory.updateMysqlConnect(this.value);
        } else if (this.isSqliteType()) {
            ShellViewFactory.updateSqliteConnect(this.value);
        } else if (this.isAccessType()) {
            ShellViewFactory.updateAccessConnect(this.value);
        } else if (this.isDuckdbType()) {
            ShellViewFactory.updateDuckdbConnect(this.value);
        } else if (this.isClickhouseType()) {
            ShellViewFactory.updateClickhouseConnect(this.value);
        } else if (this.isCrateDBType()) {
            ShellViewFactory.updateCrateDBConnect(this.value);
        } else if (this.isTdengineType()) {
            ShellViewFactory.updateTdengineConnect(this.value);
        } else if (this.isQuestdbType()) {
            ShellViewFactory.updateQuestdbConnect(this.value);
        } else if (this.isInfluxdbType()) {
            ShellViewFactory.updateInfluxdbConnect(this.value);
        } else if (this.isPhoenixType()) {
            ShellViewFactory.updatePhoenixConnect(this.value);
        } else if (this.isHiveType()) {
            ShellViewFactory.updateHiveConnect(this.value);
        } else if (this.isTrinoType()) {
            ShellViewFactory.updateTrinoConnect(this.value);
        } else if (this.isJdbcType()) {
            ShellViewFactory.updateJdbcConnect(this.value);
        } else if (this.isH2Type()) {
            ShellViewFactory.updateH2Connect(this.value);
        } else if (this.isHsqldbType()) {
            ShellViewFactory.updateHsqldbConnect(this.value);
        } else if (this.isDerbyType()) {
            ShellViewFactory.updateDerbyConnect(this.value);
        } else if (this.isMariadbType()) {
            ShellViewFactory.updateMariadbConnect(this.value);
        } else if (this.isTidbType()) {
            ShellViewFactory.updateTidbConnect(this.value);
        } else if (this.isDoltType()) {
            ShellViewFactory.updateDoltConnect(this.value);
        } else if (this.isGreatsqlType()) {
            ShellViewFactory.updateGreatsqlConnect(this.value);
        } else if (this.isOceanbaseType()) {
            ShellViewFactory.updateOceanbaseConnect(this.value);
        } else if (this.isPolardbxType()) {
            ShellViewFactory.updatePolardbxConnect(this.value);
        } else if (this.isFirebirdType()) {
            ShellViewFactory.updateFirebirdConnect(this.value);
        } else if (this.value.isIrisType()) {
            ShellViewFactory.updateIrisConnect(this.value);
        } else if (this.isDamengType()) {
            ShellViewFactory.updateDamengConnect(this.value);
        } else if (this.isPostgresqlType()) {
            ShellViewFactory.updatePostgresqlConnect(this.value);
        } else if (this.isOpenGaussType()) {
            ShellViewFactory.updateOpenGaussConnect(this.value);
        } else if (this.isKingbaseType()) {
            ShellViewFactory.updateKingbaseConnect(this.value);
        } else if (this.isCockroachDBType()) {
            ShellViewFactory.updateCockroachDBConnect(this.value);
        } else if (this.isSqlServerType()) {
            ShellViewFactory.updateSqlServerConnect(this.value);
        } else if (this.isOracleType()) {
            ShellViewFactory.updateOracleConnect(this.value);
        } else if (this.isDb2Type()) {
            ShellViewFactory.updateDb2Connect(this.value);
        } else if (this.isMongoType()) {
            ShellViewFactory.updateMongoConnect(this.value);
        } else if (this.isMoshType()) {
            ShellViewFactory.updateMoshConnect(this.value);
        } else if (this.isHttpType()) {
            ShellViewFactory.updateHttpConnect(this.value);
        } else if (this.isEtcdType()) {
            ShellViewFactory.updateEtcdConnect(this.value);
        } else if (this.isMemcachedType()) {
            ShellViewFactory.updateMemcachedConnect(this.value);
        } else if (this.isMqttType()) {
            ShellViewFactory.updateMqttConnect(this.value);
        } else {
            ShellViewFactory.updateGenericConnect(this.value);
        }
    }

    /**
     * 是否 HTTP 类型
     *
     * @return 结果
     */
    public boolean isHttpType() {
        return this.value.isHttpType();
    }

    /**
     * 是否 etcd 类型
     *
     * @return 结果
     */
    public boolean isEtcdType() {
        return this.value.isEtcdType();
    }

    /**
     * 是否 memcached 类型
     *
     * @return 结果
     */
    public boolean isMemcachedType() {
        return this.value.isMemcachedType();
    }

    /**
     * 是否MQTT类型
     *
     * @return 结果
     */
    public boolean isMqttType() {
        return this.value.isMqttType();
    }

    // /**
    //  * 传输文件
    //  */
    // private void transportFile() {
    //     ShellViewFactory.fileTransport(this.value);
    // }

    /**
     * 复制信息
     */
    private void copyInfo() {
        if (this.value.isLocalType()) {
            return;
        }
        StringBuilder builder = new StringBuilder();
        builder.append(ShellI18nHelper.label(I18nHelper.protocol(), this.value.getType())).append("\n");
        if (this.isHttpType()) {
            if (StringUtil.isNotBlank(this.value.getRemark())) {
                builder.append(ShellI18nHelper.label(I18nHelper.remark(), this.value.getRemark())).append("\n");
            }
        } else if (this.isS3Type()) {
            builder.append(ShellI18nHelper.label(I18nHelper.host(), this.value.getHost())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.userName(), this.value.getUser())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.password(), this.value.getPassword())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.region(), this.value.getRegion())).append("\n");
//        } else if (this.isSMBType()) {
//            builder.append(ShellI18nHelper.label(I18nHelper.host(), this.value.hostIp())).append("\n");
//            builder.append(ShellI18nHelper.label(I18nHelper.port(), this.value.hostPort())).append("\n");
//            if (StringUtil.isNotBlank(this.value.getUser())) {
//                builder.append(ShellI18nHelper.label(I18nHelper.userName(), this.value.getUser())).append("\n");
//            }
//            if (StringUtil.isNotBlank(this.value.getPassword())) {
//                builder.append(ShellI18nHelper.label(I18nHelper.password(), this.value.getPassword())).append("\n");
//            }
//            if (StringUtil.isNotBlank(this.value.getSmbShareName())) {
//                builder.append(ShellI18nHelper.label(I18nHelper.shareName(), this.value.getSmbShareName())).append("\n");
//            }
//            if (StringUtil.isNotBlank(this.value.getDomain())) {
//                builder.append(ShellI18nHelper.label(I18nHelper.domain(), this.value.getDomain())).append("\n");
//            }
        } else if (this.isWslType()) {
            builder.append(ShellI18nHelper.label(I18nHelper.host(), this.value.getHost())).append("\n");
            if (StringUtil.isNotBlank(this.value.getUser())) {
                builder.append(ShellI18nHelper.label(I18nHelper.userName(), this.value.getUser())).append("\n");
            }
            String workingDir = ShellWslOptions.getWorkingDir(this.value);
            if (StringUtil.isNotBlank(workingDir)) {
                builder.append(ShellI18nHelper.label(I18nHelper.directory(), workingDir)).append("\n");
            }
        } else if (this.isSerialType()) {
            builder.append(ShellI18nHelper.label(I18nHelper.portName(), this.value.getSerialPortName())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.baudRate(), this.value.getSerialBaudRate())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.numDataBits(), this.value.getSerialNumDataBits())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.parityBits(), this.value.getSerialParityBits())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.numStopBits(), this.value.getSerialNumStopBits())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.flowControl(), this.value.getSerialFlowControl())).append("\n");
        } else if (this.isJdbcType()) {
            builder.append(ShellI18nHelper.label(I18nHelper.url(), ShellJdbcHelper.url(this.value))).append("\n");
            if (StringUtil.isNotBlank(this.value.getUser())) {
                builder.append(ShellI18nHelper.label(I18nHelper.userName(), this.value.getUser())).append("\n");
            }
            if (StringUtil.isNotBlank(this.value.getPassword())) {
                builder.append(ShellI18nHelper.label(I18nHelper.password(), this.value.getPassword())).append("\n");
            }
        } else {
            builder.append(ShellI18nHelper.label(I18nHelper.host(), this.value.hostIp())).append("\n");
            builder.append(ShellI18nHelper.label(I18nHelper.port(), this.value.hostPort())).append("\n");
            if ((this.isPostgresqlType()
                    || this.isOpenGaussType()
                    || this.isKingbaseType()
                    || this.isCockroachDBType()
                    || this.isSqlServerType())
                    && StringUtil.isNotBlank(this.value.getDatabase())) {
                builder.append(ShellI18nHelper.label(I18nHelper.database(), this.value.getDatabase())).append("\n");
            }
            if (StringUtil.isNotBlank(this.value.getUser())) {
                builder.append(ShellI18nHelper.label(I18nHelper.userName(), this.value.getUser())).append("\n");
            }
            if (StringUtil.isNotBlank(this.value.getPassword())) {
                builder.append(ShellI18nHelper.label(I18nHelper.password(), this.value.getPassword())).append("\n");
            }
            if (this.isSMBType()) {
                if (StringUtil.isNotBlank(this.value.getSmbShareName())) {
                    builder.append(ShellI18nHelper.label(I18nHelper.shareName(), this.value.getSmbShareName())).append("\n");
                }
                if (StringUtil.isNotBlank(this.value.getDomain())) {
                    builder.append(ShellI18nHelper.label(I18nHelper.domain(), this.value.getDomain())).append("\n");
                }
            }
        }
        String content = builder.substring(0, builder.lastIndexOf("\n"));
        if (!ClipboardUtil.copy(content)) {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    /**
     * 克隆连接
     */
    private void cloneConnect() {
        ShellConnect shellConnect = new ShellConnect();
        shellConnect.copy(this.value);
        shellConnect.setName(ShellI18nHelper.cloneName(this.value.getName()));
        if (this.connectStore.replace(shellConnect)) {
            this.connectManager().addConnect(shellConnect);
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    @Override
    public void delete() {
        if (MessageBox.confirm(ShellI18nHelper.confirmDelete(this.value().getName()), this.getWindow())) {
            // this.closeConnect(false);
            if (this.connectManager().delConnectItem(this)) {
                ShellEventUtil.connectDeleted(this.value);
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        }
    }

    @Override
    public void rename() {
        String connectName = MessageBox.prompt(I18nHelper.contentTip1(), this.value.getName(), this.getWindow());
        // 名称为null或者跟当前名称相同，则忽略
        if (connectName == null || Objects.equals(connectName, this.value.getName())) {
            return;
        }
        // 检查名称
        if (StringUtil.isBlank(connectName)) {
            MessageBox.warn(I18nHelper.contentCanNotEmpty(), this.getWindow());
            return;
        }
        this.value.setName(connectName);
        // 修改名称
        if (this.connectStore.update(this.value)) {
            this.setValue(new ShellConnectTreeItemValue(this));
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    /**
     * 设置值
     *
     * @param value ssh信息
     */
    public void value(ShellConnect value) {
        this.value = value;
        //        this.client = new ShellBaseSSHClient(value);
        //        this.client.addStateListener((observable, o, n) -> this.refresh());
        super.setValue(new ShellConnectTreeItemValue(this));
    }

    //    /**
    //     * 是否已连接
    //     *
    //     * @return 结果
    //     */
    //    public boolean isConnected() {
    //        return this.client != null && this.client.isConnected();
    //    }
    //
    //    /**
    //     * 是否连接中
    //     *
    //     * @return 结果
    //     */
    //    public boolean isConnecting() {
    //        return this.client != null && this.client.isConnecting();
    //    }

    /**
     * 获取当前父节点
     *
     * @return 父节点
     */
    public ShellConnectManager connectManager() {
        Object object = this.getParent();
        if (object instanceof ShellConnectManager connectManager) {
            return connectManager;
        }
        return null;
    }

    @Override
    public boolean allowDrag() {
        return true;
    }

    @Override
    public void onPrimaryDoubleClick() {
        //        if (!this.isConnected() && !this.isConnecting()) {
        //            this.connect();
        ShellEventUtil.connectionOpened(this.value);
        //        } else {
        //            super.onPrimaryDoubleClick();
        //        }
    }

    /**
     * 打开sftp
     */
    private void openSFTP() {
        ShellConnect connect = new ShellConnect();
        connect.copy(this.value);
        connect.setType("sftp");
        ShellEventUtil.connectionOpened(connect);
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        return this.value.getName();
    }

    /**
     * 获取连接唯一标识
     *
     * @return 连接唯一标识
     */
    public String getId() {
        return this.value.getId();
    }

    /**
     * 获取分组id
     *
     * @return 分组id
     */
    public String getGroupId() {
        return this.value.getGroupId();
    }
}
