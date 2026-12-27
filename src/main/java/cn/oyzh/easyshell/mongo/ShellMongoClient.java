package cn.oyzh.easyshell.mongo;

import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import cn.oyzh.common.exception.ExceptionUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadLocalUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.Competitor;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.domain.ShellSSLConfig;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.file.ShellFileClient;
import cn.oyzh.easyshell.file.ShellFileDeleteTask;
import cn.oyzh.easyshell.file.ShellFileDownloadTask;
import cn.oyzh.easyshell.file.ShellFileProgressMonitor;
import cn.oyzh.easyshell.file.ShellFileTransportTask;
import cn.oyzh.easyshell.file.ShellFileUploadTask;
import cn.oyzh.easyshell.internal.ShellClientActionUtil;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.mongo.bucket.MongoBucket;
import cn.oyzh.easyshell.mongo.bucket.MongoBucketFile;
import cn.oyzh.easyshell.mongo.collection.MongoCollection;
import cn.oyzh.easyshell.mongo.collection.MongoCollectionOptions;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.condition.MongoConditionUtil;
import cn.oyzh.easyshell.mongo.database.MongoDatabase;
import cn.oyzh.easyshell.mongo.function.MongoFunction;
import cn.oyzh.easyshell.mongo.index.MongoIndex;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.mongo.script.MongoScriptCollection;
import cn.oyzh.easyshell.mongo.script.MongoScriptCursor;
import cn.oyzh.easyshell.mongo.script.MongoScriptDatabase;
import cn.oyzh.easyshell.mongo.script.MongoScriptEngine;
import cn.oyzh.easyshell.mongo.script.MongoScriptFindCursor;
import cn.oyzh.easyshell.mongo.script.MongoScriptParser;
import cn.oyzh.easyshell.mongo.user.MongoUser;
import cn.oyzh.easyshell.mongo.user.MongoUserRole;
import cn.oyzh.easyshell.mongo.view.MongoView;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.store.ShellProxyConfigStore;
import cn.oyzh.easyshell.store.ShellSSLConfigStore;
import cn.oyzh.easyshell.util.mongo.ShellMongoNodeUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoRecordUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.ssh.SSHException;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.MongoNamespace;
import com.mongodb.ServerAddress;
import com.mongodb.client.FindIterable;
import com.mongodb.client.ListDatabasesIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoIterable;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.gridfs.GridFSFindIterable;
import com.mongodb.client.gridfs.model.GridFSFile;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.CreateCollectionOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.ValidationAction;
import com.mongodb.client.model.ValidationLevel;
import com.mongodb.client.model.ValidationOptions;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.InsertManyResult;
import com.mongodb.client.result.InsertOneResult;
import com.mongodb.client.result.UpdateResult;
import com.mongodb.connection.SslSettings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.bson.BsonDocument;
import org.bson.BsonInt64;
import org.bson.BsonObjectId;
import org.bson.BsonValue;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.Code;
import org.bson.types.ObjectId;

