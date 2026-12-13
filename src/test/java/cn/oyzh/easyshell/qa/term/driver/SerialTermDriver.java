package cn.oyzh.easyshell.qa.term.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.term.AbstractTermDriver;
import cn.oyzh.easyshell.serial.ShellSerialClient;
import cn.oyzh.easyshell.serial.ShellSerialTtyConnector;
import cn.oyzh.fx.tty.TtyStreamConnector;

/**
 * 串口协议适配器。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class SerialTermDriver extends AbstractTermDriver {

    @Override
    public String id() {
        return "serial";
    }

    @Override
    public String type() {
        return "serial";
    }

    @Override
    public ShellConnect newConnect() {
        ShellConnect connect = super.newConnect();
        connect.setSerialPortName("/dev/ttyQA0");
        connect.setSerialBaudRate(9600);
        connect.setSerialNumDataBits(8);
        connect.setSerialNumStopBits(1);
        connect.setSerialParityBits(0);
        connect.setSerialFlowControl(0);
        return connect;
    }

    @Override
    public boolean matchesType(ShellConnect connect) {
        return connect.isSerialType();
    }

    @Override
    public Class<? extends ShellBaseClient> clientClass() {
        return ShellSerialClient.class;
    }

    @Override
    public String ttyName() {
        return "serial-tty";
    }

    @Override
    public TtyStreamConnector newConnector(ShellBaseClient client) {
        return new ShellSerialTtyConnector((ShellSerialClient) client);
    }

    @Override
    public boolean supportsSerialData() {
        return true;
    }
}
