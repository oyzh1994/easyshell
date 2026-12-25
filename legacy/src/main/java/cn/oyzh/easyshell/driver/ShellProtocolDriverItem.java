// 已由统一的驱动列表取代（ShellDriverItem / ShellDriverUnifiedTableView /
// ShellDriverActionTableColumn / ShellDriverTagTableColumn），驱动页不再区分
// JDBC 与协议两张表。整段注释保留，待功能稳定后统一清理。
// package cn.oyzh.easyshell.driver;
//
// import cn.oyzh.common.driver.DriverPackage;
// import cn.oyzh.common.driver.DriverVersionCheck;
// import cn.oyzh.common.driver.DriverVersionStatus;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
//
// import java.util.List;
//
// /**
//  * 协议驱动列表行。
//  *
//  * @author oyzh
//  * @since 2026-12-07
//  */
// public class ShellProtocolDriverItem {
//
//     /**
//      * 驱动包。
//      */
//     private final DriverPackage driverPackage;
//
//     /**
//      * 版本一致性结论。
//      */
//     private final DriverVersionCheck check;
//
//     /**
//      * 构造ShellProtocolDriverItem实例
//      *
//      * @param driverPackage 驱动包
//      * @param check         版本一致性结论
//      */
//     public ShellProtocolDriverItem(DriverPackage driverPackage, DriverVersionCheck check) {
//         this.driverPackage = driverPackage;
//         this.check = check;
//     }
//
//     /**
//      * 获取Driver包
//      *
//      * @return 获取到的Driver包
//      */
//     public DriverPackage getDriverPackage() {
//         return this.driverPackage;
//     }
//
//     /**
//      * 获取版本一致性结论
//      *
//      * @return 获取到的版本一致性结论
//      */
//     public DriverVersionCheck getCheck() {
//         return this.check;
//     }
//
//     /**
//      * 获取名称
//      *
//      * @return 获取到的名称
//      */
//     public String getName() {
//         return this.driverPackage == null ? "" : this.driverPackage.displayName();
//     }
//
//     /**
//      * 获取协议列表
//      *
//      * @return 获取到的协议列表
//      */
//     public List<String> getProtocols() {
//         return this.driverPackage == null ? List.of() : this.driverPackage.getProtocols();
//     }
//
//     /**
//      * 获取绑定版本
//      *
//      * @return 获取到的绑定版本
//      */
//     public String getExpected() {
//         String expected = this.check == null ? null : this.check.expected();
//         return StringUtil.isBlank(expected) ? "--" : expected;
//     }
//
//     /**
//      * 获取实际版本
//      *
//      * @return 获取到的实际版本
//      */
//     public String getInstalled() {
//         if (this.check != null && StringUtil.isNotBlank(this.check.installed())) {
//             return this.check.installed();
//         }
//         if (this.check != null && this.check.status() == DriverVersionStatus.BUNDLED) {
//             return this.getExpected();
//         }
//         return "--";
//     }
//
//     /**
//      * 获取状态文本
//      *
//      * @return 获取到的状态文本
//      */
//     public String getStatusText() {
//         return this.check == null ? ""
//                 : ShellProtocolDriverGuard.statusText(this.check.status());
//     }
//
//     /**
//      * 获取状态
//      *
//      * @return 获取到的状态
//      */
//     public DriverVersionStatus getStatus() {
//         return this.check == null ? DriverVersionStatus.UNCHECKED : this.check.status();
//     }
//
//     /**
//      * 判断是否需要关注
//      *
//      * @return 需要关注返回 true
//      */
//     public boolean isNeedsAttention() {
//         return ShellProtocolDriverGuard.needsAttention(this.check);
//     }
//
//     /**
//      * 获取状态说明
//      *
//      * @return 获取到的状态说明
//      */
//     public String getStatusTip() {
//         return this.check == null ? "" : this.check.describe();
//     }
//
//     /**
//      * 获取备注
//      *
//      * @return 获取到的备注
//      */
//     public String getNotes() {
//         return this.driverPackage == null ? "" : this.driverPackage.getNotes();
//     }
//
//     /**
//      * 获取坐标
//      *
//      * @return 获取到的坐标
//      */
//     public String getMaven() {
//         return this.driverPackage == null ? "" : this.driverPackage.getMaven();
//     }
//
//     /**
//      * 是否可以从仓库安装或更新。
//      *
//      * @return 支持返回 true
//      */
//     public boolean isInstallable() {
//         return this.driverPackage != null && this.driverPackage.isAutoDownload();
//     }
//
//     /**
//      * 获取安装动作文案。
//      *
//      * <p>没有外部驱动包时是「安装」；版本偏低或无法识别时是「更新」；
//      * 已一致或高于期望时是「重新安装」，用于覆盖被替换过的 jar。</p>
//      *
//      * @return 获取到的安装动作文案
//      */
//     public String getInstallText() {
//         if (this.check == null) {
//             return ShellI18nHelper.driverInstall();
//         }
//         return switch (this.check.status()) {
//             case BUNDLED, MISSING -> ShellI18nHelper.driverInstall();
//             case OUTDATED, UNKNOWN_VERSION -> ShellI18nHelper.driverProtocolUpdate();
//             case MATCH, NEWER, UNCHECKED -> ShellI18nHelper.driverProtocolReinstall();
//         };
//     }
// }
//
