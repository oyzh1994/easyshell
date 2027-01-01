package cn.oyzh.easyshell.util;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;

import java.util.Locale;

/**
 * @author oyzh
 * @since 2025-03-06
 */

public class ShellI18nHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellI18nHelper() {
    }

    /**
     * 获取文件Tip1
     *
     * @return 结果字符串
     */
    public static String fileTip1() {
        return I18nResourceBundle.i18nString("shell.file.tip1");
    }

    /**
     * 获取文件Tip2
     *
     * @return 结果字符串
     */
    public static String fileTip2() {
        return I18nResourceBundle.i18nString("shell.file.tip2");
    }

    /**
     * 获取文件Tip3
     *
     * @return 结果字符串
     */
    public static String fileTip3() {
        return I18nResourceBundle.i18nString("shell.file.tip3");
    }

    /**
     * 获取文件Tip4
     *
     * @return 结果字符串
     */
    public static String fileTip4() {
        return I18nResourceBundle.i18nString("shell.file.tip4");
    }

    /**
     * 获取文件Tip5
     *
     * @return 结果字符串
     */
    public static String fileTip5() {
        return I18nResourceBundle.i18nString("shell.file.tip5");
    }

    /**
     * 获取文件Tip6
     *
     * @return 结果字符串
     */
    public static String fileTip6() {
        return I18nResourceBundle.i18nString("shell.file.tip6");
    }

    /**
     * 获取文件Tip7
     *
     * @return 结果字符串
     */
    public static String fileTip7() {
        return I18nResourceBundle.i18nString("shell.file.tip7");
    }

    /**
     * 获取文件Tip8
     *
     * @return 结果字符串
     */
    public static String fileTip8() {
        return I18nResourceBundle.i18nString("shell.file.tip8");
    }

    /**
     * 获取文件Tip9
     *
     * @return 结果字符串
     */
    public static String fileTip9() {
        return I18nResourceBundle.i18nString("shell.file.tip9");
    }

    /**
     * 获取文件Tip11
     *
     * @return 结果字符串
     */
    public static String fileTip11() {
        return I18nResourceBundle.i18nString("shell.file.tip11");
    }

    /**
     * 获取文件Tip12
     *
     * @return 结果字符串
     */
    public static String fileTip12() {
        return I18nResourceBundle.i18nString("shell.file.tip12");
    }

    /**
     * 获取文件Tip13
     *
     * @return 结果字符串
     */
    public static String fileTip13() {
        return I18nResourceBundle.i18nString("shell.file.tip13");
    }

    /**
     * 获取文件Tip15
     *
     * @return 结果字符串
     */
    public static String fileTip15() {
        return I18nResourceBundle.i18nString("shell.file.tip15");
    }

    /**
     * 获取文件Tip16
     *
     * @return 结果字符串
     */
    public static String fileTip16() {
        return I18nResourceBundle.i18nString("shell.file.tip16");
    }

    /**
     * 获取文件Tip17
     *
     * @return 结果字符串
     */
    public static String fileTip17() {
        return I18nResourceBundle.i18nString("shell.file.tip17");
    }

    /**
     * 获取文件Tip18
     *
     * @return 结果字符串
     */
    public static String fileTip18() {
        return I18nResourceBundle.i18nString("shell.file.tip18");
    }

    /**
     * 获取文件Tip19
     *
     * @return 结果字符串
     */
    public static String fileTip19() {
        return I18nResourceBundle.i18nString("shell.file.tip19");
    }

    /**
     * 获取文件Tip20
     *
     * @return 结果字符串
     */
    public static String fileTip20() {
        return I18nResourceBundle.i18nString("shell.file.tip20");
    }

    /**
     * 获取文件Tip21
     *
     * @return 结果字符串
     */
    public static String fileTip21() {
        return I18nResourceBundle.i18nString("shell.file.tip21");
    }

    /**
     * 获取容器信息标题
     *
     * @return 结果字符串
     */
    public static String containerInfo() {
        return text("shell.container.info");
    }

    /**
     * 获取容器版本标题
     *
     * @return 结果字符串
     */
    public static String containerVersion() {
        return text("shell.container.version");
    }

    /**
     * 获取容器服务未找到提示
     *
     * @param engine 容器引擎名称
     * @return 结果字符串
     */
    public static String containerServiceNotFound(Object engine) {
        return text("shell.container.serviceNotFound", engine);
    }

    /**
     * 获取容器服务未启动提示
     *
     * @param engine 容器引擎名称
     * @return 结果字符串
     */
    public static String containerServiceNotStarted(Object engine) {
        return text("shell.container.serviceNotStarted", engine);
    }

    /**
     * 获取查看容器引擎信息按钮文本
     *
     * @param engine 容器引擎名称
     * @return 结果字符串
     */
    public static String containerViewInfo(Object engine) {
        return text("shell.container.viewInfo", engine);
    }

    /**
     * 获取查看容器引擎版本按钮文本
     *
     * @param engine 容器引擎名称
     * @return 结果字符串
     */
    public static String containerViewVersion(Object engine) {
        return text("shell.container.viewVersion", engine);
    }

    /**
     * 获取修剪容器按钮文本
     *
     * @return 结果字符串
     */
    public static String containerPruneContainer() {
        return text("shell.container.pruneContainer");
    }

    /**
     * 获取修剪镜像按钮文本
     *
     * @return 结果字符串
     */
    public static String containerPruneImage() {
        return text("shell.container.pruneImage");
    }

    /**
     * 获取修剪数据卷按钮文本
     *
     * @return 结果字符串
     */
    public static String containerPruneVolume() {
        return text("shell.container.pruneVolume");
    }

    /**
     * 获取修剪网络按钮文本
     *
     * @return 结果字符串
     */
    public static String containerPruneNetwork() {
        return text("shell.container.pruneNetwork");
    }

    /**
     * 获取查看容器引擎compose版本按钮文本
     *
     * @param engine 容器引擎名称
     * @return 结果字符串
     */
    public static String containerComposeVersion(Object engine) {
        return text("shell.container.composeVersion", engine);
    }

    /**
     * 获取重启容器引擎服务按钮文本
     *
     * @param engine 容器引擎名称
     * @return 结果字符串
     */
    public static String containerRestartService(Object engine) {
        return text("shell.container.restartService", engine);
    }

    /**
     * 连接Tip5
     *
     * @return 结果字符串
     */
    public static String connectTip5() {
        return I18nResourceBundle.i18nString("shell.connect.tip5");
    }

    /**
     * 连接Tip6
     *
     * @return 结果字符串
     */
    public static String connectTip6() {
        return I18nResourceBundle.i18nString("shell.connect.tip6");
    }

    /**
     * 连接Tip7
     *
     * @return 结果字符串
     */
    public static String connectTip7() {
        return I18nResourceBundle.i18nString("shell.connect.tip7");
    }

    /**
     * 获取backgroundTab
     *
     * @return 结果字符串
     */
    public static String backgroundTab() {
        return I18nResourceBundle.i18nString("shell.background.tab");
    }

    /**
     * 获取键Tip1
     *
     * @return 结果字符串
     */
    public static String keyTip1() {
        return I18nResourceBundle.i18nString("shell.key.tip1");
    }

    /**
     * 获取termTip1
     *
     * @return 结果字符串
     */
    public static String termTip1() {
        return I18nResourceBundle.i18nString("shell.term.tip1");
    }

    /**
     * 获取termTip2
     *
     * @return 结果字符串
     */
    public static String termTip2() {
        return I18nResourceBundle.i18nString("shell.term.tip2");
    }

    /**
     * 获取termTip3
     *
     * @return 结果字符串
     */
    public static String termTip3() {
        return I18nResourceBundle.i18nString("shell.term.tip3");
    }

    /**
     * 获取termTip4
     *
     * @return 结果字符串
     */
    public static String termTip4() {
        return I18nResourceBundle.i18nString("shell.term.tip4");
    }

    /**
     * 获取termTip5
     *
     * @return 结果字符串
     */
    public static String termTip5() {
        return I18nResourceBundle.i18nString("shell.term.tip5");
    }

    /**
     * 获取termTip6
     *
     * @return 结果字符串
     */
    public static String termTip6() {
        return I18nResourceBundle.i18nString("shell.term.tip6");
    }

    /**
     * 获取termTip7
     *
     * @return 结果字符串
     */
    public static String termTip7() {
        return I18nResourceBundle.i18nString("shell.term.tip7");
    }

    /**
     * 获取termTip8
     *
     * @return 结果字符串
     */
    public static String termTip8() {
        return I18nResourceBundle.i18nString("shell.term.tip8");
    }

    /**
     * 获取termTip15
     *
     * @return 结果字符串
     */
    public static String termTip15() {
        return I18nResourceBundle.i18nString("shell.term.tip15");
    }

    /**
     * 获取x11Tip1
     *
     * @return 结果字符串
     */
    public static String x11Tip1() {
        return I18nResourceBundle.i18nString("shell.x11.tip1");
    }

    /**
     * 获取redis键Tip9
     *
     * @return 结果字符串
     */
    public static String redisKeyTip9() {
        return I18nResourceBundle.i18nString("shell.redis.key.tip9");
    }

    /**
     * 获取redisTtlTip1
     *
     * @return 结果字符串
     */
    public static String redisTtlTip1() {
        return I18nResourceBundle.i18nString("shell.redis.ttl.tip1");
    }

    /**
     * 获取redis添加Tip2
     *
     * @return 结果字符串
     */
    public static String redisAddTip2() {
        return I18nResourceBundle.i18nString("shell.redis.add.tip2");
    }

    /**
     * 获取redis添加Tip3
     *
     * @return 结果字符串
     */
    public static String redisAddTip3() {
        return I18nResourceBundle.i18nString("shell.redis.add.tip3");
    }

    /**
     * 获取redis添加Tip4
     *
     * @return 结果字符串
     */
    public static String redisAddTip4() {
        return I18nResourceBundle.i18nString("shell.redis.add.tip4");
    }

    /**
     * 获取redis添加Tip1
     *
     * @return 结果字符串
     */
    public static String redisAddTip1() {
        return I18nResourceBundle.i18nString("shell.redis.add.tip1");
    }

    /**
     * 获取redis批次Tip1
     *
     * @return 结果字符串
     */
    public static String redisBatchTip1() {
        return I18nResourceBundle.i18nString("shell.redis.batch.tip1");
    }

    /**
     * 获取redis批次Tip2
     *
     * @return 结果字符串
     */
    public static String redisBatchTip2() {
        return I18nResourceBundle.i18nString("shell.redis.batch.tip2");
    }

    /**
     * 获取redis批次Tip3
     *
     * @return 结果字符串
     */
    public static String redisBatchTip3() {
        return I18nResourceBundle.i18nString("shell.redis.batch.tip3");
    }

    /**
     * 获取redis批次Tip4
     *
     * @return 结果字符串
     */
    public static String redisBatchTip4() {
        return I18nResourceBundle.i18nString("shell.redis.batch.tip4");
    }

    /**
     * 获取redis批次Tip5
     *
     * @return 结果字符串
     */
    public static String redisBatchTip5() {
        return I18nResourceBundle.i18nString("shell.redis.batch.tip5");
    }

    /**
     * 获取redis批次Tip6
     *
     * @return 结果字符串
     */
    public static String redisBatchTip6() {
        return I18nResourceBundle.i18nString("shell.redis.batch.tip6");
    }

    /**
     * 获取redis移动Tip1
     *
     * @return 结果字符串
     */
    public static String redisMoveTip1() {
        return I18nResourceBundle.i18nString("shell.redis.move.tip1");
    }

    /**
     * 获取redis移动Tip2
     *
     * @return 结果字符串
     */
    public static String redisMoveTip2() {
        return I18nResourceBundle.i18nString("shell.redis.move.tip2");
    }

    /**
     * 获取redis复制Tip1
     *
     * @return 结果字符串
     */
    public static String redisCopyTip1() {
        return I18nResourceBundle.i18nString("shell.redis.copy.tip1");
    }

    /**
     * 获取redisPubsubTip1
     *
     * @return 结果字符串
     */
    public static String redisPubsubTip1() {
        return I18nResourceBundle.i18nString("shell.redis.pubsub.tip1");
    }

    /**
     * 获取zk节点Tip1
     *
     * @return 结果字符串
     */
    public static String zkNodeTip1() {
        return I18nResourceBundle.i18nString("shell.zk.nodeTip1");
    }

    /**
     * 获取zk节点Tip2
     *
     * @return 结果字符串
     */
    public static String zkNodeTip2() {
        return I18nResourceBundle.i18nString("shell.zk.nodeTip2");
    }

    /**
     * 获取zk节点Tip3
     *
     * @return 结果字符串
     */
    public static String zkNodeTip3() {
        return I18nResourceBundle.i18nString("shell.zk.nodeTip3");
    }

    /**
     * 获取zk节点Tip4
     *
     * @return 结果字符串
     */
    public static String zkNodeTip4() {
        return I18nResourceBundle.i18nString("shell.zk.nodeTip4");
    }

    /**
     * 获取zk节点Tip5
     *
     * @return 结果字符串
     */
    public static String zkNodeTip5() {
        return I18nResourceBundle.i18nString("shell.zk.nodeTip5");
    }

    /**
     * 获取zk节点Tip6
     *
     * @return 结果字符串
     */
    public static String zkNodeTip6() {
        return I18nResourceBundle.i18nString("shell.zk.nodeTip6");
    }

    /**
     * 获取zk节点Tip7
     *
     * @return 结果字符串
     */
    public static String zkNodeTip7() {
        return I18nResourceBundle.i18nString("shell.zk.node.tip7");
    }

    /**
     * 获取zkAclC
     *
     * @return 结果字符串
     */
    public static String zkAclC() {
        return I18nResourceBundle.i18nString("shell.zk.acl.c");
    }

    /**
     * 获取rdpTip2
     *
     * @return 结果字符串
     */
    public static String rdpTip2() {
        return I18nResourceBundle.i18nString("shell.rdp.tip2");
    }

    /**
     * 获取rdpTip3
     *
     * @return 结果字符串
     */
    public static String rdpTip3() {
        return I18nResourceBundle.i18nString("shell.rdp.tip3");
    }

    /**
     * 获取settingTip1
     *
     * @return 结果字符串
     */
    public static String settingTip1() {
        return I18nResourceBundle.i18nString("shell.setting.tip1");
    }

    /**
     * 获取sshTip1
     *
     * @return 结果字符串
     */
    public static String sshTip1() {
        return I18nResourceBundle.i18nString("shell.ssh.tip1");
    }

    /**
     * 获取sshTip2
     *
     * @return 结果字符串
     */
    public static String sshTip2() {
        return I18nResourceBundle.i18nString("shell.ssh.tip2");
    }

    /**
     * 获取welcome
     *
     * @return 结果字符串
     */
    public static String welcome() {
        return I18nResourceBundle.i18nString("shell.home.welcome");
    }

    /**
     * 获取终端ConnectPrompt
     *
     * @param product 参数
     * @return 结果字符串
     */
    public static String terminalConnectPrompt(String product) {
        return text("shell.terminal.connectPrompt", product);
    }

    /**
     * 获取终端选项
     *
     * @param flag 标志
     * @param label 参数
     * @return 结果字符串
     */
    public static String terminalOption(String flag, String label) {
        return text("shell.format.option", flag, label);
    }

    /**
     * 获取终端Reconnected
     *
     * @param host 主机
     * @return 结果字符串
     */
    public static String terminalReconnected(String host) {
        return text("shell.terminal.reconnected", host);
    }

    /**
     * 获取阶段ImportInProgress
     *
     * @return 结果字符串
     */
    public static String phaseImportInProgress() {
        return text("shell.phase.importInProgress");
    }

    /**
     * 获取阶段ExportInProgress
     *
     * @return 结果字符串
     */
    public static String phaseExportInProgress() {
        return text("shell.phase.exportInProgress");
    }

    /**
     * 获取阶段TransportInProgress
     *
     * @return 结果字符串
     */
    public static String phaseTransportInProgress() {
        return text("shell.phase.transportInProgress");
    }

    /**
     * 获取阶段DumpProcessing
     *
     * @return 结果字符串
     */
    public static String phaseDumpProcessing() {
        return text("shell.phase.dumpProcessing");
    }

    /**
     * 获取阶段ExecProcessing
     *
     * @return 结果字符串
     */
    public static String phaseExecProcessing() {
        return text("shell.phase.execProcessing");
    }

    /**
     * 获取阶段ImportProcessing
     *
     * @return 结果字符串
     */
    public static String phaseImportProcessing() {
        return text("shell.phase.importProcessing");
    }

    /**
     * 获取阶段ExportProcessing
     *
     * @return 结果字符串
     */
    public static String phaseExportProcessing() {
        return text("shell.phase.exportProcessing");
    }

    /**
     * 获取阶段ConnectIng
     *
     * @return 结果字符串
     */
    public static String phaseConnectIng() {
        return text("shell.phase.connectIng");
    }

    /**
     * 获取阶段ExecuteIng
     *
     * @return 结果字符串
     */
    public static String phaseExecuteIng() {
        return text("shell.phase.executeIng");
    }

    /**
     * 获取当前时间
     *
     * @param date 日期
     * @return 结果字符串
     */
    public static String currentTime(String date) {
        return text("shell.format.currentTime", date);
    }

    /**
     * 获取numberedLabel
     *
     * @param label 参数
     * @param index 索引
     * @return 结果字符串
     */
    public static String numberedLabel(String label, int index) {
        return text("shell.format.numberedLabel", label, index);
    }

    /**
     * 获取label值
     *
     * @param labelKey label键
     * @param value 值
     * @return 结果字符串
     */
    public static String labelValue(String labelKey, Object value) {
        return text("shell.format.labelValue", I18nResourceBundle.i18nString(labelKey), value);
    }

    /**
     * 获取label
     *
     * @param label 参数
     * @param value 值
     * @return 结果字符串
     */
    public static String label(Object label, Object value) {
        return text("shell.format.labelValue", label, value);
    }

    /**
     * 查询时间
     *
     * @param milliseconds 参数
     * @return 结果字符串
     */
    public static String queryTime(Object milliseconds) {
        return text("shell.query.time", milliseconds);
    }

    /**
     * 查询时间行
     *
     * @param milliseconds 参数
     * @return 结果字符串
     */
    public static String queryTimeLine(Object milliseconds) {
        return text("shell.query.timeLine", milliseconds);
    }

    /**
     * 查询Cost行
     *
     * @param seconds 参数
     * @return 结果字符串
     */
    public static String queryCostLine(Object seconds) {
        return text("shell.query.costLine", seconds);
    }

    /**
     * 查询总数
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String queryTotal(Object count) {
        return text("shell.query.total", count);
    }

    /**
     * 获取clone查询
     *
     * @return 结果字符串
     */
    public static String cloneQuery() {
        return text("shell.query.clone");
    }

    /**
     * 获取版本信息
     *
     * @param version 版本
     * @return 结果字符串
     */
    public static String versionInfo(Object version) {
        return text("shell.home.version", version);
    }

    /**
     * 更新日期信息
     *
     * @param date 日期
     * @return 结果字符串
     */
    public static String updateDateInfo(Object date) {
        return text("shell.home.updateDate", date);
    }

    /**
     * 获取environment信息
     *
     * @param environment 参数
     * @return 结果字符串
     */
    public static String environmentInfo(Object environment) {
        return text("shell.home.environment", environment);
    }

    /**
     * 更新Title
     *
     * @return 结果字符串
     */
    public static String updateTitle() {
        return text("shell.update.title");
    }

    /**
     * 更新消息
     *
     * @param latestVersion latest版本
     * @param currentVersion 当前版本
     * @return 结果字符串
     */
    public static String updateMessage(Object latestVersion, Object currentVersion) {
        return text("shell.update.message", latestVersion, currentVersion);
    }

    /**
     * 更新Go
     *
     * @return 结果字符串
     */
    public static String updateGo() {
        return text("shell.update.go");
    }

    /**
     * 更新IgnoreDay
     *
     * @return 结果字符串
     */
    public static String updateIgnoreDay() {
        return text("shell.update.ignoreDay");
    }

    /**
     * 更新IgnoreWeek
     *
     * @return 结果字符串
     */
    public static String updateIgnoreWeek() {
        return text("shell.update.ignoreWeek");
    }

    /**
     * 更新IgnoreMonth
     *
     * @return 结果字符串
     */
    public static String updateIgnoreMonth() {
        return text("shell.update.ignoreMonth");
    }

    /**
     * 更新Tab
     *
     * @return 结果字符串
     */
    public static String updateTab() {
        return text("shell.update.tab");
    }

    /**
     * 更新当前版本
     *
     * @param version 版本
     * @return 结果字符串
     */
    public static String updateCurrentVersion(Object version) {
        return text("shell.update.current", version);
    }

    /**
     * 更新Latest版本
     *
     * @param version 版本
     * @return 结果字符串
     */
    public static String updateLatestVersion(Object version) {
        return text("shell.update.latest", version);
    }

    /**
     * 更新Reminder状态
     *
     * @param status 状态
     * @return 结果字符串
     */
    public static String updateReminderStatus(Object status) {
        return text("shell.update.reminderStatus", status);
    }

    /**
     * 更新ReminderLabel
     *
     * @return 结果字符串
     */
    public static String updateReminderLabel() {
        return text("shell.update.reminder");
    }

    /**
     * 更新Startup
     *
     * @return 结果字符串
     */
    public static String updateStartup() {
        return text("shell.update.startup");
    }

    /**
     * 更新Normal
     *
     * @return 结果字符串
     */
    public static String updateNormal() {
        return text("shell.update.normal");
    }

    /**
     * 更新Forever
     *
     * @return 结果字符串
     */
    public static String updateForever() {
        return text("shell.update.forever");
    }

    /**
     * 更新Check
     *
     * @return 结果字符串
     */
    public static String updateCheck() {
        return text("shell.update.check");
    }

    /**
     * 更新Open
     *
     * @return 结果字符串
     */
    public static String updateOpen() {
        return text("shell.update.open");
    }

    /**
     * 更新Checking
     *
     * @return 结果字符串
     */
    public static String updateChecking() {
        return text("shell.update.checking");
    }

    /**
     * 更新Unchecked
     *
     * @return 结果字符串
     */
    public static String updateUnchecked() {
        return text("shell.update.unchecked");
    }

    /**
     * 更新Failed
     *
     * @return 结果字符串
     */
    public static String updateFailed() {
        return text("shell.update.failed");
    }

    /**
     * 更新UpTo日期
     *
     * @return 结果字符串
     */
    public static String updateUpToDate() {
        return text("shell.update.upToDate");
    }

    /**
     * 更新Available
     *
     * @return 结果字符串
     */
    public static String updateAvailable() {
        return text("shell.update.available");
    }

    /**
     * 更新状态Normal
     *
     * @return 结果字符串
     */
    public static String updateStatusNormal() {
        return text("shell.update.statusNormal");
    }

    /**
     * 更新状态Days
     *
     * @param days 参数
     * @return 结果字符串
     */
    public static String updateStatusDays(Object days) {
        return text("shell.update.statusDays", days);
    }

    /**
     * 更新状态Forever
     *
     * @return 结果字符串
     */
    public static String updateStatusForever() {
        return text("shell.update.statusForever");
    }

    /**
     * 更新Found
     *
     * @return 结果字符串
     */
    public static String updateFound() {
        return text("shell.update.found");
    }

    /**
     * 获取clone名称
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String cloneName(String name) {
        return text("shell.format.cloneName", name);
    }

    /**
     * 获取memoryUsage
     *
     * @param size 大小
     * @return 结果字符串
     */
    public static String memoryUsage(Object size) {
        return text("shell.redis.memoryUsage", size);
    }

    /**
     * 获取uptimeDays
     *
     * @param days 参数
     * @return 结果字符串
     */
    public static String uptimeDays(Object days) {
        return text("shell.redis.uptimeDays", days);
    }

    /**
     * 获取redisExport后缀
     *
     * @param fileType 文件类型
     * @return 结果字符串
     */
    public static String redisExportSuffix(String fileType) {
        return text("shell.redis.exportSuffix", fileType);
    }

    /**
     * 获取zkExport文件名称
     *
     * @param connectName connect名称
     * @param fileType 文件类型
     * @return 结果字符串
     */
    public static String zkExportFileName(String connectName, String fileType) {
        return text("shell.zk.exportFileName", connectName, fileType);
    }

    /**
     * 获取数据Export文件名称
     *
     * @param date 日期
     * @return 结果字符串
     */
    public static String dataExportFileName(String date) {
        return text("shell.data.exportFileName", date);
    }

    /**
     * 获取文件信息
     *
     * @param count 数量
     * @param size 大小
     * @return 结果字符串
     */
    public static String fileInfo(Object count, String size) {
        return text("shell.file.info", count, size);
    }

    /**
     * 获取compressing
     *
     * @param path 路径
     * @return 结果字符串
     */
    public static String compressing(String path) {
        return text("shell.file.compressing", path);
    }

    /**
     * 获取uploading
     *
     * @param path 路径
     * @return 结果字符串
     */
    public static String uploading(String path) {
        return text("shell.file.uploading", path);
    }

    /**
     * 获取文件速度
     *
     * @param speed 速度
     * @return 结果字符串
     */
    public static String fileSpeed(String speed) {
        return text("shell.file.speed", speed);
    }

    /**
     * 获取键PairGenerated
     *
     * @param privateFile private文件
     * @param publicFile public文件
     * @return 结果字符串
     */
    public static String keyPairGenerated(String privateFile, String publicFile) {
        return text("shell.key.generated", privateFile, publicFile);
    }

    /**
     * 获取s3AliyunOss
     *
     * @return 结果字符串
     */
    public static String s3AliyunOss() {
        return text("shell.s3.type.aliyun");
    }

    /**
     * 获取s3TencentCos
     *
     * @return 结果字符串
     */
    public static String s3TencentCos() {
        return text("shell.s3.type.tencent");
    }

    /**
     * 获取s3HuaweiObs
     *
     * @return 结果字符串
     */
    public static String s3HuaweiObs() {
        return text("shell.s3.type.huawei");
    }

    /**
     * 获取s3Standard
     *
     * @return 结果字符串
     */
    public static String s3Standard() {
        return text("shell.s3.type.standard");
    }

    /**
     * 获取zkAuth信息
     *
     * @param user 用户
     * @param password 密码
     * @return 结果字符串
     */
    public static String zkAuthInfo(String user, String password) {
        return text("shell.zk.authInfo", user, password);
    }

    /**
     * 获取zkAuthCombo
     *
     * @param user 用户
     * @param password 密码
     * @return 结果字符串
     */
    public static String zkAuthCombo(String user, String password) {
        return text("shell.zk.authCombo", user, password);
    }

    /**
     * 获取zkDigestAuth
     *
     * @return 结果字符串
     */
    public static String zkDigestAuth() {
        return text("shell.zk.digestAuth");
    }

    /**
     * 获取blink时长
     *
     * @param label 参数
     * @param milliseconds 参数
     * @return 结果字符串
     */
    public static String blinkDuration(String label, int milliseconds) {
        return text("shell.format.millisLabel", label, milliseconds);
    }

    /**
     * 获取颜色Depth
     *
     * @param bits 参数
     * @return 结果字符串
     */
    public static String colorDepth(int bits) {
        return text("shell.format.colorDepth", bits);
    }

    /**
     * 获取invalid值
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String invalidValue(Object value) {
        return text("shell.zk.invalidValue", value);
    }

    /**
     * 获取invalid路径
     *
     * @param path 路径
     * @return 结果字符串
     */
    public static String invalidPath(String path) {
        return text("shell.zk.invalidPath", path);
    }

    /**
     * 获取invalid数据
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String invalidData(String value) {
        return text("shell.zk.invalidData", value);
    }

    /**
     * 获取invalidPerms
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String invalidPerms(String value) {
        return text("shell.zk.invalidPerms", value);
    }

    /**
     * 获取permsNotEmpty
     *
     * @return 结果字符串
     */
    public static String permsNotEmpty() {
        return text("shell.zk.permsNotEmpty");
    }

    /**
     * 获取thinkingPlaceholder
     *
     * @return 结果字符串
     */
    public static String thinkingPlaceholder() {
        return text("shell.llm.thinkingPlaceholder");
    }

    /**
     * 获取empty响应
     *
     * @return 结果字符串
     */
    public static String emptyResponse() {
        return text("shell.llm.emptyResponse");
    }

    /**
     * 获取输出Truncated
     *
     * @return 结果字符串
     */
    public static String outputTruncated() {
        return text("shell.llm.outputTruncated");
    }

    /**
     * 获取流Interrupted
     *
     * @return 结果字符串
     */
    public static String streamInterrupted() {
        return text("shell.llm.stream.interrupted");
    }

    /**
     * 获取流重试Failed
     *
     * @return 结果字符串
     */
    public static String streamRetryFailed() {
        return text("shell.llm.stream.retryFailed");
    }

    /**
     * 获取thinkingLabel
     *
     * @return 结果字符串
     */
    public static String thinkingLabel() {
        return text("shell.llm.thinkingLabel");
    }

    /**
     * 获取answerLabel
     *
     * @return 结果字符串
     */
    public static String answerLabel() {
        return text("shell.llm.answerLabel");
    }

    /**
     * 获取错误前缀
     *
     * @return 结果字符串
     */
    public static String errorPrefix() {
        return text("shell.llm.errorPrefix");
    }

    /**
     * 删除Foreign键
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String deleteForeignKey(String name) {
        return text("shell.sqlite.deleteForeignKey", name);
    }

    /**
     * 删除Check
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String deleteCheck(String name) {
        return text("shell.sqlite.deleteCheck", name);
    }

    /**
     * 获取图片标识消息
     *
     * @param imageId 图片标识
     * @return 结果字符串
     */
    public static String imageIdMessage(Object imageId) {
        return text("shell.docker.imageId", imageId);
    }

    /**
     * 获取container标识消息
     *
     * @param containerId container标识
     * @return 结果字符串
     */
    public static String containerIdMessage(Object containerId) {
        return text("shell.docker.containerId", containerId);
    }

    /**
     * 获取shortcutConflict
     *
     * @return 结果字符串
     */
    public static String shortcutConflict() {
        return text("shell.shortcut.conflict.title");
    }

    /**
     * 获取shortcutConflict消息
     *
     * @param action 参数
     * @return 结果字符串
     */
    public static String shortcutConflictMessage(Object action) {
        return text("shell.shortcut.conflict.message", action);
    }

    /**
     * 获取shortcutResetTitle
     *
     * @return 结果字符串
     */
    public static String shortcutResetTitle() {
        return text("shell.shortcut.reset.title");
    }

    /**
     * 获取shortcutResetConfirm
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String shortcutResetConfirm(Object name) {
        return text("shell.shortcut.reset.confirm", name);
    }

    /**
     * 获取shortcut删除Title
     *
     * @return 结果字符串
     */
    public static String shortcutDeleteTitle() {
        return text("shell.shortcut.delete.title");
    }

    /**
     * 获取shortcut删除Confirm
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String shortcutDeleteConfirm(Object name) {
        return text("shell.shortcut.delete.confirm", name);
    }

    /**
     * 获取shortcutTabSwitchPrompt
     *
     * @return 结果字符串
     */
    public static String shortcutTabSwitchPrompt() {
        return text("shell.shortcut.tabSwitch.prompt");
    }

    /**
     * 获取tags
     *
     * @return 结果字符串
     */
    public static String tags() {
        return text("shell.tags");
    }

    /**
     * 获取tagRed
     *
     * @return 结果字符串
     */
    public static String tagRed() {
        return text("shell.tags.red");
    }

    /**
     * 获取tagOrange
     *
     * @return 结果字符串
     */
    public static String tagOrange() {
        return text("shell.tags.orange");
    }

    /**
     * 获取tagYellow
     *
     * @return 结果字符串
     */
    public static String tagYellow() {
        return text("shell.tags.yellow");
    }

    /**
     * 获取tagGreen
     *
     * @return 结果字符串
     */
    public static String tagGreen() {
        return text("shell.tags.green");
    }

    /**
     * 获取tagBlue
     *
     * @return 结果字符串
     */
    public static String tagBlue() {
        return text("shell.tags.blue");
    }

    /**
     * 获取tagPurple
     *
     * @return 结果字符串
     */
    public static String tagPurple() {
        return text("shell.tags.purple");
    }

    /**
     * 获取tagGray
     *
     * @return 结果字符串
     */
    public static String tagGray() {
        return text("shell.tags.gray");
    }

    /**
     * 获取IPMI设备信息标题
     *
     * @return 结果字符串
     */
    public static String ipmiDevice() {
        return text("shell.ipmi.device");
    }

    /**
     * 获取IPMI传感器标题
     *
     * @return 结果字符串
     */
    public static String ipmiSensors() {
        return text("shell.ipmi.sensors");
    }

    /**
     * 获取IPMI事件日志标题
     *
     * @return 结果字符串
     */
    public static String ipmiSel() {
        return text("shell.ipmi.sel");
    }

    /**
     * 获取IPMI FRU信息标题
     *
     * @return 结果字符串
     */
    public static String ipmiFru() {
        return text("shell.ipmi.fru");
    }

    /**
     * 获取IPMI机箱状态标题
     *
     * @return 结果字符串
     */
    public static String ipmiChassis() {
        return text("shell.ipmi.chassis");
    }

    /**
     * 获取IPMI原始命令标题
     *
     * @return 结果字符串
     */
    public static String ipmiRaw() {
        return text("shell.ipmi.raw");
    }

    /**
     * 获取IPMI原始命令格式无效提示
     *
     * @param input 输入内容
     * @return 结果字符串
     */
    public static String ipmiRawInvalid(Object input) {
        return text("shell.ipmi.rawInvalid", input);
    }

    /**
     * 获取IPMI SOL控制台不可用提示
     *
     * @param error 错误信息
     * @return 结果字符串
     */
    public static String ipmiSolUnavailable(Object error) {
        return text("shell.ipmi.solUnavailable", error);
    }

    /**
     * 获取IPMI已开机状态
     *
     * @return 结果字符串
     */
    public static String ipmiPoweredOn() {
        return text("shell.ipmi.poweredOn");
    }

    /**
     * 获取IPMI已关机状态
     *
     * @return 结果字符串
     */
    public static String ipmiPoweredOff() {
        return text("shell.ipmi.poweredOff");
    }

    /**
     * 获取IPMI告警状态
     *
     * @return 结果字符串
     */
    public static String ipmiAbnormal() {
        return text("shell.ipmi.abnormal");
    }

    /**
     * 获取IPMI无故障状态
     *
     * @return 结果字符串
     */
    public static String ipmiNoFault() {
        return text("shell.ipmi.noFault");
    }

    /**
     * 确认开启服务器电源
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmPowerOn() {
        return text("shell.ipmi.confirmPowerOn");
    }

    /**
     * 确认关闭服务器电源
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmPowerOff() {
        return text("shell.ipmi.confirmPowerOff");
    }

    /**
     * 确认重启服务器
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmPowerCycle() {
        return text("shell.ipmi.confirmPowerCycle");
    }

    /**
     * 确认强制重启服务器
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmHardReset() {
        return text("shell.ipmi.confirmHardReset");
    }

    /**
     * 确认软关机
     *
     * @return 结果字符串
     */
    public static String ipmiSoftShutdown() {
        return text("shell.ipmi.confirmSoftShutdown");
    }

    /**
     * 获取IPMI开机时长标题
     *
     * @return 结果字符串
     */
    public static String ipmiPoh() {
        return text("shell.ipmi.poh");
    }

    /**
     * 获取IPMI BMC时间标题
     *
     * @return 结果字符串
     */
    public static String ipmiBmcTime() {
        return text("shell.ipmi.bmcTime");
    }

    /**
     * 获取IPMI上次重启原因标题
     *
     * @return 结果字符串
     */
    public static String ipmiRestartCause() {
        return text("shell.ipmi.restartCause");
    }

    /**
     * 获取IPMI不支持提示
     *
     * @return 结果字符串
     */
    public static String ipmiUnsupported() {
        return text("shell.ipmi.unsupported");
    }

    /**
     * 获取IPMI启动设备标题
     *
     * @return 结果字符串
     */
    public static String ipmiBootDevice() {
        return text("shell.ipmi.bootDevice");
    }

    /**
     * 获取IPMI启动设备不修改文本
     *
     * @return 结果字符串
     */
    public static String ipmiBootDeviceNone() {
        return text("shell.ipmi.bootDeviceNone");
    }

    /**
     * 获取IPMI启动设备硬盘文本
     *
     * @return 结果字符串
     */
    public static String ipmiBootDeviceHdd() {
        return text("shell.ipmi.bootDeviceHdd");
    }

    /**
     * 获取IPMI启动设备网络文本
     *
     * @return 结果字符串
     */
    public static String ipmiBootDevicePxe() {
        return text("shell.ipmi.bootDevicePxe");
    }

    /**
     * 获取IPMI启动设备光驱文本
     *
     * @return 结果字符串
     */
    public static String ipmiBootDeviceCdrom() {
        return text("shell.ipmi.bootDeviceCdrom");
    }

    /**
     * 获取IPMI启动设备BIOS文本
     *
     * @return 结果字符串
     */
    public static String ipmiBootDeviceBios() {
        return text("shell.ipmi.bootDeviceBios");
    }

    /**
     * 获取IPMI启动选项仅下次文本
     *
     * @return 结果字符串
     */
    public static String ipmiBootOptionsNext() {
        return text("shell.ipmi.bootOptionsNext");
    }

    /**
     * 获取IPMI启动选项永久文本
     *
     * @return 结果字符串
     */
    public static String ipmiBootOptionsPersistent() {
        return text("shell.ipmi.bootOptionsPersistent");
    }

    /**
     * 获取IPMI启动选项当前设置标题
     *
     * @return 结果字符串
     */
    public static String ipmiBootOptionsCurrent() {
        return text("shell.ipmi.bootOptionsCurrent");
    }

    /**
     * 确认修改启动设备
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmBootDevice() {
        return text("shell.ipmi.confirmBootDevice");
    }

    /**
     * 获取同步BMC时间标题
     *
     * @return 结果字符串
     */
    public static String ipmiSyncBmcTime() {
        return text("shell.ipmi.syncBmcTime");
    }

    /**
     * 确认同步BMC时间
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmSyncBmcTime() {
        return text("shell.ipmi.confirmSyncBmcTime");
    }

    /**
     * 获取IPMI SEL时间标题
     *
     * @return 结果字符串
     */
    public static String ipmiSelTime() {
        return text("shell.ipmi.selTime");
    }

    /**
     * 获取IPMI本机时间标题
     *
     * @return 结果字符串
     */
    public static String ipmiLocalTime() {
        return text("shell.ipmi.localTime");
    }

    /**
     * 获取IPMI筛选全部文本
     *
     * @return 结果字符串
     */
    public static String ipmiFilterAll() {
        return text("shell.ipmi.filterAll");
    }

    /**
     * 获取IPMI仅异常筛选文本
     *
     * @return 结果字符串
     */
    public static String ipmiOnlyAbnormal() {
        return text("shell.ipmi.onlyAbnormal");
    }

    /**
     * 获取IPMI事件断言方向文本
     *
     * @return 结果字符串
     */
    public static String ipmiAssertion() {
        return text("shell.ipmi.assertion");
    }

    /**
     * 获取IPMI事件解除方向文本
     *
     * @return 结果字符串
     */
    public static String ipmiDeassertion() {
        return text("shell.ipmi.deassertion");
    }

    /**
     * 获取IPMI导出CSV文本
     *
     * @return 结果字符串
     */
    public static String ipmiExportCsv() {
        return text("shell.ipmi.exportCsv");
    }

    /**
     * 获取IPMI复制所选文本
     *
     * @return 结果字符串
     */
    public static String ipmiCopySelected() {
        return text("shell.ipmi.copySelected");
    }

    /**
     * 获取IPMI清空日志文本
     *
     * @return 结果字符串
     */
    public static String ipmiClearSel() {
        return text("shell.ipmi.clearSel");
    }

    /**
     * 确认清空SEL
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmClearSel() {
        return text("shell.ipmi.confirmClearSel");
    }

    /**
     * 获取IPMI SEL已清空文本
     *
     * @return 结果字符串
     */
    public static String ipmiSelCleared() {
        return text("shell.ipmi.selCleared");
    }

    /**
     * 获取IPMI导出报告文本
     *
     * @return 结果字符串
     */
    public static String ipmiExportReport() {
        return text("shell.ipmi.exportReport");
    }

    /**
     * 获取IPMI报告已导出文本
     *
     * @return 结果字符串
     */
    public static String ipmiReportExported() {
        return text("shell.ipmi.reportExported");
    }

    /**
     * 获取IPMI传感器详情标题
     *
     * @return 结果字符串
     */
    public static String ipmiSensorDetail() {
        return text("shell.ipmi.sensorDetail");
    }

    /**
     * 获取IPMI FRU详情标题
     *
     * @return 结果字符串
     */
    public static String ipmiFruDetail() {
        return text("shell.ipmi.fruDetail");
    }

    /**
     * 获取IPMI详情文本
     *
     * @return 结果字符串
     */
    public static String ipmiDetails() {
        return text("shell.ipmi.details");
    }

    /**
     * 获取IPMI编号标题
     *
     * @return 结果字符串
     */
    public static String ipmiNumber() {
        return text("shell.ipmi.number");
    }

    /**
     * 获取IPMI阈值标题
     *
     * @return 结果字符串
     */
    public static String ipmiThreshold() {
        return text("shell.ipmi.threshold");
    }

    /**
     * 获取IPMI自动刷新标题
     *
     * @return 结果字符串
     */
    public static String ipmiAutoRefresh() {
        return text("shell.ipmi.autoRefresh");
    }

    /**
     * 获取IPMI自动刷新关闭文本
     *
     * @return 结果字符串
     */
    public static String ipmiAutoRefreshOff() {
        return text("shell.ipmi.autoRefreshOff");
    }

    /**
     * 获取IPMI自动刷新5秒文本
     *
     * @return 结果字符串
     */
    public static String ipmiAutoRefresh5s() {
        return text("shell.ipmi.autoRefresh5s");
    }

    /**
     * 获取IPMI自动刷新10秒文本
     *
     * @return 结果字符串
     */
    public static String ipmiAutoRefresh10s() {
        return text("shell.ipmi.autoRefresh10s");
    }

    /**
     * 获取IPMI自动刷新30秒文本
     *
     * @return 结果字符串
     */
    public static String ipmiAutoRefresh30s() {
        return text("shell.ipmi.autoRefresh30s");
    }

    /**
     * 获取IPMI读数文本
     *
     * @return 结果字符串
     */
    public static String ipmiReading() {
        return text("shell.ipmi.reading");
    }

    /**
     * 获取IPMI传感器摘要文本
     *
     * @return 结果字符串
     */
    public static String ipmiSensorSummary(Object total, Object abnormal) {
        return text("shell.ipmi.sensorSummary", total, abnormal);
    }

    /**
     * 获取IPMI事件日志摘要文本
     *
     * @return 结果字符串
     */
    public static String ipmiSelSummary(Object total, Object shown) {
        return text("shell.ipmi.selSummary", total, shown);
    }

    /**
     * 获取IPMI FRU摘要文本
     *
     * @return 结果字符串
     */
    public static String ipmiFruSummary(Object total) {
        return text("shell.ipmi.fruSummary", total);
    }

    /**
     * 获取IPMI原始命令模板标题
     *
     * @return 结果字符串
     */
    public static String ipmiRawTemplates() {
        return text("shell.ipmi.rawTemplates");
    }

    /**
     * 获取IPMI原始命令历史标题
     *
     * @return 结果字符串
     */
    public static String ipmiRawHistory() {
        return text("shell.ipmi.rawHistory");
    }

    /**
     * 获取IPMI原始命令复制结果文本
     *
     * @return 结果字符串
     */
    public static String ipmiRawCopy() {
        return text("shell.ipmi.rawCopy");
    }

    /**
     * 获取IPMI原始命令模板获取设备ID文本
     *
     * @return 结果字符串
     */
    public static String ipmiRawTplDeviceId() {
        return text("shell.ipmi.rawTplDeviceId");
    }

    /**
     * 获取IPMI原始命令模板获取机箱状态文本
     *
     * @return 结果字符串
     */
    public static String ipmiRawTplChassisStatus() {
        return text("shell.ipmi.rawTplChassisStatus");
    }

    /**
     * 获取IPMI原始命令模板获取SEL信息文本
     *
     * @return 结果字符串
     */
    public static String ipmiRawTplSelInfo() {
        return text("shell.ipmi.rawTplSelInfo");
    }

    /**
     * 获取IPMI原始命令模板获取SEL时间文本
     *
     * @return 结果字符串
     */
    public static String ipmiRawTplSelTime() {
        return text("shell.ipmi.rawTplSelTime");
    }

    /**
     * 获取IPMI终端清屏文本
     *
     * @return 结果字符串
     */
    public static String ipmiTerminalClear() {
        return text("shell.ipmi.terminalClear");
    }

    /**
     * 获取IPMI终端导出日志文本
     *
     * @return 结果字符串
     */
    public static String ipmiTerminalExport() {
        return text("shell.ipmi.terminalExport");
    }

    /**
     * 获取IPMI终端日志已导出文本
     *
     * @return 结果字符串
     */
    public static String ipmiTerminalExported() {
        return text("shell.ipmi.terminalExported");
    }

    /**
     * 获取IPMI启动与维护标题
     *
     * @return 结果字符串
     */
    public static String ipmiMaintenance() {
        return text("shell.ipmi.maintenance");
    }

    /**
     * 获取IPMI传感器状态位标题
     *
     * @return 结果字符串
     */
    public static String ipmiStates() {
        return text("shell.ipmi.states");
    }

    /**
     * 获取IPMI原始读数标题
     *
     * @return 结果字符串
     */
    public static String ipmiRawReading() {
        return text("shell.ipmi.rawReading");
    }

    /**
     * 获取IPMI FRU产品信息标题
     *
     * @return 结果字符串
     */
    public static String ipmiFruProduct() {
        return text("shell.ipmi.fruProduct");
    }

    /**
     * 获取IPMI FRU板卡信息标题
     *
     * @return 结果字符串
     */
    public static String ipmiFruBoard() {
        return text("shell.ipmi.fruBoard");
    }

    /**
     * 获取IPMI FRU机箱信息标题
     *
     * @return 结果字符串
     */
    public static String ipmiFruChassis() {
        return text("shell.ipmi.fruChassis");
    }

    /**
     * 获取IPMI资产标签标题
     *
     * @return 结果字符串
     */
    public static String ipmiAssetTag() {
        return text("shell.ipmi.assetTag");
    }

    /**
     * 获取IPMI生产日期标题
     *
     * @return 结果字符串
     */
    public static String ipmiMfgDate() {
        return text("shell.ipmi.mfgDate");
    }

    /**
     * 获取IPMI报告生成时间标题
     *
     * @return 结果字符串
     */
    public static String ipmiReportGenerated() {
        return text("shell.ipmi.reportGenerated");
    }

    /**
     * 获取IPMI报告连接标题
     *
     * @return 结果字符串
     */
    public static String ipmiReportHost() {
        return text("shell.ipmi.reportHost");
    }

    /**
     * 获取IPMI暂无数据文本
     *
     * @return 结果字符串
     */
    public static String ipmiNoData() {
        return text("shell.ipmi.noData");
    }

    /**
     * 获取IPMI高级页签文本
     *
     * @return 结果字符串
     */
    public static String ipmiAdvanced() {
        return text("shell.ipmi.advanced");
    }

    /**
     * 获取IPMI加密套件文本
     *
     * @return 结果字符串
     */
    public static String ipmiCipherSuite() {
        return text("shell.ipmi.cipherSuite");
    }

    /**
     * 获取IPMI加密套件提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiCipherSuiteTip() {
        return text("shell.ipmi.cipherSuiteTip");
    }

    /**
     * 获取IPMI特权级别文本
     *
     * @return 结果字符串
     */
    public static String ipmiPrivilege() {
        return text("shell.ipmi.privilege");
    }

    /**
     * 获取IPMI特权级别提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiPrivilegeTip() {
        return text("shell.ipmi.privilegeTip");
    }

    /**
     * 获取IPMI消息超时文本
     *
     * @return 结果字符串
     */
    public static String ipmiMessageTimeout() {
        return text("shell.ipmi.messageTimeout");
    }

    /**
     * 获取IPMI消息超时提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiMessageTimeoutTip() {
        return text("shell.ipmi.messageTimeoutTip");
    }

    /**
     * 获取IPMI重试次数文本
     *
     * @return 结果字符串
     */
    public static String ipmiRetries() {
        return text("shell.ipmi.retries");
    }

    /**
     * 获取IPMI重试次数提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiRetriesTip() {
        return text("shell.ipmi.retriesTip");
    }

    /**
     * 获取毫秒单位文本
     *
     * @return 结果字符串
     */
    public static String ipmiMillisecond() {
        return text("shell.ipmi.millisecond");
    }

    /**
     * 获取次数单位文本
     *
     * @return 结果字符串
     */
    public static String ipmiTimes() {
        return text("shell.ipmi.times");
    }

    /**
     * 获取IPMI认证失败诊断文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiagnosisAuth() {
        return text("shell.ipmi.diagnosisAuth");
    }

    /**
     * 获取IPMI加密套件协商失败诊断文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiagnosisCipher() {
        return text("shell.ipmi.diagnosisCipher");
    }

    /**
     * 获取IPMI连接超时诊断文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiagnosisTimeout() {
        return text("shell.ipmi.diagnosisTimeout");
    }

    /**
     * 获取IPMI端口不可达诊断文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiagnosisUnreachable() {
        return text("shell.ipmi.diagnosisUnreachable");
    }

    /**
     * 获取IPMI未知错误诊断文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiagnosisUnknown() {
        return text("shell.ipmi.diagnosisUnknown");
    }

    /**
     * 获取BMC维护文本
     *
     * @return 结果字符串
     */
    public static String ipmiBmcMaintenance() {
        return text("shell.ipmi.bmcMaintenance");
    }

    /**
     * 获取BMC自检文本
     *
     * @return 结果字符串
     */
    public static String ipmiSelfTest() {
        return text("shell.ipmi.selfTest");
    }

    /**
     * 获取执行BMC自检文本
     *
     * @return 结果字符串
     */
    public static String ipmiRunSelfTest() {
        return text("shell.ipmi.runSelfTest");
    }

    /**
     * 获取BMC自检通过文本
     *
     * @return 结果字符串
     */
    public static String ipmiSelfTestPassed() {
        return text("shell.ipmi.selfTestPassed");
    }

    /**
     * 获取BMC自检未实现文本
     *
     * @return 结果字符串
     */
    public static String ipmiSelfTestNotImplemented() {
        return text("shell.ipmi.selfTestNotImplemented");
    }

    /**
     * 获取BMC自检损坏文本
     *
     * @return 结果字符串
     */
    public static String ipmiSelfTestCorrupted() {
        return text("shell.ipmi.selfTestCorrupted");
    }

    /**
     * 获取BMC自检致命错误文本
     *
     * @return 结果字符串
     */
    public static String ipmiSelfTestFatal() {
        return text("shell.ipmi.selfTestFatal");
    }

    /**
     * 获取BMC复位文本
     *
     * @return 结果字符串
     */
    public static String ipmiBmcReset() {
        return text("shell.ipmi.bmcReset");
    }

    /**
     * 获取BMC冷复位文本
     *
     * @return 结果字符串
     */
    public static String ipmiColdReset() {
        return text("shell.ipmi.coldReset");
    }

    /**
     * 获取BMC热复位文本
     *
     * @return 结果字符串
     */
    public static String ipmiWarmReset() {
        return text("shell.ipmi.warmReset");
    }

    /**
     * 获取确认BMC冷复位文本
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmColdReset() {
        return text("shell.ipmi.confirmColdReset");
    }

    /**
     * 获取确认BMC热复位文本
     *
     * @return 结果字符串
     */
    public static String ipmiConfirmWarmReset() {
        return text("shell.ipmi.confirmWarmReset");
    }

    /**
     * 获取BMC复位说明文本
     *
     * @return 结果字符串
     */
    public static String ipmiResetNote() {
        return text("shell.ipmi.resetNote");
    }

    /**
     * 获取看门狗文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdog() {
        return text("shell.ipmi.watchdog");
    }

    /**
     * 获取看门狗状态文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogStatus() {
        return text("shell.ipmi.watchdogStatus");
    }

    /**
     * 获取看门狗用途文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogUse() {
        return text("shell.ipmi.watchdogUse");
    }

    /**
     * 获取看门狗超时动作文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogAction() {
        return text("shell.ipmi.watchdogAction");
    }

    /**
     * 获取看门狗超时时间文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogTimeout() {
        return text("shell.ipmi.watchdogTimeout");
    }

    /**
     * 获取设置看门狗文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogApply() {
        return text("shell.ipmi.watchdogApply");
    }

    /**
     * 获取停止看门狗文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogStop() {
        return text("shell.ipmi.watchdogStop");
    }

    /**
     * 获取重置看门狗倒计时文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogReset() {
        return text("shell.ipmi.watchdogReset");
    }

    /**
     * 获取看门狗运行中文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogRunning() {
        return text("shell.ipmi.watchdogRunning");
    }

    /**
     * 获取看门狗已停止文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogStopped() {
        return text("shell.ipmi.watchdogStopped");
    }

    /**
     * 获取看门狗未启用文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogNotConfigured() {
        return text("shell.ipmi.watchdogNotConfigured");
    }

    /**
     * 获取看门狗不支持文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogUnsupported() {
        return text("shell.ipmi.watchdogUnsupported");
    }

    /**
     * 获取看门狗无动作文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogNoAction() {
        return text("shell.ipmi.watchdogNoAction");
    }

    /**
     * 获取看门狗硬复位文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogHardReset() {
        return text("shell.ipmi.watchdogHardReset");
    }

    /**
     * 获取看门狗下电文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogPowerDown() {
        return text("shell.ipmi.watchdogPowerDown");
    }

    /**
     * 获取看门狗电源循环文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogPowerCycle() {
        return text("shell.ipmi.watchdogPowerCycle");
    }

    /**
     * 获取看门狗用途:BIOS FRB2文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogUseBiosFrb2() {
        return text("shell.ipmi.watchdogUseBiosFrb2");
    }

    /**
     * 获取看门狗用途:BIOS POST文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogUseBiosPost() {
        return text("shell.ipmi.watchdogUseBiosPost");
    }

    /**
     * 获取看门狗用途:OS加载文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogUseOsLoad() {
        return text("shell.ipmi.watchdogUseOsLoad");
    }

    /**
     * 获取看门狗用途:SMS/OS文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogUseSmsOs() {
        return text("shell.ipmi.watchdogUseSmsOs");
    }

    /**
     * 获取看门狗用途:OEM文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatchdogUseOem() {
        return text("shell.ipmi.watchdogUseOem");
    }

    /**
     * 获取传感器趋势文本
     *
     * @return 结果字符串
     */
    public static String ipmiSensorTrend() {
        return text("shell.ipmi.sensorTrend");
    }

    /**
     * 获取趋势传感器文本
     *
     * @return 结果字符串
     */
    public static String ipmiTrendSensor() {
        return text("shell.ipmi.trendSensor");
    }

    /**
     * 获取趋势无数据文本
     *
     * @return 结果字符串
     */
    public static String ipmiTrendNoData() {
        return text("shell.ipmi.trendNoData");
    }

    /**
     * 获取趋势采样摘要文本
     *
     * @param total 采样点数
     * @param max   最大点数
     * @return 结果字符串
     */
    public static String ipmiTrendSummary(Object total, Object max) {
        return text("shell.ipmi.trendSummary", total, max);
    }

    /**
     * 获取批量操作文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchAction() {
        return text("shell.ipmi.batchAction");
    }

    /**
     * 获取批量操作分组文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchGroup() {
        return text("shell.ipmi.batchGroup");
    }

    /**
     * 获取批量操作全部分组文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchAllGroups() {
        return text("shell.ipmi.batchAllGroups");
    }

    /**
     * 获取批量操作未分组文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchUngrouped() {
        return text("shell.ipmi.batchUngrouped");
    }

    /**
     * 获取批量目标设备文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchTargets() {
        return text("shell.ipmi.batchTargets");
    }

    /**
     * 获取批量全选文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchSelectAll() {
        return text("shell.ipmi.batchSelectAll");
    }

    /**
     * 获取批量开始执行文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchRun() {
        return text("shell.ipmi.batchRun");
    }

    /**
     * 获取批量刷新状态文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchRefresh() {
        return text("shell.ipmi.batchRefresh");
    }

    /**
     * 获取批量开机文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchPowerOn() {
        return text("shell.ipmi.batchPowerOn");
    }

    /**
     * 获取批量软关机文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchSoftShutdown() {
        return text("shell.ipmi.batchSoftShutdown");
    }

    /**
     * 获取批量关机文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchPowerOff() {
        return text("shell.ipmi.batchPowerOff");
    }

    /**
     * 获取批量电源循环文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchPowerCycle() {
        return text("shell.ipmi.batchPowerCycle");
    }

    /**
     * 获取批量硬复位文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchHardReset() {
        return text("shell.ipmi.batchHardReset");
    }

    /**
     * 获取批量操作未选择目标文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchNoTarget() {
        return text("shell.ipmi.batchNoTarget");
    }

    /**
     * 获取批量操作确认文本
     *
     * @param count 目标数量
     * @param action 操作名称
     * @return 结果字符串
     */
    public static String ipmiBatchConfirm(Object count, Object action) {
        return text("shell.ipmi.batchConfirm", count, action);
    }

    /**
     * 获取批量操作执行中文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchRunning() {
        return text("shell.ipmi.batchRunning");
    }

    /**
     * 获取批量操作结果摘要文本
     *
     * @param success 成功数量
     * @param failed 失败数量
     * @return 结果字符串
     */
    public static String ipmiBatchSummary(Object success, Object failed) {
        return text("shell.ipmi.batchSummary", success, failed);
    }

    /**
     * 获取 BMC 操作失败文本
     *
     * @param detail 失败详情（含 completion code）
     * @return 结果字符串
     */
    public static String ipmiOperationFailed(Object detail) {
        return text("shell.ipmi.operationFailed", detail);
    }

    /**
     * 获取 BMC 无效数据字段 (0xCC) 提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiInvalidDataHint() {
        return text("shell.ipmi.invalidDataHint");
    }

    /**
     * 获取批量操作已选数量文本
     *
     * @param count 已选数量
     * @return 结果字符串
     */
    public static String ipmiBatchSelected(Object count) {
        return text("shell.ipmi.batchSelected", count);
    }

    /**
     * 获取批量操作选择连接提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiBatchSelectConnect() {
        return text("shell.ipmi.batchSelectConnect");
    }

    /**
     * 获取网络与用户文本
     *
     * @return 结果字符串
     */
    public static String ipmiNetworkUsers() {
        return text("shell.ipmi.networkUsers");
    }

    /**
     * 获取网络配置文本
     *
     * @return 结果字符串
     */
    public static String ipmiNetworkConfig() {
        return text("shell.ipmi.networkConfig");
    }

    /**
     * 获取网络信息只读提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiNetworkReadonlyTip() {
        return text("shell.ipmi.networkReadonlyTip");
    }

    /**
     * 获取不支持读取网络配置文本
     *
     * @return 结果字符串
     */
    public static String ipmiNetworkUnsupported() {
        return text("shell.ipmi.networkUnsupported");
    }

    /**
     * 获取通道类型文本
     *
     * @return 结果字符串
     */
    public static String ipmiChannelType() {
        return text("shell.ipmi.channelType");
    }

    /**
     * 获取MAC地址文本
     *
     * @return 结果字符串
     */
    public static String ipmiMacAddress() {
        return text("shell.ipmi.macAddress");
    }

    /**
     * 获取IP地址文本
     *
     * @return 结果字符串
     */
    public static String ipmiIpAddress() {
        return text("shell.ipmi.ipAddress");
    }

    /**
     * 获取子网掩码文本
     *
     * @return 结果字符串
     */
    public static String ipmiSubnetMask() {
        return text("shell.ipmi.subnetMask");
    }

    /**
     * 获取网关文本
     *
     * @return 结果字符串
     */
    public static String ipmiGateway() {
        return text("shell.ipmi.gateway");
    }

    /**
     * 获取VLAN文本
     *
     * @return 结果字符串
     */
    public static String ipmiVlan() {
        return text("shell.ipmi.vlan");
    }

    /**
     * 获取BMC用户文本
     *
     * @return 结果字符串
     */
    public static String ipmiUsers() {
        return text("shell.ipmi.users");
    }

    /**
     * 获取用户数量文本
     *
     * @param count 用户数量
     * @return 结果字符串
     */
    public static String ipmiUserCount(Object count) {
        return text("shell.ipmi.userCount", count);
    }

    /**
     * 获取用户ID文本
     *
     * @return 结果字符串
     */
    public static String ipmiUserId() {
        return text("shell.ipmi.userId");
    }

    /**
     * 获取用户权限级别文本
     *
     * @return 结果字符串
     */
    public static String ipmiUserPrivilege() {
        return text("shell.ipmi.userPrivilege");
    }

    /**
     * 获取用户IPMI消息文本
     *
     * @return 结果字符串
     */
    public static String ipmiUserIpmiMsg() {
        return text("shell.ipmi.userIpmiMsg");
    }

    /**
     * 获取用户链路认证文本
     *
     * @return 结果字符串
     */
    public static String ipmiUserLinkAuth() {
        return text("shell.ipmi.userLinkAuth");
    }

    /**
     * 获取用户回拨文本
     *
     * @return 结果字符串
     */
    public static String ipmiUserCallin() {
        return text("shell.ipmi.userCallin");
    }

    /**
     * 获取DCMI文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmi() {
        return text("shell.ipmi.dcmi");
    }

    /**
     * 获取DCMI版本文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiVersion() {
        return text("shell.ipmi.dcmiVersion");
    }

    /**
     * 获取DCMI支持能力文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiCapabilities() {
        return text("shell.ipmi.dcmiCapabilities");
    }

    /**
     * 获取DCMI不支持文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiUnsupported() {
        return text("shell.ipmi.dcmiUnsupported");
    }

    /**
     * 获取功耗监测能力文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiPowerCapability() {
        return text("shell.ipmi.dcmiPowerCapability");
    }

    /**
     * 获取温度监测能力文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiTempCapability() {
        return text("shell.ipmi.dcmiTempCapability");
    }

    /**
     * 获取当前功耗文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiPowerCurrent() {
        return text("shell.ipmi.dcmiPowerCurrent");
    }

    /**
     * 获取平均功耗文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiPowerAvg() {
        return text("shell.ipmi.dcmiPowerAvg");
    }

    /**
     * 获取最小功耗文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiPowerMin() {
        return text("shell.ipmi.dcmiPowerMin");
    }

    /**
     * 获取最大功耗文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiPowerMax() {
        return text("shell.ipmi.dcmiPowerMax");
    }

    /**
     * 获取温度读数文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiTemp() {
        return text("shell.ipmi.dcmiTemp");
    }

    /**
     * 获取功耗趋势文本
     *
     * @return 结果字符串
     */
    public static String ipmiDcmiPowerTrend() {
        return text("shell.ipmi.dcmiPowerTrend");
    }

    /**
     * 获取功耗采样摘要文本
     *
     * @param count 采样点数
     * @param max 最大点数
     * @return 结果字符串
     */
    public static String ipmiDcmiSampled(Object count, Object max) {
        return text("shell.ipmi.dcmiSampled", count, max);
    }

    /**
     * 获取瓦特文本
     *
     * @return 结果字符串
     */
    public static String ipmiWatt() {
        return text("shell.ipmi.watt");
    }

    /**
     * 获取局域网发现按钮文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverButton() {
        return text("shell.ipmi.discoverButton");
    }

    /**
     * 获取发现扫描目标文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverTarget() {
        return text("shell.ipmi.discoverTarget");
    }

    /**
     * 获取发现扫描目标提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverTargetTip() {
        return text("shell.ipmi.discoverTargetTip");
    }

    /**
     * 获取发现端口文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverPort() {
        return text("shell.ipmi.discoverPort");
    }

    /**
     * 获取发现超时文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverTimeout() {
        return text("shell.ipmi.discoverTimeout");
    }

    /**
     * 获取发现开始扫描文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverStart() {
        return text("shell.ipmi.discoverStart");
    }

    /**
     * 获取发现扫描中文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverScanning() {
        return text("shell.ipmi.discoverScanning");
    }

    /**
     * 获取发现无设备文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverEmpty() {
        return text("shell.ipmi.discoverEmpty");
    }

    /**
     * 获取发现设备数量文本
     *
     * @param count 设备数量
     * @return 结果字符串
     */
    public static String ipmiDiscoverSummary(Object count) {
        return text("shell.ipmi.discoverSummary", count);
    }

    /**
     * 获取发现主机列文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverColHost() {
        return text("shell.ipmi.discoverColHost");
    }

    /**
     * 获取发现端口列文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverColPort() {
        return text("shell.ipmi.discoverColPort");
    }

    /**
     * 获取发现版本列文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverColVersion() {
        return text("shell.ipmi.discoverColVersion");
    }

    /**
     * 获取发现认证方式列文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverColAuth() {
        return text("shell.ipmi.discoverColAuth");
    }

    /**
     * 获取使用选中设备文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverUse() {
        return text("shell.ipmi.discoverUse");
    }

    /**
     * 获取请选择设备提示文本
     *
     * @return 结果字符串
     */
    public static String ipmiDiscoverSelect() {
        return text("shell.ipmi.discoverSelect");
    }

    /**
     * 获取文本
     *
     * @param key 键
     * @param args 参数
     * @return 结果字符串
     */
    private static String text(String key, Object... args) {
        String text = I18nResourceBundle.i18nString(key);
        return ArrayUtil.isEmpty(args) ? text : String.format(Locale.ROOT, text, args);
    }

    /**
     * 确认删除Jump主机
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteJumpHost(Object name) {
        return text("shell.confirm.deleteJumpHost", name);
    }

    /**
     * 确认删除Tunneling
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteTunneling(Object name) {
        return text("shell.confirm.deleteTunneling", name);
    }

    /**
     * 确认删除
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDelete(Object name) {
        return text("shell.confirm.delete", name);
    }

    /**
     * 确认Refresh数据
     *
     * @return 结果字符串
     */
    public static String confirmRefreshData() {
        return text("shell.confirm.refreshData");
    }

    /**
     * 确认删除记录
     *
     * @return 结果字符串
     */
    public static String confirmDeleteRecord() {
        return text("shell.confirm.deleteRecord");
    }

    /**
     * 确认删除字段
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteField(Object name) {
        return text("shell.confirm.deleteField", name);
    }

    /**
     * 编辑字段
     *
     * @return 结果字符串
     */
    public static String editField() {
        return text("shell.db.editField");
    }

    /**
     * 编辑索引
     *
     * @return 结果字符串
     */
    public static String editIndex() {
        return text("shell.db.editIndex");
    }

    /**
     * 编辑外键
     *
     * @return 结果字符串
     */
    public static String editForeignKey() {
        return text("shell.db.editForeignKey");
    }

    /**
     * 编辑触发器
     *
     * @return 结果字符串
     */
    public static String editTrigger() {
        return text("shell.db.editTrigger");
    }

    /**
     * 编辑检查约束
     *
     * @return 结果字符串
     */
    public static String editCheck() {
        return text("shell.db.editCheck");
    }

    /**
     * 非空
     *
     * @return 结果字符串
     */
    public static String notNull() {
        return text("shell.db.notNull");
    }

    /**
     * 限定名称
     *
     * @return 结果字符串
     */
    public static String qualifiedName() {
        return text("shell.db.qualifiedName");
    }

    /**
     * 确认删除索引
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteIndex(Object name) {
        return text("shell.confirm.deleteIndex", name);
    }

    /**
     * 添加索引
     *
     * @return 结果字符串
     */
    public static String addIndex() {
        return text("shell.db.addIndex");
    }

    /**
     * 获取design索引
     *
     * @return 结果字符串
     */
    public static String designIndex() {
        return text("shell.db.designIndex");
    }

    /**
     * 重命名索引
     *
     * @return 结果字符串
     */
    public static String renameIndex() {
        return text("shell.db.renameIndex");
    }

    /**
     * 获取clone索引
     *
     * @return 结果字符串
     */
    public static String cloneIndex() {
        return text("shell.db.cloneIndex");
    }

    /**
     * 获取 DB2 索引定义重复提示
     *
     * @param index 已存在的同名定义索引
     * @return 结果字符串
     */
    public static String db2IndexDefinitionExists(Object index) {
        return text("shell.db.db2.indexDefinitionExists", index);
    }

    /**
     * 获取索引DefinitionTip
     *
     * @return 结果字符串
     */
    public static String indexDefinitionTip() {
        return text("shell.db.indexDefinitionTip");
    }

    /**
     * 添加Trigger
     *
     * @return 结果字符串
     */
    public static String addTrigger() {
        return text("shell.db.addTrigger");
    }

    /**
     * 获取designTrigger
     *
     * @return 结果字符串
     */
    public static String designTrigger() {
        return text("shell.db.designTrigger");
    }

    /**
     * 重命名Trigger
     *
     * @return 结果字符串
     */
    public static String renameTrigger() {
        return text("shell.db.renameTrigger");
    }

    /**
     * 获取cloneTrigger
     *
     * @return 结果字符串
     */
    public static String cloneTrigger() {
        return text("shell.db.cloneTrigger");
    }

    /**
     * 获取triggerDefinitionTip
     *
     * @return 结果字符串
     */
    public static String triggerDefinitionTip() {
        return text("shell.db.triggerDefinitionTip");
    }

    /**
     * 获取types
     *
     * @return 结果字符串
     */
    public static String types() {
        return text("shell.db.types");
    }

    /**
     * 添加类型
     *
     * @return 结果字符串
     */
    public static String addType() {
        return text("shell.db.addType");
    }

    /**
     * 获取design类型
     *
     * @return 结果字符串
     */
    public static String designType() {
        return text("shell.db.designType");
    }

    /**
     * 重命名类型
     *
     * @return 结果字符串
     */
    public static String renameType() {
        return text("shell.db.renameType");
    }

    /**
     * 获取clone类型
     *
     * @return 结果字符串
     */
    public static String cloneType() {
        return text("shell.db.cloneType");
    }

    /**
     * 获取类型DefinitionTip
     *
     * @return 结果字符串
     */
    public static String typeDefinitionTip() {
        return text("shell.db.typeDefinitionTip");
    }

    /**
     * 删除类型
     *
     * @return 结果字符串
     */
    public static String deleteType() {
        return text("shell.db.deleteType");
    }

    /**
     * 确认删除类型
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteType(Object name) {
        return text("shell.confirm.deleteType", name);
    }

    /**
     * 确认删除Foreign键
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteForeignKey(Object name) {
        return text("shell.confirm.deleteForeignKey", name);
    }

    /**
     * 确认删除Trigger
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteTrigger(Object name) {
        return text("shell.confirm.deleteTrigger", name);
    }

    /**
     * 确认删除Check
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteCheck(Object name) {
        return text("shell.confirm.deleteCheck", name);
    }

    /**
     * 确认删除Function
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteFunction(Object name) {
        return text("shell.confirm.deleteFunction", name);
    }

    /**
     * 确认删除Procedure
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteProcedure(Object name) {
        return text("shell.confirm.deleteProcedure", name);
    }

    /**
     * 确认删除视图
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteView(Object name) {
        return text("shell.confirm.deleteView", name);
    }

    /**
     * 确认删除事件
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteEvent(Object name) {
        return text("shell.confirm.deleteEvent", name);
    }

    /**
     * 确认删除表
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteTable(Object name) {
        return text("shell.confirm.deleteTable", name);
    }

    /**
     * 确认清空表
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmClearTable(Object name) {
        return text("shell.confirm.clearTable", name);
    }

    /**
     * 确认Truncate表
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmTruncateTable(Object name) {
        return text("shell.confirm.truncateTable", name);
    }

    /**
     * 确认清空表数据
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmClearTableData(Object name) {
        return text("shell.confirm.clearTableData", name);
    }

    /**
     * 确认删除数据库
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteDatabase(Object name) {
        return text("shell.confirm.deleteDatabase", name);
    }

    /**
     * 确认删除Schema
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteSchema(Object name) {
        return text("shell.confirm.deleteSchema", name);
    }

    /**
     * 确认删除Sequence
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteSequence(Object name) {
        return text("shell.confirm.deleteSequence", name);
    }

    /**
     * 确认删除Collection
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteCollection(Object name) {
        return text("shell.confirm.deleteCollection", name);
    }

    /**
     * 确认清空Collection
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmClearCollection(Object name) {
        return text("shell.confirm.clearCollection", name);
    }

    /**
     * 确认删除Bucket
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteBucket(Object name) {
        return text("shell.confirm.deleteBucket", name);
    }

    /**
     * 确认清空Bucket
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmClearBucket(Object name) {
        return text("shell.confirm.clearBucket", name);
    }

    /**
     * 确认删除用户
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteUser(Object name) {
        return text("shell.confirm.deleteUser", name);
    }

    /**
     * 确认删除文档
     *
     * @return 结果字符串
     */
    public static String confirmDeleteDocument() {
        return text("shell.confirm.deleteDocument");
    }

    /**
     * 确认删除Member
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteMember(Object name) {
        return text("shell.confirm.deleteMember", name);
    }

    /**
     * 确认删除元素
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteElement(Object name) {
        return text("shell.confirm.deleteElement", name);
    }

    /**
     * 确认删除Coordinate
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteCoordinate(Object name) {
        return text("shell.confirm.deleteCoordinate", name);
    }

    /**
     * 确认删除消息
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteMessage(Object name) {
        return text("shell.confirm.deleteMessage", name);
    }

    /**
     * 确认删除键
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteKey(Object name) {
        return text("shell.confirm.deleteKey", name);
    }

    /**
     * 确认删除Acl
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteAcl(Object name) {
        return text("shell.confirm.deleteACL", name);
    }

    /**
     * 确认删除目录
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteDir(Object name) {
        return text("shell.confirm.deleteDir", name);
    }

    /**
     * 确认删除文件
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteFile(Object name) {
        return text("shell.confirm.deleteFile", name);
    }

    /**
     * 确认删除图片
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteImage(Object name) {
        return text("shell.confirm.deleteImage", name);
    }

    /**
     * 确认删除Container
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmDeleteContainer(Object name) {
        return text("shell.confirm.deleteContainer", name);
    }

    /**
     * 确认StartContainer
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmStartContainer(Object name) {
        return text("shell.confirm.start1Container", name);
    }

    /**
     * 确认StopContainer
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmStopContainer(Object name) {
        return text("shell.confirm.stop1Container", name);
    }

    /**
     * 确认KillContainer
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmKillContainer(Object name) {
        return text("shell.confirm.killContainer", name);
    }

    /**
     * 确认RestartContainer
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmRestartContainer(Object name) {
        return text("shell.confirm.restartContainer", name);
    }

    /**
     * 确认PauseContainer
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmPauseContainer(Object name) {
        return text("shell.confirm.pauseContainer", name);
    }

    /**
     * 确认UnpauseContainer
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmUnpauseContainer(Object name) {
        return text("shell.confirm.unpauseContainer", name);
    }

    /**
     * 确认KillProcess
     *
     * @param pid 参数
     * @return 结果字符串
     */
    public static String confirmKillProcess(Object pid) {
        return text("shell.confirm.killProcess", pid);
    }

    /**
     * 确认ForceKillProcess
     *
     * @param pid 参数
     * @return 结果字符串
     */
    public static String confirmForceKillProcess(Object pid) {
        return text("shell.confirm.forceKillProcess", pid);
    }

    /**
     * 确认Quit
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String confirmQuit(Object name) {
        return text("shell.confirm.quit", name);
    }

    /**
     * 确认Restart
     *
     * @return 结果字符串
     */
    public static String confirmRestart() {
        return text("shell.confirm.restart");
    }

    /**
     * 获取zk请求统计信息
     *
     * @return 结果字符串
     */
    public static String zkRequestStats() {
        return text("shell.zk.requestStats");
    }

    /**
     * 获取zkLatency
     *
     * @return 结果字符串
     */
    public static String zkLatency() {
        return text("shell.zk.latency");
    }

    /**
     * 获取zkAclEmpty
     *
     * @return 结果字符串
     */
    public static String zkAclEmpty() {
        return text("shell.zk.aclEmpty");
    }

    /**
     * 获取zkQuota
     *
     * @param count 数量
     * @param bytes 字节数组
     * @return 结果字符串
     */
    public static String zkQuota(Object count, Object bytes) {
        return text("shell.zk.quota", count, bytes);
    }

    /**
     * 获取zkAuth
     *
     * @param user 用户
     * @param password 密码
     * @return 结果字符串
     */
    public static String zkAuth(String user, String password) {
        return text("shell.zk.auth", user, password);
    }

    /**
     * 获取zk加载时间
     *
     * @param time 时间
     * @return 结果字符串
     */
    public static String zkLoadTime(Object time) {
        return text("shell.zk.loadTime", time);
    }

    /**
     * 获取zk数据大小
     *
     * @param size 大小
     * @return 结果字符串
     */
    public static String zkDataSize(Object size) {
        return text("shell.zk.dataSize", size);
    }

    /**
     * 获取zkCost
     *
     * @param seconds 参数
     * @return 结果字符串
     */
    public static String zkCost(Object seconds) {
        return text("shell.zk.cost", seconds);
    }

    /**
     * 获取zk节点AlreadyExists
     *
     * @param path 路径
     * @return 结果字符串
     */
    public static String zkNodeAlreadyExists(String path) {
        return text("shell.zk.nodeAlreadyExists", path);
    }

    /**
     * 获取redisOpenSubscribe
     *
     * @return 结果字符串
     */
    public static String redisOpenSubscribe() {
        return text("shell.redis.openSubscribe");
    }

    /**
     * 获取zkOpenAuth
     *
     * @return 结果字符串
     */
    public static String zkOpenAuth() {
        return text("shell.zk.openAuth");
    }

    /**
     * 获取数据库Hidden
     *
     * @return 结果字符串
     */
    public static String dbHidden() {
        return text("shell.db.hidden");
    }

    /**
     * 获取zkHistoryRestored
     *
     * @param connect 参数
     * @param path 路径
     * @return 结果字符串
     */
    public static String zkHistoryRestored(String connect, String path) {
        return text("shell.zk.historyRestored", connect, path);
    }

    /**
     * 获取数据库Generated列
     *
     * @return 结果字符串
     */
    public static String dbGeneratedColumn() {
        return text("shell.db.generatedColumn");
    }

    /**
     * 获取数据库Virtual列
     *
     * @return 结果字符串
     */
    public static String dbVirtualColumn() {
        return text("shell.db.virtualColumn");
    }

    /**
     * 获取字段AlreadyExists
     *
     * @param field 字段
     * @return 结果字符串
     */
    public static String fieldAlreadyExists(String field) {
        return text("shell.redis.fieldAlreadyExists", field);
    }

    /**
     * 获取memberAlreadyExists
     *
     * @param member 参数
     * @return 结果字符串
     */
    public static String memberAlreadyExists(String member) {
        return text("shell.redis.memberAlreadyExists", member);
    }

    /**
     * 获取coordinatesAlreadyExists
     *
     * @param coordinates 参数
     * @return 结果字符串
     */
    public static String coordinatesAlreadyExists(String coordinates) {
        return text("shell.redis.coordinatesAlreadyExists", coordinates);
    }

    /**
     * 获取数据库AlreadyExists
     *
     * @param database 数据库
     * @return 结果字符串
     */
    public static String databaseAlreadyExists(String database) {
        return text("shell.database.alreadyExists", database);
    }

    /**
     * 获取alreadyExists
     *
     * @param item 参数
     * @return 结果字符串
     */
    public static String alreadyExists(String item) {
        return text("shell.alert.alreadyExists", item);
    }

    /**
     * 获取redis键AlreadyExists
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisKeyAlreadyExists(String key) {
        return text("shell.alert.keyAlreadyExists", key);
    }

    /**
     * 获取zkPermsAlreadyExists
     *
     * @return 结果字符串
     */
    public static String zkPermsAlreadyExists() {
        return text("shell.zk.permsAlreadyExists");
    }

    /**
     * 连接Failed
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String connectFailed(String name) {
        return text("shell.connect.failed", name);
    }

    /**
     * 连接InitFailed
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String connectInitFailed(String name) {
        return text("shell.connect.initFailed", name);
    }

    /**
     * 下载Failed
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String downloadFailed(String error) {
        return text("shell.file.downloadFailed", error);
    }

    /**
     * 上传Failed
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String uploadFailed(String error) {
        return text("shell.file.uploadFailed", error);
    }

    /**
     * 获取transportFailed
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String transportFailed(String error) {
        return text("shell.file.transportFailed", error);
    }

    /**
     * 获取redisExpired键删除Confirm
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisExpiredKeyDeleteConfirm(String key) {
        return text("shell.redis.expiredKeyDelete", key);
    }

    /**
     * 获取redis删除键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisDeleteKeySuccess(String key) {
        return text("shell.redis.deleteKey.success", key);
    }

    /**
     * 获取redis删除键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisDeleteKeyFail(String key) {
        return text("shell.redis.deleteKey.fail", key);
    }

    /**
     * 获取redisHandle键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisHandleKeySuccess(String key) {
        return text("shell.redis.handleKey.success", key);
    }

    /**
     * 获取redisHandle键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisHandleKeyFail(String key) {
        return text("shell.redis.handleKey.fail", key);
    }

    /**
     * 获取redis移动键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisMoveKeySuccess(String key) {
        return text("shell.redis.moveKey.success", key);
    }

    /**
     * 获取redis移动键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisMoveKeyFail(String key) {
        return text("shell.redis.moveKey.fail", key);
    }

    /**
     * 获取redis复制键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisCopyKeySuccess(String key) {
        return text("shell.redis.copyKey.success", key);
    }

    /**
     * 获取redis复制键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String redisCopyKeyFail(String key) {
        return text("shell.redis.copyKey.fail", key);
    }

    /**
     * 获取redis批次Summary
     *
     * @param success 参数
     * @param fail 参数
     * @return 结果字符串
     */
    public static String redisBatchSummary(Object success, Object fail) {
        return text("shell.redis.batchSummary", success, fail);
    }

    /**
     * 获取redisFound
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String redisFound(Object count) {
        return text("shell.redis.found", count);
    }

    /**
     * 获取seconds
     *
     * @param seconds 参数
     * @return 结果字符串
     */
    public static String seconds(Object seconds) {
        return text("shell.format.seconds", seconds);
    }

    /**
     * 获取redisUnsupported命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    public static String redisUnsupportedCommand(String command) {
        return text("shell.redis.unsupportedCommand", command);
    }

    /**
     * 获取redisKeysCopied
     *
     * @param connect 参数
     * @param keys 参数
     * @param sourceDb 来源数据库
     * @param targetDb 目标数据库
     * @return 结果字符串
     */
    public static String redisKeysCopied(String connect, Object keys, int sourceDb, int targetDb) {
        return text("shell.redis.keysCopied", connect, keys, sourceDb, targetDb);
    }

    /**
     * 获取redisTtlUpdated
     *
     * @param connect 参数
     * @param key 键
     * @param db 数据库
     * @param ttl 参数
     * @return 结果字符串
     */
    public static String redisTtlUpdated(String connect, String key, int db, Long ttl) {
        return text("shell.redis.ttlUpdated", connect, key, db, ttl);
    }

    /**
     * 获取终端ConnectingPrompt
     *
     * @return 结果字符串
     */
    public static String terminalConnectingPrompt() {
        return text("shell.terminal.connectingPrompt");
    }

    /**
     * 获取终端Connecting
     *
     * @param host 主机
     * @return 结果字符串
     */
    public static String terminalConnecting(String host) {
        return text("shell.terminal.connecting", host);
    }

    /**
     * 获取终端Connected
     *
     * @param host 主机
     * @return 结果字符串
     */
    public static String terminalConnected(String host) {
        return text("shell.terminal.connected", host);
    }

    /**
     * 获取终端Closed
     *
     * @param host 主机
     * @return 结果字符串
     */
    public static String terminalClosed(String host) {
        return text("shell.terminal.closed", host);
    }

    /**
     * 获取终端Interrupted
     *
     * @param host 主机
     * @return 结果字符串
     */
    public static String terminalInterrupted(String host) {
        return text("shell.terminal.interrupted", host);
    }

    /**
     * 获取终端Failed
     *
     * @param host 主机
     * @return 结果字符串
     */
    public static String terminalFailed(String host) {
        return text("shell.terminal.failed", host);
    }

    /**
     * 获取终端Connecting数据库Prompt
     *
     * @param db 数据库
     * @return 结果字符串
     */
    public static String terminalConnectingDbPrompt(Object db) {
        return text("shell.terminal.connectingDbPrompt", db);
    }

    /**
     * 获取终端ConnectedPrompt
     *
     * @return 结果字符串
     */
    public static String terminalConnectedPrompt() {
        return text("shell.terminal.connectedPrompt");
    }

    /**
     * 获取终端Connected数据库Prompt
     *
     * @param db 数据库
     * @return 结果字符串
     */
    public static String terminalConnectedDbPrompt(Object db) {
        return text("shell.terminal.connectedDbPrompt", db);
    }

    /**
     * 获取终端ReadonlyPrompt
     *
     * @return 结果字符串
     */
    public static String terminalReadonlyPrompt() {
        return text("shell.terminal.readonlyPrompt");
    }

    /**
     * 获取终端ConnectedReadonlyPrompt
     *
     * @return 结果字符串
     */
    public static String terminalConnectedReadonlyPrompt() {
        return text("shell.terminal.connectedReadonlyPrompt");
    }

    /**
     * 获取终端Readonly数据库Prompt
     *
     * @param db 数据库
     * @return 结果字符串
     */
    public static String terminalReadonlyDbPrompt(Object db) {
        return text("shell.terminal.readonlyDbPrompt", db);
    }

    /**
     * 获取x11状态NotStarted
     *
     * @return 结果字符串
     */
    public static String x11StatusNotStarted() {
        return text("shell.x11.status.notStarted");
    }

    /**
     * 获取x11状态Running
     *
     * @param clients 参数
     * @return 结果字符串
     */
    public static String x11StatusRunning(Object clients) {
        return text("shell.x11.status.running", clients);
    }

    /**
     * 获取x11状态Stopped
     *
     * @return 结果字符串
     */
    public static String x11StatusStopped() {
        return text("shell.x11.status.stopped");
    }

    /**
     * 获取端口Scan结果
     *
     * @param total 总数
     * @param available 参数
     * @return 结果字符串
     */
    public static String portScanResult(Object total, Object available) {
        return text("shell.portScan.result", total, available);
    }

    /**
     * 读取文件Failed
     *
     * @param file 文件
     * @return 结果字符串
     */
    public static String readFileFailed(String file) {
        return text("shell.llm.readFileFailed", file);
    }

    /**
     * 获取文件NotSupported
     *
     * @param file 文件
     * @return 结果字符串
     */
    public static String fileNotSupported(String file) {
        return text("shell.llm.fileNotSupported", file);
    }

    /**
     * 获取文件NotExists
     *
     * @param file 文件
     * @return 结果字符串
     */
    public static String fileNotExists(String file) {
        return text("shell.llm.fileNotExists", file);
    }

    /**
     * 获取folderNotSupported
     *
     * @param file 文件
     * @return 结果字符串
     */
    public static String folderNotSupported(String file) {
        return text("shell.llm.folderNotSupported", file);
    }

    /**
     * 获取文件Invalid
     *
     * @param file 文件
     * @return 结果字符串
     */
    public static String fileInvalid(String file) {
        return text("shell.llm.fileInvalid", file);
    }

    /**
     * 获取文件Too大型
     *
     * @param file 文件
     * @param size 大小
     * @param maxSize 最大值大小
     * @return 结果字符串
     */
    public static String fileTooLarge(String file, Object size, Object maxSize) {
        return text("shell.llm.fileTooLarge", file, size, maxSize);
    }

    /**
     * 获取文件Description
     *
     * @param file 文件
     * @return 结果字符串
     */
    public static String fileDescription(String file) {
        return text("shell.llm.fileDescription", file);
    }

    /**
     * 连接Suspended
     *
     * @param host 主机
     * @return 结果字符串
     */
    public static String connectSuspended(String host) {
        return text("shell.connect.suspended", host);
    }

    /**
     * 获取事件ConnectAdded
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventConnectAdded(String name) {
        return text("shell.event.connect.added", name);
    }

    /**
     * 获取事件ConnectUpdated
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventConnectUpdated(String name) {
        return text("shell.event.connect.updated", name);
    }

    /**
     * 获取事件ConnectDeleted
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventConnectDeleted(String name) {
        return text("shell.event.connect.deleted", name);
    }

    /**
     * 获取事件连接Closed
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventConnectionClosed(String name) {
        return text("shell.event.connection.closed", name);
    }

    /**
     * 获取事件连接Connected
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventConnectionConnected(String name) {
        return text("shell.event.connection.connected", name);
    }

    /**
     * 获取事件组Added
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventGroupAdded(String name) {
        return text("shell.event.group.added", name);
    }

    /**
     * 获取事件组Deleted
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventGroupDeleted(String name) {
        return text("shell.event.group.deleted", name);
    }

    /**
     * 获取事件组Renamed
     *
     * @param name 名称
     * @param oldName 旧名称
     * @return 结果字符串
     */
    public static String eventGroupRenamed(String name, String oldName) {
        return text("shell.event.group.renamed", name, oldName);
    }

    /**
     * 获取事件键Added
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventKeyAdded(String name) {
        return text("shell.event.key.added", name);
    }

    /**
     * 获取事件键Updated
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventKeyUpdated(String name) {
        return text("shell.event.key.updated", name);
    }

    /**
     * 获取事件查询Added
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventQueryAdded(String name) {
        return text("shell.event.query.added", name);
    }

    /**
     * 获取事件查询Deleted
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventQueryDeleted(String name) {
        return text("shell.event.query.deleted", name);
    }

    /**
     * 获取事件查询Renamed
     *
     * @param name 名称
     * @param newName new名称
     * @return 结果字符串
     */
    public static String eventQueryRenamed(String name, String newName) {
        return text("shell.event.query.renamed", name, newName);
    }

    /**
     * 获取事件数据库Added
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventDatabaseAdded(String name) {
        return text("shell.event.database.added", name);
    }

    /**
     * 获取事件数据库Updated
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventDatabaseUpdated(String name) {
        return text("shell.event.database.updated", name);
    }

    /**
     * 获取事件数据库Deleted
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventDatabaseDeleted(String name) {
        return text("shell.event.database.deleted", name);
    }

    /**
     * 获取事件数据库Closed
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventDatabaseClosed(String name) {
        return text("shell.event.database.closed", name);
    }

    /**
     * 获取事件CollectionDropped
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventCollectionDropped(String name) {
        return text("shell.event.collection.dropped", name);
    }

    /**
     * 获取事件CollectionRenamed
     *
     * @param name 名称
     * @param newName new名称
     * @return 结果字符串
     */
    public static String eventCollectionRenamed(String name, String newName) {
        return text("shell.event.collection.renamed", name, newName);
    }

    /**
     * 获取事件FunctionDropped
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventFunctionDropped(String name) {
        return text("shell.event.function.dropped", name);
    }

    /**
     * 获取事件FunctionRenamed
     *
     * @param name 名称
     * @param newName new名称
     * @return 结果字符串
     */
    public static String eventFunctionRenamed(String name, String newName) {
        return text("shell.event.function.renamed", name, newName);
    }

    /**
     * 获取事件用户Deleted
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventUserDeleted(String name) {
        return text("shell.event.user.deleted", name);
    }

    /**
     * 获取事件BucketDropped
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String eventBucketDropped(String name) {
        return text("shell.event.bucket.dropped", name);
    }

    /**
     * 获取x11Tip2
     *
     * @return 结果字符串
     */
    public static String x11Tip2() {
        return text("shell.x11.tip2");
    }

    /**
     * 获取httpURLEmpty
     *
     * @return 结果字符串
     */
    public static String httpUrlEmpty() {
        return text("shell.http.urlEmpty");
    }

    /**
     * 获取httpURLInvalid
     *
     * @return 结果字符串
     */
    public static String httpUrlInvalid() {
        return text("shell.http.urlInvalid");
    }

    /**
     * 获取http添加Collection
     *
     * @return 结果字符串
     */
    public static String httpAddCollection() {
        return text("shell.http.addCollection");
    }

    /**
     * 获取http添加请求
     *
     * @return 结果字符串
     */
    public static String httpAddRequest() {
        return text("shell.http.addRequest");
    }

    /**
     * 获取http添加Environment
     *
     * @return 结果字符串
     */
    public static String httpAddEnvironment() {
        return text("shell.http.addEnvironment");
    }

    /**
     * 获取httpEnvironment
     *
     * @return 结果字符串
     */
    public static String httpEnvironment() {
        return text("shell.http.environment");
    }

    /**
     * 获取httpEnvironments
     *
     * @return 结果字符串
     */
    public static String httpEnvironments() {
        return text("shell.http.environments");
    }

    /**
     * 获取httpNoEnvironment
     *
     * @return 结果字符串
     */
    public static String httpNoEnvironment() {
        return text("shell.http.noEnvironment");
    }

    /**
     * 获取httpActive
     *
     * @return 结果字符串
     */
    public static String httpActive() {
        return text("shell.http.active");
    }

    /**
     * 获取httpSetActive
     *
     * @return 结果字符串
     */
    public static String httpSetActive() {
        return text("shell.http.setActive");
    }

    /**
     * 获取http复制后缀
     *
     * @return 结果字符串
     */
    public static String httpCopySuffix() {
        return text("shell.http.copySuffix");
    }

    /**
     * 获取httpUntitled请求
     *
     * @return 结果字符串
     */
    public static String httpUntitledRequest() {
        return text("shell.http.untitledRequest");
    }

    /**
     * 获取httpSending
     *
     * @return 结果字符串
     */
    public static String httpSending() {
        return text("shell.http.sending");
    }

    /**
     * 获取http请求Failed
     *
     * @return 结果字符串
     */
    public static String httpRequestFailed() {
        return text("shell.http.requestFailed");
    }

    /**
     * 获取httpNotHtml
     *
     * @return 结果字符串
     */
    public static String httpNotHtml() {
        return text("shell.http.notHtml");
    }

    /**
     * 获取http头信息
     *
     * @return 结果字符串
     */
    public static String httpHeader() {
        return text("shell.http.header");
    }

    /**
     * 获取http键Placeholder
     *
     * @return 结果字符串
     */
    public static String httpKeyPlaceholder() {
        return text("shell.http.keyPlaceholder");
    }

    /**
     * 获取http值Placeholder
     *
     * @return 结果字符串
     */
    public static String httpValuePlaceholder() {
        return text("shell.http.valuePlaceholder");
    }

    /**
     * 获取httpDescription
     *
     * @return 结果字符串
     */
    public static String httpDescription() {
        return text("shell.http.description");
    }

    /**
     * 获取httpDescriptionPlaceholder
     *
     * @return 结果字符串
     */
    public static String httpDescriptionPlaceholder() {
        return text("shell.http.descriptionPlaceholder");
    }

    /**
     * 获取httpCookieHttpOnly
     *
     * @return 结果字符串
     */
    public static String httpCookieHttpOnly() {
        return text("shell.http.cookieHttpOnly");
    }

    /**
     * 获取httpCookieSecure
     *
     * @return 结果字符串
     */
    public static String httpCookieSecure() {
        return text("shell.http.cookieSecure");
    }

    /**
     * 获取httpCookieSameSite
     *
     * @return 结果字符串
     */
    public static String httpCookieSameSite() {
        return text("shell.http.cookieSameSite");
    }

    /**
     * 获取httpCookieExpires
     *
     * @return 结果字符串
     */
    public static String httpCookieExpires() {
        return text("shell.http.cookieExpires");
    }

    /**
     * 获取http响应Too大型
     *
     * @param limit 限制
     * @return 结果字符串
     */
    public static String httpResponseTooLarge(String limit) {
        return text("shell.http.responseTooLarge", limit);
    }

    /**
     * 获取http内容Raw
     *
     * @return 结果字符串
     */
    public static String httpBodyRaw() {
        return text("shell.http.bodyRaw");
    }

    /**
     * 获取http内容Urlencoded
     *
     * @return 结果字符串
     */
    public static String httpBodyUrlencoded() {
        return text("shell.http.bodyUrlencoded");
    }

    /**
     * 获取http内容Binary
     *
     * @return 结果字符串
     */
    public static String httpBodyBinary() {
        return text("shell.http.bodyBinary");
    }

    /**
     * 获取http内容文件
     *
     * @return 结果字符串
     */
    public static String httpBodyFile() {
        return text("shell.http.bodyFile");
    }

    /**
     * 获取http内容文件Required
     *
     * @return 结果字符串
     */
    public static String httpBodyFileRequired() {
        return text("shell.http.bodyFileRequired");
    }

    /**
     * 获取http内容文件NotFound
     *
     * @param file 文件
     * @return 结果字符串
     */
    public static String httpBodyFileNotFound(Object file) {
        return text("shell.http.bodyFileNotFound", file);
    }

    /**
     * 获取httpBasicAuth
     *
     * @return 结果字符串
     */
    public static String httpBasicAuth() {
        return text("shell.http.basicAuth");
    }

    /**
     * 获取httpDigestAuth
     *
     * @return 结果字符串
     */
    public static String httpDigestAuth() {
        return text("shell.http.digestAuth");
    }

    /**
     * 获取httpBearerAuth
     *
     * @return 结果字符串
     */
    public static String httpBearerAuth() {
        return text("shell.http.bearerAuth");
    }

    /**
     * 获取httpOAuth2Auth
     *
     * @return 结果字符串
     */
    public static String httpOAuth2Auth() {
        return text("shell.http.oauth2Auth");
    }

    /**
     * 获取httpOAuth2令牌URL
     *
     * @return 结果字符串
     */
    public static String httpOAuth2TokenUrl() {
        return text("shell.http.oauth2TokenUrl");
    }

    /**
     * 获取httpOAuth2客户端标识
     *
     * @return 结果字符串
     */
    public static String httpOAuth2ClientId() {
        return text("shell.http.oauth2ClientId");
    }

    /**
     * 获取httpOAuth2客户端Secret
     *
     * @return 结果字符串
     */
    public static String httpOAuth2ClientSecret() {
        return text("shell.http.oauth2ClientSecret");
    }

    /**
     * 获取httpOAuth2作用域
     *
     * @return 结果字符串
     */
    public static String httpOAuth2Scope() {
        return text("shell.http.oauth2Scope");
    }

    /**
     * 获取httpApi键Auth
     *
     * @return 结果字符串
     */
    public static String httpApiKeyAuth() {
        return text("shell.http.apiKeyAuth");
    }

    /**
     * 获取httpConfirm删除
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String httpConfirmDelete(Object name) {
        return text("shell.http.confirmDelete", name);
    }

    /**
     * 获取httpBinary响应
     *
     * @param size 大小
     * @param contentType content类型
     * @return 结果字符串
     */
    public static String httpBinaryResponse(Object size, Object contentType) {
        String type = StringUtil.isBlank(contentType == null ? null : contentType.toString())
                ? "" : ", " + contentType;
        return text("shell.http.binaryResponse", size, type);
    }

    /**
     * 获取mongoCollection
     *
     * @return 结果字符串
     */
    public static String mongoCollection() {
        return text("shell.mongo.collection");
    }

    /**
     * 获取mongoNested字段
     *
     * @return 结果字符串
     */
    public static String mongoNestedField() {
        return text("shell.mongo.nestedField");
    }

    /**
     * 获取mongoDesignCollection
     *
     * @return 结果字符串
     */
    public static String mongoDesignCollection() {
        return text("shell.mongo.designCollection");
    }

    /**
     * 获取mongoUnnamedCollection
     *
     * @return 结果字符串
     */
    public static String mongoUnnamedCollection() {
        return text("shell.mongo.unnamedCollection");
    }

    /**
     * 获取mongoInvalidCollection名称
     *
     * @return 结果字符串
     */
    public static String mongoInvalidCollectionName() {
        return text("shell.mongo.invalidCollectionName");
    }

    /**
     * 获取mongo驱动与服务端版本不兼容的提示
     *
     * @param driverVersion 当前驱动版本
     * @param compatVersion 兼容版驱动版本
     * @return 结果字符串
     */
    public static String mongoDriverIncompatible(Object driverVersion, Object compatVersion) {
        return text("shell.mongo.driver.incompatible", driverVersion, compatVersion);
    }

    /**
     * 获取mongo老驱动不支持TLS叠加代理的提示
     *
     * @param proxyCapableVersion 有官方代理能力的最低驱动版本
     * @return 结果字符串
     */
    public static String mongoProxyTlsUnsupported(Object proxyCapableVersion) {
        return text("shell.mongo.proxy.tlsUnsupported", proxyCapableVersion);
    }

    /**
     * 获取mongoCollectionExists
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String mongoCollectionExists(Object name) {
        return text("shell.mongo.collectionExists", name);
    }

    /**
     * 获取mongoInvalid索引
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String mongoInvalidIndex(Object name) {
        return text("shell.mongo.invalidIndex", name);
    }

    /**
     * 获取mongoInvalidValidator
     *
     * @return 结果字符串
     */
    public static String mongoInvalidValidator() {
        return text("shell.mongo.invalidValidator");
    }

    /**
     * 获取mongoCapped大小Required
     *
     * @return 结果字符串
     */
    public static String mongoCappedSizeRequired() {
        return text("shell.mongo.cappedSizeRequired");
    }

    /**
     * 获取mongo标识索引NotEditable
     *
     * @return 结果字符串
     */
    public static String mongoIdIndexNotEditable() {
        return text("shell.mongo.idIndexNotEditable");
    }

    /**
     * 获取mongoOnlyNewOptions
     *
     * @return 结果字符串
     */
    public static String mongoOnlyNewOptions() {
        return text("shell.mongo.onlyNewOptions");
    }

    /**
     * 获取mongo视图来源
     *
     * @return 结果字符串
     */
    public static String mongoViewSource() {
        return text("shell.mongo.viewSource");
    }

    /**
     * 获取mongo视图Pipeline
     *
     * @return 结果字符串
     */
    public static String mongoViewPipeline() {
        return text("shell.mongo.viewPipeline");
    }

    /**
     * 获取mongoUnnamed视图
     *
     * @return 结果字符串
     */
    public static String mongoUnnamedView() {
        return text("shell.mongo.unnamedView");
    }

    /**
     * 获取mongoInvalid视图名称
     *
     * @return 结果字符串
     */
    public static String mongoInvalidViewName() {
        return text("shell.mongo.invalidViewName");
    }

    /**
     * 获取mongo视图Exists
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String mongoViewExists(Object name) {
        return text("shell.mongo.viewExists", name);
    }

    /**
     * 获取mongoInvalid视图来源
     *
     * @return 结果字符串
     */
    public static String mongoInvalidViewSource() {
        return text("shell.mongo.invalidViewSource");
    }

    /**
     * 获取mongoInvalid视图Pipeline
     *
     * @return 结果字符串
     */
    public static String mongoInvalidViewPipeline() {
        return text("shell.mongo.invalidViewPipeline");
    }

    /**
     * 获取mongoCollection信息
     *
     * @return 结果字符串
     */
    public static String mongoCollectionInfo() {
        return text("shell.mongo.collectionInfo");
    }

    // ==================== 新增连接引导页 ====================

    /**
     * 连接GuidSubtitle
     *
     * @return 结果字符串
     */
    public static String connectGuidSubtitle() {
        return text("shell.connect.guid.subtitle");
    }

    /**
     * 连接Guid结果数量
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String connectGuidResultCount(Object count) {
        return text("shell.connect.guid.resultCount", count);
    }

    /**
     * 连接GuidEmpty
     *
     * @return 结果字符串
     */
    public static String connectGuidEmpty() {
        return text("shell.connect.guid.empty");
    }

    /**
     * 连接GuidSelected
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String connectGuidSelected(Object name) {
        return text("shell.connect.guid.selected", name);
    }

    // ==================== 记录表格列头 ====================

    /**
     * 获取记录Show列类型
     *
     * @return 结果字符串
     */
    public static String recordShowColumnType() {
        return text("shell.record.showColumnType");
    }

    /**
     * 获取记录Show列Comment
     *
     * @return 结果字符串
     */
    public static String recordShowColumnComment() {
        return text("shell.record.showColumnComment");
    }

    // ==================== JDBC 驱动管理 ====================

    /**
     * 获取driver
     *
     * @return 结果字符串
     */
    public static String driver() {
        return text("shell.driver");
    }

    /**
     * 获取driverTitle
     *
     * @return 结果字符串
     */
    public static String driverTitle() {
        return text("shell.driver.title");
    }

    /**
     * 获取driver名称
     *
     * @return 结果字符串
     */
    public static String driverName() {
        return text("shell.driver.name");
    }

    /**
     * 获取driver类型
     *
     * @return 结果字符串
     */
    public static String driverType() {
        return text("shell.driver.type");
    }

    /**
     * 获取driver版本
     *
     * @return 结果字符串
     */
    public static String driverVersion() {
        return text("shell.driver.version");
    }

    /**
     * 获取driver当前版本
     *
     * @return 结果字符串
     */
    public static String driverCurrentVersion() {
        return text("shell.driver.currentVersion");
    }

    /**
     * 获取driverLatest版本
     *
     * @return 结果字符串
     */
    public static String driverLatestVersion() {
        return text("shell.driver.latestVersion");
    }

    /**
     * 获取driver类
     *
     * @return 结果字符串
     */
    public static String driverClass() {
        return text("shell.driver.driverClass");
    }

    /**
     * 获取driverLicense
     *
     * @return 结果字符串
     */
    public static String driverLicense() {
        return text("shell.driver.license");
    }

    /**
     * 获取driverSearchTip
     *
     * @return 结果字符串
     */
    public static String driverSearchTip() {
        return text("shell.driver.searchTip");
    }

    /**
     * 获取driverInstall
     *
     * @return 结果字符串
     */
    public static String driverInstall() {
        return text("shell.driver.install");
    }

    /**
     * 获取driverManage
     *
     * @return 结果字符串
     */
    public static String driverManage() {
        return text("shell.driver.manage");
    }

    /**
     * 获取driverUpgrade
     *
     * @return 结果字符串
     */
    public static String driverUpgrade() {
        return text("shell.driver.upgrade");
    }

    /**
     * 获取「一键升级」文案
     *
     * @return 结果字符串
     */
    public static String driverOneClickUpgrade() {
        return text("shell.driver.oneClickUpgrade");
    }

    /**
     * 获取「一键安装」文案
     *
     * @return 结果字符串
     */
    public static String driverOneClickInstall() {
        return text("shell.driver.oneClickInstall");
    }

    /**
     * 获取driverImport
     *
     * @return 结果字符串
     */
    public static String driverImport() {
        return text("shell.driver.import");
    }

    /**
     * 获取driverDetect
     *
     * @return 结果字符串
     */
    public static String driverDetect() {
        return text("shell.driver.detect");
    }

    /**
     * 获取driverImportTitle
     *
     * @return 结果字符串
     */
    public static String driverImportTitle() {
        return text("shell.driver.importTitle");
    }

    /**
     * 获取driver文件
     *
     * @return 结果字符串
     */
    public static String driverFile() {
        return text("shell.driver.file");
    }

    /**
     * 获取driver文件Tip
     *
     * @return 结果字符串
     */
    public static String driverFileTip() {
        return text("shell.driver.fileTip");
    }

    /**
     * 获取driverChoose文件
     *
     * @return 结果字符串
     */
    public static String driverChooseFile() {
        return text("shell.driver.chooseFile");
    }

    /**
     * 获取driverChoose目录
     *
     * @return 结果字符串
     */
    public static String driverChooseDir() {
        return text("shell.driver.chooseDir");
    }

    /**
     * 获取driver名称Required
     *
     * @return 结果字符串
     */
    public static String driverNameRequired() {
        return text("shell.driver.nameRequired");
    }

    /**
     * 获取driver路径Required
     *
     * @return 结果字符串
     */
    public static String driverPathRequired() {
        return text("shell.driver.pathRequired");
    }

    /**
     * 获取driver类Required
     *
     * @return 结果字符串
     */
    public static String driverClassRequired() {
        return text("shell.driver.classRequired");
    }

    /**
     * 获取driverDetected
     *
     * @param count 数量
     * @param version 版本
     * @return 结果字符串
     */
    public static String driverDetected(Object count, Object version) {
        return text("shell.driver.detected", count, version);
    }

    /**
     * 获取driverDetectFail
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String driverDetectFail(Object error) {
        return text("shell.driver.detectFail", error);
    }

    /**
     * 获取driver移除
     *
     * @return 结果字符串
     */
    public static String driverRemove() {
        return text("shell.driver.remove");
    }

    /**
     * 获取driverTest
     *
     * @return 结果字符串
     */
    public static String driverTest() {
        return text("shell.driver.test");
    }

    /**
     * 获取driverRefresh
     *
     * @return 结果字符串
     */
    public static String driverRefresh() {
        return text("shell.driver.refresh");
    }

    /**
     * 获取driverOpen
     *
     * @return 结果字符串
     */
    public static String driverOpen() {
        return text("shell.driver.open");
    }

    /**
     * 获取driver状态
     *
     * @param status 状态
     * @return 结果字符串
     */
    public static String driverStatus(String status) {
        return switch (status) {
            case "installed" -> text("shell.driver.status.installed");
            case "missing" -> text("shell.driver.status.missing");
            case "upgrade" -> text("shell.driver.status.upgrade");
            case "invalid" -> text("shell.driver.status.invalid");
            case "default" -> text("shell.driver.status.default");
            default -> status;
        };
    }

    /**
     * 获取驱动类型过滤文案
     *
     * @param type 过滤类型（all / jdbc / protocol）
     * @return 结果字符串
     */
    public static String driverTypeFilter(String type) {
        return switch (type) {
            case "all" -> text("shell.driver.filter.type.all");
            case "jdbc" -> text("shell.driver.filter.type.jdbc");
            case "protocol" -> text("shell.driver.filter.type.protocol");
            default -> type;
        };
    }

    /**
     * 获取通用 JDBC 默认库展示名称
     *
     * @return 结果字符串
     */
    public static String jdbcDefaultDatabase() {
        return text("shell.jdbc.defaultDatabase");
    }

    /**
     * 获取驱动标签文案
     *
     * @param tag 标签（如 compat）
     * @return 结果字符串
     */
    public static String driverTag(String tag) {
        if (StringUtil.isBlank(tag)) {
            return "";
        }
        return switch (tag.toLowerCase(Locale.ROOT)) {
            case "standard" -> text("shell.driver.tag.standard");
            case "compat" -> text("shell.driver.tag.compat");
            default -> tag;
        };
    }

    /**
     * 获取驱动状态过滤文案
     *
     * @param status 过滤状态（all / installed / missing / upgrade）
     * @return 结果字符串
     */
    public static String driverStatusFilter(String status) {
        return "all".equals(status) ? text("shell.driver.filter.status.all") : driverStatus(status);
    }

    /**
     * 获取驱动标签过滤文案
     *
     * @param tag 过滤标签（all / compat）
     * @return 结果字符串
     */
    public static String driverTagFilter(String tag) {
        return "all".equals(tag) ? text("shell.driver.filter.tag.all") : driverTag(tag);
    }

    /**
     * 获取「设为默认」
     *
     * @return 结果字符串
     */
    public static String driverSetDefault() {
        return text("shell.driver.setDefault");
    }

    /**
     * 「设为默认」完成提示（JDBC：不重启，新连接即刻使用）
     *
     * @param name    驱动名称
     * @param version 版本号
     * @return 结果字符串
     */
    public static String driverDefaultSetTip(Object name, Object version) {
        return text("shell.driver.defaultSetTip", name, version);
    }

    /**
     * 提示重启后生效
     *
     * @param name    驱动名称
     * @param version 版本号
     * @return 结果字符串
     */
    public static String driverDefaultRestartTip(Object name, Object version) {
        return text("shell.driver.defaultRestartTip", name, version);
    }

    /**
     * 提示批量升级后重启生效
     *
     * @return 结果字符串
     */
    public static String driverUpgradeRestartTip() {
        return text("shell.driver.upgradeRestartTip");
    }

    /**
     * 获取批量一键升级进度文案
     *
     * @param name  当前升级的驱动名称
     * @param index 当前序号（从 1 开始）
     * @param total 总数
     * @return 结果字符串
     */
    public static String driverUpgradeProgress(Object name, Object index, Object total) {
        return text("shell.driver.upgradeProgress", name, index, total);
    }

    /**
     * 获取批量一键安装进度文案
     *
     * @param name  当前安装的驱动名称
     * @param index 当前序号（从 1 开始）
     * @param total 总数
     * @return 结果字符串
     */
    public static String driverInstallProgress(Object name, Object index, Object total) {
        return text("shell.driver.installProgress", name, index, total);
    }

    /**
     * 获取已安装版本列名
     *
     * @return 结果字符串
     */
    public static String driverInstalledVersion() {
        return text("shell.driver.installedVersion");
    }

    /**
     * 获取要求版本列名
     *
     * @return 结果字符串
     */
    public static String driverRequiredVersion() {
        return text("shell.driver.requiredVersion");
    }

    /**
     * 获取驱动版本列表按钮文案
     *
     * @return 结果字符串
     */
    public static String driverVersionList() {
        return text("shell.driver.versionList");
    }

    /**
     * 获取驱动版本列表标题
     *
     * @return 结果字符串
     */
    public static String driverVersionListTitle() {
        return text("shell.driver.versionListTitle");
    }

    /**
     * 获取自动选择文案
     *
     * @return 结果字符串
     */
    public static String driverAuto() {
        return text("shell.driver.auto");
    }

    /**
     * 获取driverRemark
     *
     * @return 结果字符串
     */
    public static String driverRemark() {
        return text("shell.driver.remark");
    }

    /**
     * 获取driverInstalled
     *
     * @return 结果字符串
     */
    public static String driverInstalled() {
        return text("shell.driver.installed");
    }

    /**
     * 获取全部驱动数量文案
     *
     * @return 结果字符串
     */
    public static String driverTotal() {
        return text("shell.driver.total");
    }

    /**
     * 获取driverInstallTitle
     *
     * @return 结果字符串
     */
    public static String driverInstallTitle() {
        return text("shell.driver.installTitle");
    }

    /**
     * 获取升级页标题
     *
     * @return 结果字符串
     */
    public static String driverUpgradeTitle() {
        return text("shell.driver.upgradeTitle");
    }

    /**
     * 获取driver来源
     *
     * @param source 来源
     * @return 结果字符串
     */
    public static String driverSource(String source) {
        if (source == null) {
            return "";
        }
        return switch (source) {
            case "remote" -> text("shell.driver.source.remote");
            case "local" -> text("shell.driver.source.local");
            default -> source;
        };
    }

    /**
     * 获取driverAvailableVersions
     *
     * @return 结果字符串
     */
    public static String driverAvailableVersions() {
        return text("shell.driver.availableVersions");
    }

    /**
     * 获取安装页的服务端版本下拉标题。
     *
     * @return 结果字符串
     */
    public static String driverServerVersion() {
        return text("shell.driver.serverVersion");
    }

    /**
     * 未声明服务端范围的驱动所显示的版本选项。
     *
     * @return 结果字符串
     */
    public static String driverUniversal() {
        return text("shell.driver.universal");
    }

    /**
     * 获取driver选择版本
     *
     * @return 结果字符串
     */
    public static String driverSelectVersion() {
        return text("shell.driver.selectVersion");
    }

    /**
     * 获取driverNoVersions
     *
     * @return 结果字符串
     */
    public static String driverNoVersions() {
        return text("shell.driver.noVersions");
    }

    /**
     * 获取driverVersionsFail
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String driverVersionsFail(Object error) {
        return text("shell.driver.versionsFail", error);
    }

    /**
     * 获取driverOperation
     *
     * @return 结果字符串
     */
    public static String driverOperation() {
        return text("shell.driver.operation");
    }

    /**
     * 获取driverConfirm移除
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String driverConfirmRemove(Object name) {
        return text("shell.driver.confirmRemove", name);
    }

    /**
     * 获取driverInstallSuccess
     *
     * @return 结果字符串
     */
    public static String driverInstallSuccess() {
        return text("shell.driver.installSuccess");
    }

    /**
     * 获取driverInstallFail
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String driverInstallFail(Object error) {
        return text("shell.driver.installFail", error);
    }

    /**
     * 获取driverImportSuccess
     *
     * @return 结果字符串
     */
    public static String driverImportSuccess() {
        return text("shell.driver.importSuccess");
    }

    /**
     * 获取driverImportFail
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String driverImportFail(Object error) {
        return text("shell.driver.importFail", error);
    }

    /**
     * 获取driverVerifySuccess
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String driverVerifySuccess(Object value) {
        return text("shell.driver.verifySuccess", value);
    }

    /**
     * 获取driverVerifyFail
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String driverVerifyFail(Object error) {
        return text("shell.driver.verifyFail", error);
    }

    /**
     * 获取driverNoAuto下载
     *
     * @return 结果字符串
     */
    public static String driverNoAutoDownload() {
        return text("shell.driver.noAutoDownload");
    }

    /**
     * 获取driverNotInstalled
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String driverNotInstalled(Object name) {
        return text("shell.driver.notInstalled", name);
    }

    /**
     * 获取driverDownloading
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String driverDownloading(Object name) {
        return text("shell.driver.downloading", name);
    }

    /**
     * 获取driverNoDriver类
     *
     * @return 结果字符串
     */
    public static String driverNoDriverClass() {
        return text("shell.driver.noDriverClass");
    }

    /**
     * 获取driverOpen目录Fail
     *
     * @param error 错误
     * @return 结果字符串
     */
    public static String driverOpenDirFail(Object error) {
        return text("shell.driver.openDirFail", error);
    }

    /**
     * 获取driverJdkIncompatible
     *
     * @param required 参数
     * @param current 当前
     * @return 结果字符串
     */
    public static String driverJdkIncompatible(Object required, Object current) {
        return text("shell.driver.jdkIncompatible", required, current);
    }

    /**
     * 获取driverInUse
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String driverInUse(Object count) {
        return text("shell.driver.inUse", count);
    }

    /**
     * 获取国际化文本：shell.db.runFile
     *
     * @return 文本
     */
    public static String shellDbRunFile() {
        return I18nResourceBundle.i18nString("shell.db.runFile");
    }

    /**
     * 获取国际化文本：shell.db.table.tip2
     *
     * @return 文本
     */
    public static String shellDbTableTip2() {
        return I18nResourceBundle.i18nString("shell.db.table.tip2");
    }

    /**
     * 获取国际化文本：shell.db.table.tip3
     *
     * @return 文本
     */
    public static String shellDbTableTip3() {
        return I18nResourceBundle.i18nString("shell.db.table.tip3");
    }

    /**
     * 获取国际化文本：shell.db.table.tip4
     *
     * @return 文本
     */
    public static String shellDbTableTip4() {
        return I18nResourceBundle.i18nString("shell.db.table.tip4");
    }

    /**
     * 获取国际化文本：shell.derby.dbName
     *
     * @return 文本
     */
    public static String shellDerbyDbName() {
        return I18nResourceBundle.i18nString("shell.derby.dbName");
    }

    /**
     * 获取国际化文本：shell.derby.fileNotExist
     *
     * @return 文本
     */
    public static String shellDerbyFileNotExist() {
        return I18nResourceBundle.i18nString("shell.derby.fileNotExist");
    }

    /**
     * 获取国际化文本：shell.derby.invalidFileSuffix
     *
     * @return 文本
     */
    public static String shellDerbyInvalidFileSuffix() {
        return I18nResourceBundle.i18nString("shell.derby.invalidFileSuffix");
    }

    /**
     * 获取国际化文本：shell.derby.notNull
     *
     * @return 文本
     */
    public static String shellDerbyNotNull() {
        return I18nResourceBundle.i18nString("shell.derby.notNull");
    }

    /**
     * 获取国际化文本：shell.derby.openFileTitle
     *
     * @return 文本
     */
    public static String shellDerbyOpenFileTitle() {
        return I18nResourceBundle.i18nString("shell.derby.openFileTitle");
    }

    /**
     * 获取国际化文本：shell.derby.pathNotFile
     *
     * @return 文本
     */
    public static String shellDerbyPathNotFile() {
        return I18nResourceBundle.i18nString("shell.derby.pathNotFile");
    }

    /**
     * 获取国际化文本：shell.derby.dirNotDatabase
     *
     * @return 文本
     */
    public static String shellDerbyDirNotDatabase() {
        return I18nResourceBundle.i18nString("shell.derby.dirNotDatabase");
    }

    /**
     * 获取国际化文本：shell.derby.createDirNotEmpty
     *
     * @return 文本
     */
    public static String shellDerbyCreateDirNotEmpty() {
        return I18nResourceBundle.i18nString("shell.derby.createDirNotEmpty");
    }

    /**
     * 获取国际化文本：shell.derby.selectFile
     *
     * @return 文本
     */
    public static String shellDerbySelectFile() {
        return I18nResourceBundle.i18nString("shell.derby.selectFile");
    }

    /**
     * 获取国际化文本：shell.h2.dbName
     *
     * @return 文本
     */
    public static String shellH2DbName() {
        return I18nResourceBundle.i18nString("shell.h2.dbName");
    }

    /**
     * 获取国际化文本：shell.h2.fileNotExist
     *
     * @return 文本
     */
    public static String shellH2FileNotExist() {
        return I18nResourceBundle.i18nString("shell.h2.fileNotExist");
    }

    /**
     * 获取国际化文本：shell.h2.invalidFileSuffix
     *
     * @return 文本
     */
    public static String shellH2InvalidFileSuffix() {
        return I18nResourceBundle.i18nString("shell.h2.invalidFileSuffix");
    }

    /**
     * 获取国际化文本：shell.h2.notNull
     *
     * @return 文本
     */
    public static String shellH2NotNull() {
        return I18nResourceBundle.i18nString("shell.h2.notNull");
    }

    /**
     * 获取国际化文本：shell.h2.openFileTitle
     *
     * @return 文本
     */
    public static String shellH2OpenFileTitle() {
        return I18nResourceBundle.i18nString("shell.h2.openFileTitle");
    }

    /**
     * 获取国际化文本：shell.h2.pathNotFile
     *
     * @return 文本
     */
    public static String shellH2PathNotFile() {
        return I18nResourceBundle.i18nString("shell.h2.pathNotFile");
    }

    /**
     * 获取国际化文本：shell.h2.selectFile
     *
     * @return 文本
     */
    public static String shellH2SelectFile() {
        return I18nResourceBundle.i18nString("shell.h2.selectFile");
    }

    /**
     * 获取国际化文本：shell.hsqldb.dbName
     *
     * @return 文本
     */
    public static String shellHsqldbDbName() {
        return I18nResourceBundle.i18nString("shell.hsqldb.dbName");
    }

    /**
     * 获取国际化文本：shell.hsqldb.fileNotExist
     *
     * @return 文本
     */
    public static String shellHsqldbFileNotExist() {
        return I18nResourceBundle.i18nString("shell.hsqldb.fileNotExist");
    }

    /**
     * 获取国际化文本：shell.hsqldb.invalidFileSuffix
     *
     * @return 文本
     */
    public static String shellHsqldbInvalidFileSuffix() {
        return I18nResourceBundle.i18nString("shell.hsqldb.invalidFileSuffix");
    }

    /**
     * 获取国际化文本：shell.hsqldb.invalidScript
     *
     * @return 文本
     */
    public static String shellHsqldbInvalidScript() {
        return I18nResourceBundle.i18nString("shell.hsqldb.invalidScript");
    }

    /**
     * 获取国际化文本：shell.hsqldb.beforeTriggerReadOnly
     *
     * @return 文本
     */
    public static String shellHsqldbBeforeTriggerReadOnly() {
        return I18nResourceBundle.i18nString("shell.hsqldb.beforeTriggerReadOnly");
    }

    /**
     * 获取国际化文本：shell.hsqldb.notNull
     *
     * @return 文本
     */
    public static String shellHsqldbNotNull() {
        return I18nResourceBundle.i18nString("shell.hsqldb.notNull");
    }

    /**
     * 获取国际化文本：shell.hsqldb.openFileTitle
     *
     * @return 文本
     */
    public static String shellHsqldbOpenFileTitle() {
        return I18nResourceBundle.i18nString("shell.hsqldb.openFileTitle");
    }

    /**
     * 获取国际化文本：shell.hsqldb.pathNotFile
     *
     * @return 文本
     */
    public static String shellHsqldbPathNotFile() {
        return I18nResourceBundle.i18nString("shell.hsqldb.pathNotFile");
    }

    /**
     * 获取国际化文本：shell.hsqldb.selectFile
     *
     * @return 文本
     */
    public static String shellHsqldbSelectFile() {
        return I18nResourceBundle.i18nString("shell.hsqldb.selectFile");
    }

    /**
     * 获取国际化文本：shell.llm.agent.failurePolicy
     *
     * @return 文本
     */
    public static String shellLlmAgentFailurePolicy() {
        return I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy");
    }

    /**
     * 获取国际化文本：shell.llm.agent.failurePolicy.continue
     *
     * @return 文本
     */
    public static String shellLlmAgentFailurePolicyContinue() {
        return I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy.continue");
    }

    /**
     * 获取国际化文本：shell.llm.agent.failurePolicy.failFast
     *
     * @return 文本
     */
    public static String shellLlmAgentFailurePolicyFailFast() {
        return I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy.failFast");
    }

    /**
     * 获取国际化文本：shell.llm.agent.failurePolicy.retry
     *
     * @return 文本
     */
    public static String shellLlmAgentFailurePolicyRetry() {
        return I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy.retry");
    }

    /**
     * 获取国际化文本：shell.llm.agent.maxConcurrency
     *
     * @return 文本
     */
    public static String shellLlmAgentMaxConcurrency() {
        return I18nResourceBundle.i18nString("shell.llm.agent.maxConcurrency");
    }

    /**
     * 获取国际化文本：shell.llm.agent.maxConcurrency.physical
     *
     * @return 文本
     */
    public static String shellLlmAgentMaxConcurrencyPhysical() {
        return I18nResourceBundle.i18nString("shell.llm.agent.maxConcurrency.physical");
    }

    /**
     * 获取国际化文本：shell.llm.agent.maxConcurrency.unlimited
     *
     * @return 文本
     */
    public static String shellLlmAgentMaxConcurrencyUnlimited() {
        return I18nResourceBundle.i18nString("shell.llm.agent.maxConcurrency.unlimited");
    }

    /**
     * 获取国际化文本：shell.llm.agent.maxSteps
     *
     * @return 文本
     */
    public static String shellLlmAgentMaxSteps() {
        return I18nResourceBundle.i18nString("shell.llm.agent.maxSteps");
    }

    /**
     * 获取国际化文本：shell.llm.agent.orchestration
     *
     * @return 文本
     */
    public static String shellLlmAgentOrchestration() {
        return I18nResourceBundle.i18nString("shell.llm.agent.orchestration");
    }

    /**
     * 获取国际化文本：shell.llm.agent.planning
     *
     * @return 文本
     */
    public static String shellLlmAgentPlanning() {
        return I18nResourceBundle.i18nString("shell.llm.agent.planning");
    }

    /**
     * 获取国际化文本：shell.llm.agent.step
     *
     * @return 文本
     */
    public static String shellLlmAgentStep() {
        return I18nResourceBundle.i18nString("shell.llm.agent.step");
    }

    /**
     * 获取国际化文本：shell.llm.agent.stepCompleted
     *
     * @return 文本
     */
    public static String shellLlmAgentStepCompleted() {
        return I18nResourceBundle.i18nString("shell.llm.agent.stepCompleted");
    }

    /**
     * 获取国际化文本：shell.llm.agent.synthesizing
     *
     * @return 文本
     */
    public static String shellLlmAgentSynthesizing() {
        return I18nResourceBundle.i18nString("shell.llm.agent.synthesizing");
    }

    /**
     * 获取国际化文本：shell.llm.agent.trace.command
     *
     * @return 文本
     */
    public static String shellLlmAgentTraceCommand() {
        return I18nResourceBundle.i18nString("shell.llm.agent.trace.command");
    }

    /**
     * 获取国际化文本：shell.llm.agent.trace.command.group
     *
     * @return 文本
     */
    public static String shellLlmAgentTraceCommandGroup() {
        return I18nResourceBundle.i18nString("shell.llm.agent.trace.command.group");
    }

    /**
     * 获取国际化文本：shell.llm.agent.trace.emptyResult
     *
     * @return 文本
     */
    public static String shellLlmAgentTraceEmptyResult() {
        return I18nResourceBundle.i18nString("shell.llm.agent.trace.emptyResult");
    }

    /**
     * 获取国际化文本：shell.llm.agent.trace.fallback
     *
     * @return 文本
     */
    public static String shellLlmAgentTraceFallback() {
        return I18nResourceBundle.i18nString("shell.llm.agent.trace.fallback");
    }

    /**
     * 获取国际化文本：shell.llm.agent.trace.result
     *
     * @return 文本
     */
    public static String shellLlmAgentTraceResult() {
        return I18nResourceBundle.i18nString("shell.llm.agent.trace.result");
    }

    /**
     * 获取国际化文本：shell.llm.agentMode
     *
     * @return 文本
     */
    public static String shellLlmAgentMode() {
        return I18nResourceBundle.i18nString("shell.llm.agentMode");
    }

    /**
     * 获取国际化文本：shell.llm.agentMode.multi
     *
     * @return 文本
     */
    public static String shellLlmAgentModeMulti() {
        return I18nResourceBundle.i18nString("shell.llm.agentMode.multi");
    }

    /**
     * 获取国际化文本：shell.llm.agentMode.single
     *
     * @return 文本
     */
    public static String shellLlmAgentModeSingle() {
        return I18nResourceBundle.i18nString("shell.llm.agentMode.single");
    }

    /**
     * 获取国际化文本：shell.llm.attachment
     *
     * @return 文本
     */
    public static String shellLlmAttachment() {
        return I18nResourceBundle.i18nString("shell.llm.attachment");
    }

    /**
     * 获取国际化文本：shell.llm.chatPlaceholder
     *
     * @return 文本
     */
    public static String shellLlmChatPlaceholder() {
        return I18nResourceBundle.i18nString("shell.llm.chatPlaceholder");
    }

    /**
     * 获取国际化文本：shell.llm.deleteProviderConfirm
     *
     * @return 文本
     */
    public static String shellLlmDeleteProviderConfirm() {
        return I18nResourceBundle.i18nString("shell.llm.deleteProviderConfirm");
    }

    /**
     * 获取国际化文本：shell.llm.executionMode
     *
     * @return 文本
     */
    public static String shellLlmExecutionMode() {
        return I18nResourceBundle.i18nString("shell.llm.executionMode");
    }

    /**
     * 获取国际化文本：shell.llm.executionMode.approve
     *
     * @return 文本
     */
    public static String shellLlmExecutionModeApprove() {
        return I18nResourceBundle.i18nString("shell.llm.executionMode.approve");
    }

    /**
     * 获取国际化文本：shell.llm.executionMode.approve.desc
     *
     * @return 文本
     */
    public static String shellLlmExecutionModeApproveDesc() {
        return I18nResourceBundle.i18nString("shell.llm.executionMode.approve.desc");
    }

    /**
     * 获取国际化文本：shell.llm.executionMode.suggest
     *
     * @return 文本
     */
    public static String shellLlmExecutionModeSuggest() {
        return I18nResourceBundle.i18nString("shell.llm.executionMode.suggest");
    }

    /**
     * 获取国际化文本：shell.llm.executionMode.suggest.desc
     *
     * @return 文本
     */
    public static String shellLlmExecutionModeSuggestDesc() {
        return I18nResourceBundle.i18nString("shell.llm.executionMode.suggest.desc");
    }

    /**
     * 获取国际化文本：shell.llm.executionMode.unrestricted
     *
     * @return 文本
     */
    public static String shellLlmExecutionModeUnrestricted() {
        return I18nResourceBundle.i18nString("shell.llm.executionMode.unrestricted");
    }

    /**
     * 获取国际化文本：shell.llm.executionMode.unrestricted.desc
     *
     * @return 文本
     */
    public static String shellLlmExecutionModeUnrestrictedDesc() {
        return I18nResourceBundle.i18nString("shell.llm.executionMode.unrestricted.desc");
    }

    /**
     * 获取国际化文本：shell.llm.inputPlaceholder
     *
     * @return 文本
     */
    public static String shellLlmInputPlaceholder() {
        return I18nResourceBundle.i18nString("shell.llm.inputPlaceholder");
    }

    /**
     * 获取国际化文本：shell.llm.maxOutputTokens
     *
     * @return 文本
     */
    public static String shellLlmMaxOutputTokens() {
        return I18nResourceBundle.i18nString("shell.llm.maxOutputTokens");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.add
     *
     * @return 文本
     */
    public static String shellLlmMcpAdd() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.add");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.connection.checking
     *
     * @return 文本
     */
    public static String shellLlmMcpConnectionChecking() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.connection.checking");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.connection.connected
     *
     * @return 文本
     */
    public static String shellLlmMcpConnectionConnected() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.connection.connected");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.connection.failed
     *
     * @return 文本
     */
    public static String shellLlmMcpConnectionFailed() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.connection.failed");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.connection.unknown
     *
     * @return 文本
     */
    public static String shellLlmMcpConnectionUnknown() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.connection.unknown");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.deleteConfirm
     *
     * @return 文本
     */
    public static String shellLlmMcpDeleteConfirm() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.deleteConfirm");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.edit
     *
     * @return 文本
     */
    public static String shellLlmMcpEdit() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.edit");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.importInvalid
     *
     * @return 文本
     */
    public static String shellLlmMcpImportInvalid() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.importInvalid");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.importPartial
     *
     * @return 文本
     */
    public static String shellLlmMcpImportPartial() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.importPartial");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.importSuccess
     *
     * @return 文本
     */
    public static String shellLlmMcpImportSuccess() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.importSuccess");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.importTitle
     *
     * @return 文本
     */
    public static String shellLlmMcpImportTitle() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.importTitle");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.progress.connected
     *
     * @return 文本
     */
    public static String shellLlmMcpProgressConnected() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.progress.connected");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.progress.failed
     *
     * @return 文本
     */
    public static String shellLlmMcpProgressFailed() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.progress.failed");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.progress.start
     *
     * @return 文本
     */
    public static String shellLlmMcpProgressStart() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.progress.start");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.refreshSummary
     *
     * @return 文本
     */
    public static String shellLlmMcpRefreshSummary() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.refreshSummary");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.servers
     *
     * @return 文本
     */
    public static String shellLlmMcpServers() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.servers");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.testFail
     *
     * @return 文本
     */
    public static String shellLlmMcpTestFail() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.testFail");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.testSuccess
     *
     * @return 文本
     */
    public static String shellLlmMcpTestSuccess() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.testSuccess");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.testing
     *
     * @return 文本
     */
    public static String shellLlmMcpTesting() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.testing");
    }

    /**
     * 获取国际化文本：shell.llm.mcp.timeoutInvalid
     *
     * @return 文本
     */
    public static String shellLlmMcpTimeoutInvalid() {
        return I18nResourceBundle.i18nString("shell.llm.mcp.timeoutInvalid");
    }

    /**
     * 获取国际化文本：shell.llm.messageLimit
     *
     * @return 文本
     */
    public static String shellLlmMessageLimit() {
        return I18nResourceBundle.i18nString("shell.llm.messageLimit");
    }

    /**
     * 获取国际化文本：shell.llm.modelCapability
     *
     * @return 文本
     */
    public static String shellLlmModelCapability() {
        return I18nResourceBundle.i18nString("shell.llm.modelCapability");
    }

    /**
     * 获取国际化文本：shell.llm.modelCapability.unavailable
     *
     * @return 文本
     */
    public static String shellLlmModelCapabilityUnavailable() {
        return I18nResourceBundle.i18nString("shell.llm.modelCapability.unavailable");
    }

    /**
     * 获取国际化文本：shell.llm.prompt
     *
     * @return 文本
     */
    public static String shellLlmPrompt() {
        return I18nResourceBundle.i18nString("shell.llm.prompt");
    }

    /**
     * 获取国际化文本：shell.llm.prompt.add
     *
     * @return 文本
     */
    public static String shellLlmPromptAdd() {
        return I18nResourceBundle.i18nString("shell.llm.prompt.add");
    }

    /**
     * 获取国际化文本：shell.llm.prompt.contentRequired
     *
     * @return 文本
     */
    public static String shellLlmPromptContentRequired() {
        return I18nResourceBundle.i18nString("shell.llm.prompt.contentRequired");
    }

    /**
     * 获取国际化文本：shell.llm.prompt.contentTooLong
     *
     * @return 文本
     */
    public static String shellLlmPromptContentTooLong() {
        return I18nResourceBundle.i18nString("shell.llm.prompt.contentTooLong");
    }

    /**
     * 获取国际化文本：shell.llm.prompt.deleteConfirm
     *
     * @return 文本
     */
    public static String shellLlmPromptDeleteConfirm() {
        return I18nResourceBundle.i18nString("shell.llm.prompt.deleteConfirm");
    }

    /**
     * 获取国际化文本：shell.llm.prompt.edit
     *
     * @return 文本
     */
    public static String shellLlmPromptEdit() {
        return I18nResourceBundle.i18nString("shell.llm.prompt.edit");
    }

    /**
     * 获取国际化文本：shell.llm.prompt.nameDuplicate
     *
     * @return 文本
     */
    public static String shellLlmPromptNameDuplicate() {
        return I18nResourceBundle.i18nString("shell.llm.prompt.nameDuplicate");
    }

    /**
     * 获取国际化文本：shell.llm.prompt.nameTooLong
     *
     * @return 文本
     */
    public static String shellLlmPromptNameTooLong() {
        return I18nResourceBundle.i18nString("shell.llm.prompt.nameTooLong");
    }

    /**
     * 获取国际化文本：shell.llm.prompts
     *
     * @return 文本
     */
    public static String shellLlmPrompts() {
        return I18nResourceBundle.i18nString("shell.llm.prompts");
    }

    /**
     * 获取国际化文本：shell.llm.requestInProgress
     *
     * @return 文本
     */
    public static String shellLlmRequestInProgress() {
        return I18nResourceBundle.i18nString("shell.llm.requestInProgress");
    }

    /**
     * 获取国际化文本：shell.llm.sessionConnectFilterTip
     *
     * @return 文本
     */
    public static String shellLlmSessionConnectFilterTip() {
        return I18nResourceBundle.i18nString("shell.llm.sessionConnectFilterTip");
    }

    /**
     * 获取国际化文本：shell.llm.sessionConnectUnselected
     *
     * @return 文本
     */
    public static String shellLlmSessionConnectUnselected() {
        return I18nResourceBundle.i18nString("shell.llm.sessionConnectUnselected");
    }

    /**
     * 获取国际化文本：shell.llm.skill.add
     *
     * @return 文本
     */
    public static String shellLlmSkillAdd() {
        return I18nResourceBundle.i18nString("shell.llm.skill.add");
    }

    /**
     * 获取国际化文本：shell.llm.skill.deleteConfirm
     *
     * @return 文本
     */
    public static String shellLlmSkillDeleteConfirm() {
        return I18nResourceBundle.i18nString("shell.llm.skill.deleteConfirm");
    }

    /**
     * 获取国际化文本：shell.llm.skill.edit
     *
     * @return 文本
     */
    public static String shellLlmSkillEdit() {
        return I18nResourceBundle.i18nString("shell.llm.skill.edit");
    }

    /**
     * 获取国际化文本：shell.llm.skill.export
     *
     * @return 文本
     */
    public static String shellLlmSkillExport() {
        return I18nResourceBundle.i18nString("shell.llm.skill.export");
    }

    /**
     * 获取国际化文本：shell.llm.skill.exportFailed
     *
     * @return 文本
     */
    public static String shellLlmSkillExportFailed() {
        return I18nResourceBundle.i18nString("shell.llm.skill.exportFailed");
    }

    /**
     * 获取国际化文本：shell.llm.skill.exportSuccess
     *
     * @return 文本
     */
    public static String shellLlmSkillExportSuccess() {
        return I18nResourceBundle.i18nString("shell.llm.skill.exportSuccess");
    }

    /**
     * 获取国际化文本：shell.llm.skill.fileFilter
     *
     * @return 文本
     */
    public static String shellLlmSkillFileFilter() {
        return I18nResourceBundle.i18nString("shell.llm.skill.fileFilter");
    }

    /**
     * 获取国际化文本：shell.llm.skill.fileRequired
     *
     * @return 文本
     */
    public static String shellLlmSkillFileRequired() {
        return I18nResourceBundle.i18nString("shell.llm.skill.fileRequired");
    }

    /**
     * 获取国际化文本：shell.llm.skill.fileTooLarge
     *
     * @return 文本
     */
    public static String shellLlmSkillFileTooLarge() {
        return I18nResourceBundle.i18nString("shell.llm.skill.fileTooLarge");
    }

    /**
     * 获取国际化文本：shell.llm.skill.fileTypeInvalid
     *
     * @return 文本
     */
    public static String shellLlmSkillFileTypeInvalid() {
        return I18nResourceBundle.i18nString("shell.llm.skill.fileTypeInvalid");
    }

    /**
     * 获取国际化文本：shell.llm.skill.nameDuplicate
     *
     * @return 文本
     */
    public static String shellLlmSkillNameDuplicate() {
        return I18nResourceBundle.i18nString("shell.llm.skill.nameDuplicate");
    }

    /**
     * 获取国际化文本：shell.llm.skill.nameRequired
     *
     * @return 文本
     */
    public static String shellLlmSkillNameRequired() {
        return I18nResourceBundle.i18nString("shell.llm.skill.nameRequired");
    }

    /**
     * 获取国际化文本：shell.llm.skill.scriptMode.none
     *
     * @return 文本
     */
    public static String shellLlmSkillScriptModeNone() {
        return I18nResourceBundle.i18nString("shell.llm.skill.scriptMode.none");
    }

    /**
     * 获取国际化文本：shell.llm.skill.scriptMode.noneTip
     *
     * @return 文本
     */
    public static String shellLlmSkillScriptModeNoneTip() {
        return I18nResourceBundle.i18nString("shell.llm.skill.scriptMode.noneTip");
    }

    /**
     * 获取国际化文本：shell.llm.skill.scriptMode.safe
     *
     * @return 文本
     */
    public static String shellLlmSkillScriptModeSafe() {
        return I18nResourceBundle.i18nString("shell.llm.skill.scriptMode.safe");
    }

    /**
     * 获取国际化文本：shell.llm.skill.scriptMode.unsafe
     *
     * @return 文本
     */
    public static String shellLlmSkillScriptModeUnsafe() {
        return I18nResourceBundle.i18nString("shell.llm.skill.scriptMode.unsafe");
    }

    /**
     * 获取国际化文本：shell.llm.skill.selectFile
     *
     * @return 文本
     */
    public static String shellLlmSkillSelectFile() {
        return I18nResourceBundle.i18nString("shell.llm.skill.selectFile");
    }

    /**
     * 获取国际化文本：shell.llm.skill.selectFolder
     *
     * @return 文本
     */
    public static String shellLlmSkillSelectFolder() {
        return I18nResourceBundle.i18nString("shell.llm.skill.selectFolder");
    }

    /**
     * 获取国际化文本：shell.llm.skills
     *
     * @return 文本
     */
    public static String shellLlmSkills() {
        return I18nResourceBundle.i18nString("shell.llm.skills");
    }

    /**
     * 获取国际化文本：shell.llm.thinkingProcess
     *
     * @return 文本
     */
    public static String shellLlmThinkingProcess() {
        return I18nResourceBundle.i18nString("shell.llm.thinkingProcess");
    }

    /**
     * 获取国际化文本：shell.llm.thinkingProcess.hide
     *
     * @return 文本
     */
    public static String shellLlmThinkingProcessHide() {
        return I18nResourceBundle.i18nString("shell.llm.thinkingProcess.hide");
    }

    /**
     * 获取国际化文本：shell.llm.thinkingProcess.show
     *
     * @return 文本
     */
    public static String shellLlmThinkingProcessShow() {
        return I18nResourceBundle.i18nString("shell.llm.thinkingProcess.show");
    }

    /**
     * 获取国际化文本：shell.llm.timeout
     *
     * @return 文本
     */
    public static String shellLlmTimeout() {
        return I18nResourceBundle.i18nString("shell.llm.timeout");
    }

    /**
     * 获取国际化文本：shell.llm.timeout.minutes
     *
     * @return 文本
     */
    public static String shellLlmTimeoutMinutes() {
        return I18nResourceBundle.i18nString("shell.llm.timeout.minutes");
    }

    /**
     * 获取国际化文本：shell.llm.timeout.unlimited
     *
     * @return 文本
     */
    public static String shellLlmTimeoutUnlimited() {
        return I18nResourceBundle.i18nString("shell.llm.timeout.unlimited");
    }

    /**
     * 获取国际化文本：shell.llm.toolAccessMode
     *
     * @return 文本
     */
    public static String shellLlmToolAccessMode() {
        return I18nResourceBundle.i18nString("shell.llm.toolAccessMode");
    }

    /**
     * 获取国际化文本：shell.llm.toolAccessMode.complete
     *
     * @return 文本
     */
    public static String shellLlmToolAccessModeComplete() {
        return I18nResourceBundle.i18nString("shell.llm.toolAccessMode.complete");
    }

    /**
     * 获取国际化文本：shell.llm.toolAccessMode.complete.desc
     *
     * @return 文本
     */
    public static String shellLlmToolAccessModeCompleteDesc() {
        return I18nResourceBundle.i18nString("shell.llm.toolAccessMode.complete.desc");
    }

    /**
     * 获取国际化文本：shell.llm.toolAccessMode.sessionLocal
     *
     * @return 文本
     */
    public static String shellLlmToolAccessModeSessionLocal() {
        return I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionLocal");
    }

    /**
     * 获取国际化文本：shell.llm.toolAccessMode.sessionLocal.desc
     *
     * @return 文本
     */
    public static String shellLlmToolAccessModeSessionLocalDesc() {
        return I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionLocal.desc");
    }

    /**
     * 获取国际化文本：shell.llm.toolAccessMode.sessionOnly
     *
     * @return 文本
     */
    public static String shellLlmToolAccessModeSessionOnly() {
        return I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionOnly");
    }

    /**
     * 获取国际化文本：shell.llm.toolAccessMode.sessionOnly.desc
     *
     * @return 文本
     */
    public static String shellLlmToolAccessModeSessionOnlyDesc() {
        return I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionOnly.desc");
    }

    /**
     * 获取国际化文本：shell.llm.unboundTab
     *
     * @return 文本
     */
    public static String shellLlmUnboundTab() {
        return I18nResourceBundle.i18nString("shell.llm.unboundTab");
    }

    /**
     * 获取国际化文本：shell.mongo.cloneCollection
     *
     * @return 文本
     */
    public static String shellMongoCloneCollection() {
        return I18nResourceBundle.i18nString("shell.mongo.cloneCollection");
    }

    /**
     * 获取国际化文本：shell.redis.title.hashFieldAdd
     *
     * @return 文本
     */
    public static String shellRedisTitleHashFieldAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.hashFieldAdd");
    }

    /**
     * 获取国际化文本：shell.redis.title.hyLogElementsAdd
     *
     * @return 文本
     */
    public static String shellRedisTitleHyLogElementsAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.hyLogElementsAdd");
    }

    /**
     * 获取国际化文本：shell.redis.title.key.add
     *
     * @return 文本
     */
    public static String shellRedisTitleKeyAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.key.add");
    }

    /**
     * 获取国际化文本：shell.redis.title.key.batchOperation
     *
     * @return 文本
     */
    public static String shellRedisTitleKeyBatchOperation() {
        return I18nResourceBundle.i18nString("shell.redis.title.key.batchOperation");
    }

    /**
     * 获取国际化文本：shell.redis.title.key.ttlUpdate
     *
     * @return 文本
     */
    public static String shellRedisTitleKeyTtlUpdate() {
        return I18nResourceBundle.i18nString("shell.redis.title.key.ttlUpdate");
    }

    /**
     * 获取国际化文本：shell.redis.title.listRowAdd
     *
     * @return 文本
     */
    public static String shellRedisTitleListRowAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.listRowAdd");
    }

    /**
     * 获取国际化文本：shell.redis.title.setMemberAdd
     *
     * @return 文本
     */
    public static String shellRedisTitleSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.setMemberAdd");
    }

    /**
     * 获取国际化文本：shell.redis.title.streamMessageAdd
     *
     * @return 文本
     */
    public static String shellRedisTitleStreamMessageAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.streamMessageAdd");
    }

    /**
     * 获取国际化文本：shell.redis.title.zSetCoordinateAdd
     *
     * @return 文本
     */
    public static String shellRedisTitleZSetCoordinateAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.zSetCoordinateAdd");
    }

    /**
     * 获取国际化文本：shell.redis.title.zSetMemberAdd
     *
     * @return 文本
     */
    public static String shellRedisTitleZSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.redis.title.zSetMemberAdd");
    }

    /**
     * 获取国际化文本：shell.sqlite.column.kind.generated
     *
     * @return 文本
     */
    public static String shellSqliteColumnKindGenerated() {
        return I18nResourceBundle.i18nString("shell.sqlite.column.kind.generated");
    }

    /**
     * 获取国际化文本：shell.sqlite.column.kind.normal
     *
     * @return 文本
     */
    public static String shellSqliteColumnKindNormal() {
        return I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
    }

    /**
     * 获取国际化文本：shell.sqlite.defaultCollation
     *
     * @return 文本
     */
    public static String shellSqliteDefaultCollation() {
        return I18nResourceBundle.i18nString("shell.sqlite.defaultCollation");
    }

    /**
     * 获取国际化文本：shell.sqlite.fileNotExist
     *
     * @return 文本
     */
    public static String shellSqliteFileNotExist() {
        return I18nResourceBundle.i18nString("shell.sqlite.fileNotExist");
    }

    /**
     * 获取国际化文本：shell.sqlite.function.kind.expression
     *
     * @return 文本
     */
    public static String shellSqliteFunctionKindExpression() {
        return I18nResourceBundle.i18nString("shell.sqlite.function.kind.expression");
    }

    /**
     * 获取国际化文本：shell.sqlite.function.kind.generatedColumn
     *
     * @return 文本
     */
    public static String shellSqliteFunctionKindGeneratedColumn() {
        return I18nResourceBundle.i18nString("shell.sqlite.function.kind.generatedColumn");
    }

    /**
     * 获取国际化文本：shell.sqlite.function.kind.tableView
     *
     * @return 文本
     */
    public static String shellSqliteFunctionKindTableView() {
        return I18nResourceBundle.i18nString("shell.sqlite.function.kind.tableView");
    }

    /**
     * 获取国际化文本：shell.sqlite.notNull
     *
     * @return 文本
     */
    public static String shellSqliteNotNull() {
        return I18nResourceBundle.i18nString("shell.sqlite.notNull");
    }

    /**
     * 获取国际化文本：shell.sqlite.openFileTitle
     *
     * @return 文本
     */
    public static String shellSqliteOpenFileTitle() {
        return I18nResourceBundle.i18nString("shell.sqlite.openFileTitle");
    }

    /**
     * 获取国际化文本：shell.sqlite.pathNotFile
     *
     * @return 文本
     */
    public static String shellSqlitePathNotFile() {
        return I18nResourceBundle.i18nString("shell.sqlite.pathNotFile");
    }

    /**
     * 获取国际化文本：shell.sqlite.selectFile
     *
     * @return 文本
     */
    public static String shellSqliteSelectFile() {
        return I18nResourceBundle.i18nString("shell.sqlite.selectFile");
    }

    /**
     * 获取国际化文本：shell.sqlite.unique
     *
     * @return 文本
     */
    public static String shellSqliteUnique() {
        return I18nResourceBundle.i18nString("shell.sqlite.unique");
    }

    /**
     * 获取国际化文本：shell.title.main
     *
     * @return 文本
     */
    public static String shellTitleMain() {
        return I18nResourceBundle.i18nString("shell.title.main");
    }

    /**
     * 获取国际化文本：shell.valkey.title.hashFieldAdd
     *
     * @return 文本
     */
    public static String shellValkeyTitleHashFieldAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.hashFieldAdd");
    }

    /**
     * 获取国际化文本：shell.valkey.title.hyLogElementsAdd
     *
     * @return 文本
     */
    public static String shellValkeyTitleHyLogElementsAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.hyLogElementsAdd");
    }

    /**
     * 获取国际化文本：shell.valkey.title.key.add
     *
     * @return 文本
     */
    public static String shellValkeyTitleKeyAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.key.add");
    }

    /**
     * 获取国际化文本：shell.valkey.title.key.batchOperation
     *
     * @return 文本
     */
    public static String shellValkeyTitleKeyBatchOperation() {
        return I18nResourceBundle.i18nString("shell.valkey.title.key.batchOperation");
    }

    /**
     * 获取国际化文本：shell.valkey.title.key.ttlUpdate
     *
     * @return 文本
     */
    public static String shellValkeyTitleKeyTtlUpdate() {
        return I18nResourceBundle.i18nString("shell.valkey.title.key.ttlUpdate");
    }

    /**
     * 获取国际化文本：shell.valkey.title.listRowAdd
     *
     * @return 文本
     */
    public static String shellValkeyTitleListRowAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.listRowAdd");
    }

    /**
     * 获取国际化文本：shell.valkey.title.setMemberAdd
     *
     * @return 文本
     */
    public static String shellValkeyTitleSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.setMemberAdd");
    }

    /**
     * 获取国际化文本：shell.valkey.title.streamMessageAdd
     *
     * @return 文本
     */
    public static String shellValkeyTitleStreamMessageAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.streamMessageAdd");
    }

    /**
     * 获取国际化文本：shell.valkey.title.zSetCoordinateAdd
     *
     * @return 文本
     */
    public static String shellValkeyTitleZSetCoordinateAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.zSetCoordinateAdd");
    }

    /**
     * 获取国际化文本：shell.valkey.title.zSetMemberAdd
     *
     * @return 文本
     */
    public static String shellValkeyTitleZSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.valkey.title.zSetMemberAdd");
    }

    /**
     * 获取国际化文本：shell.zk.aclTip1
     *
     * @return 文本
     */
    public static String shellZkAclTip1() {
        return I18nResourceBundle.i18nString("shell.zk.aclTip1");
    }

    /**
     * 获取国际化文本：shell.zk.aclTip2
     *
     * @return 文本
     */
    public static String shellZkAclTip2() {
        return I18nResourceBundle.i18nString("shell.zk.aclTip2");
    }

    /**
     * 获取国际化文本：shell.zk.aclTip3
     *
     * @return 文本
     */
    public static String shellZkAclTip3() {
        return I18nResourceBundle.i18nString("shell.zk.aclTip3");
    }

    /**
     * 获取协议驱动标题
     *
     * @return 结果字符串
     */
    public static String driverTypeRequired() {
        return text("shell.driver.typeRequired");
    }

    /**
     * 获取协议驱动导入的版本限制提示
     *
     * @param version 绑定版本
     * @return 结果字符串
     */
    public static String driverImportVersionOnly(Object version) {
        return text("shell.driver.importVersionOnly", version);
    }

    /**
     * 获取协议驱动导入的版本不一致提醒
     *
     * @param version  实际版本
     * @param expected 要求版本
     * @return 结果字符串
     */
    public static String driverImportVersionMismatch(Object version, Object expected) {
        return text("shell.driver.importVersionMismatch", version, expected);
    }

    /**
     * 获取协议驱动导入的版本识别失败提示
     *
     * @return 结果字符串
     */
    public static String driverImportVersionUnknown() {
        return text("shell.driver.importVersionUnknown");
    }

    /**
     * 获取driver协议标题
     *
     * @return 结果字符串
     */
    public static String driverProtocolTitle() {
        return text("shell.driver.protocol.title");
    }

    /**
     * 获取协议驱动名称列名
     *
     * @return 结果字符串
     */
    public static String driverProtocolName() {
        return text("shell.driver.protocol.name");
    }

    /**
     * 获取协议驱动协议列名
     *
     * @return 结果字符串
     */
    public static String driverProtocolProtocols() {
        return text("shell.driver.protocol.protocols");
    }

    /**
     * 获取协议驱动绑定版本列名
     *
     * @return 结果字符串
     */
    public static String driverProtocolExpected() {
        return text("shell.driver.protocol.expected");
    }

    /**
     * 获取协议驱动实际版本列名
     *
     * @return 结果字符串
     */
    public static String driverProtocolInstalled() {
        return text("shell.driver.protocol.installed");
    }

    /**
     * 获取协议驱动状态列名
     *
     * @return 结果字符串
     */
    public static String driverProtocolStatus() {
        return text("shell.driver.protocol.status");
    }

    /**
     * 获取协议驱动说明列名
     *
     * @return 结果字符串
     */
    public static String driverProtocolNotes() {
        return text("shell.driver.protocol.notes");
    }

    /**
     * 获取协议驱动状态文案：一致
     *
     * @return 结果字符串
     */
    public static String driverProtocolStatusMatch() {
        return text("shell.driver.protocol.status.match");
    }

    /**
     * 获取协议驱动状态文案：需要升级
     *
     * @return 结果字符串
     */
    public static String driverProtocolStatusOutdated() {
        return text("shell.driver.protocol.status.outdated");
    }

    /**
     * 获取协议驱动状态文案：版本偏高
     *
     * @return 结果字符串
     */
    public static String driverProtocolStatusNewer() {
        return text("shell.driver.protocol.status.newer");
    }

    /**
     * 获取协议驱动状态文案：未安装
     *
     * @return 结果字符串
     */
    public static String driverProtocolStatusMissing() {
        return text("shell.driver.protocol.status.missing");
    }

    /**
     * 获取协议驱动状态文案：版本未知
     *
     * @return 结果字符串
     */
    public static String driverProtocolStatusUnknown() {
        return text("shell.driver.protocol.status.unknown");
    }

    /**
     * 获取协议驱动状态文案：不校验
     *
     * @return 结果字符串
     */
    public static String driverProtocolStatusUnchecked() {
        return text("shell.driver.protocol.status.unchecked");
    }

    /**
     * 获取协议驱动版本不一致提示
     *
     * @param name      协议驱动名称
     * @param expected  绑定版本
     * @param installed 实际版本
     * @return 结果字符串
     */
    public static String driverProtocolMismatch(Object name, Object expected, Object installed) {
        return text("shell.driver.protocol.mismatch", name, expected, installed);
    }

    /**
     * 获取协议驱动启动汇总提示
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String driverProtocolStartupTip(Object count) {
        return text("shell.driver.protocol.startupTip", count);
    }

    /**
     * 获取协议驱动操作文案：更新
     *
     * @return 结果字符串
     */
    public static String driverProtocolUpdate() {
        return text("shell.driver.protocol.update");
    }

    /**
     * 获取协议驱动操作文案：重新安装
     *
     * @return 结果字符串
     */
    public static String driverProtocolReinstall() {
        return text("shell.driver.protocol.reinstall");
    }

    /**
     * 获取协议驱动安装中提示
     *
     * @param name 协议驱动名称
     * @return 结果字符串
     */
    public static String driverProtocolInstalling(Object name) {
        return text("shell.driver.protocol.installing", name);
    }

    //    /**
    //     * 获取协议驱动未安装提示
    //     *
    //     * <p>已由「直接打开安装页」取代（对齐 JDBC 缺失驱动的处理，不再弹提示），
    //     * 待清理。</p>
    //     *
    //     * @param name     协议驱动名称
    //     * @param expected 绑定版本
    //     * @return 结果字符串
    //     */
    //    public static String driverProtocolMissing(Object name, Object expected) {
    //        return text("shell.driver.protocol.missing", name, expected);
    //    }

    //    /**
    //     * 获取协议驱动安装完成提示
    //     *
    //     * @param name    协议驱动名称
    //     * @param version 绑定版本
    //     * @return 结果字符串
    //     */
    //    public static String driverProtocolInstallDone(Object name, Object version) {
    //        return text("shell.driver.protocol.installDone", name, version);
    //    }
    // 已由 driverInstallSuccess() 取代（协议驱动与 JDBC 用同一条安装成功提示，不再带版本号），待清理

    /*
     * 表设计页无效项提示：只报「有无效项」用户不知道该改哪一行，必须带上具体对象名称
     */

    /**
     * 获取无效列提示
     *
     * @param name 列名称，名称缺失时由调用方传入行号提示
     * @return 结果字符串
     */
    public static String invalidColumn(String name) {
        return text("shell.db.invalidColumn", name);
    }

    /**
     * 获取无效索引提示
     *
     * @param name 索引名称，名称缺失时由调用方传入行号提示
     * @return 结果字符串
     */
    public static String invalidIndex(String name) {
        return text("shell.db.invalidIndex", name);
    }

    /**
     * 获取无效外键提示
     *
     * @param name 外键名称，名称缺失时由调用方传入行号提示
     * @return 结果字符串
     */
    public static String invalidForeignKey(String name) {
        return text("shell.db.invalidForeignKey", name);
    }

    /**
     * 获取无效触发器提示
     *
     * @param name 触发器名称，名称缺失时由调用方传入行号提示
     * @return 结果字符串
     */
    public static String invalidTrigger(String name) {
        return text("shell.db.invalidTrigger", name);
    }

    /**
     * 获取无效检查约束提示
     *
     * @param name 检查约束名称，名称缺失时由调用方传入行号提示
     * @return 结果字符串
     */
    public static String invalidCheck(String name) {
        return text("shell.db.invalidCheck", name);
    }

    /**
     * 获取未命名对象的行号提示
     *
     * @param row 行号，从 1 开始
     * @return 结果字符串
     */
    public static String unnamedRow(int row) {
        return text("shell.db.unnamedRow", row);
    }

    /**
     * 执行 llmContextCompacted 操作。
     *
     * @return 处理结果。
     */
    public static String llmContextCompacted( ) {
        return text("shell.llm.context.compacted");
    }

    /**
     * 执行 llmContextCompacting 操作。
     *
     * @return 处理结果。
     */
    public static String llmContextCompacting( ) {
        return text("shell.llm.context.compacting");
    }

    /**
     * 获取图标颜色
     *
     * @return 结果字符串
     */
    public static String iconColor() {
        return text("shell.iconColor");
    }

    /**
     * 获取单色图标
     *
     * @return 结果字符串
     */
    public static String iconColorMonochrome() {
        return text("shell.iconColor.monochrome");
    }

    /**
     * 获取多彩图标
     *
     * @return 结果字符串
     */
    public static String iconColorColorful() {
        return text("shell.iconColor.colorful");
    }

    /**
     * 获取国际化文本：shell.access.openFileTitle
     *
     * @return 文本
     */
    public static String shellAccessOpenFileTitle() {
        return I18nResourceBundle.i18nString("shell.access.openFileTitle");
    }

    /**
     * 获取国际化文本：shell.access.selectFile
     *
     * @return 文本
     */
    public static String shellAccessSelectFile() {
        return I18nResourceBundle.i18nString("shell.access.selectFile");
    }

    /**
     * 获取国际化文本：shell.access.fileNotExist
     *
     * @return 文本
     */
    public static String shellAccessFileNotExist() {
        return I18nResourceBundle.i18nString("shell.access.fileNotExist");
    }

    /**
     * 获取国际化文本：shell.access.pathNotFile
     *
     * @return 文本
     */
    public static String shellAccessPathNotFile() {
        return I18nResourceBundle.i18nString("shell.access.pathNotFile");
    }

    /**
     * 获取国际化文本：shell.access.invalidExtension
     *
     * @return 文本
     */
    public static String shellAccessInvalidExtension() {
        return I18nResourceBundle.i18nString("shell.access.invalidExtension");
    }

    /**
     * 获取国际化文本：shell.background.carousel
     *
     * @return 文本
     */
    public static String backgroundCarousel() {
        return I18nResourceBundle.i18nString("shell.background.carousel");
    }

    /**
     * 获取国际化文本：shell.background.carouselInterval
     *
     * @return 文本
     */
    public static String backgroundCarouselInterval() {
        return I18nResourceBundle.i18nString("shell.background.carouselInterval");
    }

    /**
     * 获取国际化文本：shell.background.carouselIntervalTip
     *
     * @return 文本
     */
    public static String backgroundCarouselIntervalTip() {
        return I18nResourceBundle.i18nString("shell.background.carouselIntervalTip");
    }

    /**
     * 获取国际化文本：shell.background.folderEmpty
     *
     * @return 文本
     */
    public static String backgroundFolderEmpty() {
        return I18nResourceBundle.i18nString("shell.background.folderEmpty");
    }

    /**
     * 获取国际化文本：shell.background.imageInvalid
     *
     * @return 文本
     */
    public static String backgroundImageInvalid() {
        return I18nResourceBundle.i18nString("shell.background.imageInvalid");
    }

    /**
     * 获取国际化文本：shell.background.imageFilter
     *
     * @return 文本
     */
    public static String backgroundImageFilter() {
        return I18nResourceBundle.i18nString("shell.background.imageFilter");
    }

    /**
     * 获取国际化文本：shell.background.imageTip
     *
     * @return 文本
     */
    public static String backgroundImageTip() {
        return I18nResourceBundle.i18nString("shell.background.imageTip");
    }

    /**
     * 获取国际化文本：shell.background.fillMode
     *
     * @return 文本
     */
    public static String backgroundFillMode() {
        return I18nResourceBundle.i18nString("shell.background.fillMode");
    }

    /**
     * 获取国际化文本：shell.background.fillMode.stretch
     *
     * @return 文本
     */
    public static String backgroundFillStretch() {
        return I18nResourceBundle.i18nString("shell.background.fillMode.stretch");
    }

    /**
     * 获取国际化文本：shell.background.fillMode.fit
     *
     * @return 文本
     */
    public static String backgroundFillFit() {
        return I18nResourceBundle.i18nString("shell.background.fillMode.fit");
    }

    /**
     * 获取国际化文本：shell.background.fillMode.center
     *
     * @return 文本
     */
    public static String backgroundFillCenter() {
        return I18nResourceBundle.i18nString("shell.background.fillMode.center");
    }

    /**
     * 获取国际化文本：shell.background.fillMode.tile
     *
     * @return 文本
     */
    public static String backgroundFillTile() {
        return I18nResourceBundle.i18nString("shell.background.fillMode.tile");
    }

    /**
     * 获取国际化文本：shell.parallel.tip.enabled
     *
     * @return 文本
     */
    public static String parallelTipEnabled() {
        return I18nResourceBundle.i18nString("shell.parallel.tip.enabled");
    }

    /**
     * 获取国际化文本：shell.parallel.tip.disabled
     *
     * @return 文本
     */
    public static String parallelTipDisabled() {
        return I18nResourceBundle.i18nString("shell.parallel.tip.disabled");
    }

    /**
     * 获取添加登录脚本标题
     *
     * @return 文本
     */
    public static String addLoginScript() {
        return text("shell.loginScript.add");
    }

    /**
     * 获取修改登录脚本标题
     *
     * @return 文本
     */
    public static String updateLoginScript() {
        return text("shell.loginScript.update");
    }

    /**
     * 获取删除登录脚本确认文本
     *
     * @return 文本
     */
    public static String confirmDeleteLoginScript() {
        return text("shell.loginScript.deleteConfirm");
    }

    /**
     * 获取正则表达式无效提示
     *
     * @return 文本
     */
    public static String loginScriptInvalidRegex() {
        return text("shell.loginScript.invalidRegex");
    }

    /**
     * 获取WSL名称
     *
     * @return 文本
     */
    public static String wslName() {
        return text("shell.wsl.name");
    }

    /**
     * 获取WSL发行版检测数量提示
     *
     * @param count 数量
     * @return 文本
     */
    public static String wslDetected(Object count) {
        return text("shell.wsl.detected", count);
    }

    /**
     * 获取WSL发行版检测失败提示
     *
     * @param error 错误信息
     * @return 文本
     */
    public static String wslDetectFailed(Object error) {
        return text("shell.wsl.detectFailed", error);
    }

    /**
     * 获取询问用户卡片标题
     *
     * @return 文本
     */
    public static String askUserTitle() {
        return text("shell.llm.ask.title");
    }

    /**
     * 获取询问用户卡片副标题
     *
     * @return 文本
     */
    public static String askUserSubtitle() {
        return text("shell.llm.ask.subtitle");
    }

    /**
     * 获取询问用户已完成步骤提示
     *
     * @param count 步骤数
     * @return 文本
     */
    public static String askUserCompletedSteps(Object count) {
        return text("shell.llm.ask.completedSteps", count);
    }

    /**
     * 获取询问用户待完成步骤提示
     *
     * @param count 步骤数
     * @return 文本
     */
    public static String askUserProgressSteps(Object count) {
        return text("shell.llm.ask.progressSteps", count);
    }

    /**
     * 获取询问用户单题徽章
     *
     * @return 文本
     */
    public static String askUserSingleQuestion() {
        return text("shell.llm.ask.singleQuestion");
    }

    /**
     * 获取询问用户步骤进度
     *
     * @param index 当前步骤
     * @param count 总步骤数
     * @return 文本
     */
    public static String askUserStepProgress(Object index, Object count) {
        return text("shell.llm.ask.stepProgress", index, count);
    }

    /**
     * 获取询问用户自定义输入提示
     *
     * @return 文本
     */
    public static String askUserInputPrompt() {
        return text("shell.llm.ask.inputPrompt");
    }

    /**
     * 获取询问用户未作答提示
     *
     * @return 文本
     */
    public static String askUserHint() {
        return text("shell.llm.ask.hint");
    }

    /**
     * 获取询问用户完成状态
     *
     * @return 文本
     */
    public static String askUserDone() {
        return text("shell.llm.ask.done");
    }

    /**
     * 获取询问用户未作答文本
     *
     * @return 文本
     */
    public static String askUserUnanswered() {
        return text("shell.llm.ask.unanswered");
    }

    /**
     * 获取询问用户问题标签
     *
     * @return 文本
     */
    public static String askUserQuestionLabel() {
        return text("shell.llm.ask.questionLabel");
    }

    /**
     * 获取询问用户回答标签
     *
     * @return 文本
     */
    public static String askUserAnswerLabel() {
        return text("shell.llm.ask.answerLabel");
    }

    /**
     * 获取询问用户未回答文本
     *
     * @return 文本
     */
    public static String askUserTimeout() {
        return text("shell.llm.ask.timeout");
    }

    /**
     * 执行 shellDuckdbSelectFile 操作。
     *
     * @return 处理结果。
     */
    public static String shellDuckdbSelectFile() {
        return text("shell.duckdb.selectFile");
    }

    /**
     * 执行 shellDuckdbOpenFileTitle 操作。
     *
     * @return 处理结果。
     */
    public static String shellDuckdbOpenFileTitle() {
        return text("shell.duckdb.openFileTitle");
    }

    /**
     * 执行 shellDuckdbFileNotExist 操作。
     *
     * @return 处理结果。
     */
    public static String shellDuckdbFileNotExist() {
        return text("shell.duckdb.fileNotExist");
    }

    /**
     * 执行 shellDuckdbPathNotFile 操作。
     *
     * @return 处理结果。
     */
    public static String shellDuckdbPathNotFile() {
        return text("shell.duckdb.pathNotFile");
    }

    /**
     * 执行 shellDuckdbInvalidExtension 操作。
     *
     * @return 处理结果。
     */
    public static String shellDuckdbInvalidExtension() {
        return text("shell.duckdb.invalidExtension");
    }

    /**
     * 获取etcd标题
     *
     * @return 结果字符串
     */
    public static String etcdTitle() {
        return text("shell.etcd.title");
    }

    /**
     * 获取etcd键空间
     *
     * @return 结果字符串
     */
    public static String etcdKeys() {
        return text("shell.etcd.keys");
    }

    /**
     * 获取etcd服务端
     *
     * @return 结果字符串
     */
    public static String etcdServer() {
        return text("shell.etcd.server");
    }

    /**
     * 获取etcd新增键标题
     *
     * @return 结果字符串
     */
    public static String etcdNewKeyTitle() {
        return text("shell.etcd.newKeyTitle");
    }

    /**
     * 获取etcd键名为空提示
     *
     * @return 结果字符串
     */
    public static String etcdKeyEmpty() {
        return text("shell.etcd.keyEmpty");
    }

    /**
     * 获取etcd键路径非法提示
     *
     * @return 结果字符串
     */
    public static String etcdKeyPathInvalid() {
        return text("shell.etcd.keyPathInvalid");
    }

    /**
     * 获取etcd键已存在提示
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String etcdKeyExists(Object key) {
        return text("shell.etcd.keyExists", key);
    }

    /**
     * 获取etcd删除键确认
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String etcdDeleteKeyConfirm(Object key) {
        return text("shell.etcd.deleteKeyConfirm", key);
    }

    /**
     * 获取etcd删除前缀确认
     *
     * @param prefix 前缀
     * @return 结果字符串
     */
    public static String etcdDeletePrefixConfirm(Object prefix) {
        return text("shell.etcd.deletePrefixConfirm", prefix);
    }

    /**
     * 获取etcd删除键数量
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String etcdDeletedKeys(Object count) {
        return text("shell.etcd.deletedKeys", count);
    }

    /**
     * 获取etcd键不存在提示
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String etcdKeyNotFound(Object key) {
        return text("shell.etcd.keyNotFound", key);
    }

    /**
     * 获取etcd TTL非法提示
     *
     * @return 结果字符串
     */
    public static String etcdTtlInvalid() {
        return text("shell.etcd.ttlInvalid");
    }

    /**
     * 获取etcd修改键TTL标题
     *
     * @return 文本
     */
    public static String etcdKeyTtlUpdateTitle() {
        return text("shell.etcd.title.key.ttlUpdate");
    }

    /**
     * 获取etcd键TTL展示文本
     *
     * @param ttl TTL
     * @return 文本
     */
    public static String etcdKeyTtlDisplay(Object ttl) {
        return text("shell.etcd.key.ttlDisplay", ttl);
    }

    /**
     * 获取etcd TTL设置为0确认提示
     *
     * @return 文本
     */
    public static String etcdTtlExpireConfirm() {
        return text("shell.etcd.ttl.tip1");
    }

    /**
     * 获取etcd加载耗时
     *
     * @param time 耗时
     * @return 结果字符串
     */
    public static String etcdLoadTime(Object time) {
        return text("shell.etcd.loadTime", time);
    }

    /**
     * 获取etcd数据大小
     *
     * @param size 大小
     * @return 结果字符串
     */
    public static String etcdDataSize(Object size) {
        return text("shell.etcd.dataSize", size);
    }

    /**
     * 获取etcd元数据文本
     *
     * @param label 标签
     * @param value 值
     * @return 结果字符串
     */
    public static String etcdMeta(Object label, Object value) {
        return text("shell.etcd.meta", label, value == null ? "—" : value);
    }

    /**
     * 获取etcd创建版本
     *
     * @return 结果字符串
     */
    public static String etcdCreateRevision() {
        return text("shell.etcd.key.createRevision");
    }

    /**
     * 获取etcd修改版本
     *
     * @return 结果字符串
     */
    public static String etcdModRevision() {
        return text("shell.etcd.key.modRevision");
    }

    /**
     * 获取etcd键版本号
     *
     * @return 结果字符串
     */
    public static String etcdKeyVersion() {
        return text("shell.etcd.key.version");
    }

    /**
     * 获取etcd键租约
     *
     * @return 结果字符串
     */
    public static String etcdKeyLease() {
        return text("shell.etcd.key.lease");
    }

    /**
     * 获取etcd服务端版本
     *
     * @return 结果字符串
     */
    public static String etcdServerVersion() {
        return text("shell.etcd.server.version");
    }

    /**
     * 获取etcd集群版本
     *
     * @return 结果字符串
     */
    public static String etcdClusterVersion() {
        return text("shell.etcd.server.clusterVersion");
    }

    /**
     * 获取etcd集群id
     *
     * @return 结果字符串
     */
    public static String etcdClusterId() {
        return text("shell.etcd.server.clusterId");
    }

    /**
     * 获取etcd成员id
     *
     * @return 结果字符串
     */
    public static String etcdMemberId() {
        return text("shell.etcd.server.memberId");
    }

    /**
     * 获取etcd当前版本
     *
     * @return 结果字符串
     */
    public static String etcdRevision() {
        return text("shell.etcd.server.revision");
    }

    /**
     * 获取etcd Raft任期
     *
     * @return 结果字符串
     */
    public static String etcdRaftTerm() {
        return text("shell.etcd.server.raftTerm");
    }

    /**
     * 获取etcd Raft索引
     *
     * @return 结果字符串
     */
    public static String etcdRaftIndex() {
        return text("shell.etcd.server.raftIndex");
    }

    /**
     * 获取etcd已应用Raft索引
     *
     * @return 结果字符串
     */
    public static String etcdRaftAppliedIndex() {
        return text("shell.etcd.server.raftAppliedIndex");
    }

    /**
     * 获取etcd领导者
     *
     * @return 结果字符串
     */
    public static String etcdLeader() {
        return text("shell.etcd.server.leader");
    }

    /**
     * 获取etcd集群成员
     *
     * @return 结果字符串
     */
    public static String etcdMembers() {
        return text("shell.etcd.server.members");
    }

    /**
     * 获取etcd学习者
     *
     * @return 结果字符串
     */
    public static String etcdLearner() {
        return text("shell.etcd.server.learner");
    }

    /**
     * 获取etcd数据库大小
     *
     * @return 结果字符串
     */
    public static String etcdDbSize() {
        return text("shell.etcd.server.dbSize");
    }

    /**
     * 获取etcd数据库已用大小
     *
     * @return 结果字符串
     */
    public static String etcdDbSizeInUse() {
        return text("shell.etcd.server.dbSizeInUse");
    }

    /**
     * 获取etcd认证状态
     *
     * @return 结果字符串
     */
    public static String etcdAuthStatus() {
        return text("shell.etcd.server.authStatus");
    }

    /**
     * 获取etcd告警数量
     *
     * @return 结果字符串
     */
    public static String etcdAlarms() {
        return text("shell.etcd.server.alarms");
    }

    /**
     * 获取etcd已启用
     *
     * @return 结果字符串
     */
    public static String etcdEnabled() {
        return text("shell.etcd.server.enabled");
    }

    /**
     * 获取etcd未启用
     *
     * @return 结果字符串
     */
    public static String etcdDisabled() {
        return text("shell.etcd.server.disabled");
    }

    /**
     * 获取etcd是
     *
     * @return 结果字符串
     */
    public static String etcdYes() {
        return text("shell.etcd.yes");
    }

    /**
     * 获取etcd否
     *
     * @return 结果字符串
     */
    public static String etcdNo() {
        return text("shell.etcd.no");
    }
    /**
     * 获取etcd实时监控标签
     *
     * @return 结果字符串
     */
    public static String etcdServerTabMonitor() {
        return text("shell.etcd.server.tab.monitor");
    }

    /**
     * 获取etcd端点信息标签
     *
     * @return 结果字符串
     */
    public static String etcdServerTabInfo() {
        return text("shell.etcd.server.tab.info");
    }

    /**
     * 获取etcd集群成员标签
     *
     * @return 结果字符串
     */
    public static String etcdServerTabCluster() {
        return text("shell.etcd.server.tab.cluster");
    }

    /**
     * 获取etcd告警标签
     *
     * @return 结果字符串
     */
    public static String etcdServerTabAlarms() {
        return text("shell.etcd.server.tab.alarms");
    }

    /**
     * 获取etcd集群健康
     *
     * @return 结果字符串
     */
    public static String etcdClusterHealth() {
        return text("shell.etcd.server.health");
    }

    /**
     * 获取etcd正常
     *
     * @return 结果字符串
     */
    public static String etcdHealthy() {
        return text("shell.etcd.server.healthy");
    }

    /**
     * 获取etcd告警
     *
     * @return 结果字符串
     */
    public static String etcdWarning() {
        return text("shell.etcd.server.warning");
    }

    /**
     * 获取etcd异常
     *
     * @return 结果字符串
     */
    public static String etcdUnhealthy() {
        return text("shell.etcd.server.unhealthy");
    }

    /**
     * 获取etcd数据库使用
     *
     * @return 结果字符串
     */
    public static String etcdDbUsage() {
        return text("shell.etcd.server.dbUsage");
    }

    /**
     * 获取etcd总量文本
     *
     * @param total 参数
     * @return 结果字符串
     */
    public static String etcdDbTotal(Object total) {
        return text("shell.etcd.server.dbTotal", total);
    }

    /**
     * 获取etcd键数量文本
     *
     * @param total 参数
     * @return 结果字符串
     */
    public static String etcdKeysTotal(Object total) {
        return text("shell.etcd.server.keysTotal", total);
    }

    /**
     * 获取etcdRaft同步
     *
     * @return 结果字符串
     */
    public static String etcdRaftSync() {
        return text("shell.etcd.server.raftSync");
    }

    /**
     * 获取etcd已同步
     *
     * @return 结果字符串
     */
    public static String etcdRaftSynced() {
        return text("shell.etcd.server.raftSynced");
    }

    /**
     * 获取etcdRaft落后文本
     *
     * @param lag 参数
     * @return 结果字符串
     */
    public static String etcdRaftLag(Object lag) {
        return text("shell.etcd.server.raftLag", lag);
    }

    /**
     * 获取etcdRaft元数据文本
     *
     * @param term 参数
     * @param index 参数
     * @return 结果字符串
     */
    public static String etcdRaftMeta(Object term, Object index) {
        return text("shell.etcd.server.raftMeta", term, index);
    }

    /**
     * 获取etcd健康信息文本
     *
     * @param leader 参数
     * @param members 参数
     * @return 结果字符串
     */
    public static String etcdHealthMeta(Object leader, Object members) {
        return text("shell.etcd.server.healthMeta", leader, members);
    }

    /**
     * 获取etcd成员数量文本
     *
     * @param count 参数
     * @return 结果字符串
     */
    public static String etcdMemberCount(Object count) {
        return text("shell.etcd.server.memberCount", count);
    }

    /**
     * 获取etcd写入吞吐
     *
     * @return 结果字符串
     */
    public static String etcdWriteRate() {
        return text("shell.etcd.server.writeRate");
    }

    /**
     * 获取etcd每秒速率文本
     *
     * @param rate 参数
     * @return 结果字符串
     */
    public static String etcdPerSecond(Object rate) {
        return text("shell.etcd.server.perSecond", rate);
    }

    /**
     * 获取etcd失败文本
     *
     * @param failed 参数
     * @return 结果字符串
     */
    public static String etcdFailedTotal(Object failed) {
        return text("shell.etcd.server.failedTotal", failed);
    }

    /**
     * 获取etcdWAL落盘P99
     *
     * @return 结果字符串
     */
    public static String etcdWalFsync() {
        return text("shell.etcd.server.walFsync");
    }

    /**
     * 获取etcd提交P99文本
     *
     * @param value 参数
     * @return 结果字符串
     */
    public static String etcdBackendCommit(Object value) {
        return text("shell.etcd.server.backendCommit", value);
    }

    /**
     * 获取etcd进程内存
     *
     * @return 结果字符串
     */
    public static String etcdMemory() {
        return text("shell.etcd.server.memory");
    }

    /**
     * 获取etcdCPU文本
     *
     * @param value 参数
     * @return 结果字符串
     */
    public static String etcdCpu(Object value) {
        return text("shell.etcd.server.cpu", value);
    }

    /**
     * 获取etcdCPU标签
     *
     * @return 结果字符串
     */
    public static String etcdCpuLabel() {
        return text("shell.etcd.server.cpuLabel");
    }

    /**
     * 获取etcd指标不可用
     *
     * @return 结果字符串
     */
    public static String etcdMetricsUnavailable() {
        return text("shell.etcd.server.metricsUnavailable");
    }

    /**
     * 获取etcd端点地址
     *
     * @return 结果字符串
     */
    public static String etcdEndpoint() {
        return text("shell.etcd.server.endpoint");
    }

    /**
     * 获取etcd接口延迟
     *
     * @return 结果字符串
     */
    public static String etcdStatusLatency() {
        return text("shell.etcd.server.statusLatency");
    }

    /**
     * 获取etcdRaft延迟标签
     *
     * @return 结果字符串
     */
    public static String etcdRaftLagLabel() {
        return text("shell.etcd.server.raftLagLabel");
    }

    /**
     * 获取etcdRaft延迟数量文本
     *
     * @param lag 参数
     * @return 结果字符串
     */
    public static String etcdRaftLagCount(Object lag) {
        return text("shell.etcd.server.raftLagCount", lag);
    }

    /**
     * 获取etcd无告警提示
     *
     * @return 结果字符串
     */
    public static String etcdAlarmsEmpty() {
        return text("shell.etcd.server.alarmsEmpty");
    }

    /**
     * 获取etcd集群汇总文本
     *
     * @param members 参数
     * @param learners 参数
     * @return 结果字符串
     */
    public static String etcdClusterSummary(Object members, Object learners) {
        return text("shell.etcd.server.clusterSummary", members, learners);
    }

    /**
     * 获取etcd最后更新时间文本
     *
     * @param time 参数
     * @param cost 参数
     * @return 结果字符串
     */
    public static String etcdLastUpdated(Object time, Object cost) {
        return text("shell.etcd.server.lastUpdated", time, cost);
    }

    /**
     * 获取etcd告警类型
     *
     * @return 结果字符串
     */
    public static String etcdAlarmType() {
        return text("shell.etcd.server.alarm.type");
    }

    /**
     * 获取etcd基本信息分组
     *
     * @return 结果字符串
     */
    public static String etcdInfoBasic() {
        return text("shell.etcd.server.info.basic");
    }

    /**
     * 获取etcd存储与版本分组
     *
     * @return 结果字符串
     */
    public static String etcdInfoStorage() {
        return text("shell.etcd.server.info.storage");
    }

    /**
     * 获取etcdRaft与集群分组
     *
     * @return 结果字符串
     */
    public static String etcdInfoRaft() {
        return text("shell.etcd.server.info.raft");
    }

    /**
     * 获取etcd运行时指标分组
     *
     * @return 结果字符串
     */
    public static String etcdInfoRuntime() {
        return text("shell.etcd.server.info.runtime");
    }

    /**
     * 获取etcd已用占比
     *
     * @return 结果字符串
     */
    public static String etcdDbRatio() {
        return text("shell.etcd.server.dbRatio");
    }

    /**
     * 获取etcd总大小图表名
     *
     * @return 结果字符串
     */
    public static String etcdChartDbTotal() {
        return text("shell.etcd.server.chart.dbTotal");
    }

    /**
     * 获取etcd已用图表名
     *
     * @return 结果字符串
     */
    public static String etcdChartDbUsed() {
        return text("shell.etcd.server.chart.dbUsed");
    }

    /**
     * 获取etcdRevision图表名
     *
     * @return 结果字符串
     */
    public static String etcdChartRevision() {
        return text("shell.etcd.server.chart.revision");
    }

    /**
     * 获取etcdRaft索引图表名
     *
     * @return 结果字符串
     */
    public static String etcdChartRaftIndex() {
        return text("shell.etcd.server.chart.raftIndex");
    }

    /**
     * 获取etcd已应用索引图表名
     *
     * @return 结果字符串
     */
    public static String etcdChartRaftApplied() {
        return text("shell.etcd.server.chart.raftApplied");
    }

    /**
     * 获取etcd已应用每秒图表名
     *
     * @return 结果字符串
     */
    public static String etcdChartWriteApplied() {
        return text("shell.etcd.server.chart.writeApplied");
    }

    /**
     * 获取etcd失败每秒图表名
     *
     * @return 结果字符串
     */
    public static String etcdChartWriteFailed() {
        return text("shell.etcd.server.chart.writeFailed");
    }
    /**
     * 获取etcd键数量标签
     *
     * @return 结果字符串
     */
    public static String etcdKeyCount() {
        return text("shell.etcd.server.keyCount");
    }

    /**
     * 获取etcd磁盘提交延迟标签
     *
     * @return 结果字符串
     */
    public static String etcdBackendCommitLabel() {
        return text("shell.etcd.server.backendCommitLabel");
    }

    /**
     * 获取etcd查询键列表标签
     *
     * @return 结果字符串
     */
    public static String etcdQueryTabKeys() {
        return text("shell.etcd.query.tab.keys");
    }

    /**
     * 获取etcd查询租约标签
     *
     * @return 结果字符串
     */
    public static String etcdQueryTabLease() {
        return text("shell.etcd.query.tab.lease");
    }

    /**
     * 获取etcd查询值大小标签
     *
     * @return 结果字符串
     */
    public static String etcdQueryValueSize() {
        return text("shell.etcd.query.valueSize");
    }

    /**
     * 获取etcd查询剩余TTL标签
     *
     * @return 结果字符串
     */
    public static String etcdQueryRemainingTtl() {
        return text("shell.etcd.query.remainingTtl");
    }

    /**
     * 获取etcd查询授予TTL标签
     *
     * @return 结果字符串
     */
    public static String etcdQueryGrantedTtl() {
        return text("shell.etcd.query.grantedTtl");
    }

    /**
     * 获取etcd查询关联键标签
     *
     * @return 结果字符串
     */
    public static String etcdQueryLeaseKeys() {
        return text("shell.etcd.query.lease.keys");
    }

    /**
     * 获取etcd查询结果页标题
     *
     * @param title  标题
     * @param target 目标
     * @return 结果字符串
     */
    public static String etcdQueryTabTitle(Object title, Object target) {
        if (target == null || target.toString().isEmpty()) {
            return String.valueOf(title);
        }
        return text("shell.etcd.query.tabTitle", title, target);
    }

    /**
     * 获取etcd用户管理树节点名称
     *
     * @return 结果字符串
     */
    public static String etcdAuthNode() {
        return text("shell.etcd.auth.node");
    }

    /**
     * 获取etcd用户管理页标题
     *
     * @return 结果字符串
     */
    public static String etcdAuthTitle() {
        return text("shell.etcd.auth.title");
    }

    /**
     * 获取etcd打开用户管理菜单文案
     *
     * @return 结果字符串
     */
    public static String etcdOpenAuth() {
        return text("shell.etcd.auth.open");
    }

    /**
     * 获取etcd认证状态文案
     *
     * @param status 状态文本
     * @return 结果字符串
     */
    public static String etcdAuthStatus(Object status) {
        return text("shell.etcd.auth.status", status);
    }

    /**
     * 获取etcd认证已开启文案
     *
     * @return 结果字符串
     */
    public static String etcdAuthStatusEnabled() {
        return text("shell.etcd.auth.enabled");
    }

    /**
     * 获取etcd认证未开启文案
     *
     * @return 结果字符串
     */
    public static String etcdAuthStatusDisabled() {
        return text("shell.etcd.auth.disabled");
    }

    /**
     * 获取etcd启用认证文案
     *
     * @return 结果字符串
     */
    public static String etcdEnableAuth() {
        return text("shell.etcd.auth.enable");
    }

    /**
     * 获取etcd启用认证确认文案
     *
     * @return 结果字符串
     */
    public static String etcdEnableAuthConfirm() {
        return text("shell.etcd.auth.enableConfirm");
    }

    /**
     * 获取etcd关闭认证文案
     *
     * @return 结果字符串
     */
    public static String etcdDisableAuth() {
        return text("shell.etcd.auth.disable");
    }

    /**
     * 获取etcd关闭认证确认文案
     *
     * @return 结果字符串
     */
    public static String etcdDisableAuthConfirm() {
        return text("shell.etcd.auth.disableConfirm");
    }

    /**
     * 获取etcd认证已启用提示
     *
     * @return 结果字符串
     */
    public static String etcdAuthEnabledToast() {
        return text("shell.etcd.auth.enabledToast");
    }

    /**
     * 获取etcd认证已关闭提示
     *
     * @return 结果字符串
     */
    public static String etcdAuthDisabledToast() {
        return text("shell.etcd.auth.disabledToast");
    }

    /**
     * 获取etcd认证启用但连接未配置凭据提示
     *
     * @return 结果字符串
     */
    public static String etcdAuthNoCredentialTip() {
        return text("shell.etcd.auth.noCredentialTip");
    }

    /**
     * 获取etcd新增用户文案
     *
     * @return 结果字符串
     */
    public static String etcdUserAddTitle() {
        return text("shell.etcd.auth.user.add");
    }

    /**
     * 获取etcd修改密码文案
     *
     * @return 结果字符串
     */
    public static String etcdUserPasswordTitle() {
        return text("shell.etcd.auth.user.password");
    }

    /**
     * 获取etcd修改密码菜单文案
     *
     * @return 结果字符串
     */
    public static String etcdUserPassword() {
        return text("shell.etcd.auth.user.password");
    }

    /**
     * 获取etcd授予权限菜单文案
     *
     * @return 结果字符串
     */
    public static String etcdPermGrant() {
        return text("shell.etcd.auth.perm.grant");
    }

    /**
     * 获取etcd撤销权限菜单文案
     *
     * @return 结果字符串
     */
    public static String etcdPermRevoke() {
        return text("shell.etcd.auth.perm.revoke");
    }

    /**
     * 获取etcd角色授权文案
     *
     * @return 结果字符串
     */
    public static String etcdUserRolesTitle() {
        return text("shell.etcd.auth.user.rolesTitle");
    }

    /**
     * 获取etcd新增角色文案
     *
     * @return 结果字符串
     */
    public static String etcdRoleAddTitle() {
        return text("shell.etcd.auth.role.add");
    }

    /**
     * 获取etcd授予权限文案
     *
     * @return 结果字符串
     */
    public static String etcdPermGrantTitle() {
        return text("shell.etcd.auth.perm.grantTitle");
    }

    /**
     * 获取etcd删除用户确认文案
     *
     * @param user 用户名
     * @return 结果字符串
     */
    public static String etcdDeleteUserConfirm(Object user) {
        return text("shell.etcd.auth.user.deleteConfirm", user);
    }

    /**
     * 获取etcd用户已存在文案
     *
     * @param user 用户名
     * @return 结果字符串
     */
    public static String etcdUserExists(Object user) {
        return text("shell.etcd.auth.user.exists", user);
    }

    /**
     * 获取etcd密码不一致文案
     *
     * @return 结果字符串
     */
    public static String etcdPasswordMismatch() {
        return text("shell.etcd.auth.passwordMismatch");
    }

    /**
     * 获取etcd密码已修改文案
     *
     * @return 结果字符串
     */
    public static String etcdPasswordChanged() {
        return text("shell.etcd.auth.passwordChanged");
    }

    /**
     * 获取etcd角色已存在文案
     *
     * @param role 角色名
     * @return 结果字符串
     */
    public static String etcdRoleExists(Object role) {
        return text("shell.etcd.auth.role.exists", role);
    }

    /**
     * 获取etcd删除角色确认文案
     *
     * @param role 角色名
     * @return 结果字符串
     */
    public static String etcdDeleteRoleConfirm(Object role) {
        return text("shell.etcd.auth.role.deleteConfirm", role);
    }

    /**
     * 获取etcd内置root角色提示
     *
     * @return 结果字符串
     */
    public static String etcdRoleBuiltinTip() {
        return text("shell.etcd.auth.role.builtinTip");
    }

    /**
     * 获取etcd权限键不能为空文案
     *
     * @return 结果字符串
     */
    public static String etcdPermKeyEmpty() {
        return text("shell.etcd.auth.perm.keyEmpty");
    }

    /**
     * 获取etcd全部键权限文案
     *
     * @return 结果字符串
     */
    public static String etcdPermAllKeys() {
        return text("shell.etcd.auth.perm.allKeys");
    }

    /**
     * 获取etcd单个键权限文案
     *
     * @return 结果字符串
     */
    public static String etcdPermSingleKey() {
        return text("shell.etcd.auth.perm.singleKey");
    }

    /**
     * 获取etcd前缀权限文案
     *
     * @param key 键前缀
     * @return 结果字符串
     */
    public static String etcdPermPrefix(Object key) {
        return text("shell.etcd.auth.perm.prefixText", key);
    }

    /**
     * 获取etcd键范围权限文案
     *
     * @param key      起始键
     * @param rangeEnd 结束键
     * @return 结果字符串
     */
    public static String etcdPermRange(Object key, Object rangeEnd) {
        return text("shell.etcd.auth.perm.rangeText", key, rangeEnd);
    }

    /**
     * 获取etcd权限生效范围文案
     *
     * @param scope 范围文本
     * @return 结果字符串
     */
    public static String etcdPermPreview(Object scope) {
        return text("shell.etcd.auth.perm.preview", scope);
    }

    /**
     * 获取etcd撤销权限确认文案
     *
     * @param role 角色名
     * @param perm 权限描述
     * @return 结果字符串
     */
    public static String etcdPermRevokeConfirm(Object role, Object perm) {
        return text("shell.etcd.auth.perm.revokeConfirm", role, perm);
    }

    /**
     * 获取etcd历史版本提示文案
     *
     * @param count     历史版本数量
     * @param compacted 是否有较早历史已被压缩
     * @return 结果字符串
     */
    public static String etcdHistoryTip(int count, boolean compacted) {
        return text(compacted ? "shell.etcd.history.tipCompacted" : "shell.etcd.history.tip", count);
    }

    /**
     * 获取zk历史版本提示文案
     *
     * @param count 历史版本数量
     * @return 结果字符串
     */
    public static String zkHistoryTip(int count) {
        return text("shell.zk.history.tip", count);
    }

    /**
     * 获取etcd键类型：所有键文案
     *
     * @return 结果字符串
     */
    public static String etcdPermKeyTypeAll() {
        return text("shell.etcd.auth.perm.keyType.all");
    }

    /**
     * 获取etcd键类型：前缀文案
     *
     * @return 结果字符串
     */
    public static String etcdPermKeyTypePrefix() {
        return text("shell.etcd.auth.perm.keyType.prefix");
    }

    /**
     * 获取etcd键类型：精确键文案
     *
     * @return 结果字符串
     */
    public static String etcdPermKeyTypeExact() {
        return text("shell.etcd.auth.perm.keyType.exact");
    }

    /**
     * 获取etcd权限类型：只读文案
     *
     * @return 结果字符串
     */
    public static String etcdPermTypeRead() {
        return text("shell.etcd.auth.perm.type.read");
    }

    /**
     * 获取etcd权限类型：只写文案
     *
     * @return 结果字符串
     */
    public static String etcdPermTypeWrite() {
        return text("shell.etcd.auth.perm.type.write");
    }

    /**
     * 获取etcd权限类型：读写文案
     *
     * @return 结果字符串
     */
    public static String etcdPermTypeReadWrite() {
        return text("shell.etcd.auth.perm.type.readwrite");
    }

    /**
     * 获取etcd初始权限标题文案
     *
     * @return 结果字符串
     */
    public static String etcdPermInitial() {
        return text("shell.etcd.auth.perm.initial");
    }

    /**
     * 获取etcd初始权限提示文案
     *
     * @return 结果字符串
     */
    public static String etcdPermInitialTip() {
        return text("shell.etcd.auth.perm.initialTip");
    }

    /**
     * 获取etcd创建角色标题文案
     *
     * @return 结果字符串
     */
    public static String etcdRoleCreateTitle() {
        return text("shell.etcd.auth.role.create");
    }

    /**
     * 获取MQTT v5新增订阅文案
     *
     * @return 结果字符串
     */
    public static String mqttSubAdd() {
        return text("shell.mqtt.sub.add");
    }

    /**
     * 获取MQTT v5订阅分类文案
     *
     * @return 结果字符串
     */
    public static String mqttSubscriptionsTitle() {
        return text("shell.mqtt.root.subscriptions");
    }

    /**
     * 获取MQTT v5主题分类文案
     *
     * @return 结果字符串
     */
    public static String mqttTopicsTitle() {
        return text("shell.mqtt.root.topics");
    }

    /**
     * 获取MQTT v5主题操作列文案
     *
     * @return 结果字符串
     */
    public static String mqttTopicsOperation() {
        return text("shell.mqtt.topics.operation");
    }

    /**
     * 获取MQTT v5主题详情文案
     *
     * @return 结果字符串
     */
    public static String mqttTopicsDetail() {
        return text("shell.mqtt.topics.detail");
    }

    /**
     * 获取查看文案
     *
     * @return 结果字符串
     */
    public static String mqttView() {
        return text("shell.mqtt.action.view");
    }

    /**
     * 获取清空消息确认文案
     *
     * @return 结果字符串
     */
    public static String mqttConfirmClearMessages() {
        return text("shell.mqtt.confirm.clearMessages");
    }

    /**
     * 获取取消订阅确认文案
     *
     * @param topicFilter 主题过滤器
     * @return 结果字符串
     */
    public static String mqttUnsubscribeConfirm(Object topicFilter) {
        return text("shell.mqtt.sub.deleteConfirm", topicFilter);
    }

    /**
     * 获取MQTT v5消息分类文案
     *
     * @return 结果字符串
     */
    public static String mqttMessagesTitle() {
        return text("shell.mqtt.root.messages");
    }

    /**
     * 获取MQTT v5 服务器文案
     *
     * @return 结果字符串
     */
    public static String mqttServerTitle() {
        return I18nHelper.server();
    }

    /**
     * 获取打开服务器文案
     *
     * @return 结果字符串
     */
    public static String mqttOpenServer() {
        return I18nHelper.openServer();
    }

    /**
     * 获取打开主题文案
     *
     * @return 结果字符串
     */
    public static String mqttOpenTopic() {
        return text("shell.mqtt.action.openTopic");
    }

    /**
     * 获取打开订阅文案
     *
     * @return 结果字符串
     */
    public static String mqttOpenSubscription() {
        return text("shell.mqtt.action.openSubscription");
    }

    /**
     * 获取发布消息文案
     *
     * @return 结果字符串
     */
    public static String mqttPublishMessage() {
        return text("shell.mqtt.action.publish");
    }

    /**
     * 获取订阅文案
     *
     * @return 结果字符串
     */
    public static String mqttSubscribe() {
        return text("shell.mqtt.action.subscribe");
    }

    /**
     * 获取取消订阅文案
     *
     * @return 结果字符串
     */
    public static String mqttUnsubscribe() {
        return text("shell.mqtt.action.unsubscribe");
    }

    /**
     * 获取已取消订阅文案
     *
     * @return 结果字符串
     */
    public static String mqttUnsubscribed() {
        return text("shell.mqtt.action.unsubscribed");
    }

    /**
     * 获取清除保留消息文案
     *
     * @return 结果字符串
     */
    public static String mqttClearRetained() {
        return text("shell.mqtt.action.clearRetained");
    }

    /**
     * 获取MQTT协议版本文案
     *
     * @return 结果字符串
     */
    public static String mqttProtocolVersion() {
        return text("shell.mqtt.protocolVersion");
    }

    /**
     * 获取MQTT Clean Session文案
     *
     * @return 结果字符串
     */
    public static String mqttCleanSession() {
        return text("shell.mqtt.cleanSession");
    }

    /**
     * 获取MQTT Clean Start文案
     *
     * @return 结果字符串
     */
    public static String mqttCleanStart() {
        return text("shell.mqtt.cleanStart");
    }

    /**
     * 获取MQTT主题页签文案
     *
     * @return 结果字符串
     */
    public static String mqttTabTopic() {
        return text("shell.mqtt.tab.topic");
    }

    /**
     * 获取MQTT v5发布页签文案
     *
     * @return 结果字符串
     */
    public static String mqttTabPublish() {
        return text("shell.mqtt.tab.publish");
    }

    /**
     * 获取MQTT v5订阅页签文案
     *
     * @return 结果字符串
     */
    public static String mqttTabSubscriptions() {
        return text("shell.mqtt.tab.subscriptions");
    }

    /**
     * 获取MQTT v5 服务器页签文案
     *
     * @return 结果字符串
     */
    public static String mqttTabServer() {
        return I18nHelper.server();
    }

    /**
     * 获取已订阅文案
     *
     * @return 结果字符串
     */
    public static String mqttSubscribed() {
        return text("shell.mqtt.topic.subscribed");
    }

    /**
     * 获取未订阅文案
     *
     * @return 结果字符串
     */
    public static String mqttNotSubscribed() {
        return text("shell.mqtt.topic.notSubscribed");
    }

    /**
     * 获取全部筛选项文案
     *
     * @return 结果字符串
     */
    public static String mqttFilterAll() {
        return text("shell.mqtt.filter.all");
    }

    /**
     * 获取保留文案
     *
     * @return 结果字符串
     */
    public static String mqttMsgRetain() {
        return text("shell.mqtt.msg.retain");
    }

    /**
     * 获取不保留文案
     *
     * @return 结果字符串
     */
    public static String mqttFilterNotRetain() {
        return text("shell.mqtt.filter.notRetain");
    }

    /**
     * 获取操作成功文案
     *
     * @return 结果字符串
     */
    public static String mqttOperationSuccess() {
        return text("shell.mqtt.operation.success");
    }

    /**
     * 获取请输入主题文案
     *
     * @return 结果字符串
     */
    public static String mqttPublishNeedTopic() {
        return text("shell.mqtt.publish.needTopic");
    }

    /**
     * 获取Payload Format未指定文案
     *
     * @return 结果字符串
     */
    public static String mqttPublishFormatUnspecified() {
        return text("shell.mqtt.publish.formatUnspecified");
    }

    /**
     * 获取Payload Format UTF-8文案
     *
     * @return 结果字符串
     */
    public static String mqttPublishFormatUtf8() {
        return text("shell.mqtt.publish.formatUtf8");
    }

    /**
     * 获取遗嘱主题必填文案
     *
     * @return 结果字符串
     */
    public static String mqttWillTopicRequired() {
        return text("shell.mqtt.willTopicRequired");
    }

    /**
     * 获取新增订阅弹窗标题文案
     *
     * @return 结果字符串
     */
    public static String mqttSubDialogAdd() {
        return text("shell.mqtt.sub.dialogTitle.add");
    }

    /**
     * 获取编辑订阅弹窗标题文案
     *
     * @return 结果字符串
     */
    public static String mqttSubDialogEdit() {
        return text("shell.mqtt.sub.dialogTitle.edit");
    }

    /**
     * 获取请输入主题过滤器文案
     *
     * @return 结果字符串
     */
    public static String mqttSubNeedFilter() {
        return text("shell.mqtt.sub.needFilter");
    }

    /**
     * 获取订阅标识符非法文案
     *
     * @return 结果字符串
     */
    public static String mqttSubIdInvalid() {
        return text("shell.mqtt.sub.subIdInvalid");
    }

    /**
     * 获取 QoS 0 选项文案
     *
     * @return 结果字符串
     */
    public static String mqttQos0() {
        return text("shell.mqtt.sub.qos0");
    }

    /**
     * 获取 QoS 1 选项文案
     *
     * @return 结果字符串
     */
    public static String mqttQos1() {
        return text("shell.mqtt.sub.qos1");
    }

    /**
     * 获取 QoS 2 选项文案
     *
     * @return 结果字符串
     */
    public static String mqttQos2() {
        return text("shell.mqtt.sub.qos2");
    }

    /**
     * 获取订阅时发送保留消息文案
     *
     * @return 结果字符串
     */
    public static String mqttRetainHandlingSend() {
        return text("shell.mqtt.sub.retainHandling.send");
    }

    /**
     * 获取仅新订阅时发送保留消息文案
     *
     * @return 结果字符串
     */
    public static String mqttRetainHandlingSendNew() {
        return text("shell.mqtt.sub.retainHandling.sendNew");
    }

    /**
     * 获取不发送保留消息文案
     *
     * @return 结果字符串
     */
    public static String mqttRetainHandlingDoNotSend() {
        return text("shell.mqtt.sub.retainHandling.doNotSend");
    }

    /**
     * 获取订阅数量文案
     *
     * @param total  总数
     * @param shown  显示数
     * @return 结果字符串
     */
    public static String mqttSubCountText(int total, int shown) {
        return text("shell.mqtt.sub.countText", total, shown);
    }

    /**
     * 获取Broker空状态文案
     *
     * @return 结果字符串
     */
    public static String mqttBrokerEmpty() {
        return text("shell.mqtt.broker.empty");
    }

    /**
     * 获取国际化文本：开放认证(WORLD)
     *
     * @return 开放认证(WORLD)
     */
    public static String zkAclWorld() {
        return text("shell.zk.acl.world");
    }

    /**
     * 获取国际化文本：摘要认证(DIGEST)-用户密码明文
     *
     * @return 摘要认证(DIGEST)-用户密码明文
     */
    public static String zkAclDigestPlain() {
        return text("shell.zk.acl.digest.plain");
    }

    /**
     * 获取国际化文本：摘要认证(DIGEST)-用户密码摘要
     *
     * @return 摘要认证(DIGEST)-用户密码摘要
     */
    public static String zkAclDigestDigest() {
        return text("shell.zk.acl.digest.digest");
    }

    /**
     * 获取国际化文本：摘要认证(DIGEST)-已有认证信息
     *
     * @return 摘要认证(DIGEST)-已有认证信息
     */
    public static String zkAclDigestExisting() {
        return text("shell.zk.acl.digest.existing");
    }

    /**
     * 获取国际化文本：IP认证-单IP
     *
     * @return IP认证-单IP
     */
    public static String zkAclIpSingle() {
        return text("shell.zk.acl.ip.single");
    }

    /**
     * 获取国际化文本：IP认证-多IP
     *
     * @return IP认证-多IP
     */
    public static String zkAclIpMultiple() {
        return text("shell.zk.acl.ip.multiple");
    }

    /**
     * 获取国际化文本：用户密码明文
     *
     * @return 用户密码明文
     */
    public static String zkAuthPlain() {
        return text("shell.zk.auth.plain");
    }

    /**
     * 获取国际化文本：已有认证信息
     *
     * @return 已有认证信息
     */
    public static String zkAuthExisting() {
        return text("shell.zk.auth.existing");
    }

    /**
     * 获取国际化文本：持久节点(PERSISTENT)
     *
     * @return 持久节点(PERSISTENT)
     */
    public static String zkModePersistent() {
        return text("shell.zk.createMode.persistent");
    }

    /**
     * 获取国际化文本：临时节点(EPHEMERAL)
     *
     * @return 临时节点(EPHEMERAL)
     */
    public static String zkModeEphemeral() {
        return text("shell.zk.createMode.ephemeral");
    }

    /**
     * 获取国际化文本：持久顺序节点(PERSISTENT_SEQUENTIAL)
     *
     * @return 持久顺序节点(PERSISTENT_SEQUENTIAL)
     */
    public static String zkModePersistentSequential() {
        return text("shell.zk.createMode.persistentSequential");
    }

    /**
     * 获取国际化文本：临时顺序节点(EPHEMERAL_SEQUENTIAL)
     *
     * @return 临时顺序节点(EPHEMERAL_SEQUENTIAL)
     */
    public static String zkModeEphemeralSequential() {
        return text("shell.zk.createMode.ephemeralSequential");
    }

    /**
     * 获取国际化文本：容器节点(CONTAINER)
     *
     * @return 容器节点(CONTAINER)
     */
    public static String zkModeContainer() {
        return text("shell.zk.createMode.container");
    }

    /**
     * 获取国际化文本：选举节点
     *
     * @return 选举节点
     */
    public static String zkNodeParticipant() {
        return text("shell.zk.node.participant");
    }

    /**
     * 获取国际化文本：观察节点
     *
     * @return 观察节点
     */
    public static String zkNodeObserver() {
        return text("shell.zk.node.observer");
    }

    /**
     * 获取国际化文本：标识
     *
     * @return 标识
     */
    public static String zkAclTag() {
        return text("shell.zk.acl.tag");
    }

    /**
     * 获取国际化文本：任何人
     *
     * @return 任何人
     */
    public static String zkAclAnyone() {
        return text("shell.zk.acl.anyone");
    }

    /**
     * 获取国际化文本：开放认证
     *
     * @return 开放认证
     */
    public static String zkAclWorldShort() {
        return text("shell.zk.acl.worldShort");
    }

    /**
     * 获取国际化文本：创建节点事务ID
     *
     * @return 创建节点事务ID
     */
    public static String zkStatCzxid() {
        return text("shell.zk.stat.czxid");
    }

    /**
     * 获取国际化文本：最后修改节点事务ID
     *
     * @return 最后修改节点事务ID
     */
    public static String zkStatMzxid() {
        return text("shell.zk.stat.mzxid");
    }

    /**
     * 获取国际化文本：最后修改子节点事务ID
     *
     * @return 最后修改子节点事务ID
     */
    public static String zkStatPzxid() {
        return text("shell.zk.stat.pzxid");
    }

    /**
     * 获取国际化文本：创建时间
     *
     * @return 创建时间
     */
    public static String zkStatCtime() {
        return text("shell.zk.stat.ctime");
    }

    /**
     * 获取国际化文本：最后修改时间
     *
     * @return 最后修改时间
     */
    public static String zkStatMtime() {
        return text("shell.zk.stat.mtime");
    }

    /**
     * 获取国际化文本：数据版本号
     *
     * @return 数据版本号
     */
    public static String zkStatVersion() {
        return text("shell.zk.stat.version");
    }

    /**
     * 获取国际化文本：权限版本号
     *
     * @return 权限版本号
     */
    public static String zkStatAversion() {
        return text("shell.zk.stat.aversion");
    }

    /**
     * 获取国际化文本：子节点版本号
     *
     * @return 子节点版本号
     */
    public static String zkStatCversion() {
        return text("shell.zk.stat.cversion");
    }

    /**
     * 获取国际化文本：子节点数量
     *
     * @return 子节点数量
     */
    public static String zkStatNumChildren() {
        return text("shell.zk.stat.numChildren");
    }

    /**
     * 获取国际化文本：数据长度
     *
     * @return 数据长度
     */
    public static String zkStatDataLength() {
        return text("shell.zk.stat.dataLength");
    }

    /**
     * 获取国际化文本：会话ID
     *
     * @return 会话ID
     */
    public static String zkStatEphemeralOwner() {
        return text("shell.zk.stat.ephemeralOwner");
    }

    /**
     * 获取国际化文本：DuckDB 不支持自定义或重命名检查约束名称，名称由数据库自动生成
     *
     * @return DuckDB 不支持自定义或重命名检查约束名称，名称由数据库自动生成
     */
    public static String duckdbCheckNameTooltip() {
        return text("shell.duckdb.checkNameTooltip");
    }

    /**
     * 获取国际化文本：DuckDB 不支持自定义或重命名外键名称，名称由数据库自动生成
     *
     * @return DuckDB 不支持自定义或重命名外键名称，名称由数据库自动生成
     */
    public static String duckdbForeignKeyNameTooltip() {
        return text("shell.duckdb.foreignKeyNameTooltip");
    }

    /**
     * 获取国际化文本：当前对象不支持统一记录页
     *
     * @return 当前对象不支持统一记录页
     */
    public static String recordUnsupported() {
        return text("shell.record.unsupported");
    }

    /**
     * 获取国际化文本：函数返回类型不能为空，请在“返回值”页签选择类型后再保存
     *
     * @return 函数返回类型不能为空，请在“返回值”页签选择类型后再保存
     */
    public static String functionReturnTypeRequired() {
        return text("shell.function.returnTypeRequired");
    }

    /**
     * 获取国际化文本：函数参数不完整，请检查参数名和类型
     *
     * @param name 参数名称或行号
     * @return 函数参数不完整提示
     */
    public static String functionParamRequired(String name) {
        return text("shell.function.paramRequired", name);
    }

    /**
     * 获取内存模式标准选项文案
     *
     * @return 标准选项文案
     */
    public static String memoryModeStandard() {
        return text("shell.memoryMode.standard");
    }

    /**
     * 获取内存模式压缩+交换选项文案
     *
     * @return 压缩+交换选项文案
     */
    public static String memoryModeCompressionSwap() {
        return text("shell.memoryMode.compressionSwap");
    }

    /**
     * 获取内存模式压缩选项文案
     *
     * @return 压缩选项文案
     */
    public static String memoryModeCompression() {
        return text("shell.memoryMode.compression");
    }

    /**
     * 获取标准内存模式 Tooltip 说明
     *
     * @return 标准模式说明
     */
    public static String memoryModeStandardTip() {
        return text("shell.memoryMode.standardTip");
    }

    /**
     * 获取压缩+交换内存模式 Tooltip 说明
     *
     * @return 压缩+交换模式说明
     */
    public static String memoryModeCompressionSwapTip() {
        return text("shell.memoryMode.compressionSwapTip");
    }

    /**
     * 获取压缩内存模式 Tooltip 说明
     *
     * @return 压缩模式说明
     */
    public static String memoryModeCompressionTip() {
        return text("shell.memoryMode.compressionTip");
    }

    /**
     * DBX 导入提示
     */
    public static String importTipDbx() {
        return text("shell.import.tipDbx");
    }

    /**
     * Navicat 导入提示
     */
    public static String importTipNavicat() {
        return text("shell.import.tipNavicat");
    }

    /**
     * FinalShell 导入提示
     */
    public static String importTipFinalShell() {
        return text("shell.import.tipFinalShell");
    }

    /**
     * MobaXterm 导入提示
     */
    public static String importTipMobaXterm() {
        return text("shell.import.tipMobaXterm");
    }

    /**
     * DBeaver 导入提示
     */
    public static String importTipDbeaver() {
        return text("shell.import.tipDbeaver");
    }

    /**
     * DataGrip 导入提示
     */
    public static String importTipDataGrip() {
        return text("shell.import.tipDataGrip");
    }

    /**
     * 需要输入解密密钥提示
     */
    public static String importPassphraseRequired() {
        return text("shell.import.passphraseRequired");
    }

    /**
     * 解密密钥错误提示
     */
    public static String importPassphraseWrong() {
        return text("shell.import.passphraseWrong");
    }

    /**
     * 导入来源文件格式错误提示
     */
    public static String importInvalidSourceFile() {
        return text("shell.import.invalidSourceFile");
    }

    /**
     * 无可导入连接提示
     */
    public static String importNoSupportedConnect() {
        return text("shell.import.noSupportedConnect");
    }

    /**
     * 删除非空目录时如何处理其中连接的提示
     */
    public static String deleteFolderConnectTip(String folderName, int count) {
        return text("shell.group.deleteConnectTip", folderName, count);
    }

    /**
     * 移至根目录按钮文本
     */
    public static String deleteFolderConnectMove() {
        return text("shell.group.deleteConnectMove");
    }

    /**
     * 获取国际化文本：memcached标题
     *
     * @return 文本
     */
    public static String memcachedTitle() {
        return text("shell.memcached.title");
    }

    /**
     * 获取国际化文本：memcached键空间
     *
     * @return 文本
     */
    public static String memcachedKeys() {
        return text("shell.memcached.keys");
    }

    /**
     * 获取国际化文本：memcached服务端
     *
     * @return 文本
     */
    public static String memcachedServer() {
        return text("shell.memcached.server");
    }

    /**
     * 获取国际化文本：memcached新增键提示
     *
     * @return 文本
     */
    public static String memcachedAddKeyTip() {
        return text("shell.memcached.addKeyTip");
    }

    /**
     * 获取国际化文本：memcached新增键标题
     *
     * @return 文本
     */
    public static String memcachedNewKeyTitle() {
        return text("shell.memcached.newKeyTitle");
    }

    /**
     * 获取国际化文本：memcached键名提示
     *
     * @return 文本
     */
    public static String memcachedKeyPathTip() {
        return text("shell.memcached.keyPathTip");
    }

    /**
     * 获取国际化文本：memcached键名为空提示
     *
     * @return 文本
     */
    public static String memcachedKeyEmpty() {
        return text("shell.memcached.keyEmpty");
    }

    /**
     * 获取国际化文本：memcached键名非法提示
     *
     * @return 文本
     */
    public static String memcachedKeyInvalid() {
        return text("shell.memcached.keyInvalid");
    }

    /**
     * 获取国际化文本：memcached键已存在提示
     *
     * @param key 键
     * @return 文本
     */
    public static String memcachedKeyExists(Object key) {
        return text("shell.memcached.keyExists", key);
    }

    /**
     * 获取国际化文本：memcached删除键确认
     *
     * @param key 键
     * @return 文本
     */
    public static String memcachedDeleteKeyConfirm(Object key) {
        return text("shell.memcached.deleteKeyConfirm", key);
    }

    /**
     * 获取国际化文本：memcached删除键成功
     *
     * @param key 键
     * @return 文本
     */
    public static String memcachedDeletedKey(Object key) {
        return text("shell.memcached.deletedKey", key);
    }

    /**
     * 获取国际化文本：memcached删除键失败
     *
     * @param key 键
     * @return 文本
     */
    public static String memcachedNotDeleted(Object key) {
        return text("shell.memcached.notDeleted", key);
    }

    /**
     * 获取国际化文本：memcached键不存在提示
     *
     * @param key 键
     * @return 文本
     */
    public static String memcachedKeyNotFound(Object key) {
        return text("shell.memcached.keyNotFound", key);
    }

    /**
     * 获取国际化文本：memcached TTL非法提示
     *
     * @return 文本
     */
    public static String memcachedTtlInvalid() {
        return text("shell.memcached.ttlInvalid");
    }

    /**
     * 获取国际化文本：memcached修改键TTL标题
     *
     * @return 文本
     */
    public static String memcachedKeyTtlUpdateTitle() {
        return text("shell.memcached.title.key.ttlUpdate");
    }

    /**
     * 获取国际化文本：memcached键TTL展示文本
     *
     * @param ttl TTL
     * @return 文本
     */
    public static String memcachedKeyTtlDisplay(Object ttl) {
        return text("shell.memcached.key.ttlDisplay", ttl);
    }

    /**
     * 获取国际化文本：memcached键永不过期文本
     *
     * @return 文本
     */
    public static String memcachedKeyTtlNever() {
        return text("shell.memcached.key.ttlNever");
    }

    /**
     * 获取国际化文本：memcached键TTL未知文本
     *
     * @return 文本
     */
    public static String memcachedKeyTtlUnknown() {
        return text("shell.memcached.key.ttlUnknown");
    }

    /**
     * 获取国际化文本：memcached键TTL编辑提示
     *
     * @return 文本
     */
    public static String memcachedKeyTtlEditTip() {
        return text("shell.memcached.key.ttlEditTip");
    }

    /**
     * 获取国际化文本：memcached TTL设置为0确认提示
     *
     * @return 文本
     */
    public static String memcachedTtlExpireConfirm() {
        return text("shell.memcached.ttl.tip1");
    }

    /**
     * 获取国际化文本：memcached键标志位文本
     *
     * @param flags 标志位
     * @return 文本
     */
    public static String memcachedKeyFlags(Object flags) {
        return text("shell.memcached.key.flags", flags);
    }

    /**
     * 获取国际化文本：memcached键cas文本
     *
     * @param cas cas值
     * @return 文本
     */
    public static String memcachedKeyCas(Object cas) {
        return text("shell.memcached.key.cas", cas);
    }

    /**
     * 获取国际化文本：memcached键大小文本
     *
     * @param size 大小
     * @return 文本
     */
    public static String memcachedKeySize(Object size) {
        return text("shell.memcached.key.size", size);
    }

    /**
     * 获取国际化文本：memcached加载耗时
     *
     * @param time 耗时
     * @return 文本
     */
    public static String memcachedLoadTime(Object time) {
        return text("shell.memcached.loadTime", time);
    }

    /**
     * 获取国际化文本：memcached数据大小
     *
     * @param size 大小
     * @return 文本
     */
    public static String memcachedDataSize(Object size) {
        return text("shell.memcached.dataSize", size);
    }

    /**
     * 获取国际化文本：memcached清空全部数据确认
     *
     * @return 文本
     */
    public static String memcachedFlushAllConfirm() {
        return text("shell.memcached.flushAllConfirm");
    }

    /**
     * 获取国际化文本：memcached清空全部数据标题
     *
     * @return 文本
     */
    public static String memcachedFlushAllTitle() {
        return text("shell.memcached.flushAllTitle");
    }

    /**
     * 获取国际化文本：memcached清空全部数据成功
     *
     * @return 文本
     */
    public static String memcachedFlushAllSuccess() {
        return text("shell.memcached.flushAllSuccess");
    }

    /**
     * 获取国际化文本：memcached查询标签标题
     *
     * @param name 名称
     * @param type 类型
     * @return 文本
     */
    public static String memcachedQueryTabTitle(Object name, Object type) {
        return text("shell.memcached.query.tabTitle", name, type);
    }

    /**
     * 获取国际化文本：memcached查询数据标签
     *
     * @return 文本
     */
    public static String memcachedQueryTabData() {
        return text("shell.memcached.query.tab.data");
    }

    /**
     * 获取国际化文本：memcached查询统计标签
     *
     * @return 文本
     */
    public static String memcachedQueryTabStats() {
        return text("shell.memcached.query.tab.stats");
    }

    /**
     * 获取国际化文本：memcached查询键列表标签
     *
     * @return 文本
     */
    public static String memcachedQueryTabKeys() {
        return text("shell.memcached.query.tab.keys");
    }

    /**
     * 获取国际化文本：memcached查询消息标签
     *
     * @return 文本
     */
    public static String memcachedQueryTabMsg() {
        return text("shell.memcached.query.tab.msg");
    }

    /**
     * 获取国际化文本：memcached查询键列
     *
     * @return 文本
     */
    public static String memcachedQueryKey() {
        return text("shell.memcached.query.key");
    }

    /**
     * 获取国际化文本：memcached查询标志位列
     *
     * @return 文本
     */
    public static String memcachedQueryFlags() {
        return text("shell.memcached.query.flags");
    }

    /**
     * 获取国际化文本：memcached查询大小列
     *
     * @return 文本
     */
    public static String memcachedQuerySize() {
        return text("shell.memcached.query.size");
    }

    /**
     * 获取国际化文本：memcached查询TTL列
     *
     * @return 文本
     */
    public static String memcachedQueryTtl() {
        return text("shell.memcached.query.ttl");
    }

    /**
     * 获取国际化文本：memcached查询CAS列
     *
     * @return 文本
     */
    public static String memcachedQueryCas() {
        return text("shell.memcached.query.cas");
    }

    /**
     * 获取国际化文本：memcached查询类别列
     *
     * @return 文本
     */
    public static String memcachedQueryCls() {
        return text("shell.memcached.query.cls");
    }

    /**
     * 获取国际化文本：memcached查询统计项列
     *
     * @return 文本
     */
    public static String memcachedQueryStatName() {
        return text("shell.memcached.query.stat.name");
    }

    /**
     * 获取国际化文本：memcached查询统计值列
     *
     * @return 文本
     */
    public static String memcachedQueryStatValue() {
        return text("shell.memcached.query.stat.value");
    }

    /**
     * 获取国际化文本：memcached服务端版本标签
     *
     * @return 文本
     */
    public static String memcachedServerVersion() {
        return text("shell.memcached.server.version");
    }

    /**
     * 获取国际化文本：memcached运行时长标签
     *
     * @return 文本
     */
    public static String memcachedServerUptime() {
        return text("shell.memcached.server.uptime");
    }

    /**
     * 获取国际化文本：memcached当前连接数标签
     *
     * @return 文本
     */
    public static String memcachedServerCurrConnections() {
        return text("shell.memcached.server.currConnections");
    }

    /**
     * 获取国际化文本：memcached总连接数标签
     *
     * @return 文本
     */
    public static String memcachedServerTotalConnections() {
        return text("shell.memcached.server.totalConnections");
    }

    /**
     * 获取国际化文本：memcached当前项数标签
     *
     * @return 文本
     */
    public static String memcachedServerCurrItems() {
        return text("shell.memcached.server.currItems");
    }

    /**
     * 获取国际化文本：memcached总项数标签
     *
     * @return 文本
     */
    public static String memcachedServerTotalItems() {
        return text("shell.memcached.server.totalItems");
    }

    /**
     * 获取国际化文本：memcached内存使用标签
     *
     * @return 文本
     */
    public static String memcachedServerMemory() {
        return text("shell.memcached.server.memory");
    }

    /**
     * 获取国际化文本：memcached内存使用文本
     *
     * @param used 已用
     * @param limit 上限
     * @return 文本
     */
    public static String memcachedServerMemoryValue(Object used, Object limit) {
        return text("shell.memcached.server.memoryValue", used, limit);
    }

    /**
     * 获取国际化文本：memcached命中未命中标签
     *
     * @return 文本
     */
    public static String memcachedServerHitsMisses() {
        return text("shell.memcached.server.hitsMisses");
    }

    /**
     * 获取国际化文本：memcached命中未命中文本
     *
     * @param hits 命中
     * @param misses 未命中
     * @return 文本
     */
    public static String memcachedServerHitsMissesValue(Object hits, Object misses) {
        return text("shell.memcached.server.hitsMissesValue", hits, misses);
    }

    /**
     * 获取国际化文本：memcached命中率标签
     *
     * @return 文本
     */
    public static String memcachedServerHitRate() {
        return text("shell.memcached.server.hitRate");
    }

    /**
     * 获取国际化文本：memcached命令GET/SET标签
     *
     * @return 文本
     */
    public static String memcachedServerCmdGetSet() {
        return text("shell.memcached.server.cmdGetSet");
    }

    /**
     * 获取国际化文本：memcached命令GET/SET文本
     *
     * @param get get次数
     * @param set set次数
     * @return 文本
     */
    public static String memcachedServerCmdGetSetValue(Object get, Object set) {
        return text("shell.memcached.server.cmdGetSetValue", get, set);
    }

    /**
     * 获取国际化文本：memcached驱逐数标签
     *
     * @return 文本
     */
    public static String memcachedServerEvictions() {
        return text("shell.memcached.server.evictions");
    }

    /**
     * 获取国际化文本：memcached线程数标签
     *
     * @return 文本
     */
    public static String memcachedServerThreads() {
        return text("shell.memcached.server.threads");
    }

    /**
     * 获取国际化文本：memcached刷新文本
     *
     * @return 文本
     */
    public static String memcachedServerRefresh() {
        return text("shell.memcached.server.refresh");
    }

    /**
     * 获取国际化文本：memcached自动刷新文本
     *
     * @return 文本
     */
    public static String memcachedServerAutoRefresh() {
        return text("shell.memcached.server.autoRefresh");
    }

    /**
     * 获取国际化文本：memcached服务端更新时间
     *
     * @param time 时间
     * @param cost 耗时
     * @return 文本
     */
    public static String memcachedServerUpdatedAt(Object time, Object cost) {
        return text("shell.memcached.server.updatedAt", time, cost);
    }

    /**
     * 获取国际化文本：memcached端点地址标签
     *
     * @return 文本
     */
    public static String memcachedServerEndpoint() {
        return text("shell.memcached.server.endpoint");
    }

    /**
     * 获取国际化文本：memcached服务端概览标签
     *
     * @return 文本
     */
    public static String memcachedServerTabGeneral() {
        return text("shell.memcached.server.tab.general");
    }

    /**
     * 获取国际化文本：memcached服务端设置标签
     *
     * @return 文本
     */
    public static String memcachedServerTabSettings() {
        return text("shell.memcached.server.tab.settings");
    }

    /**
     * 获取国际化文本：memcached服务端缓存项标签
     *
     * @return 文本
     */
    public static String memcachedServerTabItems() {
        return text("shell.memcached.server.tab.items");
    }

    /**
     * 获取国际化文本：memcached服务端内存块标签
     *
     * @return 文本
     */
    public static String memcachedServerTabSlabs() {
        return text("shell.memcached.server.tab.slabs");
    }

    /**
     * 获取国际化文本：memcached服务端尺寸标签
     *
     * @return 文本
     */
    public static String memcachedServerTabSizes() {
        return text("shell.memcached.server.tab.sizes");
    }

    /**
     * 获取国际化文本：memcached内存上限标签
     *
     * @return 文本
     */
    public static String memcachedServerMemoryLimit() {
        return text("shell.memcached.server.memoryLimit");
    }

    /**
     * 获取国际化文本：memcached服务端监控标签
     *
     * @return 文本
     */
    public static String memcachedServerTabMonitor() {
        return text("shell.memcached.server.tab.monitor");
    }

    /**
     * 获取国际化文本：memcached服务端名称列
     *
     * @return 文本
     */
    public static String memcachedServerName() {
        return text("shell.memcached.server.name");
    }

    /**
     * 获取国际化文本：memcached服务端值列
     *
     * @return 文本
     */
    public static String memcachedServerValue() {
        return text("shell.memcached.server.value");
    }

    /**
     * 获取tendis键Tip9
     *
     * @return 结果字符串
     */
    public static String tendisKeyTip9() {
        return I18nResourceBundle.i18nString("shell.tendis.key.tip9");
    }

    /**
     * 获取tendisTtlTip1
     *
     * @return 结果字符串
     */
    public static String tendisTtlTip1() {
        return I18nResourceBundle.i18nString("shell.tendis.ttl.tip1");
    }

    /**
     * 获取tendis添加Tip2
     *
     * @return 结果字符串
     */
    public static String tendisAddTip2() {
        return I18nResourceBundle.i18nString("shell.tendis.add.tip2");
    }

    /**
     * 获取tendis添加Tip3
     *
     * @return 结果字符串
     */
    public static String tendisAddTip3() {
        return I18nResourceBundle.i18nString("shell.tendis.add.tip3");
    }

    /**
     * 获取tendis添加Tip4
     *
     * @return 结果字符串
     */
    public static String tendisAddTip4() {
        return I18nResourceBundle.i18nString("shell.tendis.add.tip4");
    }

    /**
     * 获取tendis添加Tip1
     *
     * @return 结果字符串
     */
    public static String tendisAddTip1() {
        return I18nResourceBundle.i18nString("shell.tendis.add.tip1");
    }

    /**
     * 获取tendis批次Tip1
     *
     * @return 结果字符串
     */
    public static String tendisBatchTip1() {
        return I18nResourceBundle.i18nString("shell.tendis.batch.tip1");
    }

    /**
     * 获取tendis批次Tip2
     *
     * @return 结果字符串
     */
    public static String tendisBatchTip2() {
        return I18nResourceBundle.i18nString("shell.tendis.batch.tip2");
    }

    /**
     * 获取tendis批次Tip3
     *
     * @return 结果字符串
     */
    public static String tendisBatchTip3() {
        return I18nResourceBundle.i18nString("shell.tendis.batch.tip3");
    }

    /**
     * 获取tendis批次Tip4
     *
     * @return 结果字符串
     */
    public static String tendisBatchTip4() {
        return I18nResourceBundle.i18nString("shell.tendis.batch.tip4");
    }

    /**
     * 获取tendis批次Tip5
     *
     * @return 结果字符串
     */
    public static String tendisBatchTip5() {
        return I18nResourceBundle.i18nString("shell.tendis.batch.tip5");
    }

    /**
     * 获取tendis批次Tip6
     *
     * @return 结果字符串
     */
    public static String tendisBatchTip6() {
        return I18nResourceBundle.i18nString("shell.tendis.batch.tip6");
    }

    /**
     * 获取tendis移动Tip1
     *
     * @return 结果字符串
     */
    public static String tendisMoveTip1() {
        return I18nResourceBundle.i18nString("shell.tendis.move.tip1");
    }

    /**
     * 获取tendis移动Tip2
     *
     * @return 结果字符串
     */
    public static String tendisMoveTip2() {
        return I18nResourceBundle.i18nString("shell.tendis.move.tip2");
    }

    /**
     * 获取tendis复制Tip1
     *
     * @return 结果字符串
     */
    public static String tendisCopyTip1() {
        return I18nResourceBundle.i18nString("shell.tendis.copy.tip1");
    }

    /**
     * 获取tendisPubsubTip1
     *
     * @return 结果字符串
     */
    public static String tendisPubsubTip1() {
        return I18nResourceBundle.i18nString("shell.tendis.pubsub.tip1");
    }

    /**
     * 获取tendisExport后缀
     *
     * @param fileType 文件类型
     * @return 结果字符串
     */
    public static String tendisExportSuffix(String fileType) {
        return text("shell.tendis.exportSuffix", fileType);
    }

    /**
     * 获取tendisOpenSubscribe
     *
     * @return 结果字符串
     */
    public static String tendisOpenSubscribe() {
        return text("shell.tendis.openSubscribe");
    }

    /**
     * 获取tendis键AlreadyExists
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisKeyAlreadyExists(String key) {
        return text("shell.alert.keyAlreadyExists", key);
    }

    /**
     * 获取tendisExpired键删除Confirm
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisExpiredKeyDeleteConfirm(String key) {
        return text("shell.tendis.expiredKeyDelete", key);
    }

    /**
     * 获取tendis删除键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisDeleteKeySuccess(String key) {
        return text("shell.tendis.deleteKey.success", key);
    }

    /**
     * 获取tendis删除键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisDeleteKeyFail(String key) {
        return text("shell.tendis.deleteKey.fail", key);
    }

    /**
     * 获取tendisHandle键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisHandleKeySuccess(String key) {
        return text("shell.tendis.handleKey.success", key);
    }

    /**
     * 获取tendisHandle键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisHandleKeyFail(String key) {
        return text("shell.tendis.handleKey.fail", key);
    }

    /**
     * 获取tendis移动键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisMoveKeySuccess(String key) {
        return text("shell.tendis.moveKey.success", key);
    }

    /**
     * 获取tendis移动键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisMoveKeyFail(String key) {
        return text("shell.tendis.moveKey.fail", key);
    }

    /**
     * 获取tendis复制键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisCopyKeySuccess(String key) {
        return text("shell.tendis.copyKey.success", key);
    }

    /**
     * 获取tendis复制键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String tendisCopyKeyFail(String key) {
        return text("shell.tendis.copyKey.fail", key);
    }

    /**
     * 获取tendis批次Summary
     *
     * @param success 参数
     * @param fail 参数
     * @return 结果字符串
     */
    public static String tendisBatchSummary(Object success, Object fail) {
        return text("shell.tendis.batchSummary", success, fail);
    }

    /**
     * 获取tendisFound
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String tendisFound(Object count) {
        return text("shell.tendis.found", count);
    }

    /**
     * 获取tendisUnsupported命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    public static String tendisUnsupportedCommand(String command) {
        return text("shell.tendis.unsupportedCommand", command);
    }

    /**
     * 获取tendisKeysCopied
     *
     * @param connect 参数
     * @param keys 参数
     * @param sourceDb 来源数据库
     * @param targetDb 目标数据库
     * @return 结果字符串
     */
    public static String tendisKeysCopied(String connect, Object keys, int sourceDb, int targetDb) {
        return text("shell.tendis.keysCopied", connect, keys, sourceDb, targetDb);
    }

    /**
     * 获取tendisTtlUpdated
     *
     * @param connect 参数
     * @param key 键
     * @param db 数据库
     * @param ttl 参数
     * @return 结果字符串
     */
    public static String tendisTtlUpdated(String connect, String key, int db, Long ttl) {
        return text("shell.tendis.ttlUpdated", connect, key, db, ttl);
    }

    /**
     * 获取国际化文本：shell.tendis.title.hashFieldAdd
     *
     * @return 文本
     */
    public static String shellTendisTitleHashFieldAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.hashFieldAdd");
    }

    /**
     * 获取国际化文本：shell.tendis.title.hyLogElementsAdd
     *
     * @return 文本
     */
    public static String shellTendisTitleHyLogElementsAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.hyLogElementsAdd");
    }

    /**
     * 获取国际化文本：shell.tendis.title.key.add
     *
     * @return 文本
     */
    public static String shellTendisTitleKeyAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.key.add");
    }

    /**
     * 获取国际化文本：shell.tendis.title.key.batchOperation
     *
     * @return 文本
     */
    public static String shellTendisTitleKeyBatchOperation() {
        return I18nResourceBundle.i18nString("shell.tendis.title.key.batchOperation");
    }

    /**
     * 获取国际化文本：shell.tendis.title.key.ttlUpdate
     *
     * @return 文本
     */
    public static String shellTendisTitleKeyTtlUpdate() {
        return I18nResourceBundle.i18nString("shell.tendis.title.key.ttlUpdate");
    }

    /**
     * 获取国际化文本：shell.tendis.title.listRowAdd
     *
     * @return 文本
     */
    public static String shellTendisTitleListRowAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.listRowAdd");
    }

    /**
     * 获取国际化文本：shell.tendis.title.setMemberAdd
     *
     * @return 文本
     */
    public static String shellTendisTitleSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.setMemberAdd");
    }

    /**
     * 获取国际化文本：shell.tendis.title.streamMessageAdd
     *
     * @return 文本
     */
    public static String shellTendisTitleStreamMessageAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.streamMessageAdd");
    }

    /**
     * 获取国际化文本：shell.tendis.title.zSetCoordinateAdd
     *
     * @return 文本
     */
    public static String shellTendisTitleZSetCoordinateAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.zSetCoordinateAdd");
    }

    /**
     * 获取国际化文本：shell.tendis.title.zSetMemberAdd
     *
     * @return 文本
     */
    public static String shellTendisTitleZSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.tendis.title.zSetMemberAdd");
    }

    /**
     * 获取garnet键Tip9
     *
     * @return 结果字符串
     */
    public static String garnetKeyTip9() {
        return I18nResourceBundle.i18nString("shell.garnet.key.tip9");
    }

    /**
     * 获取garnetTtlTip1
     *
     * @return 结果字符串
     */
    public static String garnetTtlTip1() {
        return I18nResourceBundle.i18nString("shell.garnet.ttl.tip1");
    }

    /**
     * 获取garnet添加Tip2
     *
     * @return 结果字符串
     */
    public static String garnetAddTip2() {
        return I18nResourceBundle.i18nString("shell.garnet.add.tip2");
    }

    /**
     * 获取garnet添加Tip3
     *
     * @return 结果字符串
     */
    public static String garnetAddTip3() {
        return I18nResourceBundle.i18nString("shell.garnet.add.tip3");
    }

    /**
     * 获取garnet添加Tip4
     *
     * @return 结果字符串
     */
    public static String garnetAddTip4() {
        return I18nResourceBundle.i18nString("shell.garnet.add.tip4");
    }

    /**
     * 获取garnet添加Tip1
     *
     * @return 结果字符串
     */
    public static String garnetAddTip1() {
        return I18nResourceBundle.i18nString("shell.garnet.add.tip1");
    }

    /**
     * 获取garnet批次Tip1
     *
     * @return 结果字符串
     */
    public static String garnetBatchTip1() {
        return I18nResourceBundle.i18nString("shell.garnet.batch.tip1");
    }

    /**
     * 获取garnet批次Tip2
     *
     * @return 结果字符串
     */
    public static String garnetBatchTip2() {
        return I18nResourceBundle.i18nString("shell.garnet.batch.tip2");
    }

    /**
     * 获取garnet批次Tip3
     *
     * @return 结果字符串
     */
    public static String garnetBatchTip3() {
        return I18nResourceBundle.i18nString("shell.garnet.batch.tip3");
    }

    /**
     * 获取garnet批次Tip4
     *
     * @return 结果字符串
     */
    public static String garnetBatchTip4() {
        return I18nResourceBundle.i18nString("shell.garnet.batch.tip4");
    }

    /**
     * 获取garnet批次Tip5
     *
     * @return 结果字符串
     */
    public static String garnetBatchTip5() {
        return I18nResourceBundle.i18nString("shell.garnet.batch.tip5");
    }

    /**
     * 获取garnet批次Tip6
     *
     * @return 结果字符串
     */
    public static String garnetBatchTip6() {
        return I18nResourceBundle.i18nString("shell.garnet.batch.tip6");
    }

    /**
     * 获取garnet移动Tip1
     *
     * @return 结果字符串
     */
    public static String garnetMoveTip1() {
        return I18nResourceBundle.i18nString("shell.garnet.move.tip1");
    }

    /**
     * 获取garnet移动Tip2
     *
     * @return 结果字符串
     */
    public static String garnetMoveTip2() {
        return I18nResourceBundle.i18nString("shell.garnet.move.tip2");
    }

    /**
     * 获取garnet复制Tip1
     *
     * @return 结果字符串
     */
    public static String garnetCopyTip1() {
        return I18nResourceBundle.i18nString("shell.garnet.copy.tip1");
    }

    /**
     * 获取garnetPubsubTip1
     *
     * @return 结果字符串
     */
    public static String garnetPubsubTip1() {
        return I18nResourceBundle.i18nString("shell.garnet.pubsub.tip1");
    }

    /**
     * 获取garnetExport后缀
     *
     * @param fileType 文件类型
     * @return 结果字符串
     */
    public static String garnetExportSuffix(String fileType) {
        return text("shell.garnet.exportSuffix", fileType);
    }

    /**
     * 获取garnetOpenSubscribe
     *
     * @return 结果字符串
     */
    public static String garnetOpenSubscribe() {
        return text("shell.garnet.openSubscribe");
    }

    /**
     * 获取garnet键AlreadyExists
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetKeyAlreadyExists(String key) {
        return text("shell.alert.keyAlreadyExists", key);
    }

    /**
     * 获取garnetExpired键删除Confirm
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetExpiredKeyDeleteConfirm(String key) {
        return text("shell.garnet.expiredKeyDelete", key);
    }

    /**
     * 获取garnet删除键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetDeleteKeySuccess(String key) {
        return text("shell.garnet.deleteKey.success", key);
    }

    /**
     * 获取garnet删除键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetDeleteKeyFail(String key) {
        return text("shell.garnet.deleteKey.fail", key);
    }

    /**
     * 获取garnetHandle键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetHandleKeySuccess(String key) {
        return text("shell.garnet.handleKey.success", key);
    }

    /**
     * 获取garnetHandle键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetHandleKeyFail(String key) {
        return text("shell.garnet.handleKey.fail", key);
    }

    /**
     * 获取garnet移动键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetMoveKeySuccess(String key) {
        return text("shell.garnet.moveKey.success", key);
    }

    /**
     * 获取garnet移动键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetMoveKeyFail(String key) {
        return text("shell.garnet.moveKey.fail", key);
    }

    /**
     * 获取garnet复制键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetCopyKeySuccess(String key) {
        return text("shell.garnet.copyKey.success", key);
    }

    /**
     * 获取garnet复制键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String garnetCopyKeyFail(String key) {
        return text("shell.garnet.copyKey.fail", key);
    }

    /**
     * 获取garnet批次Summary
     *
     * @param success 参数
     * @param fail 参数
     * @return 结果字符串
     */
    public static String garnetBatchSummary(Object success, Object fail) {
        return text("shell.garnet.batchSummary", success, fail);
    }

    /**
     * 获取garnetFound
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String garnetFound(Object count) {
        return text("shell.garnet.found", count);
    }

    /**
     * 获取garnetUnsupported命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    public static String garnetUnsupportedCommand(String command) {
        return text("shell.garnet.unsupportedCommand", command);
    }

    /**
     * 获取garnetKeysCopied
     *
     * @param connect 参数
     * @param keys 参数
     * @param sourceDb 来源数据库
     * @param targetDb 目标数据库
     * @return 结果字符串
     */
    public static String garnetKeysCopied(String connect, Object keys, int sourceDb, int targetDb) {
        return text("shell.garnet.keysCopied", connect, keys, sourceDb, targetDb);
    }

    /**
     * 获取garnetTtlUpdated
     *
     * @param connect 参数
     * @param key 键
     * @param db 数据库
     * @param ttl 参数
     * @return 结果字符串
     */
    public static String garnetTtlUpdated(String connect, String key, int db, Long ttl) {
        return text("shell.garnet.ttlUpdated", connect, key, db, ttl);
    }

    /**
     * 获取国际化文本：shell.garnet.title.hashFieldAdd
     *
     * @return 文本
     */
    public static String shellGarnetTitleHashFieldAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.hashFieldAdd");
    }

    /**
     * 获取国际化文本：shell.garnet.title.hyLogElementsAdd
     *
     * @return 文本
     */
    public static String shellGarnetTitleHyLogElementsAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.hyLogElementsAdd");
    }

    /**
     * 获取国际化文本：shell.garnet.title.key.add
     *
     * @return 文本
     */
    public static String shellGarnetTitleKeyAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.key.add");
    }

    /**
     * 获取国际化文本：shell.garnet.title.key.batchOperation
     *
     * @return 文本
     */
    public static String shellGarnetTitleKeyBatchOperation() {
        return I18nResourceBundle.i18nString("shell.garnet.title.key.batchOperation");
    }

    /**
     * 获取国际化文本：shell.garnet.title.key.ttlUpdate
     *
     * @return 文本
     */
    public static String shellGarnetTitleKeyTtlUpdate() {
        return I18nResourceBundle.i18nString("shell.garnet.title.key.ttlUpdate");
    }

    /**
     * 获取国际化文本：shell.garnet.title.listRowAdd
     *
     * @return 文本
     */
    public static String shellGarnetTitleListRowAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.listRowAdd");
    }

    /**
     * 获取国际化文本：shell.garnet.title.setMemberAdd
     *
     * @return 文本
     */
    public static String shellGarnetTitleSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.setMemberAdd");
    }

    /**
     * 获取国际化文本：shell.garnet.title.streamMessageAdd
     *
     * @return 文本
     */
    public static String shellGarnetTitleStreamMessageAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.streamMessageAdd");
    }

    /**
     * 获取国际化文本：shell.garnet.title.zSetCoordinateAdd
     *
     * @return 文本
     */
    public static String shellGarnetTitleZSetCoordinateAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.zSetCoordinateAdd");
    }

    /**
     * 获取国际化文本：shell.garnet.title.zSetMemberAdd
     *
     * @return 文本
     */
    public static String shellGarnetTitleZSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.garnet.title.zSetMemberAdd");
    }

    /**
     * 获取kvrocks键Tip9
     *
     * @return 结果字符串
     */
    public static String kvrocksKeyTip9() {
        return I18nResourceBundle.i18nString("shell.kvrocks.key.tip9");
    }

    /**
     * 获取kvrocksTtlTip1
     *
     * @return 结果字符串
     */
    public static String kvrocksTtlTip1() {
        return I18nResourceBundle.i18nString("shell.kvrocks.ttl.tip1");
    }

    /**
     * 获取kvrocks添加Tip2
     *
     * @return 结果字符串
     */
    public static String kvrocksAddTip2() {
        return I18nResourceBundle.i18nString("shell.kvrocks.add.tip2");
    }

    /**
     * 获取kvrocks添加Tip3
     *
     * @return 结果字符串
     */
    public static String kvrocksAddTip3() {
        return I18nResourceBundle.i18nString("shell.kvrocks.add.tip3");
    }

    /**
     * 获取kvrocks添加Tip4
     *
     * @return 结果字符串
     */
    public static String kvrocksAddTip4() {
        return I18nResourceBundle.i18nString("shell.kvrocks.add.tip4");
    }

    /**
     * 获取kvrocks添加Tip1
     *
     * @return 结果字符串
     */
    public static String kvrocksAddTip1() {
        return I18nResourceBundle.i18nString("shell.kvrocks.add.tip1");
    }

    /**
     * 获取kvrocks批次Tip1
     *
     * @return 结果字符串
     */
    public static String kvrocksBatchTip1() {
        return I18nResourceBundle.i18nString("shell.kvrocks.batch.tip1");
    }

    /**
     * 获取kvrocks批次Tip2
     *
     * @return 结果字符串
     */
    public static String kvrocksBatchTip2() {
        return I18nResourceBundle.i18nString("shell.kvrocks.batch.tip2");
    }

    /**
     * 获取kvrocks批次Tip3
     *
     * @return 结果字符串
     */
    public static String kvrocksBatchTip3() {
        return I18nResourceBundle.i18nString("shell.kvrocks.batch.tip3");
    }

    /**
     * 获取kvrocks批次Tip4
     *
     * @return 结果字符串
     */
    public static String kvrocksBatchTip4() {
        return I18nResourceBundle.i18nString("shell.kvrocks.batch.tip4");
    }

    /**
     * 获取kvrocks批次Tip5
     *
     * @return 结果字符串
     */
    public static String kvrocksBatchTip5() {
        return I18nResourceBundle.i18nString("shell.kvrocks.batch.tip5");
    }

    /**
     * 获取kvrocks批次Tip6
     *
     * @return 结果字符串
     */
    public static String kvrocksBatchTip6() {
        return I18nResourceBundle.i18nString("shell.kvrocks.batch.tip6");
    }

    /**
     * 获取kvrocks移动Tip1
     *
     * @return 结果字符串
     */
    public static String kvrocksMoveTip1() {
        return I18nResourceBundle.i18nString("shell.kvrocks.move.tip1");
    }

    /**
     * 获取kvrocks移动Tip2
     *
     * @return 结果字符串
     */
    public static String kvrocksMoveTip2() {
        return I18nResourceBundle.i18nString("shell.kvrocks.move.tip2");
    }

    /**
     * 获取kvrocks复制Tip1
     *
     * @return 结果字符串
     */
    public static String kvrocksCopyTip1() {
        return I18nResourceBundle.i18nString("shell.kvrocks.copy.tip1");
    }

    /**
     * 获取kvrocksPubsubTip1
     *
     * @return 结果字符串
     */
    public static String kvrocksPubsubTip1() {
        return I18nResourceBundle.i18nString("shell.kvrocks.pubsub.tip1");
    }

    /**
     * 获取kvrocksExport后缀
     *
     * @param fileType 文件类型
     * @return 结果字符串
     */
    public static String kvrocksExportSuffix(String fileType) {
        return text("shell.kvrocks.exportSuffix", fileType);
    }

    /**
     * 获取kvrocksOpenSubscribe
     *
     * @return 结果字符串
     */
    public static String kvrocksOpenSubscribe() {
        return text("shell.kvrocks.openSubscribe");
    }

    /**
     * 获取kvrocks键AlreadyExists
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksKeyAlreadyExists(String key) {
        return text("shell.alert.keyAlreadyExists", key);
    }

    /**
     * 获取kvrocksExpired键删除Confirm
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksExpiredKeyDeleteConfirm(String key) {
        return text("shell.kvrocks.expiredKeyDelete", key);
    }

    /**
     * 获取kvrocks删除键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksDeleteKeySuccess(String key) {
        return text("shell.kvrocks.deleteKey.success", key);
    }

    /**
     * 获取kvrocks删除键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksDeleteKeyFail(String key) {
        return text("shell.kvrocks.deleteKey.fail", key);
    }

    /**
     * 获取kvrocksHandle键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksHandleKeySuccess(String key) {
        return text("shell.kvrocks.handleKey.success", key);
    }

    /**
     * 获取kvrocksHandle键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksHandleKeyFail(String key) {
        return text("shell.kvrocks.handleKey.fail", key);
    }

    /**
     * 获取kvrocks移动键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksMoveKeySuccess(String key) {
        return text("shell.kvrocks.moveKey.success", key);
    }

    /**
     * 获取kvrocks移动键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksMoveKeyFail(String key) {
        return text("shell.kvrocks.moveKey.fail", key);
    }

    /**
     * 获取kvrocks复制键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksCopyKeySuccess(String key) {
        return text("shell.kvrocks.copyKey.success", key);
    }

    /**
     * 获取kvrocks复制键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String kvrocksCopyKeyFail(String key) {
        return text("shell.kvrocks.copyKey.fail", key);
    }

    /**
     * 获取kvrocks批次Summary
     *
     * @param success 参数
     * @param fail 参数
     * @return 结果字符串
     */
    public static String kvrocksBatchSummary(Object success, Object fail) {
        return text("shell.kvrocks.batchSummary", success, fail);
    }

    /**
     * 获取kvrocksFound
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String kvrocksFound(Object count) {
        return text("shell.kvrocks.found", count);
    }

    /**
     * 获取kvrocksUnsupported命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    public static String kvrocksUnsupportedCommand(String command) {
        return text("shell.kvrocks.unsupportedCommand", command);
    }

    /**
     * 获取kvrocksKeysCopied
     *
     * @param connect 参数
     * @param keys 参数
     * @param sourceDb 来源数据库
     * @param targetDb 目标数据库
     * @return 结果字符串
     */
    public static String kvrocksKeysCopied(String connect, Object keys, int sourceDb, int targetDb) {
        return text("shell.kvrocks.keysCopied", connect, keys, sourceDb, targetDb);
    }

    /**
     * 获取kvrocksTtlUpdated
     *
     * @param connect 参数
     * @param key 键
     * @param db 数据库
     * @param ttl 参数
     * @return 结果字符串
     */
    public static String kvrocksTtlUpdated(String connect, String key, int db, Long ttl) {
        return text("shell.kvrocks.ttlUpdated", connect, key, db, ttl);
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.hashFieldAdd
     *
     * @return 文本
     */
    public static String shellKVRocksTitleHashFieldAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.hashFieldAdd");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.hyLogElementsAdd
     *
     * @return 文本
     */
    public static String shellKVRocksTitleHyLogElementsAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.hyLogElementsAdd");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.key.add
     *
     * @return 文本
     */
    public static String shellKVRocksTitleKeyAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.key.add");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.key.batchOperation
     *
     * @return 文本
     */
    public static String shellKVRocksTitleKeyBatchOperation() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.key.batchOperation");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.key.ttlUpdate
     *
     * @return 文本
     */
    public static String shellKVRocksTitleKeyTtlUpdate() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.key.ttlUpdate");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.listRowAdd
     *
     * @return 文本
     */
    public static String shellKVRocksTitleListRowAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.listRowAdd");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.setMemberAdd
     *
     * @return 文本
     */
    public static String shellKVRocksTitleSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.setMemberAdd");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.streamMessageAdd
     *
     * @return 文本
     */
    public static String shellKVRocksTitleStreamMessageAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.streamMessageAdd");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.zSetCoordinateAdd
     *
     * @return 文本
     */
    public static String shellKVRocksTitleZSetCoordinateAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.zSetCoordinateAdd");
    }

    /**
     * 获取国际化文本：shell.kvrocks.title.zSetMemberAdd
     *
     * @return 文本
     */
    public static String shellKVRocksTitleZSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.kvrocks.title.zSetMemberAdd");
    }

    /**
     * 获取dragonfly添加Tip1
     *
     * @return 结果字符串
     */
    public static String dragonflyAddTip1() {
        return I18nResourceBundle.i18nString("shell.dragonfly.add.tip1");
    }

    /**
     * 获取dragonfly添加Tip2
     *
     * @return 结果字符串
     */
    public static String dragonflyAddTip2() {
        return I18nResourceBundle.i18nString("shell.dragonfly.add.tip2");
    }

    /**
     * 获取dragonfly添加Tip3
     *
     * @return 结果字符串
     */
    public static String dragonflyAddTip3() {
        return I18nResourceBundle.i18nString("shell.dragonfly.add.tip3");
    }

    /**
     * 获取dragonfly添加Tip4
     *
     * @return 结果字符串
     */
    public static String dragonflyAddTip4() {
        return I18nResourceBundle.i18nString("shell.dragonfly.add.tip4");
    }

    /**
     * 获取dragonfly批次Summary
     *
     * @param success 参数
     * @param fail 参数
     * @return 结果字符串
     */
    public static String dragonflyBatchSummary(Object success, Object fail) {
        return text("shell.dragonfly.batchSummary", success, fail);
    }

    /**
     * 获取dragonfly批次Tip3
     *
     * @return 结果字符串
     */
    public static String dragonflyBatchTip3() {
        return I18nResourceBundle.i18nString("shell.dragonfly.batch.tip3");
    }

    /**
     * 获取dragonfly批次Tip4
     *
     * @return 结果字符串
     */
    public static String dragonflyBatchTip4() {
        return I18nResourceBundle.i18nString("shell.dragonfly.batch.tip4");
    }

    /**
     * 获取dragonfly批次Tip5
     *
     * @return 结果字符串
     */
    public static String dragonflyBatchTip5() {
        return I18nResourceBundle.i18nString("shell.dragonfly.batch.tip5");
    }

    /**
     * 获取dragonfly批次Tip6
     *
     * @return 结果字符串
     */
    public static String dragonflyBatchTip6() {
        return I18nResourceBundle.i18nString("shell.dragonfly.batch.tip6");
    }

    /**
     * 获取dragonfly复制键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyCopyKeyFail(String key) {
        return text("shell.dragonfly.copyKey.fail", key);
    }

    /**
     * 获取dragonfly复制键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyCopyKeySuccess(String key) {
        return text("shell.dragonfly.copyKey.success", key);
    }

    /**
     * 获取dragonfly复制Tip1
     *
     * @return 结果字符串
     */
    public static String dragonflyCopyTip1() {
        return I18nResourceBundle.i18nString("shell.dragonfly.copy.tip1");
    }

    /**
     * 获取dragonfly删除键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyDeleteKeyFail(String key) {
        return text("shell.dragonfly.deleteKey.fail", key);
    }

    /**
     * 获取dragonfly删除键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyDeleteKeySuccess(String key) {
        return text("shell.dragonfly.deleteKey.success", key);
    }

    /**
     * 获取dragonflyExpired键删除Confirm
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyExpiredKeyDeleteConfirm(String key) {
        return text("shell.dragonfly.expiredKeyDelete", key);
    }

    /**
     * 获取dragonflyExport后缀
     *
     * @param fileType 文件类型
     * @return 结果字符串
     */
    public static String dragonflyExportSuffix(String fileType) {
        return text("shell.dragonfly.exportSuffix", fileType);
    }

    /**
     * 获取dragonflyFound
     *
     * @param count 数量
     * @return 结果字符串
     */
    public static String dragonflyFound(Object count) {
        return text("shell.dragonfly.found", count);
    }

    /**
     * 获取dragonflyHandle键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyHandleKeyFail(String key) {
        return text("shell.dragonfly.handleKey.fail", key);
    }

    /**
     * 获取dragonflyHandle键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyHandleKeySuccess(String key) {
        return text("shell.dragonfly.handleKey.success", key);
    }

    /**
     * 获取dragonfly键AlreadyExists
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyKeyAlreadyExists(String key) {
        return text("shell.alert.keyAlreadyExists", key);
    }

    /**
     * 获取dragonflyKeysCopied
     *
     * @param connect 参数
     * @param keys 参数
     * @param sourceDb 来源数据库
     * @param targetDb 目标数据库
     * @return 结果字符串
     */
    public static String dragonflyKeysCopied(String connect, Object keys, int sourceDb, int targetDb) {
        return text("shell.dragonfly.keysCopied", connect, keys, sourceDb, targetDb);
    }

    /**
     * 获取dragonfly键Tip9
     *
     * @return 结果字符串
     */
    public static String dragonflyKeyTip9() {
        return I18nResourceBundle.i18nString("shell.dragonfly.key.tip9");
    }

    /**
     * 获取dragonfly移动键Fail
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyMoveKeyFail(String key) {
        return text("shell.dragonfly.moveKey.fail", key);
    }

    /**
     * 获取dragonfly移动键Success
     *
     * @param key 键
     * @return 结果字符串
     */
    public static String dragonflyMoveKeySuccess(String key) {
        return text("shell.dragonfly.moveKey.success", key);
    }

    /**
     * 获取dragonfly移动Tip1
     *
     * @return 结果字符串
     */
    public static String dragonflyMoveTip1() {
        return I18nResourceBundle.i18nString("shell.dragonfly.move.tip1");
    }

    /**
     * 获取dragonfly移动Tip2
     *
     * @return 结果字符串
     */
    public static String dragonflyMoveTip2() {
        return I18nResourceBundle.i18nString("shell.dragonfly.move.tip2");
    }

    /**
     * 获取dragonflyOpenSubscribe
     *
     * @return 结果字符串
     */
    public static String dragonflyOpenSubscribe() {
        return text("shell.dragonfly.openSubscribe");
    }

    /**
     * 获取dragonflyTtlTip1
     *
     * @return 结果字符串
     */
    public static String dragonflyTtlTip1() {
        return I18nResourceBundle.i18nString("shell.dragonfly.ttl.tip1");
    }

    /**
     * 获取dragonflyTtlUpdated
     *
     * @param connect 参数
     * @param key 键
     * @param db 数据库
     * @param ttl 参数
     * @return 结果字符串
     */
    public static String dragonflyTtlUpdated(String connect, String key, int db, Long ttl) {
        return text("shell.dragonfly.ttlUpdated", connect, key, db, ttl);
    }

    /**
     * 获取dragonflyUnsupported命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    public static String dragonflyUnsupportedCommand(String command) {
        return text("shell.dragonfly.unsupportedCommand", command);
    }


    /**
     * 获取国际化文本：shell.dragonfly.title.hashFieldAdd
     *
     * @return 文本
     */
    public static String shellDragonflyTitleHashFieldAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.hashFieldAdd");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.hyLogElementsAdd
     *
     * @return 文本
     */
    public static String shellDragonflyTitleHyLogElementsAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.hyLogElementsAdd");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.key.add
     *
     * @return 文本
     */
    public static String shellDragonflyTitleKeyAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.key.add");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.key.batchOperation
     *
     * @return 文本
     */
    public static String shellDragonflyTitleKeyBatchOperation() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.key.batchOperation");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.key.ttlUpdate
     *
     * @return 文本
     */
    public static String shellDragonflyTitleKeyTtlUpdate() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.key.ttlUpdate");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.listRowAdd
     *
     * @return 文本
     */
    public static String shellDragonflyTitleListRowAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.listRowAdd");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.setMemberAdd
     *
     * @return 文本
     */
    public static String shellDragonflyTitleSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.setMemberAdd");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.streamMessageAdd
     *
     * @return 文本
     */
    public static String shellDragonflyTitleStreamMessageAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.streamMessageAdd");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.zSetCoordinateAdd
     *
     * @return 文本
     */
    public static String shellDragonflyTitleZSetCoordinateAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.zSetCoordinateAdd");
    }

    /**
     * 获取国际化文本：shell.dragonfly.title.zSetMemberAdd
     *
     * @return 文本
     */
    public static String shellDragonflyTitleZSetMemberAdd() {
        return I18nResourceBundle.i18nString("shell.dragonfly.title.zSetMemberAdd");
    }


}
