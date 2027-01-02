package cn.oyzh.easyshell.util;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.etcd.ShellEtcdProtocolVersion;
import cn.oyzh.easyshell.etcdv2.ShellEtcdV2Client;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.mqtt.ShellMqttProtocolVersion;
import cn.oyzh.easyshell.mqttv3.ShellMqttV3Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
// FTP 客户端改由模块加载器创建，共享类常量池不再直接引用模块类
//import cn.oyzh.easyshell.ftp.ShellFTPClient;
import cn.oyzh.easyshell.http.ShellHttpClient;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.local.ShellLocalClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.mosh.ShellMoshClient;
// SMB 客户端改由模块加载器创建，共享类常量池不再直接引用模块类，便于空闲时卸载
//import cn.oyzh.easyshell.smb.ShellSMBClient;
import cn.oyzh.easyshell.module.ShellProtocolModules;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.rdp.ShellRDPClient;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.rlogin.ShellRLoginClient;
import cn.oyzh.easyshell.rsh.ShellRshClient;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.serial.ShellSerialClient;
import cn.oyzh.easyshell.sftp.ShellSFTPClient;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.telnet.ShellTelnetClient;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
// vnc入口切回jfxvnc 2.x实现（vnc包），旧的vnc1实现保留源码、仅移除入口引用
//import cn.oyzh.easyshell.vnc1.ShellVNCClient;
import cn.oyzh.easyshell.vnc.ShellVNCClient;
import cn.oyzh.easyshell.wsl.ShellWslClient;
// Webdav 客户端改由模块加载器创建，共享类常量池不再直接引用模块类
//import cn.oyzh.easyshell.webdav.ShellWebdavClient;
import cn.oyzh.easyshell.zk.ShellZKClient;

/**
 * 客户端工具类
 *
 * @author oyzh
 * @since 2025-05-12
 */
