package cn.oyzh.easyshell.trees.connect;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellConnectTag;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

import java.util.List;
import java.util.Locale;

/**
 * shell连接节点值
 *
 * @author oyzh
 * @since 2025-02-14
 */
public class ShellConnectTreeItemValue extends RichTreeItemValue {

    /**
     * 设置
     */
    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 构造连接节点值
     *
     * @param item 连接节点
     */
    public ShellConnectTreeItemValue(ShellConnectTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellConnectTreeItem item() {
        return (ShellConnectTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().value().getName();
    }

    @Override
    public String extra() {
        ShellConnect connect = this.item().value();
        String type = connect.getType();
        StringBuilder sb = new StringBuilder();
        if (this.setting.isConnectShowMoreInfo()) {
            if (StringUtil.isNotBlank(connect.getUser())) {
                sb.append(connect.getUser()).append("@");
            }
            if (StringUtil.isNotBlank(connect.getHost())) {
                sb.append(connect.getHost());
            }
        }
        if (this.setting.isConnectShowType()) {
            sb.append("@").append(type.toUpperCase(Locale.ROOT));
        }
        if (sb.toString().startsWith("@")) {
            return sb.substring(1);
        }
        if (!sb.isEmpty()) {
            return sb.toString();
        }
        return null;
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(ShellOsTypeComboBox.getGlyph(this.item().value().getOsType()));
        }
        return super.graphic();
    }

    @Override
    public Color extraColor() {
        if (this.item().isSSHType()) {
            return Color.valueOf("#2563EB");
        }
        if (this.item().isSFTPType()) {
            return Color.valueOf("#059669");
        }
        if (this.item().isFTPType()) {
            return Color.valueOf("#F97316");
        }
        if (this.item().isValkeyType()) {
            return Color.valueOf("#DC2626");
        }
        if (this.item().isTendisType()) {
            return Color.valueOf("#B91C1C");
        }
        if (this.item().isGarnetType()) {
            return Color.valueOf("#9F1239");
        }
        if (this.item().isKVRocksType()) {
            return Color.valueOf("#C2410C");
        }
        if (this.item().isDragonflyType()) {
            return Color.valueOf("#0F766E");
        }
        if (this.item().isRedisType()) {
            return Color.valueOf("#7C3AED");
        }
        if (this.item().isZKType()) {
            return Color.valueOf("#DB2777");
        }
        if (this.item().isEtcdType()) {
            return Color.valueOf("#0EA5E9");
        }
        if (this.item().isMemcachedType()) {
            return Color.valueOf("#16A34A");
        }
        if (this.item().isMqttType()) {
            return Color.valueOf("#7C3AED");
        }
        if (this.item().isSerialType()) {
            return Color.valueOf("#0891B2");
        }
        if (this.item().isRloginType()) {
            return Color.valueOf("#D97706");
        }
        if (this.item().isRshType()) {
            return Color.valueOf("#B45309");
        }
        if (this.item().isLocalType()) {
            return Color.valueOf("#166534");
        }
        if (this.item().isWslType()) {
            return Color.valueOf("#0284C7");
        }
        if (this.item().isTelnetType()) {
            return Color.valueOf("#5B21B6");
        }
        if (this.item().isS3Type()) {
            return Color.valueOf("#EC4899");
        }
        if (this.item().isSMBType()) {
            return Color.valueOf("#10B981");
        }
        if (this.item().isWebdavType()) {
            return Color.valueOf("#3B82F6");
        }
        if (this.item().isIpmiType()) {
            return Color.valueOf("#0D9488");
        }
        if (this.item().isVNCType()) {
            return Color.valueOf("#C2410C");
        }
        if (this.item().isRDPType()) {
            return Color.valueOf("#4F46E5");
        }
        if (this.item().isMysqlType()) {
            return Color.valueOf("#CA8A04");
        }
        if (this.item().isTidbType()) {
            return Color.valueOf("#E30C34");
        }
        if (this.item().isDoltType()) {
            return Color.valueOf("#1B7A57");
        }
        if (this.item().isGreatsqlType()) {
            return Color.valueOf("#1E6B3A");
        }
        if (this.item().isPostgresqlType()) {
            return Color.valueOf("#336791");
        }
        if (this.item().isOpenGaussType()) {
            return Color.valueOf("#1677FF");
        }
        if (this.item().isKingbaseType()) {
            return Color.valueOf("#1677FF");
        }
        if (this.item().isCockroachDBType()) {
            return Color.valueOf("#6933FF");
        }
        if (this.item().isSqlServerType()) {
            return Color.valueOf("#CC2927");
        }
        if (this.item().isOracleType()) {
            return Color.valueOf("#C74634");
        }
        if (this.item().isDb2Type()) {
            return Color.valueOf("#0F62FE");
        }
        if (this.item().isSqliteType()) {
            return Color.valueOf("#2563EB");
        }
        if (this.item().isAccessType()) {
            return Color.valueOf("#A4373A");
        }
        if (this.item().isDuckdbType()) {
            return Color.valueOf("#E0A800");
        }
        if (this.item().isClickhouseType()) {
            return Color.valueOf("#E0A800");
        }
        if (this.item().isCrateDBType()) {
            return Color.valueOf("#003B5C");
        }
        if (this.item().isTdengineType()) {
            return Color.valueOf("#2F6FED");
        }
        if (this.item().isQuestdbType()) {
            return Color.valueOf("#E4572E");
        }
        if (this.item().isInfluxdbType()) {
            return Color.valueOf("#22ADF6");
        }
        if (this.item().isPhoenixType()) {
            return Color.valueOf("#F58220");
        }
        if (this.item().isHiveType()) {
            return Color.valueOf("#FDEE21");
        }
        if (this.item().isTrinoType()) {
            return Color.valueOf("#DD00A1");
        }
        if (this.item().isJdbcType()) {
            return Color.valueOf("#0E7490");
        }
        if (this.item().isMariadbType()) {
            return Color.valueOf("#00758F");
        }
        if (this.item().isOceanbaseType()) {
            return Color.valueOf("#0B4F9C");
        }
        if (this.item().isPolardbxType()) {
            return Color.valueOf("#1D4ED8");
        }
        if (this.item().isMongoType()) {
            return Color.valueOf("#9F7AEA");
        }
        if (this.item().isMoshType()) {
            return Color.valueOf("#65A30D");
        }
        // B91C1C
        // 0E7490
        // 8B5CF6
        return Color.DARKGREY;
    }

    @Override
    public List<Color> tagColors() {
        return ShellConnectTag.colors(this.item().value().getTags());
    }
}
