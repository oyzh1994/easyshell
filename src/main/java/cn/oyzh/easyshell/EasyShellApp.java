package cn.oyzh.easyshell;

import cn.oyzh.common.SysConst;
import cn.oyzh.common.dto.Project;
import cn.oyzh.common.exception.ExceptionUtil;
import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.log.JulLevel;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.log.JulUtil;
import cn.oyzh.common.object.ObjectWatcherManager;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.system.ProcessInstanceLock;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellExceptionParser;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.store.ShellStoreUtil;
import cn.oyzh.easyshell.tabs.message.ShellMessageTabController;
import cn.oyzh.easyshell.util.ShellMemoryUtil;
import cn.oyzh.easyshell.util.ShellVersionChecker;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.easyshell.util.access.ShellAccessColumnUtil;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseColumnUtil;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineColumnUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltColumnUtil;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbColumnUtil;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbColumnUtil;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbConditionUtil;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbConditionUtil;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.easyshell.util.trino.ShellTrinoConditionUtil;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.easyshell.util.hive.ShellHiveConditionUtil;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdColumnUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixConditionUtil;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.easyshell.util.h2.ShellH2ColumnUtil;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbColumnUtil;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;
import cn.oyzh.easyshell.derby.condition.DerbyConditionUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseColumnUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoColumnUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.easyshell.util.tidb.ShellTidbColumnUtil;
import cn.oyzh.easyshell.x11.ShellX11Manager;
import cn.oyzh.event.EventFactory;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.event.FXEventBus;
import cn.oyzh.fx.plus.event.FXEventConfig;
import cn.oyzh.fx.plus.ext.FXApplication;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.opacity.OpacityManager;
import cn.oyzh.fx.plus.theme.ThemeManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nManager;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.bouncycastle.crypto.encodings.PKCS1Encoding;

import java.io.File;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;

