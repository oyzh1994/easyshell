package cn.oyzh.easyshell;

import cn.oyzh.common.system.ImeEnv;

/**
 * 程序启动器
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class EasyShellBootstrap {

    /**
     * 程序主入口
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        // 必须早于 JavaFX toolkit 初始化，否则 GTK 输入法模块已读取环境变量
        ImeEnv.install();
        EasyShellApp.main(args);
    }
}
