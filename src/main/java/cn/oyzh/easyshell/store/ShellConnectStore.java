package cn.oyzh.easyshell.store;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.domain.ShellSSLConfig;
import cn.oyzh.easyshell.domain.ShellTunnelingConfig;
import cn.oyzh.easyshell.domain.ShellX11Config;
import cn.oyzh.easyshell.domain.zk.ShellZKAuth;
import cn.oyzh.easyshell.domain.zk.ShellZKSASLConfig;
import cn.oyzh.easyshell.store.http.ShellHttpWorkspaceStore;
import cn.oyzh.easyshell.store.zk.ShellZKAuthStore;
import cn.oyzh.easyshell.store.zk.ShellZKSASLConfigStore;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.SelectParam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * shell信息存储
 *
 * @author oyzh
 * @since 2025-02-14
 */
public class ShellConnectStore extends JdbcStandardStore<ShellConnect> {

    /**
     * 当前实例
     */
    public static final ShellConnectStore INSTANCE = new ShellConnectStore();

    /**
     * x11配置存储
     */
    private final ShellX11ConfigStore x11ConfigStore = ShellX11ConfigStore.INSTANCE;

    /**
     * 跳板配置存储
     */
    private final ShellJumpConfigStore jumpConfigStore = ShellJumpConfigStore.INSTANCE;

    /**
     * 代理配置存储
     */
    private final ShellProxyConfigStore proxyConfigStore = ShellProxyConfigStore.INSTANCE;

    /**
     * shell文件收藏
     */
    private final ShellFileCollectStore fileCollectStore = ShellFileCollectStore.INSTANCE;

    /**
     * shell ssl配置
     */
    private final ShellSSLConfigStore sslConfigStore = ShellSSLConfigStore.INSTANCE;

    /**
     * shell zk-auth配置
     */
    private final ShellZKAuthStore zkAuthStore = ShellZKAuthStore.INSTANCE;

    /**
     * shell zk-sasl配置
     */
    private final ShellZKSASLConfigStore zkSaslConfigStore = ShellZKSASLConfigStore.INSTANCE;

    /**
     * shell 隧道配置存储
     */
    private final ShellTunnelingConfigStore tunnelingConfigStore = ShellTunnelingConfigStore.INSTANCE;

    /**
     * 加载连接列表
     *
     * @return 连接列表
     */
    public synchronized List<ShellConnect> load() {
        return super.selectList();
    }