/**
 * 程序主入口
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class EasyShellApp extends FXApplication implements EventListener {

    static {
        normalizeDefaultLocale();
    }

    /**
     * 规范化默认区域设置，移除脚本扩展（如 zh_CN_#Hans）。
     * JDK 27 起默认 Locale 会携带脚本信息，Derby 客户端在异常回退流程中会把 Locale 字符串写入固定长度的 CHAR 字段，
     * 脚本扩展会触发 22001 截断异常；同时部分方言判断依赖 Locale.CHINA 等传统区域对象。
     */
    private static void normalizeDefaultLocale() {
        Locale locale = Locale.getDefault();
        if (!locale.getScript().isEmpty()) {
            Locale.Builder builder = new Locale.Builder().setLanguage(locale.getLanguage());
            if (!locale.getCountry().isEmpty()) {
                builder.setRegion(locale.getCountry());
            }
            if (!locale.getVariant().isEmpty()) {
                builder.setVariant(locale.getVariant());
            }
            if (!locale.getExtensionKeys().isEmpty()) {
                locale.getExtensionKeys().forEach(key -> builder.setExtension(key, locale.getExtension(key)));
            }
            Locale.setDefault(builder.build());
        }
    }

    /**
     * 项目信息
     */
    private static final Project PROJECT = Project.load();

    /**
     * 实例锁文件名
     */
    private static final String INSTANCE_LOCK_FILE = "easyshell.lock";

    /**
     * 实例锁
     */
    private static ProcessInstanceLock instanceLock;

    /**
     * 程序主入口
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        try {
            // 首先要初始化这部分信息
            SysConst.projectName(PROJECT.getName());
            //            SysConst.tempDir(ShellConst.getTempPath());
            SysConst.storeDir(ShellConst.getStorePath());
            SysConst.cacheDir(ShellConst.getCachePath());
            // 单例检查
            if (!checkSingleInstance()) {
                return;
            }
            //            // 初始化jfx缓存目录
            //            ShellConst.initJfxCache();
            //            // 禁用mysql主动清理线程
            //            System.setProperty(PropertyDefinitions.SYSP_disableAbandonedConnectionCleanup, "true");
            // 关闭BouncyCastle的自签名检查
            System.setProperty(PKCS1Encoding.NOT_STRICT_LENGTH_ENABLED_PROPERTY, "true");
            //            // 开启fx的预览功能
            //            FXUtil.enablePreview();
            // 设置默认异常捕捉器
            Thread.setDefaultUncaughtExceptionHandler((t, ex) -> {
                if (!ExceptionUtil.hasMessage(ex, "isImageAutoSize")) {
                    ex.printStackTrace();
                    JulLog.error("thread:{} caught error:{}", t.getName(), ex.getMessage(), ex);
                }
            });
            // 储存初始化
            ShellStoreUtil.init();
            // 配置对象
            ShellSetting setting = ShellSettingStore.SETTING;
            // 预处理管线
            FXUtil.prepareOrder(setting.getGraphicMode());
            // 预处理prism
            FXUtil.preparePrism();
            if (JulLog.isInfoEnabled()) {
                JulLog.info("Application starting...");
            }
            if (OSUtil.isWindows()) {
                FXConst.appIcon(ShellConst.ICON_32_PATH);
            } else {
                FXConst.appIcon(ShellConst.ICON_PATH);
            }
            JulLog.setLevel(JulLevel.WARN);
            // 事件总线
            EventFactory.registerEventBus(FXEventBus.class);
            EventFactory.syncEventConfig(FXEventConfig.SYNC);
            EventFactory.asyncEventConfig(FXEventConfig.ASYNC);
            EventFactory.defaultEventConfig(FXEventConfig.DEFAULT);
            launch(EasyShellApp.class, args);
        } catch (Exception ex) {
            ex.printStackTrace();
            JulLog.warn("main error", ex);
        } finally {
            releaseInstanceLock();
        }
    }

    /**
     * 检查程序是否重复启动。
     *
     * @return 是否允许启动
     */
    private static boolean checkSingleInstance() {
        Path lockFile = Path.of(ShellConst.getStorePath(), INSTANCE_LOCK_FILE);
        try {
            ProcessInstanceLock lock = ProcessInstanceLock.tryAcquire(lockFile);
            if (lock.isAcquired()) {
                instanceLock = lock;
                return true;
            }
            JulLog.warn("another EasyShell instance is running, lock:{}, status:{}, pid:{}",
                    lock.getLockFile(), lock.getStatus(), lock.getOwnerPid());
            MessageBox.warn(I18nHelper.programTip1(), (Window) null);
        } catch (Exception ex) {
            JulLog.error("check single instance failed, lock:{}", lockFile, ex);
            String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
            MessageBox.warn(message, (Window) null);
        }
        return false;
    }

    /**
     * 释放实例锁。
     */
    private static void releaseInstanceLock() {
        if (instanceLock != null) {
            instanceLock.close();
            instanceLock = null;
        }
    }

    @Override
    public void init() throws Exception {
        try {
            // fx程序实例
            FXConst.INSTANCE = this;
            // 日志开始
            if (JulLog.isInfoEnabled()) {
                JulLog.info("{} init start.", SysConst.projectName());
            }
            // 配置对象
            ShellSetting setting = ShellSettingStore.SETTING;
            // 应用区域
            I18nManager.apply(setting.getLocale());
            // 应用字体
            FontManager.apply(setting.fontConfig());
            // 应用主题
            ThemeManager.apply(setting.themeConfig());
            // 应用图标颜色配置（默认单色，可在设置中开启多彩）
            SVGGlyph.setGlobalColorful(setting.isColorfulIcon());
            // 应用透明度
            OpacityManager.apply(setting.opacityConfig());
            // 注册异常处理器
            MessageBox.registerExceptionParser(ShellExceptionParser.INSTANCE);
            // 注册事件处理
            EventListener.super.register();
            // 调用父类
            super.init();
        } catch (Exception ex) {
            ex.printStackTrace();
            JulLog.warn("main error", ex);
        }
    }

    //    @Override
    //    public void start(Stage primaryStage) {
    //        try {
    //            super.start(primaryStage);
    //            // 注册处理器
    //            // TerminalManager.setLoadHandler(ZKTerminalPane.TERMINAL_NAME, ZKTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(RedisTerminalPane.TERMINAL_NAME, RedisTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(ValkeyTerminalPane.TERMINAL_NAME, ValkeyTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(MysqlTerminalPane.TERMINAL_NAME, MysqlTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(MariadbTerminalPane.TERMINAL_NAME, MariadbTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(MongoTerminalPane.TERMINAL_NAME, MongoTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(DamengTerminalPane.TERMINAL_NAME, DamengTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(PostgresqlTerminalPane.TERMINAL_NAME, PostgresqlTerminalManager::registerHandlers);
    //            // TerminalManager.setLoadHandler(ShellSqliteTerminalPane.TERMINAL_NAME, ShellSqliteTerminalManager::registerHandlers);
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            JulLog.warn("start error", ex);
    //        }
    //    }

    @Override
    protected void afterStarted() {
        DBColumnFieldManager.registerInitializer(DBDialect.MYSQL, ShellMysqlColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.GREATSQL, ShellGreatsqlColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.MONGODB, ShellMongoColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DAMENG, ShellDamengColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.FIREBIRD, ShellFirebirdColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.IRIS, ShellIrisColumnUtil::init);
        IrisConditionUtil.ensureRegistered();
        DBColumnFieldManager.registerInitializer(DBDialect.SQLITE, ShellSqliteColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.H2, ShellH2ColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.HSQLDB, ShellHsqldbColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DERBY, ShellDerbyColumnUtil::init);
        DerbyConditionUtil.ensureRegistered();
        DBColumnFieldManager.registerInitializer(DBDialect.MARIADB, ShellMariadbColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.TIDB, ShellTidbColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DOLT, ShellDoltColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.OCEANBASE, ShellOceanbaseColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.POLARDBX, ShellPolardbxColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.OPENGAUSS, ShellOpenGaussColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.KINGBASE, ShellKingbaseColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.COCKROACHDB, ShellCockroachDBColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.ORACLE, ShellOracleColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.SQLSERVER, ShellSqlServerColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DB2, ShellDb2ColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.JDBC, ShellJdbcColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.ACCESS, ShellAccessColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DUCKDB, ShellDuckdbColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.CLICKHOUSE, ShellClickhouseColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.CRATEDB, ShellCrateDBColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.TDENGINE, ShellTdengineColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.QUESTDB, ShellQuestdbColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.INFLUXDB, ShellInfluxdbColumnUtil::init);
        ShellInfluxdbConditionUtil.ensureRegistered();
        DBColumnFieldManager.registerInitializer(DBDialect.PHOENIX, ShellPhoenixColumnUtil::init);
        ShellQuestdbConditionUtil.ensureRegistered();
        DBColumnFieldManager.registerInitializer(DBDialect.TRINO, ShellTrinoColumnUtil::init);
        ShellTrinoConditionUtil.ensureRegistered();
        ShellPhoenixConditionUtil.ensureRegistered();
        DBColumnFieldManager.registerInitializer(DBDialect.HIVE, ShellHiveColumnUtil::init);
        ShellHiveConditionUtil.ensureRegistered();
        // 动态 JDBC Provider 改为延迟注册：启动阶段只登记提供者，首次创建 JDBC 连接时
        // 才由 ShellJdbcDriverContext 初始化驱动注册表与隔离类加载器池，避免启动时预加载相关类
        // 初始化动态 JDBC Provider
        // ShellJdbcDriverContext.initialize();
        DBConnManager.configureProvider(() -> ShellJdbcDriverContext.MANAGER);
        // 协议驱动 jar 的挂载、自检与版本校验改为按需执行：连接/聊天/终端/导入导出等入口
        // 在使用协议前由 ShellProtocolDriverGuard 校验并按需追加驱动 jar，驱动安装流程装完也会自检；
        // 启动阶段不再扫描驱动目录、创建隔离类加载器加载入口类，避免无谓的元空间占用
        // 把已装的协议驱动 jar 接进应用类路径（启动器新建的类加载器不含用户驱动目录）
        // ShellDriverClassLoaders.appendInstalled();
        // 自检已装驱动目录里的 jar 是否自洽（缺件会写日志，不让用户在连接时报缺类）
        // ShellDriverClassLoaders.selfCheckInstalled();
        // 校验协议驱动版本与应用绑定版本是否一致（结论写日志，启动时不弹窗）
        // ShellProtocolDriverGuard.verifyAtStartup();
        // 协议驱动版本不一致时汇总一次（当前只写日志，提示方式待定）
        // ShellProtocolDriverGuard.reportStartupProblems();
        // 开启更新提醒时才在启动后异步检测正式版本
        ShellVersionChecker.checkOnStartup();
        // 正式环境
        if (SystemUtil.isProd()) {
            // 开启定期gc
            SystemUtil.gcInterval(60_000);
            // 禁用对象观察
            ObjectWatcherManager.disable();
            //                // 打印元数据
            //                DBUtil.ENABLE_PRINT_METADATA = false;
        } else {
            // 开启定期gc
            SystemUtil.gcInterval(15_000);
            //                // 打印元数据
            //                DBUtil.ENABLE_PRINT_METADATA = true;
            // 启用对象观察
            // ObjectWatcherManager.enable();
            ObjectWatcherManager.disable();
        }
        // 配置对象
        ShellSetting setting = ShellSettingStore.SETTING;
        // 按内存模式应用定期页卸载：标准不启用，压缩加交换与压缩分别走对应策略，重启后生效
        ShellMemoryUtil.applyOnStartup(setting.getMemoryMode(), 5000, 15000);
        // 初始gc，尽快降低内存占用
        ThreadUtil.startVirtual(() -> {
            int count = 3;
            while (count-- > 0) {
                SystemUtil.gc();
                ThreadUtil.sleep(3000);
            }
        });
        super.afterStarted();
    }

    @Override
    public void stop() {
        try {
            // 停止客户端检测
            ShellClientChecker.stop();
            // 关闭x11服务
            ShellX11Manager.stopXServer_built_in();
            // 储存销毁
            ShellStoreUtil.destroy();
            // 取消注册事件处理
            EventListener.super.unregister();
            // 清理缓存
            File cacheDir = new File(ShellConst.getCachePath());
            FileUtil.clearDir(cacheDir, null, null, null, null);
            // 清理日志，仅保留15天内的日志
            File logsDir = new File(JulUtil.getLogsDir());
            FileUtil.clearDir(logsDir, null, null, null, file -> {
                long now = System.currentTimeMillis();
                return now - file.lastModified() > 15 * 24 * 3600 * 1000L;
            });
        } finally {
            // 所有资源释放后再移除实例锁
            releaseInstanceLock();
        }
        super.stop();
    }

    @Override
    protected void showMainView() {
        // try {
        //     // 显示主页面
        //     StageManager.showStage(MainController.class);
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     JulLog.warn("showMainView error", ex);
        // }
        ShellViewFactory.shellMain();
        // 绑定全屏按钮
        if (!OSUtil.isMacOS()) {
            Stage stage = StageManager.getPrimaryStage();
            stage.setFullScreenExitKeyCombination(new KeyCodeCombination(KeyCode.F11));
            AtomicBoolean fullScreen = new AtomicBoolean();
            stage.fullScreenProperty().addListener((observable, oldValue, newValue) -> {
                if (oldValue && !newValue) {
                    fullScreen.set(true);
                    FXUtil.runLater(() -> fullScreen.set(false));
                }
            });
            stage.getScene().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.F11) {
                    if (fullScreen.get() || stage.isFullScreen()) {
                        event.consume();
                    } else if (!event.isConsumed()) {
                        stage.setFullScreen(true);
                        event.consume();
                    }
                } else if (stage.isFullScreen()) {
                    event.consume();
                }
            });
        }
    }

    //    @Override
    //    protected void initSystemTray() {
    // try {
    //     if (!TrayManager.supported()) {
    //         JulLog.warn("tray is not supported.");
    //         return;
    //     }
    //     if (TrayManager.exist()) {
    //         return;
    //     }
    //     // 初始化
    //     if (OSUtil.isWindows()) {
    //         TrayManager.init(ShellConst.ICON_24_PATH);
    //     } else {
    //         TrayManager.init(ShellConst.ICON_PATH);
    //     }
    //     // 设置标题
    //     TrayManager.setTitle(PROJECT.getName() + " v" + PROJECT.getVersion());
    //     // 打开主页
    //     TrayManager.addMenuItem(new DesktopTrayItem( ShellViewFactory::shellMain));
    //     // 打开设置
    //     TrayManager.addMenuItem(new SettingTrayItem( ShellViewFactory::setting));
    //     // 退出程序
    //     TrayManager.addMenuItem(new QuitTrayItem( () -> {
    //         JulLog.warn("exit app by tray.");
    //         StageManager.exit();
    //     }));
    //     // 鼠标事件
    //     TrayManager.onMouseClicked(e -> {
    //         // 单击鼠标主键，显示主页
    //         if (e.getButton() == MouseEvent.BUTTON1) {
    //             ShellViewFactory.shellMain();
    //         }
    //     });
    //     // 显示托盘
    //     TrayManager.show();
    // } catch (Exception ex) {
    //     JulLog.warn("不支持系统托盘!", ex);
    // }
    //    }

    /**
     * 事件消息
     *
     * @param formatter 事件
     */
    @EventSubscribe
    private void onEventMsg(EventFormatter formatter) {
        ShellMessageTabController.pushEvent(formatter);
    }
}
