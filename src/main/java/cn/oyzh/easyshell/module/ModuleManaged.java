package cn.oyzh.easyshell.module;

/**
 * 可卸载模块实例：由模块实现类持有租约，并在关闭时归还。
 *
 * <p>模块内的客户端、标签页等实例在创建完成后由
 * {@link ShellProtocolModules} 调用 {@link #onModuleLease(ModuleLease)} 绑定租约；
 * 实例销毁或连接关闭时必须关闭租约，否则模块加载器不会进入空闲回收。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public interface ModuleManaged {

    /**
     * 绑定模块租约。
     *
     * @param lease 模块租约
     */
    void onModuleLease(ModuleLease lease);
}
