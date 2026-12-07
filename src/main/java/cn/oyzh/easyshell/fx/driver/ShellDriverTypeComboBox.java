package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入驱动的目标类型下拉框。
 *
 * <p>既包含数据库类型，也包含清单里声明的协议协议驱动（MongoDB、Redis、S3 等），
 * 这样导入本地 jar 时可以直接指定协议目标。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverTypeComboBox extends FXComboBox<ShellDriverTypeChoice> {

    /**
     * 构造ShellDriverTypeComboBox实例
     */
    public ShellDriverTypeComboBox() {
        List<ShellDriverTypeChoice> items = new ArrayList<>();
        for (String type : ShellJdbcDriverContext.SUPPORTED_TYPES) {
            items.add(new ShellDriverTypeChoice(ShellDriverTypeChoice.Kind.JDBC, type, type));
        }
        for (DriverPackage driverPackage : ShellProtocolDriverRegistry.INSTANCE.drivers()) {
            String protocols = String.join("/", driverPackage.getProtocols());
            items.add(new ShellDriverTypeChoice(ShellDriverTypeChoice.Kind.PROTOCOL,
                    driverPackage.getId(),
                    driverPackage.displayName() + "  ·  " + protocols));
        }
        if (!items.isEmpty()) {
            this.addItems(items.toArray(ShellDriverTypeChoice[]::new));
            this.value(items.getFirst());
        }
    }

    /**
     * 按数据库类型选中对应选项。
     *
     * @param type 数据库类型
     */
    public void selectJdbc(String type) {
        if (type == null) {
            return;
        }
        for (ShellDriverTypeChoice item : this.getItems()) {
            if (!item.isProtocol() && type.equalsIgnoreCase(item.value())) {
                this.value(item);
                return;
            }
        }
    }
}