import javax.net.ssl.SSLContext;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * db客户端封装
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoClient implements ShellFileClient<MongoBucketFile> {

    @Override
    public String serverVersion() {
        return this.selectVersion();
    }

    /**
     * 连接信息
     */
    protected ShellConnect shellConnect;

    /**
     * ssh端口转发器
     */
    private SSHJumpForwarder jumpForwarder;

    /**
     * ssl配置
     */
    private final ShellSSLConfigStore sslConfigStore = ShellSSLConfigStore.INSTANCE;

    /**
     * 代理配置存储
     */
    private final ShellProxyConfigStore proxyConfigStore = ShellProxyConfigStore.INSTANCE;

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>(ShellConnState.NOT_INITIALIZED);

    /**
     * 当前状态监听器
     */
    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellFileClient.super.onStateChanged(state3);

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    /**
     * 构造ShellMongoClient实例
     *
     * @param value 值
     */
    public ShellMongoClient(ShellConnect value) {
        this.shellConnect = value;
        this.addStateListener(this.stateListener);
    }

    @Override
    public boolean isConnected() {
        if (this.mongoClient == null) {
            return false;
        }
        try {
            List<String> dbNames = this.listDatabaseNames();
            if (CollectionUtil.isEmpty(dbNames)) {
                return true;
            }
            for (String dbName : dbNames) {
                if (this.ping(dbName)) {
                    return true;
                }
            }
            return true;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    @Override
    public void close() {
        try {
            if (this.mongoClient != null) {
                this.mongoClient.close();
            }
            this.removeStateListener(this.stateListener);
            this.state.set(ShellConnState.CLOSED);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Zookeeper client close error.", ex);
        }
    }

    /**
     * 执行ping
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public boolean ping(String dbName) {
        try {
            com.mongodb.client.MongoDatabase database = mongoClient.getDatabase(dbName);
            // 构建 ping 命令
            BsonDocument pingCommand = new BsonDocument("ping", new BsonInt64(1));
            // 执行命令
            Document result = database.runCommand(pingCommand);
            // 检查返回结果是否包含 'ok' 且值为 1
            return result.getDouble("ok") == 1.0;
        } catch (Exception ignore) {

        }
        return false;
    }

    /**
     * 初始化连接
     *
     * @return 连接
     */
    private String initHost() {
        // 连接地址
        String host;
        // 初始化跳板转发
        if (this.shellConnect.isEnableJump()) {
            if (this.jumpForwarder == null) {
                this.jumpForwarder = new SSHJumpForwarder();
            }
            // 初始化跳板配置
            List<ShellJumpConfig> jumpConfigs = this.shellConnect.getEnableJumpConfigs();
            // 转换为目标连接
            SSHConnect target = new SSHConnect();
            target.setHost(this.shellConnect.hostIp());
            target.setPort(this.shellConnect.hostPort());
            // 执行连接
            int localPort = this.jumpForwarder.forward(jumpConfigs, target);
            // 连接信息
            host = "127.0.0.1:" + localPort;
        } else {// 直连
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
            // 连接信息
            host = this.shellConnect.hostIp() + ":" + this.shellConnect.hostPort();
        }
        return host;
    }

    /**
     * mongo客户端
     */
    private MongoClient mongoClient;

    /**
     * 脚本引擎
     */
    private MongoScriptEngine engine;

    /**
     * 创建shell引擎
     *
     * @return 结果
     */
    public MongoScriptEngine shellEngine() {
        if (this.engine == null) {
            this.engine = new MongoScriptEngine(this.mongoClient);
        }
        return this.engine;
    }

    /**
     * 读取代理配置
     *
     * @return 代理配置，未启用代理时返回 null
     */
    private ShellProxyConfig resolveProxyConfig() {
        if (!this.shellConnect.isEnableProxy()) {
            return null;
        }
        // 初始化ssh转发器
        ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
        // 从数据库获取
        if (proxyConfig == null) {
            proxyConfig = this.proxyConfigStore.getByIid(this.shellConnect.getId());
        }
        if (proxyConfig == null) {
            JulLog.warn("proxy is enable but proxy config is null");
            throw new SSHException("proxy is enable but proxy config is null");
        }
        return proxyConfig;
    }

    ///**
    // * 初始化代理
    // *
    // * <p>4.11 之前的驱动（如可选老线 4.7.2）没有 {@code ProxySettings}，这里的方法签名依赖该类型，
    // * 编译目标切到 4.7.2 时不可用；代理改为 {@link ShellMongoProxySupport} 分派，
    // * 具体注入方式由 base-mongodb 的 {@code MongoProxySupport} 按运行期驱动能力决定
    // * （官方 {@code ProxySettings} 或自定义 {@code streamFactoryFactory}）。以下为原实现，待清理。</p>
    // *
    // * @param builder 代理配置
    // */
    //private void initProxy(ProxySettings.Builder builder) {
    //    ShellProxyConfig proxyConfig = this.resolveProxyConfig();
    //    int proxyPort = proxyConfig.getPort();
    //    String proxyHost = proxyConfig.getHost();
    //    String proxyUser = null;
    //    String proxyPassword = null;
    //    if (proxyConfig.isPasswordAuth()) {
    //        proxyUser = StringUtil.isBlank(proxyConfig.getUser()) ? null : proxyConfig.getUser();
    //        proxyPassword = StringUtil.isBlank(proxyConfig.getPassword()) ? null : proxyConfig.getPassword();
    //    }
    //    builder.host(proxyHost);
    //    builder.port(proxyPort);
    //    if (proxyUser != null) {
    //        builder.username(proxyUser);
    //    }
    //    if (proxyPassword != null) {
    //        builder.password(proxyPassword);
    //    }
    //}

    ///**
    // * 初始化代理
    // *
    // * @param builder 代理配置
    // */
    //private void initProxy(MongoClientSettings.Builder builder, String host, int port, int timeoutMs) {
    //    // 初始化代理
    //    ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
    //    if (proxyConfig == null) {
    //        proxyConfig = this.proxyConfigStore.getByIid(this.shellConnect.getId());
    //    }
    //    if (proxyConfig == null) {
    //        JulLog.warn("MongoDB proxy is enabled but proxy config is null");
    //    }
    //    // 代理设置
    //    ShellProxyConfig finalProxyConfig = proxyConfig;
    //    builder.streamFactoryFactory((socketSettings, sslSettings) -> {
    //        SocketFactory socketFactory = ShellMongoHelper.initProxySocketFactory(finalProxyConfig, timeoutMs, host, port);
    //        return new SocketStreamFactory(socketSettings, sslSettings, socketFactory);
    //    });
    //}

    /**
     * 初始化 SSL
     *
     * @param ssl SslSettings Builder
     */
    private void initSSL(SslSettings.Builder ssl) {
        ShellSSLConfig sslConfig = this.shellConnect.getSslConfig();
        // 查询数据库
        if (sslConfig == null) {
            sslConfig = this.sslConfigStore.getByIid(this.iid());
        }
        if (sslConfig == null) {
            JulLog.warn("ssl is enable, but sslConfig is null!");
            // 仅启用 TLS，使用系统默认信任库
            ssl.enabled(true);
            return;
        }
        try {
            SSLContext sslContext = ShellMongoHelper.buildSSLContext(sslConfig);
            ssl.enabled(true);
            ssl.invalidHostNameAllowed(true);
            ssl.context(sslContext);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("MongoDB SSL init error, fallback to default", ex);
            ssl.enabled(true);
        }
    }

    /**
     * 初始化客户端
     *
     * @param timeoutMs 超时时间
     */
    private void initClient(int timeoutMs) {
        // 连接信息
        String host = this.initHost();
        String hostIp = host.split(":")[0];
        int port = Integer.parseInt(host.split(":")[1]);
        // 代理配置只解析一次，两条代理路径共用
        ShellProxyConfig proxyConfig = this.resolveProxyConfig();
        boolean nativeProxy = proxyConfig != null && ShellMongoProxySupport.hasNativeProxy();
        MongoClientSettings.Builder builder = MongoClientSettings.builder()
                .applyToClusterSettings(b -> {
                    b.hosts(Collections.singletonList(new ServerAddress(hostIp, port)));
                    b.serverSelectionTimeout(timeoutMs, TimeUnit.MILLISECONDS);
                })
                .applyToSocketSettings(b -> {
                    b.readTimeout(timeoutMs, TimeUnit.MILLISECONDS);
                    b.connectTimeout(timeoutMs, TimeUnit.MILLISECONDS);
                    // 4.11 起有官方 ProxySettings，只能在这一层注入（5.x 已删掉 streamFactoryFactory）
                    if (nativeProxy) {
                        ShellMongoProxySupport.applyNative(b, proxyConfig);
                    }
                })
                .applyToSslSettings(b -> {
                    if (this.shellConnect.isSSLMode()) {
                        this.initSSL(b);
                    }
                });
        // 4.11 之前的驱动没有 ProxySettings，改用自定义 StreamFactory 接管建连
        if (proxyConfig != null && !nativeProxy) {
            ShellMongoProxySupport.applyLegacy(builder, proxyConfig, hostIp, port, timeoutMs);
        }
        // 密码认证
        if (StringUtil.isNotBlank(this.shellConnect.getMongoAuthDatabase())) {
            String user = this.shellConnect.getUser();
            String database = this.shellConnect.getMongoAuthDatabase();
            String password = this.shellConnect.getPassword();
            MongoCredential credential = MongoCredential.createCredential(user, database, password.toCharArray());
            builder.credential(credential);
        }
        MongoClientSettings settings = builder.build();
        this.mongoClient = MongoClients.create(settings);
    }

    @Override
    public void start(int timeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        // 初始化客户端
        this.initClient(timeout);
        try {
            // 开始连接时间
            final AtomicLong starTime = new AtomicLong(System.currentTimeMillis());
            // 更新连接状态
            this.state.set(ShellConnState.CONNECTING);
            // 检查连接（需迭代才能触发实际网络请求和认证）
            //if (StringUtil.isNotBlank(this.shellConnect.getMongoAuthDatabase())) {
            //    //                this.mongoClient.getDatabase(this.shellConnect.getMongoAuthDatabase()).listCollections().first();
            //}
            if (CollectionUtil.isNotEmpty(this.shellConnect.mongoSpecifiedDatabases())) {
                //                Set<String> databases = this.shellConnect.mongoSpecifiedDatabases();
                //                this.mongoClient.getDatabase(CollectionUtil.getFirst(databases)).listCollections().first();
            } else {
                this.mongoClient.listDatabases().first();
            }
            // 更新连接状态
            this.state.set(ShellConnState.CONNECTED);
            // 开始连接时间
            starTime.set(System.currentTimeMillis());
            // 添加到状态监听器队列
            ShellClientChecker.push(this);
        } catch (Exception ex) {
            this.state.set(ShellConnState.FAILED);
            JulLog.warn("Mongo client start error", ex);
            // 驱动与服务端版本不匹配时给出可操作的提示，而不是把 wire version 直接抛给用户
            String incompatible = ShellMongoDriverCompat.incompatibleMessage(ex);
            if (incompatible != null) {
                throw new ShellException(incompatible);
            }
            // 老驱动没法在 TLS 上叠加代理，提示换驱动而不是丢一句 "proxy bypassed"
            String tlsProxy = ShellMongoProxySupport.tlsUnsupportedMessage(ex);
            if (tlsProxy != null) {
                throw new ShellException(tlsProxy);
            }
            throw new ShellException(ex);
        }
    }

    /**
     * 获取数据库
     *
     * @param dbName 数据库
     * @return 结果
     */
    public MongoDatabase database(String dbName) {
        MongoDatabase database1 = new MongoDatabase();
        database1.setName(dbName);
        return database1;
    }

    /**
     * 列举数据库
     *
     * @return 结果
     */
    public List<MongoDatabase> listDatabases() {
        List<MongoDatabase> databases = new ArrayList<>();
        try {
            Set<String> specifiedDatabases = this.shellConnect.mongoSpecifiedDatabases();
            if (CollectionUtil.isNotEmpty(specifiedDatabases)) {
                for (String specifiedDatabase : specifiedDatabases) {
                    databases.add(this.database(specifiedDatabase));
                }
            } else {
                ListDatabasesIterable<Document> documents = this.mongoClient.listDatabases();
                for (Document document : documents) {
                    MongoDatabase database = new MongoDatabase();
                    String name = document.getString("name");
                    database.setName(name);
                    Object sizeOnDisk = document.get("sizeOnDisk");
                    if (sizeOnDisk instanceof Number number) {
                        database.setSizeOnDisk(number.doubleValue());
                    }
                    databases.add(database);
                }
            }
        } catch (Exception ex) {
            if (ExceptionUtil.hasMessage(ex, "not authorized") && this.shellConnect.getMongoAuthDatabase() != null) {
                MongoDatabase database = new MongoDatabase();
                database.setName(this.shellConnect.getMongoAuthDatabase());
                databases.add(database);
            }
        }
        if (databases.isEmpty() && this.shellConnect.getMongoAuthDatabase() != null) {
            MongoDatabase database = new MongoDatabase();
            database.setName(this.shellConnect.getMongoAuthDatabase());
            databases.add(database);
        }
        return databases;
    }

    /**
     * 列举数据库名称
     *
     * @return 结果
     */
    public List<String> listDatabaseNames() {
        List<String> list = new ArrayList<>();
        try {
            Set<String> specifiedDatabases = this.shellConnect.mongoSpecifiedDatabases();
            if (CollectionUtil.isNotEmpty(specifiedDatabases)) {
                list.addAll(specifiedDatabases);
            } else {
                MongoIterable<String> iterable = this.mongoClient.listDatabaseNames();
                for (String s : iterable) {
                    list.add(s);
                }
            }
        } catch (Exception ex) {
            if (ExceptionUtil.hasMessage(ex, "not authorized") && this.shellConnect.getMongoAuthDatabase() != null) {
                list.add(this.shellConnect.getMongoAuthDatabase());
            }
        }
        if (list.isEmpty() && this.shellConnect.getMongoAuthDatabase() != null) {
            list.add(this.shellConnect.getMongoAuthDatabase());
        }
        return list;
    }

    /**
     * 获取collection
     *
     * @param dbName 数据库名称
     * @param collectionName collection名称
     * @return 结果集合
     */
    private com.mongodb.client.MongoCollection<Document> collection(String dbName, String collectionName) {
        return this.mongoClient.getDatabase(dbName).getCollection(collectionName);
    }

    /**
     * 创建数据库
     *
     * @param dbName 数据库名称
     */
    public void createDatabase(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        database.createCollection("_empty_");
    }

    /**
     * 判断是否exist数据库
     *
     * @param dbName 数据库名称
     * @return 是否满足条件
     */
    public boolean existDatabase(String dbName) {
        try {
            com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
            MongoIterable<String> iterable = database.listCollectionNames();
            return iterable.first() != null;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    //    public boolean alterDatabase(MongoDatabase database) {
    //        return false;
    //    }

    /**
     * 判断是否drop数据库
     *
     * @param dbName 数据库名称
     * @return 是否满足条件
     */
    public boolean dropDatabase(String dbName) {
        try {
            com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
            database.drop();
            return true;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    /**
     * 删除集合
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     */
    public void dropCollection(String dbName, String collectionName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, collectionName);
        collection.drop();
    }

    /**
     * 列举集合
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public List<MongoCollection> listCollections(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        List<MongoCollection> collections = new ArrayList<>();
        for (Document document : database.listCollections()) {
            String name = document.getString("name");
            if (!ShellMongoRecordUtil.isCollection(name)) {
                continue;
            }
            if ("view".equals(document.getString("type"))) {
                continue;
            }
            MongoCollection collection = new MongoCollection();
            collection.setDbName(dbName);
            collection.setName(name);
            collections.add(collection);
        }
        collections = collections.stream().sorted(Comparator.comparing(MongoCollection::getName)).toList();
        return collections;
    }

    /**
     * 列举视图
     *
     * @param dbName 数据库名称
     * @return 视图列表
     */
    public List<MongoView> listViews(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        List<MongoView> views = new ArrayList<>();
        for (Document document : database.listCollections()) {
            String name = document.getString("name");
            if (!ShellMongoRecordUtil.isCollection(name)
                    || !"view".equals(document.getString("type"))) {
                continue;
            }
            MongoView view = MongoView.from(document);
            view.setDbName(dbName);
            views.add(view);
        }
        return views.stream().sorted(Comparator.comparing(MongoView::getName)).toList();
    }

    /**
     * 查询视图
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @return 视图
     */
    public MongoView selectView(String dbName, String viewName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        Document info = database.listCollections()
                .filter(Filters.eq("name", viewName))
                .first();
        if (info == null || !"view".equals(info.getString("type"))) {
            return null;
        }
        MongoView view = MongoView.from(info);
        view.setDbName(dbName);
        return view;
    }

    /**
     * 创建视图
     *
     * @param view 视图
     */
    public void createView(MongoView view) {
        if (view == null || StringUtil.isBlank(view.getName()) || StringUtil.isBlank(view.getViewOn())) {
            throw new IllegalArgumentException("view name and source can not be empty");
        }
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(view.getDbName());
        List<Document> pipeline = view.getPipeline() == null ? List.of() : view.getPipeline();
        database.createView(view.getName(), view.getViewOn(), pipeline);
    }

    /**
     * 修改视图
     *
     * @param view 视图
     * @return 命令结果
     */
    public Document updateView(MongoView view) {
        Document command = new Document("collMod", view.getName())
                .append("viewOn", view.getViewOn())
                .append("pipeline", view.getPipeline() == null ? List.of() : view.getPipeline());
        return this.mongoClient.getDatabase(view.getDbName()).runCommand(command);
    }

    /**
     * 删除视图
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     */
    public void dropView(String dbName, String viewName) {
        this.dropCollection(dbName, viewName);
    }

    /**
     * 列举集合名称
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public List<String> listCollectionNames(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        MongoIterable<String> iterable = database.listCollectionNames();
        List<String> list = new ArrayList<>();
        for (String name : iterable) {
            if (ShellMongoRecordUtil.isCollection(name)) {
                list.add(name);
            }
        }
        return list;
    }

    /**
     * 是否存在集合
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @return 结果
     */
    public boolean existCollection(String dbName, String collectionName) {
        List<String> list = this.listCollectionNames(dbName);
        return list.contains(collectionName);
    }

    /**
     * 查询集合记录
     *
     * @param param 参数
     * @return 结果
     */
    public List<MongoRecord> selectCollectionRecords(DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param) throws Exception {
        String dbName = param.getDbName();
        String collectionName = param.getCollectionName();
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, collectionName);
        Bson filters = MongoConditionUtil.buildCondition(param.getFilters());
        FindIterable<Document> iterable = collection.find(filters);
        if (param.getStart() != null) {
            int skip = Math.toIntExact(param.getStart());
            iterable = iterable.skip(skip);
        }
        if (param.getLimit() != null) {
            int limit = Math.toIntExact(param.getLimit());
            iterable = iterable.limit(limit);
        }
        return ShellMongoRecordUtil.docToRecord(dbName, collectionName, iterable);
    }

    /**
     * 查询集合记录
     *
     * @param dbName         数据库
     * @param collectionName 集合
     * @param id             对象id
     * @return 结果
     */
    public MongoRecord selectCollectionRecord(String dbName, String collectionName, Object id) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, collectionName);
        Bson filters = Filters.eq(ShellMongoUtil.ID, id);
        FindIterable<Document> iterable = collection.find(filters);
        Document document = iterable.first();
        if (document == null) {
            return null;
        }
        return ShellMongoRecordUtil.docToRecord(dbName, collectionName, document);
    }

    /**
     * 查询集合记录数量
     *
     * @param param 参数
     * @return 结果
     */
    public long selectCollectionRecordCount(DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param) throws Exception {
        String dbName = param.getDbName();
        String collectionName = param.getCollectionName();
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, collectionName);
        Bson filters = MongoConditionUtil.buildCondition(param.getFilters());
        return collection.countDocuments(filters);
    }

    /**
     * 新增集合记录
     *
     * @param record 数据
     * @return 结果
     */
    public BsonValue insertCollectionRecord(MongoRecord record) {
        String dbName = record.getColumns().getFirst().getDbName();
        String collectionName = record.getColumns().getFirst().getTableName();
        Document document = new Document();
        for (MongoColumn column : record.getColumns()) {
            DBRecordProperty property = record.getProperty(column.getName());
            Object value = column.is_id()
                    ? (record.isCreated() && property != null ? property.get() : record._idValue())
                    : record.getValue(column.getName());
            if (column.is_id()) {
                if (value == null) {
                    continue;
                }
            }
            document.append(column.getName(), ShellMongoNodeUtil.normalizeValue(value, column));
        }
        if (dbName != null) {
            com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
            com.mongodb.client.MongoCollection<Document> collection = database.getCollection(collectionName);
            InsertOneResult result = collection.insertOne(document);
            return result.getInsertedId();
        }
        return null;
    }

    /**
     * 新增多条集合记录
     *
     * @param records 数据列表
     * @return 结果
     */
    public List<BsonValue> insertCollectionRecord(List<MongoRecord> records) {
        if (CollectionUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        String dbName = records.getFirst().getColumns().dbName();
        String collectionName = records.getFirst().getColumns().tableName();
        if (StringUtil.isBlank(dbName) || StringUtil.isBlank(collectionName)) {
            throw new ShellException("Mongo collection target is missing");
        }
        List<Document> documents = new ArrayList<>();
        for (MongoRecord record : records) {
            Document document = new Document();
            for (String col : record.columns()) {
                Object value = ShellMongoUtil.ID.equals(col) ? record._idValue() : record.getValue(col);
                if (ShellMongoUtil.ID.equals(col) && value == null) {
                    continue;
                }
                document.append(col, value);
            }
            documents.add(document);
        }
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        com.mongodb.client.MongoCollection<Document> collection = database.getCollection(collectionName);
        InsertManyResult result = collection.insertMany(documents);
        Map<Integer, BsonValue> map = result.getInsertedIds();
        return new ArrayList<>(map.values());
    }

    /**
     * 删除集合记录
     *
     * @param record 数据
     * @return 结果
     */
    public long deleteCollectionRecord(MongoRecord record) {
        MongoColumn column = record._idColumn();
        if (column == null) {
            throw new IllegalArgumentException("_id");
        }
        String dbName = column.getDbName();
        String collectionName = column.getTableName();
        Object _id = record._idValue();
        Bson filter = Filters.eq(ShellMongoUtil.ID, _id);
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, collectionName);
        DeleteResult result = collection.deleteOne(filter);
        return result.getDeletedCount();
    }

    /**
     * 创建集合
     *
     * @param collection 集合
     */
    public void createCollection(MongoCollection collection) {
        this.createCollection(collection.getDbName(), collection.getName());
    }

    /**
     * 创建集合
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     */
    public void createCollection(String dbName, String collectionName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        database.createCollection(collectionName);
    }

    /**
     * 查询集合设计参数
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @return 集合设计参数
     */
    public MongoCollectionOptions selectCollectionOptions(String dbName, String collectionName) {
        MongoCollectionOptions options = new MongoCollectionOptions();
        options.setDbName(dbName);
        options.setName(collectionName);
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        Document info = database.listCollections()
                .filter(Filters.eq("name", collectionName))
                .first();
        if (info == null) {
            return options;
        }
        Document optionDocument = MongoIndex.asDocument(info.get("options"));
        if (optionDocument == null) {
            return options;
        }
        options.setCapped(Boolean.TRUE.equals(optionDocument.getBoolean("capped")));
        Object size = optionDocument.get("size");
        if (size instanceof Number number) {
            options.setSizeInBytes(number.longValue());
        }
        Object max = optionDocument.get("max");
        if (max instanceof Number number) {
            options.setMaxDocuments(number.longValue());
        }
        options.setValidator(MongoIndex.asDocument(optionDocument.get("validator")));
        options.setValidationLevel(optionDocument.getString("validationLevel"));
        options.setValidationAction(optionDocument.getString("validationAction"));
        return options;
    }

    /**
     * 查询集合统计信息
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @return 统计信息
     */
    public Document collectionStats(String dbName, String collectionName) {
        return this.mongoClient.getDatabase(dbName)
                .runCommand(new Document("collStats", collectionName));
    }

    /**
     * 查询集合文档数量
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @return 文档数量
     */
    public long collectionCount(String dbName, String collectionName) {
        return this.collection(dbName, collectionName).countDocuments();
    }

    /**
     * 查询集合索引列表
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @return 索引列表
     */
    public List<MongoIndex> listCollectionIndexes(String dbName, String collectionName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, collectionName);
        List<MongoIndex> indexes = new ArrayList<>();
        for (Document document : collection.listIndexes()) {
            indexes.add(MongoIndex.from(document));
        }
        return indexes;
    }

    /**
     * 按设计参数创建集合
     *
     * @param options 集合设计参数
     */
    public void createCollection(MongoCollectionOptions options) {
        if (options == null || StringUtil.isBlank(options.getName())) {
            throw new IllegalArgumentException("collection name can not be empty");
        }
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(options.getDbName());
        CreateCollectionOptions createOptions = new CreateCollectionOptions();
        if (options.isCapped()) {
            createOptions.capped(true);
            if (options.getSizeInBytes() != null) {
                createOptions.sizeInBytes(options.getSizeInBytes());
            }
            if (options.getMaxDocuments() != null) {
                createOptions.maxDocuments(options.getMaxDocuments());
            }
        }
        if (options.getValidator() != null) {
            ValidationOptions validationOptions = new ValidationOptions()
                    .validator(options.getValidator());
            if (StringUtil.isNotBlank(options.getValidationLevel())) {
                validationOptions.validationLevel(ValidationLevel.fromString(options.getValidationLevel()));
            }
            if (StringUtil.isNotBlank(options.getValidationAction())) {
                validationOptions.validationAction(ValidationAction.fromString(options.getValidationAction()));
            }
            createOptions.validationOptions(validationOptions);
        }
        database.createCollection(options.getName(), createOptions);
    }

    /**
     * 修改集合校验器参数
     *
     * @param dbName  数据库名称
     * @param options 集合设计参数
     * @return 命令结果
     */
    public Document updateCollectionOptions(String dbName, MongoCollectionOptions options) {
        Document command = new Document("collMod", options.getName());
        command.append("validator", options.getValidator() == null
                ? new Document() : options.getValidator());
        if (StringUtil.isNotBlank(options.getValidationLevel())) {
            command.append("validationLevel", options.getValidationLevel());
        }
        if (StringUtil.isNotBlank(options.getValidationAction())) {
            command.append("validationAction", options.getValidationAction());
        }
        return this.mongoClient.getDatabase(dbName).runCommand(command);
    }

    /**
     * 创建集合索引
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @param index          索引
     * @return 索引名称
     */
    public String createIndex(String dbName, String collectionName, MongoIndex index) {
        if (index == null || CollectionUtil.isEmpty(index.getKeys())) {
            throw new IllegalArgumentException("index keys can not be empty");
        }
        IndexOptions indexOptions = new IndexOptions();
        if (StringUtil.isNotBlank(index.getName())) {
            indexOptions.name(index.getName());
        }
        indexOptions.unique(index.isUnique());
        indexOptions.sparse(index.isSparse());
        indexOptions.background(index.isBackground());
        indexOptions.hidden(index.isHidden());
        if (index.getExpireAfterSeconds() != null) {
            indexOptions.expireAfter(index.getExpireAfterSeconds(), TimeUnit.SECONDS);
        }
        if (index.getPartialFilterExpression() != null
                && !index.getPartialFilterExpression().isEmpty()) {
            indexOptions.partialFilterExpression(index.getPartialFilterExpression());
        }
        return this.collection(dbName, collectionName).createIndex(index.getKeys(), indexOptions);
    }

    /**
     * 删除集合索引
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @param indexName      索引名称
     */
    public void dropIndex(String dbName, String collectionName, String indexName) {
        this.collection(dbName, collectionName).dropIndex(indexName);
    }

    /**
     * 清空集合
     *
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     * @return 结果
     */
    public long clearCollection(String dbName, String collectionName) {
        com.mongodb.client.MongoCollection<Document> collection1 = this.collection(dbName, collectionName);
        DeleteResult result = collection1.deleteMany(new Document());
        return result.getDeletedCount();
    }

    /**
     * 重命名集合
     *
     * @param dbName  数据库名称
     * @param oldName 旧名称
     * @param newName 新名称
     */
    public void renameCollection(String dbName, String oldName, String newName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, oldName);
        MongoNamespace namespace = new MongoNamespace(dbName, newName);
        collection.renameCollection(namespace);
    }

    /**
     * 克隆集合。
     *
     * @param dbName         数据库名称
     * @param sourceName     来源集合
     * @param targetName     目标集合
     * @param includeRecords 是否复制文档
     */
    public void cloneCollection(String dbName, String sourceName, String targetName,
                                boolean includeRecords) {
        if (this.existCollection(dbName, targetName)) {
            throw new ShellException("Collection already exists: " + targetName);
        }
        MongoCollectionOptions options = this.selectCollectionOptions(dbName, sourceName);
        options.setName(targetName);
        this.createCollection(options);
        try {
            for (MongoIndex index : this.listCollectionIndexes(dbName, sourceName)) {
                if (!"_id_".equals(index.getName())) {
                    this.createIndex(dbName, targetName, index);
                }
            }
            if (includeRecords) {
                com.mongodb.client.MongoCollection<Document> source = this.collection(dbName, sourceName);
                com.mongodb.client.MongoCollection<Document> target = this.collection(dbName, targetName);
                List<Document> documents = new ArrayList<>(1000);
                for (Document document : source.find()) {
                    documents.add(document);
                    if (documents.size() >= 1000) {
                        target.insertMany(documents);
                        documents.clear();
                    }
                }
                if (!documents.isEmpty()) {
                    target.insertMany(documents);
                }
            }
        } catch (Exception ex) {
            this.dropCollection(dbName, targetName);
            throw ex;
        }
    }

    /**
     * 更新集合记录
     *
     * @param record 数据
     * @return 结果
     */
    public long updateCollectionRecord(MongoRecord record) {
        MongoColumn column = record._idColumn();
        if (column == null) {
            throw new IllegalArgumentException("_id");
        }
        String dbName = column.getDbName();
        String collectionName = column.getTableName();
        com.mongodb.client.MongoCollection<Document> collection1 = this.collection(dbName, collectionName);
        Object _id = record._idValue();
        Bson filter = Filters.eq(ShellMongoUtil.ID, _id);
        FindIterable<Document> iterable = collection1.find(filter);
        Document document = iterable.first();
        if (document == null) {
            return 0;
        }
        Bson update = null;
        for (MongoColumn mongoColumn : record.getColumns()) {
            if (mongoColumn.is_id()) {
                continue;
            }
            String colName = mongoColumn.getName();
            Bson bson = Updates.set(colName, record.getValue(colName));
            if (update == null) {
                update = bson;
            } else {
                update = Updates.combine(update, bson);
            }
        }

        for (String colName : document.keySet()) {
            if (record.column(colName) == null) {
                Bson bson = Updates.unset(colName);
                update = Updates.combine(update, bson);
            }
        }

        if (update != null) {
            UpdateResult result = collection1.updateOne(filter, update);
            return result.getMatchedCount();
        }
        return 0;
    }

    /**
     * 列举存储桶
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public List<MongoBucket> listBuckets(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        MongoIterable<String> collectionNames = database.listCollectionNames();
        List<MongoBucket> buckets = new ArrayList<>();
        for (String collectionName : collectionNames) {
            if (!ShellMongoRecordUtil.isBucket(collectionName)) {
                continue;
            }
            MongoBucket gridFS = new MongoBucket();
            gridFS.setDbName(dbName);
            gridFS.setName(collectionName.substring(0, collectionName.lastIndexOf(".")));
            buckets.add(gridFS);
        }
        buckets = buckets.stream().sorted(Comparator.comparing(MongoBucket::getName)).toList();
        return buckets;
    }

    /**
     * 列举存储桶名称
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public List<String> listBucketNames(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        MongoIterable<String> collectionNames = database.listCollectionNames();
        List<String> buckets = new ArrayList<>();
        for (String collectionName : collectionNames) {
            if (!ShellMongoRecordUtil.isBucket(collectionName)) {
                continue;
            }
            buckets.add(collectionName);
        }
        return buckets;
    }

    /**
     * 是否存在存储桶
     *
     * @param dbName     数据库名称
     * @param bucketName 存储桶名称
     * @return 结果
     */
    public boolean existBucket(String dbName, String bucketName) {
        List<String> list = this.listBucketNames(dbName);
        return list.contains(bucketName + ".files");
    }

    /**
     * 获取存储桶
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     */
    public GridFSBucket bucket(String dbName, String bucketName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        return GridFSBuckets.create(database, bucketName);
    }

    /**
     * 创建存储桶
     *
     * @param bucket 存储桶
     */
    public void createBucket(MongoBucket bucket) {
        String dbName = bucket.getDbName();
        String bucketName = bucket.getName();
        GridFSBucket fsBucket = this.bucket(dbName, bucketName);
        // 需要上传一次数据，不然桶不会出现
        ByteArrayInputStream bis = new ByteArrayInputStream(new byte[]{});
        ObjectId _id = fsBucket.uploadFromStream("_empty_", bis);
        // 删除此数据
        this.deleteBucketRecord(dbName, bucketName, new BsonObjectId(_id));
    }

    /**
     * 删除存储桶
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     */
    public void dropBucket(String dbName, String bucketName) {
        this.dropCollection(dbName, bucketName + ".files");
    }

    /**
     * 清除存储桶
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     */
    public void clearBucket(String dbName, String bucketName) {
        GridFSBucket bucket = this.bucket(dbName, bucketName);
        bucket.find().forEach(file -> bucket.delete(file.getObjectId()));
    }

    //    /**
    //     * 转换为存储桶记录
    //     *
    //     * @param columns 列
    //     * @param file    文件
    //     * @return 结果
    //     */
    //    private MongoRecord toBucketRecord(DBColumns<MongoColumn> columns, GridFSFile file) {
    //        MongoRecord record = new MongoRecord(columns, true);
    //        BsonValue id = file.getId();
    //        long length = file.getLength();
    //        int chunkSize = file.getChunkSize();
    //        String filename = file.getFilename();
    //        Document metadata = file.getMetadata();
    //        Date uploadDate = file.getUploadDate();
    //        record.putValue(columns.column(ShellMongoUtil.ID), id);
    //        record.putValue(columns.column("filename"), filename);
    //        record.putValue(columns.column("length"), NumberUtil.formatSize(length, 2));
    //        record.putValue(columns.column("chunkSize"), NumberUtil.formatSize(chunkSize, 2));
    //        record.putValue(columns.column("uploadDate"), ShellMongoUtil.DATE_FORMAT.format(uploadDate));
    //        record.putValue(columns.column("metadata"), metadata == null ? "" : JSONUtil.toJson(metadata));
    //        record.getProperty("metadata").setOriginal(metadata);
    //        return record;
    //    }

    //    /**
    //     * 查询存储桶记录
    //     *
    //     * @param param 参数
    //     * @return 结果
    //     */
    //    public List<MongoRecord> selectBucketRecords(DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param) {
    //        String dbName = param.getDbName();
    //        String bucketName = param.getCollectionName();
    //        GridFSBucket bucket = this.bucket(dbName, bucketName);
    //        int skip = Math.toIntExact(param.getStart());
    //        int limit = Math.toIntExact(param.getLimit());
    //        Bson filters = MongoConditionUtil.buildCondition(param.getFilters());
    //        GridFSFindIterable iterable = bucket.find(filters).limit(limit).skip(skip);
    //        List<MongoRecord> records = new ArrayList<>();
    //        DBColumns<MongoColumn> columns = this.bucketColumns();
    //        for (MongoColumn column : columns) {
    //            column.setDbName(dbName);
    //            column.setCollectionName(bucketName);
    //        }
    //        for (GridFSFile file : iterable) {
    //            MongoRecord record = this.toBucketRecord(columns, file);
    //            records.add(record);
    //        }
    //        return records;
    //    }
    //
    //    /**
    //     * 查询存储桶记录
    //     *
    //     * @param param 参数
    //     * @return 结果
    //     */
    //    public List<MongoRecord> selectBucketRecords(DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param) {
    //        String dbName = param.getDbName();
    //        String bucketName = param.getCollectionName();
    //        GridFSBucket bucket = this.bucket(dbName, bucketName);
    //        int skip = Math.toIntExact(param.getStart());
    //        int limit = Math.toIntExact(param.getLimit());
    //        Bson filters = MongoConditionUtil.buildCondition(param.getFilters());
    //        GridFSFindIterable iterable = bucket.find(filters).limit(limit).skip(skip);
    //        List<MongoRecord> records = new ArrayList<>();
    //        DBColumns<MongoColumn> columns = this.bucketColumns();
    //        for (MongoColumn column : columns) {
    //            column.setDbName(dbName);
    //            column.setCollectionName(bucketName);
    //        }
    //        for (GridFSFile file : iterable) {
    //            MongoRecord record = this.toBucketRecord(columns, file);
    //            records.add(record);
    //        }
    //        return records;
    //    }

    /**
     * 查询存储桶文件
     *
     * @param param 参数
     * @return 结果
     */
    public List<MongoBucketFile> selectBucketRecords(DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param) throws Exception {
        String dbName = param.getDbName();
        String bucketName = param.getCollectionName();
        GridFSBucket bucket = this.bucket(dbName, bucketName);
        int skip = Math.toIntExact(param.getStart());
        int limit = Math.toIntExact(param.getLimit());
        Bson filters = MongoConditionUtil.buildCondition(param.getFilters());
        GridFSFindIterable iterable = bucket.find(filters).limit(limit).skip(skip);
        List<MongoBucketFile> files = new ArrayList<>();
        for (GridFSFile file : iterable) {
            MongoBucketFile file1 = MongoBucketFile.of(file);
            file1.setDbName(dbName);
            file1.setBucketName(bucketName);
            files.add(file1);
        }
        return files;
    }

    //    /**
    //     * 查询单个记录
    //     *
    //     * @param dbName     数据库名称
    //     * @param bucketName 存储桶名称
    //     * @param _id        数据id
    //     * @return 结果
    //     */
    //    public MongoRecord selectBucketRecord(String dbName, String bucketName, Object _id) {
    //        if (_id == null) {
    //            throw new IllegalArgumentException("_id");
    //        }
    //        GridFSBucket bucket = this.bucket(dbName, bucketName);
    //        Bson filters = Filters.eq(ShellMongoUtil.ID, _id);
    //        GridFSFindIterable iterable = bucket.find(filters).limit(1);
    //        DBColumns<MongoColumn> columns = this.bucketColumns();
    //        for (MongoColumn column : columns) {
    //            column.setDbName(dbName);
    //            column.setCollectionName(bucketName);
    //        }
    //        GridFSFile file = iterable.first();
    //        if (file != null) {
    //            return this.toBucketRecord(columns, file);
    //        }
    //        return null;
    //    }

    /**
     * 查询单个记录
     *
     * @param dbName     数据库名称
     * @param bucketName 存储桶名称
     * @param _id        数据id
     * @return 结果
     */
    public MongoBucketFile selectBucketRecord(String dbName, String bucketName, Object _id) {
        if (dbName == null || bucketName == null || _id == null) {
            return null;
        }
        GridFSBucket bucket = this.bucket(dbName, bucketName);
        Bson filters = Filters.eq(ShellMongoUtil.ID, _id);
        GridFSFindIterable iterable = bucket.find(filters).limit(1);
        //        DBColumns<MongoColumn> columns = this.bucketColumns();
        //        for (MongoColumn column : columns) {
        //            column.setDbName(dbName);
        //            column.setCollectionName(bucketName);
        //        }
        GridFSFile file = iterable.first();
        if (file != null) {
            MongoBucketFile file1 = MongoBucketFile.of(file);
            file1.setDbName(dbName);
            file1.setBucketName(bucketName);
            return file1;
        }
        return null;
    }

    /**
     * 查询存储桶记录数量
     *
     * @param param 参数
     * @return 结果
     */
    public long selectBucketRecordCount(DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param) throws Exception {
        String dbName = param.getDbName();
        String collectionName = param.getCollectionName();
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, collectionName + ".files");
        Bson filters = MongoConditionUtil.buildCondition(param.getFilters());
        return collection.countDocuments(filters);
    }

    //    /**
    //     * 存储桶字段列表
    //     *
    //     * @return 结果
    //     */
    //    public DBColumns<MongoColumn> bucketColumns() {
    //        DBColumns<MongoColumn> columns = new DBColumns<>();
    //        MongoColumn idColumn = new MongoColumn("_id", I18nHelper.id());
    //        columns.add(idColumn);
    //        MongoColumn fileNameColumn = new MongoColumn("filename", I18nHelper.fileName());
    //        columns.add(fileNameColumn);
    //        MongoColumn lengthColumn = new MongoColumn("length", I18nHelper.length());
    //        columns.add(lengthColumn);
    //        MongoColumn chunkSizeColumn = new MongoColumn("chunkSize", I18nHelper.chunkSize());
    //        columns.add(chunkSizeColumn);
    //        MongoColumn uploadDateColumn = new MongoColumn("uploadDate", I18nHelper.uploadDate());
    //        columns.add(uploadDateColumn);
    //        //        MongoColumn contentTypeColumn = new MongoColumn("contentType", I18nHelper.contentType());
    //        //        columns.add(contentTypeColumn);
    //        //        MongoColumn md5Column = new MongoColumn("md5", "MD5");
    //        //        columns.add(md5Column);
    //        MongoColumn metadataColumn = new MongoColumn("metadata", I18nHelper.metadata());
    //        columns.add(metadataColumn);
    //        return columns;
    //    }

    /**
     * 上传存储桶记录
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     * @param file       文件
     * @return 结果
     */
    public ObjectId uploadBucketRecord(String dbName, String bucketName, File file) throws Exception {
        if (file == null) {
            throw new IllegalArgumentException("file");
        }
        //GridFSBucket bucket = this.bucket(dbName, bucketName);
        //FileInputStream fis = new FileInputStream(file);
        //ObjectId objectId;
        //try (fis) {
        //    objectId = bucket.uploadFromStream(file.getName(), fis);
        //}
        return this.uploadBucketRecord(dbName, bucketName, file.getName(), new FileInputStream(file));
    }

    /**
     * 上传存储桶记录
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     * @param file       文件
     * @param fName f名称
     * @return 结果
     */
    public ObjectId uploadBucketRecord(String dbName, String bucketName, String fName, InputStream file) throws Exception {
        if (file == null) {
            throw new IllegalArgumentException("file");
        }
        GridFSBucket bucket = this.bucket(dbName, bucketName);
        ObjectId objectId;
        try (file) {
            objectId = bucket.uploadFromStream(fName, file);
        }
        IOUtil.close(file);
        return objectId;
    }

    /**
     * 重新上传存储桶记录
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     * @param id         文件id
     * @param filename   文件名
     * @param file       文件
     */
    public void reuploadBucketRecord(String dbName, String bucketName, Object id, String filename, File file) throws Exception {
        if (file == null) {
            throw new IllegalArgumentException("file");
        }
        // 删除旧文件
        this.deleteBucketRecord(dbName, bucketName, id);
        // 上传记录
        if (id instanceof BsonValue bsonValue) {
            GridFSBucket bucket = this.bucket(dbName, bucketName);
            FileInputStream fis = new FileInputStream(file);
            try (fis) {
                bucket.uploadFromStream(bsonValue, filename, fis);
            }
        }
    }

    /**
     * 下载存储桶记录
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     * @param _id        数据id
     * @param file       文件
     */
    public void downloadBucketRecord(String dbName, String bucketName, Object _id, String file) throws FileNotFoundException {
        if (_id == null) {
            throw new IllegalArgumentException("_id");
        }
        if (file == null) {
            throw new IllegalArgumentException("file");
        }
        //GridFSBucket bucket = this.bucket(dbName, bucketName);
        //FileOutputStream fos = new FileOutputStream(file);
        //if (_id instanceof BsonValue bsonValue) {
        //    bucket.downloadToStream(bsonValue, fos);
        //} else if (_id instanceof ObjectId objectId) {
        //    bucket.downloadToStream(objectId, fos);
        //}
        //IOUtil.close(fos);
        this.downloadBucketRecord(dbName, bucketName, _id, new FileOutputStream(file));
    }

    /**
     * 下载存储桶记录
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     * @param _id        数据id
     * @param file       文件
     */
    public void downloadBucketRecord(String dbName, String bucketName, Object _id, OutputStream file) throws FileNotFoundException {
        if (_id == null) {
            throw new IllegalArgumentException("_id");
        }
        if (file == null) {
            throw new IllegalArgumentException("file");
        }
        GridFSBucket bucket = this.bucket(dbName, bucketName);
        if (_id instanceof BsonValue bsonValue) {
            bucket.downloadToStream(bsonValue, file);
        } else if (_id instanceof ObjectId objectId) {
            bucket.downloadToStream(objectId, file);
        }
        IOUtil.close(file);
    }

    /**
     * 删除存储桶记录
     *
     * @param dbName     数据库名称
     * @param bucketName 桶名称
     * @param _id        数据id
     * @return 结果
     */
    public long deleteBucketRecord(String dbName, String bucketName, Object _id) {
        if (_id == null) {
            throw new IllegalArgumentException("_id");
        }
        GridFSBucket bucket = this.bucket(dbName, bucketName);
        if (_id instanceof BsonValue bsonValue) {
            bucket.delete(bsonValue);
        } else if (_id instanceof ObjectId objectId) {
            bucket.delete(objectId);
        }
        return 1;
    }

    //    /**
    //     * 修改存储桶记录
    //     *
    //     * @param record 记录
    //     * @return 结果
    //     */
    //    public long updateBucketRecord(MongoRecord record) {
    //        MongoColumn column = record._idColumn();
    //        if (column == null) {
    //            throw new IllegalArgumentException("_id");
    //        }
    //        String dbName = column.getDbName();
    //        String bucketName = column.getCollectionName();
    //        com.mongodb.client.MongoCollection<Document> collection1 = this.collection(dbName, bucketName + ".files");
    //        Object _id = record._idValue();
    //        Bson filter = Filters.eq(ShellMongoUtil.ID, _id);
    //        FindIterable<Document> iterable = collection1.find(filter);
    //        Document document = iterable.first();
    //        if (document == null) {
    //            return 0;
    //        }
    //        Bson update = Updates.combine(
    //                Updates.set("filename", record.getValue("filename")),
    //                Updates.set("metadata", record.getValue("metadata"))
    //                //                Updates.set("contentType", record.getValue("contentType"))
    //        );
    //        UpdateResult result = collection1.updateOne(filter, update);
    //        return result.getMatchedCount();
    //    }

    /**
     * 修改存储桶记录
     *
     * @param record 记录
     * @return 结果
     */
    public long updateBucketRecord(MongoBucketFile record) {
        String dbName = record.getDbName();
        String bucketName = record.getBucketName();
        com.mongodb.client.MongoCollection<Document> collection1 = this.collection(dbName, bucketName + ".files");
        BsonValue _id = record.getId();
        Bson filter = Filters.eq(ShellMongoUtil.ID, _id);
        FindIterable<Document> iterable = collection1.find(filter);
        Document document = iterable.first();
        if (document == null) {
            return 0;
        }
        Bson update = null;
        if (record.getFileName() != null) {
            update = Updates.combine(Updates.set("filename", record.getFileName()));
        }
        if (record.getMetadata() != null) {
            update = Updates.combine(update, Updates.set("metadata", record.getMetadata()));
        }
        if (update != null) {
            UpdateResult result = collection1.updateOne(filter, update);
            return result.getMatchedCount();
        }
        return 0;
    }

    /**
     * 查询字段列表
     *
     * @param param 参数
     * @return 字段列表
     */
    public List<? extends MongoColumn> selectColumns(DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param) throws Exception {
        List<MongoRecord> records = this.selectCollectionRecords(param);
        return ShellMongoRecordUtil.columns(records);
    }

    /**
     * 版本号
     */
    private String version;

    /**
     * 查询版本信息
     *
     * @return 结果
     */
    public String selectVersion() {
        if (this.version == null) {
            Document buildInfo = this.mongoClient.getDatabase("admin")
                    .runCommand(new Document("buildInfo", 1));
            this.version = buildInfo.getString("version");
        }
        return this.version;
    }

    /**
     * 查询服务信息信息
     *
     * @return 结果
     */
    public Map<?, ?> selectHostInfo() {
        Document hostInfo = this.mongoClient.getDatabase("admin")
                .runCommand(new Document("hostInfo", 1));
        return new HashMap<>(hostInfo);
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    /**
     * 执行单段脚本
     *
     * @param dbName 数据库名称
     * @param script 脚本
     * @return 结果
     */
    public ShellMongoExecuteResult executeSingleScript(String dbName, String script) {
        this.shellEngine().db(dbName);
        ShellMongoExecuteResult result = new ShellMongoExecuteResult();
        result.setContent(script);
        long start = System.currentTimeMillis();
        try {
            Object obj = this.shellEngine().eval(script);
            this.parseResult(result, obj, dbName, null);
            result.setMsg("ok");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            result.setSuccess(false);
            result.setMsg(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
        }
        long end = System.currentTimeMillis();
        result.setUsed(end - start);
        return result;
    }

    /**
     * Execute a MongoDB database command.
     *
     * @param dbName  database name
     * @param command command
     * @return command result
     */
    public Document runCommand(String dbName, Bson command) {
        if (this.mongoClient == null) {
            throw new IllegalStateException("MongoDB client is not connected");
        }
        if (StringUtil.isBlank(dbName)) {
            throw new IllegalArgumentException("Database is required");
        }
        if (command == null) {
            throw new IllegalArgumentException("Command is required");
        }
        return this.mongoClient.getDatabase(dbName).runCommand(command);
    }

    /**
     * 解析结果
     *
     * @param result         结果
     * @param obj            对象
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     */
    private void parseResult(ShellMongoExecuteResult result, Object obj, String dbName, String collectionName) {
        if (obj instanceof MongoScriptFindCursor cursor) {
            this.parseResult(result, cursor.toArray(), cursor.getDbName(), cursor.getCollectionName());
        } else if (obj instanceof MongoScriptCursor cursor) {
            this.parseResult(result, cursor.toArray(), dbName, collectionName);
        } else if (obj instanceof List<?> list) {
            result.setSuccess(true);
            List<MongoRecord> records = new ArrayList<>();
            for (Object o : list) {
                MongoRecord record = toMongoRecord(o, dbName, collectionName);
                if (record != null) {
                    records.add(record);
                }
            }
            result.parseResult(records);
        } else if (obj instanceof DeleteResult result1) {
            result.setSuccess(true);
            result.setUpdateCount(result1.getDeletedCount());
        } else if (obj instanceof InsertOneResult result1) {
            result.setSuccess(true);
            if (result1.getInsertedId() != null) {
                result.setUpdateCount(1);
            }
        } else if (obj instanceof InsertManyResult result1) {
            result.setSuccess(true);
            result.setUpdateCount(result1.getInsertedIds().size());
        } else if (obj instanceof UpdateResult result1) {
            result.setSuccess(true);
            result.setUpdateCount(result1.getModifiedCount());
        } else if (isScriptWrapper(obj)) {
            // createCollection/getSiblingDB/getCollection 等 DDL 返回的是脚本引擎包装对象，
            // 不是查询结果；若被 toMongoRecord 序列化成单行 JSON，query 页会误判为查询并弹出结果 tab。
            result.setSuccess(true);
        } else {
            result.setSuccess(true);
            MongoRecord record = this.toMongoRecord(obj, dbName, collectionName);
            if (record != null) {
                result.parseResult(List.of(record));
            }
        }
    }

    /**
     * 判断是否为脚本引擎的包装对象（库/集合/游标）。这类对象是 DDL 或链式调用的中间态，
     * 不应作为查询结果展示，否则查询页会误弹结果 tab（显示一整段序列化 JSON）。
     *
     * @param obj 脚本求值结果
     * @return 包装对象返回 true
     */
    private static boolean isScriptWrapper(Object obj) {
        return obj instanceof MongoScriptDatabase
                || obj instanceof MongoScriptCollection
                || obj instanceof MongoScriptCursor
                || obj instanceof MongoScriptFindCursor;
    }

    /**
     * 转换为mongo记录
     *
     * @param obj            对象
     * @param dbName         数据库名称
     * @param collectionName 集合名称
     */
    private MongoRecord toMongoRecord(Object obj, String dbName, String collectionName) {
        if (obj instanceof Document document) {
            return ShellMongoRecordUtil.docToRecord(dbName, collectionName, document);
        }
        if (obj != null) {
            DBColumns<MongoColumn> columns = new DBColumns<>();
            MongoColumn column = new MongoColumn(I18nHelper.result());
            column.setDbName(dbName);
            column.setTableName(collectionName);
            columns.add(column);
            MongoRecord record = new MongoRecord(columns);
            record.putValue(column, JSONUtil.toJson(obj));
            return record;
        }
        return null;
    }

    /**
     * 执行脚本
     *
     * @param dbName 数据库名称
     * @param script 脚本
     * @return 结果
     */
    public DBQueryResults<ShellMongoExecuteResult> executeScript(String dbName, String script) {
        this.shellEngine().db(dbName);
        DBQueryResults<ShellMongoExecuteResult> results = new DBQueryResults<>();
        try {
            MongoScriptParser parser = MongoScriptParser.getParser(script);
            List<String> sqlList = parser.parseScript();
            if (sqlList.isEmpty()) {
                throw new IllegalArgumentException(
                        "No executable MongoDB statement found. Statements must start with db. and end with ';'.");
            }
            for (String sql1 : sqlList) {
                ShellMongoExecuteResult result = this.executeSingleScript(dbName, sql1);
                results.addResult(result);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            results.parseError(ex);
        }
        return results;
    }

    /**
     * 列举函数
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public List<MongoFunction> listFunctions(String dbName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, ShellMongoUtil.SYSTEM_JS);
        List<MongoFunction> functions = new ArrayList<>();
        FindIterable<Document> iter = collection.find();
        for (Document document : iter) {
            MongoFunction function = new MongoFunction();
            Object value = document.get("value");
            if (value instanceof Code code) {
                function.setName(document.getString("_id"));
                function.setCode(code.getCode());
                function.setDbName(dbName);
                functions.add(function);
            }
        }
        return functions;
    }

    /**
     * 创建函数
     *
     * @param dbName       数据库名称
     * @param functionName 函数名称
     * @param code         函数代码
     * @return 结果
     */
    public BsonValue createFunction(String dbName, String functionName, String code) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, ShellMongoUtil.SYSTEM_JS);
        Document funcDoc = new Document()
                .append("_id", functionName)
                .append("value", new Code(code));
        InsertOneResult result = collection.insertOne(funcDoc);
        return result.getInsertedId();
    }

    /**
     * 修改函数
     *
     * @param dbName       数据库名称
     * @param functionName 函数名称
     * @param code         函数代码
     * @return 结果
     */
    public boolean alertFunction(String dbName, String functionName, String code) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, ShellMongoUtil.SYSTEM_JS);
        Bson filter = Filters.eq("_id", functionName);
        Bson update = Updates.set("value", new Code(code));
        UpdateResult result = collection.updateOne(filter, update);
        return result.getMatchedCount() == 1;
    }

    /**
     * 查询函数
     *
     * @param dbName       数据库名称
     * @param functionName 函数名称
     * @return 结果
     */
    public MongoFunction selectFunction(String dbName, String functionName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, ShellMongoUtil.SYSTEM_JS);
        Bson filter = Filters.eq("_id", functionName);
        FindIterable<Document> iter = collection.find(filter);
        Document document = iter.first();
        if (document != null) {
            MongoFunction function = new MongoFunction();
            Code code = (Code) document.get("value");
            function.setName(document.getString("_id"));
            function.setCode(code.getCode());
            function.setDbName(dbName);
            return function;
        }
        return null;
    }

    /**
     * 删除函数
     *
     * @param dbName       数据库名称
     * @param functionName 函数名称
     * @return 结果
     */
    public boolean dropFunction(String dbName, String functionName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, ShellMongoUtil.SYSTEM_JS);
        Bson filter = Filters.eq("_id", functionName);
        Document document = collection.findOneAndDelete(filter);
        return document != null;
    }

    /**
     * 重命名函数
     *
     * @param dbName  数据库名称
     * @param oldName 旧名称
     * @param newName 新名称
     * @return 结果
     */
    public boolean renameFunction(String dbName, String oldName, String newName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, ShellMongoUtil.SYSTEM_JS);
        Bson filter = Filters.eq("_id", oldName);
        FindIterable<Document> iter = collection.find(filter);
        Document document = iter.first();
        if (document != null) {
            Document newFunc = new Document()
                    .append("_id", newName)
                    .append("value", document.get("value"));
            collection.insertOne(newFunc);
            collection.deleteOne(filter);

            return true;
        }
        return false;
    }

    /**
     * 获取函数数量
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public long functionSize(String dbName) {
        com.mongodb.client.MongoCollection<Document> collection = this.collection(dbName, ShellMongoUtil.SYSTEM_JS);
        return collection.countDocuments();
    }

    /**
     * 列举用户
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public List<MongoUser> listUsers(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        Document document = ShellMongoUserUtil.getUsers(database);
        List<Document> list = document.getList("users", Document.class);
        List<MongoUser> users = new ArrayList<>();
        for (Document document1 : list) {
            MongoUser user = new MongoUser();
            user.setDb(document1.getString("db"));
            user.setUser(document1.getString("user"));
            List<Document> roles = document1.getList("roles", Document.class);
            List<MongoUserRole> rolesList = new ArrayList<>();
            for (Document role : roles) {
                MongoUserRole userRole = new MongoUserRole();
                userRole.setDb(role.getString("db"));
                userRole.setRole(role.getString("role"));
                rolesList.add(userRole);
            }
            user.setRoles(rolesList);
            users.add(user);
        }
        return users;
    }

    /**
     * 创建用户
     *
     * @param dbName 数据库名称
     * @param user   用户
     * @return 结果
     */
    public boolean createUser(String dbName, MongoUser user) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        List<Document> roles = new ArrayList<>();
        for (MongoUserRole role : user.getRoles()) {
            Document document = new Document();
            document.put("db", role.getDb());
            document.put("role", role.getRole());
            roles.add(document);
        }
        Document document = ShellMongoUserUtil.createUser(database, user.getUser(), user.getPassword(), roles);
        return !document.isEmpty();
    }

    /**
     * 删除用户
     *
     * @param dbName 数据库名称
     * @param user   用户
     * @return 结果
     */
    public boolean dropUser(String dbName, String user) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        Document document = ShellMongoUserUtil.dropUser(database, user);
        return !document.isEmpty();
    }

    /**
     * 获取用户数量
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public long userSize(String dbName) {
        com.mongodb.client.MongoDatabase database = this.mongoClient.getDatabase(dbName);
        Document document = ShellMongoUserUtil.getUsers(database);
        if (document.get("users") instanceof Collection<?> collection) {
            return collection.size();
        }
        return 0;
    }

    /**
     * 执行脚本
     *
     * @param dbName 数据库名称
     * @param script 脚本
     * @return 结果
     * @throws Exception 异常
     */
    public Object eval(String dbName, String script) throws Exception {
        try {
            this.shellEngine().db(dbName);
            return this.shellEngine().eval(script);
        } catch (Exception ex) {
            JulLog.warn("script:\n" + script);
            throw ex;
        }
    }

    @Override
    public void lsFileDynamic(String filePath, Consumer<MongoBucketFile> fileCallback) throws Exception {

    }

    @Override
    public void delete(MongoBucketFile file) throws Exception {
        this.deleteBucketRecord(file.getDbName(), file.getBucketName(), file.getId());
    }

    @Override
    public void delete(String file) throws Exception {

    }

    @Override
    public void deleteDir(String dir) throws Exception {

    }

    @Override
    public void deleteDirRecursive(String dir) throws Exception {

    }

    @Override
    public boolean rename(MongoBucketFile file, String newName) throws Exception {
        MongoBucketFile file1 = new MongoBucketFile();
        file1.setId(file.getId());
        file1.setFileName(newName);
        file1.setDbName(file.getDbName());
        file1.setBucketName(file.getBucketName());
        return this.updateBucketRecord(file1) != 0;
    }

    @Override
    public boolean exist(String filePath) throws Exception {
        return false;
    }

    @Override
    public String realpath(String filePath) throws Exception {
        return "";
    }

    @Override
    public void touch(String filePath) throws Exception {

    }

    @Override
    public boolean createDir(String filePath) throws Exception {
        return false;
    }

    @Override
    public String workDir() throws Exception {
        return "";
    }

    @Override
    public void cd(String filePath) throws Exception {

    }

    @Override
    public void get(MongoBucketFile remoteFile, String localFile, Function<Long, Boolean> callback) throws Exception {
        // 操作
        ShellClientActionUtil.forAction(this.connectName(), "get " + remoteFile.getFileName());
        if (callback == null) {
            this.downloadBucketRecord(remoteFile.getDbName(), remoteFile.getBucketName(), remoteFile.getId(), localFile);
        } else {
            OutputStream os = ShellFileProgressMonitor.of(new FileOutputStream(localFile), callback);
            this.downloadBucketRecord(remoteFile.getDbName(), remoteFile.getBucketName(), remoteFile.getId(), os);
        }
    }

    @Override
    public InputStream getStream(MongoBucketFile remoteFile, Function<Long, Boolean> callback) throws Exception {
        return null;
    }

    @Override
    public void put(InputStream localFile, String remoteFile, Function<Long, Boolean> callback) throws Exception {
        String dbName = ShellMongoHelper.getDbName(remoteFile);
        String bucketName = ShellMongoHelper.getBucketName(remoteFile);
        String fileName = ShellMongoHelper.getFileName(remoteFile);
        InputStream in;
        if (callback != null) {
            in = ShellFileProgressMonitor.of(localFile, callback);
        } else {
            in = localFile;
        }
        ObjectId id = this.uploadBucketRecord(dbName, bucketName, fileName, in);
        ThreadLocalUtil.setVal("id", id);
        ThreadLocalUtil.setVal("dbName", dbName);
        ThreadLocalUtil.setVal("bucketName", bucketName);
    }

    @Override
    public OutputStream putStream(String remoteFile, Function<Long, Boolean> callback) throws Exception {
        return null;
    }

    /**
     * 删除竞争器
     */
    private final Competitor deleteCompetitor = new Competitor(5);

    @Override
    public Competitor deleteCompetitor() {
        return this.deleteCompetitor;
    }

    private final ObservableList<ShellFileDeleteTask> deleteTasks = FXCollections.observableArrayList();

    @Override
    public ObservableList<ShellFileDeleteTask> deleteTasks() {
        return deleteTasks;
    }

    /**
     * 上传竞争器
     */
    private final Competitor uploadCompetitor = new Competitor(2);

    @Override
    public Competitor uploadCompetitor() {
        return this.uploadCompetitor;
    }

    private final ObservableList<ShellFileUploadTask> uploadTasks = FXCollections.observableArrayList();

    @Override
    public ObservableList<ShellFileUploadTask> uploadTasks() {
        return uploadTasks;
    }

    /**
     * 下载竞争器
     */
    private final Competitor downloadCompetitor = new Competitor(2);

    @Override
    public Competitor downloadCompetitor() {
        return this.downloadCompetitor;
    }

    private final ObservableList<ShellFileDownloadTask> downloadTasks = FXCollections.observableArrayList();

    @Override
    public ObservableList<ShellFileDownloadTask> downloadTasks() {
        return downloadTasks;
    }

    @Override
    public Competitor transportCompetitor() {
        return null;
    }

    @Override
    public ObservableList<ShellFileTransportTask> transportTasks() {
        return null;
    }

    @Override
    public void closeDelayResources() {

    }

    @Override
    public boolean chmod(int permissions, String filePath) throws Exception {
        return false;
    }

    @Override
    public MongoBucketFile fileInfo(String filePath) throws Exception {
        return null;
    }
}
