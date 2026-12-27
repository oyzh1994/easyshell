package cn.oyzh.easyshell.test;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.tty.zmodem.TtyZModemTtyConnector;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.ConnectionException;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.connection.channel.forwarded.SocketForwardingConnectListener;
import net.schmizz.sshj.connection.channel.forwarded.X11Forwarder;
import net.schmizz.sshj.transport.TransportException;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URISyntaxException;
import java.nio.charset.Charset;

/**
 * 基于 sshj 实现支持 X11 转发的 SSH 终端 JavaFX 测试应用
 *
 * @author oyzh
 * @since 2025-06-18
 */
public class ShellTerminalApp3 extends Application {

    private ShellTestTermWidget widget = new ShellTestTermWidget();
    private TextField inputField, hostField, userField;
    private TextField passField;

    private Session session;

    private Session.Shell channel;

    // private InputStream in;
    //
    private OutputStream out;

    /**
     * 连接
     */
    private void connect() {
        String host = hostField.getText();
        String user = userField.getText();
        String pass = passField.getText();

        // System.setProperty(org.slf4j.impl.SimpleLogger.DEFAULT_LOG_LEVEL_KEY, "DEBUG");

        try {
            SSHClient ssh = new SSHClient();
            // 禁用主机密钥验证（不推荐在生产环境使用）
            ssh.addHostKeyVerifier(new PromiscuousVerifier());

            ssh.connect(host, 22);
            ssh.authPassword(user, pass);

            //Connector connector1 = ConnectorFactory.getDefault().createConnector();
            //AgentProxy agentProxy = new AgentProxy(connector1);
            //Identity[] identities = agentProxy.getIdentities();
            //List<AuthMethod> authMethods = new ArrayList<>();
            //for (Identity identity : identities) {
            //    System.out.println(identity);
            //    authMethods.add(new AuthAgent(agentProxy, identity));
            //}
            //ssh.auth(user, new AuthAgent(agentProxy, identities[0]));

            session = ssh.startSession();

            InetSocketAddress address = new InetSocketAddress("127.0.0.1", 6010);
            X11Forwarder  forwarder= ssh.registerX11Forwarder(new SocketForwardingConnectListener(address));
            // 启用X11转发
            session.reqX11Forwarding("127.0.0.1", "", 0);

            session.allocateDefaultPTY();

            channel = session.startShell();

            // in = channel.getInputStream();
            out = channel.getOutputStream();

            ShellTestTtyConnector connector = widget.createTtyConnector(Charset.defaultCharset());
            connector.init(channel);
            TtyZModemTtyConnector adaptor = new TtyZModemTtyConnector(widget.getTerminal(), connector);
            this.widget.openSession(adaptor);
                    } catch (Exception e) {
            JulLog.error("Exception caught", e);
        }
    }

    /**
     * 发送CtrlC命令
     */
    private void sendCtrlCCommand() {
        inputField.clear();
        try {
            out.write(0x03);
            out.flush();
        } catch (IOException e) {
        }
    }

    /**
     * 发送Esc命令
     */
    private void sendEscCommand() {
        inputField.clear();
        try {
            out.write(27);
            out.flush();
        } catch (IOException e) {
        }
    }

    /**
     * 追加文本
     *
     * @param text 文本
     * @throws IOException 异常
     */
    private void appendText(String text) throws IOException {
        widget.getTtyConnector().write(text);
    }

    /**
     * 断开连接
     *
     * @throws TransportException 异常
     * @throws ConnectionException 异常
     */
    public void disconnect() throws TransportException, ConnectionException {
        if (channel != null)
            channel.close();
        if (session != null)
            session.close();
    }

    /**
     * 程序入口
     *
     * @param args 参数
     */
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {

        VBox root = new VBox();
        root.setSpacing(10);
        root.getChildren().add(hostField = new TextField());
        root.getChildren().add(userField = new TextField());
        root.getChildren().add(passField = new TextField());

        Button button = new Button("连接");
        button.setOnAction(event -> {
            connect();
        });
        Button button1 = new Button("断开");
        button1.setOnAction(event -> {
            try {
                disconnect();
            } catch (TransportException e) {
                throw new RuntimeException(e);
            } catch (ConnectionException e) {
                throw new RuntimeException(e);
            }
        });
        HBox box = new HBox(button, button1);
        root.getChildren().add(box);
        root.getChildren().add(inputField = new TextField());
        // Button button2 = new Button("发送");
        // button2.setOnAction(event -> {
        //    sendCommand();
        //});
        Button button3 = new Button("中断");
        button3.setOnAction(event -> {
            sendCtrlCCommand();
        });
        Button button4 = new Button("esc");
        button4.setOnAction(event -> {
            sendEscCommand();
        });
        HBox box1 = new HBox(button3, button4);
        root.getChildren().add(box1);

        root.getChildren().add(widget);
        widget.setPrefHeight(600);
        widget.setPrefWidth(800);

        userField.setText("root");
        passField.setText("user@147");
        hostField.setText("192.168.22.152");
        Scene scene = new Scene(root);
        primaryStage.setScene(scene);
        primaryStage.setTitle("SSH Terminal");
        primaryStage.show();

    }

    public static class SSHTerminalApp3Test {

        /**
         * 程序入口
         *
         * @param args 参数
         * @throws URISyntaxException 异常
         */
        public static void main(String[] args) throws URISyntaxException {
            ShellTerminalApp3.main(args);
        }

    }

}