    /**
     * 加载ssh类型
     *
     * @return ssh类型连接
     */
    public List<ShellConnect> loadSSHType() {
        // SelectParam selectParam = new SelectParam();
        // selectParam.addQueryParam(QueryParam.of("type", "ssh"));
        // return super.selectList(selectParam);
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isSSHType).collect(Collectors.toList());

    }

    /**
     * 加载IPMI类型
     *
     * @return IPMI类型连接
     */
    public List<ShellConnect> loadIpmiType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isIpmiType).collect(Collectors.toList());
    }

    /**
     * 加载WSL类型
     *
     * @return WSL类型连接
     */
    public List<ShellConnect> loadWslType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isWslType).collect(Collectors.toList());
    }

    /**
     * 加载redis类型
     *
     * @return redis类型连接
     */
    public List<ShellConnect> loadRedisType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isRedisType).collect(Collectors.toList());
    }

    /**
     * 加载valkey类型
     *
     * @return valkey类型连接
     */
    public List<ShellConnect> loadValkeyType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isValkeyType).collect(Collectors.toList());
    }

    /**
     * 加载tendis类型
     *
     * @return tendis类型连接
     */
    public List<ShellConnect> loadTendisType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isTendisType).collect(Collectors.toList());
    }

    /**
     * 加载garnet类型
     *
     * @return garnet类型连接
     */
    public List<ShellConnect> loadGarnetType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isGarnetType).collect(Collectors.toList());
    }

    /**
     * 加载kvrocks类型
     *
     * @return kvrocks类型连接
     */
    public List<ShellConnect> loadKVRocksType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isKVRocksType).collect(Collectors.toList());
    }

    /**
     * 加载dragonfly类型
     *
     * @return dragonfly类型连接
     */
    public List<ShellConnect> loadDragonflyType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isDragonflyType).collect(Collectors.toList());
    }

    /**
     * 加载zk类型
     *
     * @return zk类型连接
     */
    public List<ShellConnect> loadZKType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isZKType).collect(Collectors.toList());
    }

    /**
     * 加载mysql类型
     *
     * @return mysql类型连接
     */
    public List<ShellConnect> loadMysqlType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isMysqlType).collect(Collectors.toList());
    }

    /**
     * 加载MariaDB类型
     *
     * @return MariaDB类型连接
     */
    public List<ShellConnect> loadMariadbType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isMariadbType).collect(Collectors.toList());
    }

    /**
     * 加载TiDB类型连接
     *
     * @return TiDB类型连接
     */
    public List<ShellConnect> loadTidbType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isTidbType).collect(Collectors.toList());
    }

    /**
     * 加载Dolt类型连接
     *
     * @return Dolt类型连接
     */
    public List<ShellConnect> loadDoltType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isDoltType).collect(Collectors.toList());
    }

    /**
     * 加载GreatSQL类型连接
     *
     * @return GreatSQL类型连接
     */
    public List<ShellConnect> loadGreatsqlType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isGreatsqlType).collect(Collectors.toList());
    }

    /**
     * 加载OceanBase类型
     *
     * @return OceanBase类型连接
     */
    public List<ShellConnect> loadOceanbaseType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isOceanbaseType).collect(Collectors.toList());
    }

    /**
     * 加载PolarDB-X类型
     *
     * @return PolarDB-X类型连接
     */
    public List<ShellConnect> loadPolardbxType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isPolardbxType).collect(Collectors.toList());
    }

    /**
     * 加载SQLite类型
     *
     * @return SQLite类型连接
     */
    public List<ShellConnect> loadSqliteType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isSqliteType).collect(Collectors.toList());
    }

    /**
     * 加载 Microsoft Access 类型连接
     *
     * @return Access 类型连接
     */
    public List<ShellConnect> loadAccessType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isAccessType).collect(Collectors.toList());
    }

    /**
     * 加载 DuckDB 类型连接
     *
     * @return DuckDB 类型连接
     */
    public List<ShellConnect> loadDuckdbType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isDuckdbType).collect(Collectors.toList());
    }

    /**
     * 加载 ClickHouse 类型连接
     *
     * @return ClickHouse 类型连接
     */
    public List<ShellConnect> loadClickhouseType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isClickhouseType).collect(Collectors.toList());
    }

    /**
     * 加载 TDengine 类型连接
     *
     * @return TDengine 类型连接
     */
    public List<ShellConnect> loadTdengineType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isTdengineType).collect(Collectors.toList());
    }

    /**
     * 加载 CrateDB 类型连接
     *
     * @return CrateDB 类型连接
     */
    public List<ShellConnect> loadCrateDBType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isCrateDBType).collect(Collectors.toList());
    }

    /**
     * 加载 Phoenix 类型连接
     *
     * @return Phoenix 类型连接
     */
    public List<ShellConnect> loadPhoenixType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isPhoenixType).collect(Collectors.toList());
    }

    /**
     * 加载通用 JDBC 类型连接
     *
     * @return 通用 JDBC 类型连接
     */
    public List<ShellConnect> loadJdbcType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isJdbcType).collect(Collectors.toList());
    }

    /**
     * 加载H2类型
     *
     * @return H2类型连接
     */
    public List<ShellConnect> loadH2Type() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isH2Type).collect(Collectors.toList());
    }

    /**
     * 加载HSQLDB类型
     *
     * @return HSQLDB类型连接
     */
    public List<ShellConnect> loadHsqldbType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isHsqldbType).collect(Collectors.toList());
     }

    /**
     * 加载Derby类型
     *
     * @return Derby类型连接
     */
    public List<ShellConnect> loadDerbyType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isDerbyType).collect(Collectors.toList());
    }

    /**
     * 加载mongo类型
     *
     * @return mongo类型连接
     */
    public List<ShellConnect> loadMongoType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isMongoType).collect(Collectors.toList());
    }

    /**
     * 加载dameng类型
     *
     * @return dameng类型连接
     */
    public List<ShellConnect> loadDamengType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isDamengType).collect(Collectors.toList());
    }
    /**
     * 加载firebird类型连接
     *
     * @return firebird类型连接
     */
    public List<ShellConnect> loadFirebirdType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isFirebirdType).collect(Collectors.toList());
    }

    /**
     * 加载questdb类型连接
     *
     * @return questdb类型连接
     */
    public List<ShellConnect> loadQuestdbType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isQuestdbType).collect(Collectors.toList());
    }

    /**
     * 加载influxdb类型连接
     *
     * @return influxdb类型连接
     */
    public List<ShellConnect> loadInfluxdbType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isInfluxdbType).collect(Collectors.toList());
    }

    /**
     * 加载hive类型连接
     *
     * @return hive类型连接
     */
    public List<ShellConnect> loadHiveType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isHiveType).collect(Collectors.toList());
    }

    /**
     * 加载Trino类型连接
     *
     * @return Trino类型连接
     */
    public List<ShellConnect> loadTrinoType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isTrinoType).collect(Collectors.toList());
    }

    /**
     * 加载PostgreSQL类型
     *
     * @return PostgreSQL类型连接
     */
    public List<ShellConnect> loadPostgresqlType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isPostgresqlType).collect(Collectors.toList());
    }

    /**
     * 加载OpenGauss类型
     *
     * @return OpenGauss类型连接
     */
    public List<ShellConnect> loadOpenGaussType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isOpenGaussType).collect(Collectors.toList());
    }

    /**
     * 加载CockroachDB类型连接
     *
     * @return CockroachDB类型连接
     */
    public List<ShellConnect> loadCockroachDBType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isCockroachDBType).collect(Collectors.toList());
    }

    /**
     * 加载Kingbase类型
     *
     * @return Kingbase类型连接
     */
    public List<ShellConnect> loadKingbaseType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isKingbaseType).collect(Collectors.toList());
    }

    /**
     * 加载InterSystems IRIS类型连接
     *
     * @return InterSystems IRIS类型连接
     */
    public List<ShellConnect> loadIrisType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isIrisType).collect(Collectors.toList());
    }

    /**
     * 加载SQL Server类型
     *
     * @return SQL Server类型连接
     */
    public List<ShellConnect> loadSqlServerType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isSqlServerType).collect(Collectors.toList());
    }

    /**
     * 加载Oracle类型
     *
     * @return Oracle类型连接
     */
    public List<ShellConnect> loadOracleType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isOracleType).collect(Collectors.toList());
    }

    /**
     * 加载DB2类型
     *
     * @return DB2类型连接
     */
    public List<ShellConnect> loadDb2Type() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isDb2Type).collect(Collectors.toList());
    }

    /**
     * 加载终端类型
     *
     * @return 终端类型连接
     */
    public List<ShellConnect> loadTermType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isTermType).collect(Collectors.toList());
    }

    /**
     * 加载文件类型
     *
     * @return 终端类型连接
     */
    public List<ShellConnect> loadFileType() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnect::isFileType).collect(Collectors.toList());
    }

    /**
     * 加载支持大模型的连接
     *
     * @return 支持大模型的连接
     */
    public List<ShellConnect> loadLLMSupported() {
        SelectParam selectParam = new SelectParam();
        List<ShellConnect> connects = super.selectList(selectParam);
        return connects.stream().filter(ShellConnectStore::isLLMSupported).collect(Collectors.toList());
    }

    /**
     * 判断连接是否支持大模型
     *
     * @param connect 连接
     * @return 是否支持
     */
    public static boolean isLLMSupported(ShellConnect connect) {
        if (connect == null) {
            return false;
        }
        return connect.isSSHType()
                || connect.isLocalType()
                || connect.isWslType()
                || connect.isSFTPType()
                || connect.isFTPType()
                || connect.isS3Type()
                || connect.isSMBType()
                || connect.isWebdavType()
                || connect.isRedisType()
                || connect.isValkeyType()
                || connect.isTendisType()
                || connect.isGarnetType()
                || connect.isKVRocksType()
                || connect.isDragonflyType()
                || connect.isZKType()
                || connect.isEtcdType()
                || connect.isMemcachedType()
                || connect.isMqttType()
                || connect.isMongoType()
                || connect.isIpmiType()
                || connect.isRshType()
                || connect.isMoshType()
                || connect.isHttpType()
                || connect.isMysqlType()
                || connect.isMariadbType()
                || connect.isTidbType()
                || connect.isDoltType()
                || connect.isGreatsqlType()
                || connect.isOceanbaseType()
                || connect.isPolardbxType()
                || connect.isSqliteType()
                || connect.isH2Type()
                || connect.isHsqldbType()
                || connect.isDerbyType()
                || connect.isDamengType()
                || connect.isFirebirdType()
                || connect.isQuestdbType()
                || connect.isPostgresqlType()
                || connect.isOpenGaussType()
                || connect.isKingbaseType()
                || connect.isCockroachDBType()
                || connect.isSqlServerType()
                || connect.isIrisType()
                || connect.isOracleType()
                || connect.isDb2Type()
                || connect.isJdbcType()
                || connect.isAccessType()
                || connect.isDuckdbType()
                || connect.isClickhouseType()
                || connect.isCrateDBType()
                || connect.isPhoenixType()
                || connect.isHiveType()
                || connect.isTrinoType()
                || connect.isTdengineType()
                || connect.isInfluxdbType();
    }

    @Override
    protected Class<ShellConnect> modelClass() {
        return ShellConnect.class;
    }

    /**
     * 加载完整连接列表
     *
     * @return 连接列表
     */
    public List<ShellConnect> loadFull() {
        List<ShellConnect> connects = this.load();
        this.initExtra(connects);
        return connects;
    }

    /**
     * 初始化额外内容
     *
     * @param connects 连接列表
     */
    public void initExtra(List<ShellConnect> connects) {
        if (CollectionUtil.isEmpty(connects)) {
            return;
        }
        boolean hasZKType = connects.stream().anyMatch(ShellConnect::isZKType);
        boolean hasSSHType = connects.stream().anyMatch(ShellConnect::isSSHType);
        boolean hasSSLType = connects.stream().anyMatch(connect -> connect.isRedisType() || connect.isValkeyType() || connect.isTendisType() || connect.isGarnetType() || connect.isKVRocksType() || connect.isDragonflyType() || connect.isMongoType());
        ConfigGroup configGroup = new ConfigGroup();
        List<Runnable> tasks = new ArrayList<>();
        tasks.add(() -> configGroup.jumpConfigMap = this.jumpConfigStore.loadGroupByIid());
        tasks.add(() -> configGroup.proxyConfigMap = this.proxyConfigStore.loadGroupByIid());
        if (hasSSLType) {
            tasks.add(() -> configGroup.sslConfigMap = this.sslConfigStore.loadGroupByIid());
        }
        if (hasSSHType) {
            tasks.add(() -> configGroup.x11ConfigMap = this.x11ConfigStore.loadGroupByIid());
            tasks.add(() -> configGroup.tunnelingConfigMap = this.tunnelingConfigStore.loadGroupByIid());
        }
        if (hasZKType) {
            tasks.add(() -> configGroup.zkSaslConfigMap = this.zkSaslConfigStore.loadGroupByIid());
        }
        // 并发查询各关联配置表，降低启动加载耗时
        ThreadUtil.submitVirtual(tasks);
        // 处理业务
        for (ShellConnect connect : connects) {
            String id = connect.getId();
            connect.setProxyConfig(configGroup.proxyConfigMap.get(id));
            connect.setJumpConfigs(configGroup.jumpConfigMap.getOrDefault(id, new ArrayList<>()));
            if (connect.isSSHType()) {
                connect.setX11Config(configGroup.x11ConfigMap.get(id));
                connect.setTunnelingConfigs(configGroup.tunnelingConfigMap.getOrDefault(id, new ArrayList<>()));
            } else if (connect.isRedisType() || connect.isValkeyType() || connect.isTendisType() || connect.isGarnetType() || connect.isKVRocksType() || connect.isDragonflyType() || connect.isMongoType()) {
                connect.setSslConfig(configGroup.sslConfigMap.get(id));
            } else if (connect.isZKType()) {
                connect.setSaslConfig(configGroup.zkSaslConfigMap.get(id));
            }
        }
    }

    @Override
    public boolean delete(ShellConnect model) {
        boolean result = super.delete(model);
        // 删除关联配置
        if (result) {
            this.jumpConfigStore.deleteByIid(model.getId());
            this.proxyConfigStore.deleteByIid(model.getId());
            this.fileCollectStore.deleteByIid(model.getId());
            if (model.isSSHType()) {
                this.x11ConfigStore.deleteByIid(model.getId());
                this.tunnelingConfigStore.deleteByIid(model.getId());
            } else if (model.isRedisType() || model.isValkeyType() || model.isTendisType() || model.isGarnetType() || model.isKVRocksType() || model.isDragonflyType() || model.isMongoType()) {
                this.sslConfigStore.deleteByIid(model.getId());
            } else if (model.isZKType()) {
                this.zkAuthStore.deleteByIid(model.getId());
                this.zkSaslConfigStore.deleteByIid(model.getId());
            } else if (model.isHttpType()) {
                ShellHttpWorkspaceStore.INSTANCE.deleteByIid(model.getId());
            }
        }
        return result;
    }

    /**
     * 替换
     *
     * @param model 模型
     * @return 结果
     */
    public boolean replace(ShellConnect model) {
        boolean result = false;
        if (model != null) {
            ShellConnect oldConnect = model.isZKType() && super.exist(model.getId())
                    ? super.selectOne(model.getId())
                    : null;
            if (super.exist(model.getId())) {
                result = this.update(model);
            } else {
                result = this.insert(model);
            }

            // 跳板机处理
            List<ShellJumpConfig> jumpConfigs = model.getJumpConfigs();
            if (CollectionUtil.isNotEmpty(jumpConfigs)) {
                for (ShellJumpConfig jumpConfig : jumpConfigs) {
                    jumpConfig.setIid(model.getId());
                    this.jumpConfigStore.replace(jumpConfig);
                }
            }

            // 代理处理
            ShellProxyConfig proxyConfig = model.getProxyConfig();
            if (proxyConfig != null) {
                proxyConfig.setIid(model.getId());
                this.proxyConfigStore.replace(proxyConfig);
            } else {
                this.proxyConfigStore.deleteByIid(model.getId());
            }

            // 按具体类型更新数据
            if (model.isSSHType()) {
                // x11处理
                ShellX11Config x11Config = model.getX11Config();
                if (x11Config != null) {
                    x11Config.setIid(model.getId());
                    this.x11ConfigStore.replace(x11Config);
                } else {
                    this.x11ConfigStore.deleteByIid(model.getId());
                }
                // 隧道处理
                List<ShellTunnelingConfig> tunnelingConfigs = model.getTunnelingConfigs();
                if (CollectionUtil.isNotEmpty(tunnelingConfigs)) {
                    for (ShellTunnelingConfig tunnelingConfig : tunnelingConfigs) {
                        tunnelingConfig.setIid(model.getId());
                        this.tunnelingConfigStore.replace(tunnelingConfig);
                    }
                }
            } else if (model.isRedisType() || model.isValkeyType() || model.isTendisType() || model.isGarnetType() || model.isKVRocksType() || model.isDragonflyType() || model.isMongoType()) {
                // ssl处理
                ShellSSLConfig sslConfig = model.getSslConfig();
                if (sslConfig != null) {
                    sslConfig.setIid(model.getId());
                    this.sslConfigStore.replace(sslConfig);
                } else {
                    this.sslConfigStore.deleteByIid(model.getId());
                }
            } else if (model.isZKType()) {
                //                // 认证处理
                //                List<ShellZKAuth> auths = model.getAuths();
                //                if (CollectionUtil.isNotEmpty(auths)) {
                //                    for (ShellZKAuth auth : auths) {
                //                        auth.setIid(model.getId());
                //                        this.zkAuthStore.replace(auth);
                //                    }
                //                }
                // sasl配置不再单独存储，旧sasl配置仅作兼容读取
                // digest初始认证处理
                if (oldConnect != null && oldConnect.isZkDigestAuth()) {
                    boolean digestChanged = !model.isZkDigestAuth()
                            || !Objects.equals(oldConnect.getUser(), model.getUser())
                            || !Objects.equals(oldConnect.getPassword(), model.getPassword());
                    if (digestChanged) {
                        this.zkAuthStore.delete(oldConnect.getUser(), oldConnect.getPassword(), model.getId());
                    }
                }
                if (model.isZkDigestAuth() && StringUtil.isNotBlank(model.getUser())
                        && StringUtil.isNotBlank(model.getPassword())) {
                    ShellZKAuth auth = new ShellZKAuth(model.getId(), model.getUser(), model.getPassword());
                    auth.setEnable(true);
                    this.zkAuthStore.replace(auth);
                }
            }
        }
        return result;
    }

    /**
     * 同步，数据同步专用，仅更新，不删除
     *
     * @param model 模型
     * @return 结果
     */
    public boolean sync(ShellConnect model) {
        boolean result = false;
        if (model != null) {
            if (super.exist(model.getId())) {
                result = this.update(model);
            } else {
                result = this.insert(model);
            }

            // 跳板机处理
            List<ShellJumpConfig> jumpConfigs = model.getJumpConfigs();
            if (CollectionUtil.isNotEmpty(jumpConfigs)) {
                for (ShellJumpConfig jumpConfig : jumpConfigs) {
                    jumpConfig.setIid(model.getId());
                    this.jumpConfigStore.replace(jumpConfig);
                }
            }

            // 代理处理
            ShellProxyConfig proxyConfig = model.getProxyConfig();
            if (proxyConfig != null) {
                proxyConfig.setIid(model.getId());
                this.proxyConfigStore.replace(proxyConfig);
            }

            // 按具体类型更新数据
            if (model.isSSHType()) {
                // x11处理
                ShellX11Config x11Config = model.getX11Config();
                if (x11Config != null) {
                    x11Config.setIid(model.getId());
                    this.x11ConfigStore.replace(x11Config);
                }
                // 隧道处理
                List<ShellTunnelingConfig> tunnelingConfigs = model.getTunnelingConfigs();
                if (CollectionUtil.isNotEmpty(tunnelingConfigs)) {
                    for (ShellTunnelingConfig tunnelingConfig : tunnelingConfigs) {
                        tunnelingConfig.setIid(model.getId());
                        this.tunnelingConfigStore.replace(tunnelingConfig);
                    }
                }
            } else if (model.isRedisType() || model.isValkeyType() || model.isTendisType() || model.isGarnetType() || model.isKVRocksType() || model.isDragonflyType() || model.isMongoType()) {
                // ssl处理
                ShellSSLConfig sslConfig = model.getSslConfig();
                if (sslConfig != null) {
                    sslConfig.setIid(model.getId());
                    this.sslConfigStore.replace(sslConfig);
                }
            } else if (model.isZKType()) {
                //                // 认证处理
                //                List<ShellZKAuth> auths = model.getAuths();
                //                if (CollectionUtil.isNotEmpty(auths)) {
                //                    for (ShellZKAuth auth : auths) {
                //                        auth.setIid(model.getId());
                //                        this.zkAuthStore.replace(auth);
                //                    }
                //                }
                // sasl配置不再单独存储，旧sasl配置仅作兼容读取
                // digest初始认证处理
                if (model.isZkDigestAuth() && StringUtil.isNotBlank(model.getUser())
                        && StringUtil.isNotBlank(model.getPassword())) {
                    ShellZKAuth auth = new ShellZKAuth(model.getId(), model.getUser(), model.getPassword());
                    auth.setEnable(true);
                    this.zkAuthStore.replace(auth);
                }
            }
        }
        return result;
    }

    /**
     * 连接关联配置分组结果
     *
     * @author oyzh
     * @since 2026-12-22
     */
    private static class ConfigGroup {

        /**
         * 代理配置映射
         */
        private Map<String, ShellProxyConfig> proxyConfigMap = Collections.emptyMap();

        /**
         * 跳板配置映射
         */
        private Map<String, List<ShellJumpConfig>> jumpConfigMap = Collections.emptyMap();

        /**
         * x11配置映射
         */
        private Map<String, ShellX11Config> x11ConfigMap = Collections.emptyMap();

        /**
         * 隧道配置映射
         */
        private Map<String, List<ShellTunnelingConfig>> tunnelingConfigMap = Collections.emptyMap();

        /**
         * ssl配置映射
         */
        private Map<String, ShellSSLConfig> sslConfigMap = Collections.emptyMap();

        /**
         * zk-sasl配置映射
         */
        private Map<String, ShellZKSASLConfig> zkSaslConfigMap = Collections.emptyMap();
    }

}