public class ShellClientUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellClientUtil() {
    }

    /**
     * 客户端是否可用
     *
     * @param client 客户端
     * @return 结果
     */
    public static boolean isAvailable(ShellBaseClient client) {
        if (client == null) {
            return false;
        }
        try {
            return client.isConnected();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /**
     * 创建新客户端
     *
     * @param connect 连接
     * @param <T>     范型
     * @return 客户端
     */
    public static <T extends ShellBaseClient> T newClient(ShellConnect connect) {
        ShellBaseClient client = null;
        if (connect.isSSHType()) {
            client = new ShellSSHClient(connect);
        } else if (connect.isSFTPType()) {
            client = new ShellSFTPClient(connect);
        } else if (connect.isFTPType()) {
            // 旧实现直接 new，共享类常量池会钉住 FTP 模块加载器
            //client = new ShellFTPClient(connect);
            client = ShellProtocolModules.newClient(ShellProtocolModules.FTP, connect);
        } else if (connect.isSerialType()) {
            client = new ShellSerialClient(connect);
        } else if (connect.isTelnetType()) {
            client = new ShellTelnetClient(connect);
        } else if (connect.isRloginType()) {
            client = new ShellRLoginClient(connect);
        } else if (connect.isRshType()) {
            client = new ShellRshClient(connect);
        } else if (connect.isVNCType()) {
            client = new ShellVNCClient(connect);
        } else if (connect.isLocalType()) {
            client = new ShellLocalClient(connect);
        } else if (connect.isWslType()) {
            client = new ShellWslClient(connect);
        } else if (connect.isS3Type()) {
//            client = new ShellS3Client(connect);
            client = new ShellS3ClientV2(connect);
        } else if (connect.isSMBType()) {
            // 旧实现直接 new，共享类常量池会钉住 SMB 模块加载器
            //client = new ShellSMBClient(connect);
            client = ShellProtocolModules.newClient(ShellProtocolModules.SMB, connect);
        } else if (connect.isRDPType()) {
            client = new ShellRDPClient(connect);
        } else if (connect.isValkeyType()) {
            client = new ShellValkeyClient(connect);
        } else if (connect.isTendisType()) {
            client = new ShellTendisClient(connect);
        } else if (connect.isGarnetType()) {
            client = new ShellGarnetClient(connect);
        } else if (connect.isKVRocksType()) {
            client = new ShellKVRocksClient(connect);
        } else if (connect.isDragonflyType()) {
            client = new ShellDragonflyClient(connect);
        } else if (connect.isRedisType()) {
            client = new ShellRedisClientV2(connect);
        } else if (connect.isZKType()) {
            client = new ShellZKClient(connect);
        } else if (connect.isWebdavType()) {
            // 旧实现直接 new，共享类常量池会钉住 Webdav 模块加载器
            //client = new ShellWebdavClient(connect);
            client = ShellProtocolModules.newClient(ShellProtocolModules.WEBDAV, connect);
        } else if (connect.isIpmiType()) {
            // IPMI 客户端由模块加载器定义，共享类常量池不直接引用模块类
            client = ShellProtocolModules.newClient(ShellProtocolModules.IPMI, connect);
        } else if (connect.isMysqlType()) {
            client = new ShellMysqlClient(connect);
        } else if (connect.isSqliteType()) {
            client = new ShellSqliteClient(connect);
        } else if (connect.isAccessType()) {
            client = new ShellAccessClient(connect);
        } else if (connect.isDuckdbType()) {
            client = new ShellDuckdbClient(connect);
        } else if (connect.isClickhouseType()) {
            client = new ShellClickhouseClient(connect);
        } else if (connect.isTdengineType()) {
            client = new ShellTdengineClient(connect);
        } else if (connect.isCrateDBType()) {
            client = new ShellCrateDBClient(connect);
        } else if (connect.isPhoenixType()) {
            client = new ShellPhoenixClient(connect);
        } else if (connect.isJdbcType()) {
            client = new ShellJdbcClient(connect);
        } else if (connect.isH2Type()) {
            client = new ShellH2Client(connect);
        } else if (connect.isHsqldbType()) {
            client = new ShellHsqldbClient(connect);
        } else if (connect.isDerbyType()) {
            client = new ShellDerbyClient(connect);
        } else if (connect.isMariadbType()) {
            client = new ShellMariadbClient(connect);
        } else if (connect.isTidbType()) {
            client = new ShellTidbClient(connect);
        } else if (connect.isDoltType()) {
            client = new ShellDoltClient(connect);
        } else if (connect.isGreatsqlType()) {
            client = new ShellGreatsqlClient(connect);
        } else if (connect.isOceanbaseType()) {
            client = new ShellOceanbaseClient(connect);
        } else if (connect.isPolardbxType()) {
            client = new ShellPolardbxClient(connect);
        } else if (connect.isMongoType()) {
            client = new ShellMongoClient(connect);
        } else if (connect.isMoshType()) {
            client = new ShellMoshClient(connect);
        } else if (connect.isDamengType()) {
            client = new ShellDamengClient(connect);
        } else if (connect.isFirebirdType()) {
            client = new ShellFirebirdClient(connect);
        } else if (connect.isQuestdbType()) {
            client = new ShellQuestdbClient(connect);
        } else if (connect.isInfluxdbType()) {
            client = new ShellInfluxdbClient(connect);
        } else if (connect.isHiveType()) {
            client = new ShellHiveClient(connect);
        } else if (connect.isTrinoType()) {
            client = new ShellTrinoClient(connect);
        } else if (connect.isIrisType()) {
            client = new ShellIrisClient(connect);
        } else if (connect.isPostgresqlType()) {
            client = new ShellPostgresqlClient(connect);
        } else if (connect.isOpenGaussType()) {
            client = new ShellOpenGaussClient(connect);
        } else if (connect.isKingbaseType()) {
            client = new ShellKingbaseClient(connect);
        } else if (connect.isCockroachDBType()) {
            client = new ShellCockroachDBClient(connect);
        } else if (connect.isSqlServerType()) {
            client = new ShellSqlServerClient(connect);
        } else if (connect.isOracleType()) {
            client = new ShellOracleClient(connect);
        } else if (connect.isDb2Type()) {
            client = new ShellDb2Client(connect);
        } else if (connect.isHttpType()) {
            client = new ShellHttpClient(connect);
        } else if (connect.isEtcdType()) {
            if (ShellEtcdProtocolVersion.get(connect).isV2()) {
                client = new ShellEtcdV2Client(connect);
            } else {
                client = new ShellEtcdV3Client(connect);
            }
        } else if (connect.isMqttType()) {
            if (ShellMqttProtocolVersion.get(connect).isV3()) {
                client = new ShellMqttV3Client(connect);
            } else {
                client = new ShellMqttV5Client(connect);
            }
        } else if (connect.isMemcachedType()) {
            client = new ShellMemcachedClient(connect);
        }
        return (T) client;
    }

}
