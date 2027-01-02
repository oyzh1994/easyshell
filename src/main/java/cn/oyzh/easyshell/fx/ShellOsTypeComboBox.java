package cn.oyzh.easyshell.fx;
import java.util.Locale;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.svg.glyph.os.AppleSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.ArchSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.CentosSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.DebianSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.DeepinSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.FedoraSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.FreebsdSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.LinuxSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.MintSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.RaspberrypiSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.RedhatSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.UbuntuSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.os.WindowsSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.other.AlibabaCloudSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.other.HuaweiCloudSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.other.MinioSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.other.TencentCloudSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.EtcdSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.MemcachedSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.MqttSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.FTPSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.MoshSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.RDPSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.RLoginSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.S3SVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.SFTPSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.SMBSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.SerialPortSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.TelnetSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.VNCSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.protocol.WebdavSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.RedisSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.JdbcSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.ValkeySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.TendisSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.GarnetSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.KVRocksSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.DragonflySVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.zk.ZookeeperSVGGlyph;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DamengSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.FirebirdSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.IrisSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PostgreSQLSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.KingbaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CockroachDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.OpenGuassSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.OracleSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DB2SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.MariadbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.OceanbaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.OracleSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DB2SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.MariadbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PolardbxSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.MongodbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.MysqlSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TidbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DoltSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.GreatsqlSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.AccessSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DuckdbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ClickhouseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CrateDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TDengineSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.QuestDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TrinoSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PhoenixSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.HiveSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SqliteSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.H2SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.HSqlDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DerbySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SqlServerSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.HttpSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.IpmiSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.RshSVGGlyph;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.util.Callback;

/**
 * shell 系统、协议、应用类型选择框
 *
 * @author oyzh
 * @since 2025-03-27
 */
public class ShellOsTypeComboBox extends FXComboBox<String> {

