package cn.oyzh.easyshell.fx.serial;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import com.fazecast.jSerialComm.SerialPort;

/**
 * 串口名称输入框
 *
 * @author oyzh
 * @since 2025-04-24
 */
public class ShellSerialPortNameTextFiled extends SelectTextFiled<String> {

    {
        SerialPort[] ports = SerialPort.getCommPorts();
        for (SerialPort port : ports) {
            this.addItem(port.getSystemPortName());
        }
        if (ArrayUtil.isNotEmpty(ports)) {
            this.setText(ports[0].getSystemPortName());
        }
    }
}
