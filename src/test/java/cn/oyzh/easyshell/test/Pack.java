package cn.oyzh.easyshell.test;

import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.pkg.PackCost;
import cn.oyzh.pkg.Packer;
import cn.oyzh.pkg.config.PackConfig;
import cn.oyzh.pkg.jar.JarConfig;
import cn.oyzh.pkg.woa.WoaUtil;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 项目安装包打包的验证
 *
 * @author oyzh
 * @since 2025-03-09
 */
public class Pack {

    //    private boolean woa = OSUtil.isWindows() && OSUtil.isAarch64();

    private boolean appImage = false;

    private boolean githubAction = false;

    /**
     * 获取Project路径
     *
     * @return 获取到的Project路径
     */
    private String getProjectPath() {
        String projectPath = getClass().getResource("").getPath();
        if (OSUtil.isWindows()) {
            projectPath = projectPath.substring(1, projectPath.indexOf("/target/"));
        } else {
            projectPath = projectPath.substring(0, projectPath.indexOf("/target/"));
        }
        return projectPath;
    }

    /**
     * 获取Pkg路径
     *
     * @return 获取到的Pkg路径
     */
    private String getPkgPath() {
        try {
            String projectPath = Packer.class.getResource("").getPath();
            if (OSUtil.isWindows()) {
                projectPath = projectPath.substring(1, projectPath.indexOf("/target/"));
            } else {
                projectPath = projectPath.substring(0, projectPath.indexOf("/target/"));
            }
            return projectPath;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /**
     * 获取Package路径
     *
     * @return 获取到的Package路径
     */
    private String getPackagePath() {
        return this.getProjectPath() + "/package/";
    }

    //    private String getGithubPath() {
    //        return this.getProjectPath() + "/dist/";
    //    }
    //
    //    private String getTargetDestPath() {
    //        return this.getProjectPath() + "/target/dest";
    //    }

    /**
     * 执行winexe处理
     *
     * @throws Exception 异常
     */
    @Test
    public void win_exe() throws Exception {
        String packagePath = this.getPackagePath();
        String win_pack_config = packagePath + "/win_exe.toml";
        this.pack(win_pack_config);
    }

    /**
     * 执行winmsi处理
     *
     * @throws Exception 异常
     */
    @Test
    public void win_msi() throws Exception {
        String packagePath = this.getPackagePath();
        String win_pack_config = packagePath + "/win_msi.toml";
        this.pack(win_pack_config);
    }

    /**
     * 执行win图片处理
     *
     * @throws Exception 异常
     */
    @Test
    public void win_image() throws Exception {
        String packagePath = this.getPackagePath();
        String win_pack_config = packagePath + "/win_image.toml";
        this.pack(win_pack_config);
    }

    /**
     * 执行linuxdeb处理
     *
     * @throws Exception 异常
     */
    @Test
    public void linux_deb() throws Exception {
        String packagePath = this.getPackagePath();
        String linux_pack_config = packagePath + "/linux_deb.toml";
        this.pack(linux_pack_config);
    }

    /**
     * 执行linuxrpm处理
     *
     * @throws Exception 异常
     */
    @Test
    public void linux_rpm() throws Exception {
        String packagePath = this.getPackagePath();
        String linux_pack_config = packagePath + "/linux_rpm.toml";
        this.pack(linux_pack_config);
    }

    /**
     * 执行linux图片处理
     *
     * @throws Exception 异常
     */
    @Test
    public void linux_image() throws Exception {
        String packagePath = this.getPackagePath();
        String linux_pack_config = packagePath + "/linux_image.toml";
        this.pack(linux_pack_config);
    }

    /**
     * 执行linuxApp图片处理
     *
     * @throws Exception 异常
     */
    @Test
    public void linux_AppImage() throws Exception {
        String packagePath = this.getPackagePath();
        String linux_pack_config = packagePath + "/linux_AppImage.toml";
        this.appImage = true;
        this.pack(linux_pack_config);
    }

    /**
     * 执行macosdmg处理
     *
     * @throws Exception 异常
     */
    @Test
    public void macos_dmg() throws Exception {
        String packagePath = this.getPackagePath();
        String macos_pack_config = packagePath + "/macos_dmg.toml";
        this.pack(macos_pack_config);
    }

    /**
     * 执行macospkg处理
     *
     * @throws Exception 异常
     */
    @Test
    public void macos_pkg() throws Exception {
        String packagePath = this.getPackagePath();
        String macos_pack_config = packagePath + "/macos_pkg.toml";
        this.pack(macos_pack_config);
    }

    /**
     * 执行macos图片处理
     *
     * @throws Exception 异常
     */
    @Test
    public void macos_image() throws Exception {
        String packagePath = this.getPackagePath();
        String macos_pack_config = packagePath + "/macos_image.toml";
        this.pack(macos_pack_config);
    }

    /**
     * 执行打包
     *
     * @param platform_config 平台打包配置
     * @throws Exception 异常
     */
    private void pack(String platform_config) throws Exception {
        Map<String, Object> properties = new HashMap<>();
        // 打包工程路径
        String pkgPath = this.getPkgPath();
        if (pkgPath != null) {
            properties.put(PackCost.PKG_PATH, pkgPath);
        }
        // 项目路径
        String projectPath = this.getProjectPath();
        properties.put(PackCost.PROJECT_PATH, projectPath);
        Packer packer = new Packer();
        //        // windows on arm处理
        //        if (this.woa) {
        //            packer.registerWoaHandler();
        //        }
        // appImage处理
        if (this.appImage) {
            packer.registerAppImageHandler();
        }
        // github action处理
        if (this.githubAction) {
            //            String githubPath = this.getGithubPath();
            ////            properties.put(PackCost.GITHUB_DIST, githubPath);
            ////            packer.registerGitHubHandler();
            ////            // 覆盖dest设置
            ////            String targetDestPath = this.getTargetDestPath();
            ////            properties.put(PackCost.DEST, targetDestPath);
            packer.steupGitHub(properties);
        }
        packer.registerProjectHandler();
        //        packer.registerJdepsHandler();
        String packagePath = this.getPackagePath();
        String pack_config = packagePath + "/main.toml";
        // 配置回调
        Consumer<PackConfig> callback = config -> {
            // woa环境特殊处理
            if (WoaUtil.isWoa()) {
                JarConfig jarConfig = config.getJarConfig();
                // 默认开启部分优化
                if (jarConfig != null && jarConfig.isEnable()) {
                    jarConfig.setJavafxOptimize(true);
                }
            }
            // ci环境特殊处理
            if (SystemUtil.isCIEnv()) {
                JarConfig jarConfig = config.getJarConfig();
                // 默认开启部分优化
                if (jarConfig != null && jarConfig.isEnable()) {
                    jarConfig.setCompact(true);
                    jarConfig.setJavafxOptimize(true);
                }
                // ci环境用系统的appimagetool
                config.setAppImageRuntime(null);
            }
        };
        packer.pack(pack_config, platform_config, properties, callback);
    }

    /**
     * 程序入口
     *
     * @param args 参数
     * @throws Exception 异常
     */
    public static void main(String[] args) throws Exception {
        String packTypes = null;
        if (args.length > 0) {
            packTypes = args[0];
        }
        if (packTypes == null) {
            throw new NullPointerException("packTypes");
        }
        Pack pack = new Pack();
        //        pack.githubAction = true;
        pack.githubAction = SystemUtil.isCIEnv();
        String[] types = packTypes.split(",");
        for (String packType : types) {
            // 每次都按当前打包类型重置标记，避免多类型连续打包时状态残留
            pack.appImage = StringUtil.equalsIgnoreCase(packType, "linux_AppImage");
            if (StringUtil.equalsIgnoreCase(packType, "macos_pkg")) {
                pack.macos_pkg();
            } else if (StringUtil.equalsIgnoreCase(packType, "macos_dmg")) {
                pack.macos_dmg();
            } else if (StringUtil.equalsIgnoreCase(packType, "macos_image")) {
                pack.macos_image();
            } else if (StringUtil.equalsIgnoreCase(packType, "linux_deb")) {
                pack.linux_deb();
            } else if (StringUtil.equalsIgnoreCase(packType, "linux_rpm")) {
                pack.linux_rpm();
            } else if (StringUtil.equalsIgnoreCase(packType, "linux_image")) {
                pack.linux_image();
            } else if (StringUtil.equalsIgnoreCase(packType, "linux_AppImage")) {
                pack.linux_AppImage();
            } else if (StringUtil.equalsIgnoreCase(packType, "windows_exe")) {
                pack.win_exe();
            } else if (StringUtil.equalsIgnoreCase(packType, "windows_msi")) {
                pack.win_msi();
            } else if (StringUtil.equalsIgnoreCase(packType, "windows_image")) {
                pack.win_image();
            } else {
                throw new RuntimeException("unknown packType:" + packType);
            }
        }
    }

    public static class PackStarter {

        /**
         * 程序入口
         *
         * @param args 参数
         * @throws Exception 异常
         */
        public static void main(String[] args) throws Exception {
            // Pack.main(new String[]{"macos_image"});
            Pack.main(new String[]{"windows_image"});
            // Pack.main(new String[]{"windows_msi"});
            //Pack.main(new String[]{"macos_pkg"});
        }

    }
}