    @Override
    public void initNode() {
        this.addItem("Ubuntu");
        this.addItem("Centos");
        this.addItem("Debian");
        this.addItem("Arch");
        this.addItem("Raspberrypi");
        this.addItem("Deepin");
        this.addItem("Freebsd");
        this.addItem("Fedora");
        this.addItem("Redhat");
        this.addItem("Mint");
        this.addItem("Linux");
        this.addItem("Macos");
        this.addItem("Windows");
        this.addItem(ShellPrototype.SFTP);
        this.addItem(ShellPrototype.FTP);
        this.addItem(ShellPrototype.S3);
        this.addItem(ShellPrototype.VNC);
        this.addItem(ShellPrototype.RDP);
        this.addItem(ShellPrototype.SMB);
        this.addItem(ShellPrototype.MINIO);
        this.addItem(ShellPrototype.REDIS);
        this.addItem(ShellPrototype.VALKEY);
        this.addItem(ShellPrototype.TENDIS);
        this.addItem(ShellPrototype.GARNET);
        this.addItem(ShellPrototype.KVROCKS);
        this.addItem(ShellPrototype.DRAGONFLY);
        this.addItem(ShellPrototype.RLOGIN);
        this.addItem(ShellPrototype.RSH);
        this.addItem(ShellPrototype.WEBDAV);
        this.addItem(ShellPrototype.IPMI);
        this.addItem(ShellPrototype.TELNET);
        this.addItem(ShellPrototype.ZOOKEEPER);
        this.addItem(ShellPrototype.SERIAL);
        this.addItem(ShellPrototype.MYSQL);
        this.addItem(ShellPrototype.MARIADB);
        this.addItem(ShellPrototype.TIDB);
        this.addItem(ShellPrototype.DOLT);
        this.addItem(ShellPrototype.GREATSQL);
        this.addItem(ShellPrototype.OCEANBASE);
        this.addItem(ShellPrototype.POLARDBX);
        this.addItem(ShellPrototype.SQLITE);
        this.addItem(ShellPrototype.ACCESS);
        this.addItem(ShellPrototype.DUCKDB);
        this.addItem(ShellPrototype.CLICKHOUSE);
        this.addItem(ShellPrototype.CRATEDB);
        this.addItem(ShellPrototype.TDENGINE);
        this.addItem(ShellPrototype.QUESTDB);
        this.addItem(ShellPrototype.INFLUXDB);
        this.addItem(ShellPrototype.PHOENIX);
        this.addItem(ShellPrototype.HIVE);
        this.addItem(ShellPrototype.TRINO);
        this.addItem(ShellPrototype.JDBC);
        this.addItem(ShellPrototype.H2);
        this.addItem(ShellPrototype.HSQLDB);
        this.addItem(ShellPrototype.DERBY);
        this.addItem(ShellPrototype.MONGO);
        this.addItem(ShellPrototype.MOSH);
        this.addItem(ShellPrototype.DAMENG);
        this.addItem(ShellPrototype.FIREBIRD);
        this.addItem(ShellPrototype.IRIS);
        this.addItem(ShellPrototype.POSTGRESQL);
        this.addItem(ShellPrototype.OPENGAUSS);
        this.addItem(ShellPrototype.KINGBASE);
        this.addItem(ShellPrototype.COCKROACHDB);
        this.addItem(ShellPrototype.SQLSERVER);
        this.addItem(ShellPrototype.ORACLE);
        this.addItem(ShellPrototype.DB2);
        this.addItem(ShellPrototype.HTTP);
        this.addItem(ShellPrototype.ETCD);
        this.addItem(ShellPrototype.MQTT);
        this.addItem(ShellPrototype.MEMCACHED);
        this.addItem(ShellPrototype.WSL);
        this.addItem("Alibaba Cloud");
        this.addItem("Tencent Cloud");
        this.addItem("Huawei Cloud");
        // 设置单元格工厂
        this.cellFactory(new Callback<>() {
            @Override
            public ListCell<String> call(ListView<String> param) {
                return new ListCell<>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                            setGraphic(null);
                        } else {
                            setText(item);
                            setGraphic(getGlyph(item));
                        }
                    }
                };
            }
        });
        // 设置显示在下拉框中的单元格
        this.setButtonCell(this.getCellFactory().call(null));
        super.initNode();
    }

    /**
     * 根据类型选择对应项
     *
     * @param type 类型
     */
    public void selectType(String type) {
        if (StringUtil.equalsIgnoreCase(type, ShellPrototype.SFTP)) {
            super.select(ShellPrototype.SFTP);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.FTP)) {
            super.select(ShellPrototype.FTP);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.SMB)) {
            super.select(ShellPrototype.SMB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.VNC)) {
            super.select(ShellPrototype.VNC);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.S3)) {
            super.select(ShellPrototype.S3);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.TELNET)) {
            super.select(ShellPrototype.TELNET);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.SERIAL)) {
            super.select(ShellPrototype.SERIAL);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.RLOGIN)) {
            super.select(ShellPrototype.RLOGIN);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.RSH)) {
            super.select(ShellPrototype.RSH);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.MINIO)) {
            super.select(ShellPrototype.MINIO);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.REDIS)) {
            super.select(ShellPrototype.REDIS);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.VALKEY)) {
            super.select(ShellPrototype.VALKEY);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.TENDIS)) {
            super.select(ShellPrototype.TENDIS);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.GARNET)) {
            super.select(ShellPrototype.GARNET);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.KVROCKS)) {
            super.select(ShellPrototype.KVROCKS);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.DRAGONFLY)) {
            super.select(ShellPrototype.DRAGONFLY);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.ZOOKEEPER)) {
            super.select(ShellPrototype.ZOOKEEPER);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.RDP)) {
            super.select(ShellPrototype.RDP);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.WEBDAV)) {
            super.select(ShellPrototype.WEBDAV);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.IPMI)) {
            super.select(ShellPrototype.IPMI);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.MYSQL)) {
            super.select(ShellPrototype.MYSQL);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.MARIADB)) {
            super.select(ShellPrototype.MARIADB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.TIDB)) {
            super.select(ShellPrototype.TIDB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.DOLT)) {
            super.select(ShellPrototype.DOLT);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.GREATSQL)) {
            super.select(ShellPrototype.GREATSQL);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.OCEANBASE)) {
            super.select(ShellPrototype.OCEANBASE);
        } else if (StringUtil.equalsAnyIgnoreCase(type, ShellPrototype.POLARDBX, "Polardb")) {
            // 兼容旧版本持久化的连接类型 "Polardb"
            super.select(ShellPrototype.POLARDBX);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.SQLITE)) {
            super.select(ShellPrototype.SQLITE);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.ACCESS)) {
            super.select(ShellPrototype.ACCESS);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.DUCKDB)) {
            super.select(ShellPrototype.DUCKDB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.CLICKHOUSE)) {
            super.select(ShellPrototype.CLICKHOUSE);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.CRATEDB)) {
            super.select(ShellPrototype.CRATEDB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.TDENGINE)) {
            super.select(ShellPrototype.TDENGINE);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.QUESTDB)) {
            super.select(ShellPrototype.QUESTDB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.INFLUXDB)) {
            super.select(ShellPrototype.INFLUXDB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.PHOENIX)) {
            super.select(ShellPrototype.PHOENIX);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.HIVE)) {
            super.select(ShellPrototype.HIVE);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.TRINO)) {
            super.select(ShellPrototype.TRINO);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.JDBC)) {
            super.select(ShellPrototype.JDBC);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.H2)) {
            super.select(ShellPrototype.H2);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.HSQLDB)) {
            super.select(ShellPrototype.HSQLDB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.DERBY)) {
            super.select(ShellPrototype.DERBY);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.MONGO)) {
            super.select(ShellPrototype.MONGO);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.MOSH)) {
            super.select(ShellPrototype.MOSH);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.DAMENG)) {
            super.select(ShellPrototype.DAMENG);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.FIREBIRD)) {
            super.select(ShellPrototype.FIREBIRD);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.IRIS)) {
            super.select(ShellPrototype.IRIS);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.POSTGRESQL)) {
            super.select(ShellPrototype.POSTGRESQL);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.OPENGAUSS)) {
            super.select(ShellPrototype.OPENGAUSS);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.KINGBASE)) {
            super.select(ShellPrototype.KINGBASE);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.COCKROACHDB)) {
            super.select(ShellPrototype.COCKROACHDB);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.SQLSERVER)) {
            super.select(ShellPrototype.SQLSERVER);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.ORACLE)) {
            super.select(ShellPrototype.ORACLE);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.DB2)) {
            super.select(ShellPrototype.DB2);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.HTTP)) {
            super.select(ShellPrototype.HTTP);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.ETCD)) {
            super.select(ShellPrototype.ETCD);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.MQTT)) {
            super.select(ShellPrototype.MQTT);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.MEMCACHED)) {
            super.select(ShellPrototype.MEMCACHED);
        } else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.WSL)) {
            super.select(ShellPrototype.WSL);
        } else {
            super.select(type);
        }
    }

    /**
     * 获取指定名称对应的图标
     *
     * @param name 名称
     * @return 对应的图标
     */
    public static SVGGlyph getGlyph(String name) {
        if (StringUtil.isBlank(name)) {
            return new LinuxSVGGlyph();
        }
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "macos" -> new AppleSVGGlyph();
            case "ubuntu" -> new UbuntuSVGGlyph();
            case "centos" -> new CentosSVGGlyph();
            case "windows" -> new WindowsSVGGlyph();
            case "arch" -> new ArchSVGGlyph();
            case "mint" -> new MintSVGGlyph();
            case "raspberrypi" -> new RaspberrypiSVGGlyph();
            case "redhat" -> new RedhatSVGGlyph();
            case "debian" -> new DebianSVGGlyph();
            case "deepin" -> new DeepinSVGGlyph();
            case "freebsd" -> new FreebsdSVGGlyph();
            case "fedora" -> new FedoraSVGGlyph();
            case "sftp" -> new SFTPSVGGlyph();
            case "ftp" -> new FTPSVGGlyph();
            case "smb" -> new SMBSVGGlyph();
            case "vnc" -> new VNCSVGGlyph();
            case "s3" -> new S3SVGGlyph();
            case "telnet" -> new TelnetSVGGlyph();
            case "serial" -> new SerialPortSVGGlyph();
            case "rlogin" -> new RLoginSVGGlyph();
            case "rsh" -> new RshSVGGlyph();
            case "minio" -> new MinioSVGGlyph();
            case "alibaba cloud" -> new AlibabaCloudSVGGlyph();
            case "tencent cloud" -> new TencentCloudSVGGlyph();
            case "huawei cloud" -> new HuaweiCloudSVGGlyph();
            case "redis" -> new RedisSVGGlyph();
            case "valkey" -> new ValkeySVGGlyph();
            case "tendis" -> new TendisSVGGlyph();
            case "garnet" -> new GarnetSVGGlyph();
            case "kvrocks" -> new KVRocksSVGGlyph();
            case "dragonfly" -> new DragonflySVGGlyph();
            case "zk", "zookeeper" -> new ZookeeperSVGGlyph();
            case "rdp" -> new RDPSVGGlyph();
            case "webdav" -> new WebdavSVGGlyph();
            case "ipmi" -> new IpmiSVGGlyph();
            case "mysql" -> new MysqlSVGGlyph();
            case "mariadb" -> new MariadbSVGGlyph();
            case "tidb" -> new TidbSVGGlyph();
            case "dolt" -> new DoltSVGGlyph();
            case "greatsql" -> new GreatsqlSVGGlyph();
            case "oceanbase" -> new OceanbaseSVGGlyph();
            case "polardbx", "polardb" -> new PolardbxSVGGlyph();
            case "sqlite" -> new SqliteSVGGlyph();
            case "access" -> new AccessSVGGlyph();
            case "duckdb" -> new DuckdbSVGGlyph();
            case "clickhouse" -> new ClickhouseSVGGlyph();
            case "cratedb" -> new CrateDBSVGGlyph();
            case "tdengine" -> new TDengineSVGGlyph();
            case "questdb" -> new QuestDBSVGGlyph();
            case "influxdb" -> new InfluxDBSVGGlyph();
            case "phoenix" -> new PhoenixSVGGlyph();
            case "hive" -> new HiveSVGGlyph();
            case "trino" -> new TrinoSVGGlyph();
            case "jdbc", "generic-jdbc" -> new JdbcSVGGlyph();
            case "h2" -> new H2SVGGlyph();
            case "hsqldb" -> new HSqlDBSVGGlyph();
            case "derby" -> new DerbySVGGlyph();
            case "mongodb" -> new MongodbSVGGlyph();
            case "mosh" -> new MoshSVGGlyph();
            case "dameng" -> new DamengSVGGlyph();
            case "firebird" -> new FirebirdSVGGlyph();
            case "iris" -> new IrisSVGGlyph();
            case "postgresql" -> new PostgreSQLSVGGlyph();
            case "opengauss" -> new OpenGuassSVGGlyph();
            case "kingbase" -> new KingbaseSVGGlyph();
            case "cockroachdb" -> new CockroachDBSVGGlyph();
            case "sqlserver" -> new SqlServerSVGGlyph();
            case "oracle" -> new OracleSVGGlyph();
            case "db2" -> new DB2SVGGlyph();
            case "http" -> new HttpSVGGlyph();
            case "etcd" -> new EtcdSVGGlyph();
            case "mqttv3", "mqttv5", "mqtt" -> new MqttSVGGlyph();
            case "memcached" -> new MemcachedSVGGlyph();
            case "wsl", "ssh" -> new LinuxSVGGlyph();
            default -> new LinuxSVGGlyph();
        };
    }
}
