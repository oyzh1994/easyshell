package cn.oyzh.easyshell.util;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.AboutController;
import cn.oyzh.easyshell.controller.MainController;
import cn.oyzh.easyshell.controller.SettingController;
import cn.oyzh.easyshell.controller.connect.ShellAddConnectGuidController;
import cn.oyzh.easyshell.controller.connect.db2.ShellAddDb2ConnectController;
import cn.oyzh.easyshell.controller.connect.db2.ShellUpdateDb2ConnectController;
import cn.oyzh.easyshell.controller.connect.dameng.ShellAddDamengConnectController;
import cn.oyzh.easyshell.controller.connect.firebird.ShellAddFirebirdConnectController;
import cn.oyzh.easyshell.controller.connect.iris.ShellAddIrisConnectController;
import cn.oyzh.easyshell.controller.connect.iris.ShellUpdateIrisConnectController;
import cn.oyzh.easyshell.controller.connect.firebird.ShellUpdateFirebirdConnectController;
import cn.oyzh.easyshell.controller.connect.dameng.ShellUpdateDamengConnectController;
import cn.oyzh.easyshell.controller.connect.generic.ShellUpdateGenericConnectController;
// FTP 连接编辑窗口改由模块加载器打开，共享类不再直接引用窗口控制器类
//import cn.oyzh.easyshell.controller.connect.ftp.ShellAddFTPConnectController;
//import cn.oyzh.easyshell.controller.connect.ftp.ShellUpdateFTPConnectController;
import cn.oyzh.easyshell.controller.connect.http.ShellAddHttpConnectController;
import cn.oyzh.easyshell.controller.connect.http.ShellUpdateHttpConnectController;
import cn.oyzh.easyshell.controller.connect.local.ShellAddLocalConnectController;
import cn.oyzh.easyshell.controller.connect.local.ShellUpdateLocalConnectController;
import cn.oyzh.easyshell.controller.connect.wsl.ShellAddWslConnectController;
import cn.oyzh.easyshell.controller.connect.wsl.ShellUpdateWslConnectController;
import cn.oyzh.easyshell.controller.connect.mariadb.ShellAddMariadbConnectController;
import cn.oyzh.easyshell.controller.connect.mariadb.ShellUpdateMariadbConnectController;
import cn.oyzh.easyshell.controller.connect.oceanbase.ShellAddOceanbaseConnectController;
import cn.oyzh.easyshell.controller.connect.oceanbase.ShellUpdateOceanbaseConnectController;
import cn.oyzh.easyshell.controller.connect.polardbx.ShellAddPolardbxConnectController;
import cn.oyzh.easyshell.controller.connect.polardbx.ShellUpdatePolardbxConnectController;
import cn.oyzh.easyshell.controller.connect.mongo.ShellAddMongoConnectController;
import cn.oyzh.easyshell.controller.connect.mongo.ShellUpdateMongoConnectController;
import cn.oyzh.easyshell.controller.connect.mosh.ShellAddMoshConnectController;
import cn.oyzh.easyshell.controller.connect.mosh.ShellUpdateMoshConnectController;
import cn.oyzh.easyshell.controller.connect.mysql.ShellAddMysqlConnectController;
import cn.oyzh.easyshell.controller.connect.tidb.ShellAddTidbConnectController;
import cn.oyzh.easyshell.controller.connect.dolt.ShellAddDoltConnectController;
import cn.oyzh.easyshell.controller.connect.greatsql.ShellAddGreatsqlConnectController;
import cn.oyzh.easyshell.controller.connect.mysql.ShellUpdateMysqlConnectController;
import cn.oyzh.easyshell.controller.connect.tidb.ShellUpdateTidbConnectController;
import cn.oyzh.easyshell.controller.connect.dolt.ShellUpdateDoltConnectController;
import cn.oyzh.easyshell.controller.connect.greatsql.ShellUpdateGreatsqlConnectController;
import cn.oyzh.easyshell.controller.connect.oracle.ShellAddOracleConnectController;
import cn.oyzh.easyshell.controller.connect.oracle.ShellUpdateOracleConnectController;
import cn.oyzh.easyshell.controller.connect.opengauss.ShellAddOpenGaussConnectController;
import cn.oyzh.easyshell.controller.connect.opengauss.ShellUpdateOpenGaussConnectController;
import cn.oyzh.easyshell.controller.connect.kingbase.ShellAddKingbaseConnectController;
import cn.oyzh.easyshell.controller.connect.cockroachdb.ShellAddCockroachDBConnectController;
import cn.oyzh.easyshell.controller.connect.cockroachdb.ShellUpdateCockroachDBConnectController;
import cn.oyzh.easyshell.controller.connect.kingbase.ShellUpdateKingbaseConnectController;
import cn.oyzh.easyshell.controller.connect.postgresql.ShellAddPostgresqlConnectController;
import cn.oyzh.easyshell.controller.connect.postgresql.ShellUpdatePostgresqlConnectController;
import cn.oyzh.easyshell.controller.connect.sqlserver.ShellAddSqlServerConnectController;
import cn.oyzh.easyshell.controller.connect.sqlserver.ShellUpdateSqlServerConnectController;
import cn.oyzh.easyshell.controller.connect.rdp.ShellAddRDPConnectController;
import cn.oyzh.easyshell.controller.connect.rdp.ShellUpdateRDPConnectController;
import cn.oyzh.easyshell.controller.connect.redis.ShellAddRedisConnectController;
import cn.oyzh.easyshell.controller.connect.valkey.ShellAddValkeyConnectController;
import cn.oyzh.easyshell.controller.connect.redis.ShellUpdateRedisConnectController;
import cn.oyzh.easyshell.controller.connect.valkey.ShellUpdateValkeyConnectController;
import cn.oyzh.easyshell.controller.connect.tendis.ShellAddTendisConnectController;
import cn.oyzh.easyshell.controller.connect.tendis.ShellUpdateTendisConnectController;
import cn.oyzh.easyshell.controller.connect.garnet.ShellAddGarnetConnectController;
import cn.oyzh.easyshell.controller.connect.garnet.ShellUpdateGarnetConnectController;
import cn.oyzh.easyshell.controller.connect.kvrocks.ShellAddKVRocksConnectController;
import cn.oyzh.easyshell.controller.connect.kvrocks.ShellUpdateKVRocksConnectController;
import cn.oyzh.easyshell.controller.connect.dragonfly.ShellAddDragonflyConnectController;
import cn.oyzh.easyshell.controller.connect.dragonfly.ShellUpdateDragonflyConnectController;
import cn.oyzh.easyshell.controller.connect.rlogin.ShellAddRLoginConnectController;
import cn.oyzh.easyshell.controller.connect.rlogin.ShellUpdateRLoginConnectController;
import cn.oyzh.easyshell.controller.connect.rsh.ShellAddRshConnectController;
import cn.oyzh.easyshell.controller.connect.rsh.ShellUpdateRshConnectController;
import cn.oyzh.easyshell.controller.connect.s3.ShellAddS3ConnectController;
import cn.oyzh.easyshell.controller.connect.s3.ShellUpdateS3ConnectController;
import cn.oyzh.easyshell.controller.connect.serial.ShellAddSerialConnectController;
import cn.oyzh.easyshell.controller.connect.serial.ShellUpdateSerialConnectController;
import cn.oyzh.easyshell.controller.connect.sftp.ShellAddSFTPConnectController;
import cn.oyzh.easyshell.controller.connect.sftp.ShellUpdateSFTPConnectController;
// SMB 连接编辑窗口改由模块加载器打开，共享类不再直接引用窗口控制器类
//import cn.oyzh.easyshell.controller.connect.smb.ShellAddSMBConnectController;
//import cn.oyzh.easyshell.controller.connect.smb.ShellUpdateSMBConnectController;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.easyshell.module.ShellProtocolModules;
import cn.oyzh.easyshell.controller.connect.ssh.ShellAddSSHConnectController;
import cn.oyzh.easyshell.controller.connect.ssh.ShellUpdateSSHConnectController;
import cn.oyzh.easyshell.controller.connect.jdbc.ShellAddJdbcConnectController;
import cn.oyzh.easyshell.controller.connect.jdbc.ShellUpdateJdbcConnectController;
import cn.oyzh.easyshell.controller.connect.access.ShellAddAccessConnectController;
import cn.oyzh.easyshell.controller.connect.duckdb.ShellAddDuckdbConnectController;
import cn.oyzh.easyshell.controller.connect.questdb.ShellAddQuestdbConnectController;
import cn.oyzh.easyshell.controller.connect.hive.ShellAddHiveConnectController;
import cn.oyzh.easyshell.controller.connect.trino.ShellAddTrinoConnectController;
import cn.oyzh.easyshell.controller.connect.trino.ShellUpdateTrinoConnectController;
import cn.oyzh.easyshell.controller.connect.hive.ShellUpdateHiveConnectController;
import cn.oyzh.easyshell.controller.connect.questdb.ShellUpdateQuestdbConnectController;
import cn.oyzh.easyshell.controller.connect.influxdb.ShellAddInfluxdbConnectController;
import cn.oyzh.easyshell.controller.connect.influxdb.ShellUpdateInfluxdbConnectController;
import cn.oyzh.easyshell.controller.connect.duckdb.ShellUpdateDuckdbConnectController;
import cn.oyzh.easyshell.controller.connect.clickhouse.ShellAddClickhouseConnectController;
import cn.oyzh.easyshell.controller.connect.tdengine.ShellAddTdengineConnectController;
import cn.oyzh.easyshell.controller.connect.tdengine.ShellUpdateTdengineConnectController;
import cn.oyzh.easyshell.controller.connect.clickhouse.ShellUpdateClickhouseConnectController;
import cn.oyzh.easyshell.controller.connect.cratedb.ShellAddCrateDBConnectController;
import cn.oyzh.easyshell.controller.connect.cratedb.ShellUpdateCrateDBConnectController;
import cn.oyzh.easyshell.controller.connect.phoenix.ShellAddPhoenixConnectController;
import cn.oyzh.easyshell.controller.connect.phoenix.ShellUpdatePhoenixConnectController;
import cn.oyzh.easyshell.controller.connect.access.ShellUpdateAccessConnectController;
import cn.oyzh.easyshell.controller.connect.sqlite.ShellAddSqliteConnectController;
import cn.oyzh.easyshell.controller.connect.sqlite.ShellUpdateSqliteConnectController;
import cn.oyzh.easyshell.controller.connect.h2.ShellAddH2ConnectController;
import cn.oyzh.easyshell.controller.connect.derby.ShellAddDerbyConnectController;
import cn.oyzh.easyshell.controller.connect.h2.ShellUpdateH2ConnectController;
import cn.oyzh.easyshell.controller.connect.hsqldb.ShellAddHsqldbConnectController;
import cn.oyzh.easyshell.controller.connect.hsqldb.ShellUpdateHsqldbConnectController;
import cn.oyzh.easyshell.controller.connect.derby.ShellUpdateDerbyConnectController;
import cn.oyzh.easyshell.controller.connect.telnet.ShellAddTelnetConnectController;
import cn.oyzh.easyshell.controller.connect.telnet.ShellUpdateTelnetConnectController;
import cn.oyzh.easyshell.controller.connect.vnc.ShellAddVNCConnectController;
import cn.oyzh.easyshell.controller.connect.vnc.ShellUpdateVNCConnectController;
// Webdav 连接编辑窗口改由模块加载器打开，共享类不再直接引用窗口控制器类
//import cn.oyzh.easyshell.controller.connect.webdav.ShellAddWebdavConnectController;
//import cn.oyzh.easyshell.controller.connect.webdav.ShellUpdateWebdavConnectController;
import cn.oyzh.easyshell.controller.connect.etcd.ShellAddEtcdConnectController;
import cn.oyzh.easyshell.controller.connect.memcached.ShellAddMemcachedConnectController;
import cn.oyzh.easyshell.controller.connect.memcached.ShellUpdateMemcachedConnectController;
import cn.oyzh.easyshell.controller.connect.etcd.ShellUpdateEtcdConnectController;
import cn.oyzh.easyshell.controller.connect.mqtt.ShellAddMqttConnectController;
import cn.oyzh.easyshell.controller.connect.mqtt.ShellUpdateMqttConnectController;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.controller.connect.zk.ShellAddZKConnectController;
import cn.oyzh.easyshell.controller.connect.zk.ShellUpdateZKConnectController;
import cn.oyzh.easyshell.controller.data.ShellDataExportController;
import cn.oyzh.easyshell.controller.data.ShellDataImportController;
import cn.oyzh.easyshell.controller.docker.ShellDockerCommitController;
import cn.oyzh.easyshell.controller.docker.ShellDockerImageHistoryController;
import cn.oyzh.easyshell.controller.docker.ShellDockerInfoController;
import cn.oyzh.easyshell.controller.docker.ShellDockerInspectController;
import cn.oyzh.easyshell.controller.docker.ShellDockerLogsController;
import cn.oyzh.easyshell.controller.docker.ShellDockerPortController;
import cn.oyzh.easyshell.controller.docker.ShellDockerResourceController;
import cn.oyzh.easyshell.controller.docker.ShellDockerRunController;
import cn.oyzh.easyshell.controller.docker.ShellDockerSaveController;
import cn.oyzh.easyshell.controller.docker.ShellDockerTagController;
import cn.oyzh.easyshell.controller.docker.ShellDockerVersionController;
import cn.oyzh.easyshell.controller.driver.ShellDriverController;
import cn.oyzh.easyshell.controller.file.ShellFileEditController;
import cn.oyzh.easyshell.controller.file.ShellFileErrorController;
import cn.oyzh.easyshell.controller.file.ShellFileInfoController;
import cn.oyzh.easyshell.controller.file.ShellFileManageController;
import cn.oyzh.easyshell.controller.file.ShellFilePermissionController;
import cn.oyzh.easyshell.controller.file.ShellFilePkgUploadController;
import cn.oyzh.easyshell.controller.file.ShellFileTransportController;
import cn.oyzh.easyshell.controller.file.ShellFileViewController;
import cn.oyzh.easyshell.controller.llm.ShellLLMFileViewController;
import cn.oyzh.easyshell.controller.jump.ShellAddHostController;
import cn.oyzh.easyshell.controller.jump.ShellAddJumpController;
import cn.oyzh.easyshell.controller.jump.ShellUpdateJumpController;
import cn.oyzh.easyshell.controller.login.ShellAddLoginScriptController;
import cn.oyzh.easyshell.controller.login.ShellUpdateLoginScriptController;
import cn.oyzh.easyshell.controller.key.ShellAddKeyController;
import cn.oyzh.easyshell.controller.key.ShellCopyIdKeyController;
import cn.oyzh.easyshell.controller.key.ShellImportKeyController;
import cn.oyzh.easyshell.controller.key.ShellUpdateKeyController;
import cn.oyzh.easyshell.controller.llm.ShellLLMAddProviderController;
import cn.oyzh.easyshell.controller.llm.ShellLLMAddMcpServerController;
import cn.oyzh.easyshell.controller.llm.ShellLLMAddPromptController;
import cn.oyzh.easyshell.controller.llm.ShellLLMAddSkillController;
import cn.oyzh.easyshell.controller.llm.ShellLLMProviderListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMAddModelController;
import cn.oyzh.easyshell.controller.llm.ShellLLMModelListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMUpdateModelController;
import cn.oyzh.easyshell.controller.llm.ShellLLMMcpServerListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMMcpImportController;
import cn.oyzh.easyshell.controller.llm.ShellLLMPromptListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMSkillListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMSessionListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMUpdateProviderController;
import cn.oyzh.easyshell.controller.llm.ShellLLMUpdateMcpServerController;
import cn.oyzh.easyshell.controller.llm.ShellLLMUpdatePromptController;
import cn.oyzh.easyshell.controller.llm.ShellLLMUpdateSkillController;
import cn.oyzh.easyshell.controller.s3.ShellS3AddBucketController;
import cn.oyzh.easyshell.controller.s3.ShellS3ShareFileController;
import cn.oyzh.easyshell.controller.s3.ShellS3UpdateBucketController;
import cn.oyzh.easyshell.controller.snippet.ShellSnippetController;
import cn.oyzh.easyshell.controller.split.ShellSplitGuidController;
import cn.oyzh.easyshell.controller.ssh.ShellSSHAuthController;
import cn.oyzh.easyshell.controller.tool.ShellToolController;
import cn.oyzh.easyshell.controller.tunneling.ShellAddTunnelingController;
import cn.oyzh.easyshell.controller.tunneling.ShellUpdateTunnelingController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellKey;
import cn.oyzh.easyshell.domain.ShellSnippet;
import cn.oyzh.easyshell.domain.ShellTunnelingConfig;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileClient;
import cn.oyzh.easyshell.file.ShellFileTask;
import cn.oyzh.easyshell.llm.provider.LLMProvider;
import cn.oyzh.easyshell.llm.model.LLMCustomModel;
import cn.oyzh.easyshell.llm.mcp.LLMMcpServer;
import cn.oyzh.easyshell.llm.prompt.LLMPrompt;
import cn.oyzh.easyshell.llm.skill.LLMSkill;
import cn.oyzh.easyshell.popups.snippet.ShellSnippetPopupController;
import cn.oyzh.easyshell.popups.term.ShellTermHistoryPopupController;
import cn.oyzh.easyshell.s3.ShellS3Bucket;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.s3.ShellS3File;
import cn.oyzh.easyshell.sftp.ShellSFTPClient;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.docker.ShellDockerContainer;
import cn.oyzh.easyshell.ssh.container.AbstractShellContainerExec;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImage;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImageHistory;
import cn.oyzh.easyshell.ssh.docker.ShellDockerPort;
import cn.oyzh.easyshell.ssh.docker.ShellDockerResource;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.Node;
import javafx.stage.Window;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;

/**
 * shell页面工厂
 *
 * @author oyzh
 * @since 2025-04-24
 */
public class ShellViewFactory {

    /**
     * 新增连接引导
     *
     */
    public static void addConnectGuid() {
        addConnectGuid(null);
    }

    /**
     * 新增连接引导
     *
     * @param group 分组
     */
    public static void addConnectGuid(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddConnectGuidController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增SSH连接
     *
     * @param group 分组
     */
    public static void addSSHConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddSSHConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增本地连接
     *
     * @param group 分组
     */
    public static void addLocalConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddLocalConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增WSL连接
     *
     * @param group 分组
     */
    public static void addWslConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddWslConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("open WSL connect dialog failed", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增telnet连接
     *
     * @param group 分组
     */
    public static void addTelnetConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddTelnetConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增串口连接
     *
     * @param group 分组
     */
    public static void addSerialConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddSerialConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增sftp连接
     *
     * @param group 分组
     */
    public static void addSFTPConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddSFTPConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增ftp连接
     *
     * @param group 分组
     */
    public static void addFTPConnect(ShellGroup group) {
        try {
            // 旧实现直接 parseStage 控制器类，共享类常量池会钉住 FTP 模块加载器
            //StageAdapter adapter = StageManager.parseStage(ShellAddFTPConnectController.class, StageManager.getPrimaryStage());
            //adapter.setProp("group", group);
            //adapter.display();
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.FTP,
                    "cn.oyzh.easyshell.controller.connect.ftp.ShellAddFTPConnectController",
                    StageManager.getPrimaryStage(), "group", group);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增s3连接
     *
     * @param group  分组
     * @param s3Type s3类型
     */
    public static void addS3Connect(ShellGroup group, String s3Type) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddS3ConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.setProp("s3Type", s3Type);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增vnc连接
     *
     * @param group 分组
     */
    public static void addVNCConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddVNCConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增RLogin连接
     *
     * @param group 分组
     */
    public static void addRLoginConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddRLoginConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Rsh连接
     *
     * @param group 分组
     */
    public static void addRshConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddRshConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增smb连接
     *
     * @param group 分组
     */
    public static void addSMBConnect(ShellGroup group) {
        try {
            // 旧实现直接 parseStage 控制器类，共享类常量池会钉住 SMB 模块加载器
            //StageAdapter adapter = StageManager.parseStage(ShellAddSMBConnectController.class, StageManager.getPrimaryStage());
            //adapter.setProp("group", group);
            //adapter.display();
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.SMB,
                    "cn.oyzh.easyshell.controller.connect.smb.ShellAddSMBConnectController",
                    StageManager.getPrimaryStage(), "group", group);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增redis连接
     *
     * @param group 分组
     */
    public static void addRedisConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddRedisConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增valkey连接
     *
     * @param group 分组
     */
    public static void addValkeyConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddValkeyConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增tendis连接
     *
     * @param group 分组
     */
    public static void addTendisConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddTendisConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增garnet连接
     *
     * @param group 分组
     */
    public static void addGarnetConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddGarnetConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增kvrocks连接
     *
     * @param group 分组
     */
    public static void addKVRocksConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddKVRocksConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增dragonfly连接
     *
     * @param group 分组
     */
    public static void addDragonflyConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddDragonflyConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增etcd连接
     *
     * @param group 分组
     */
    public static void addEtcdConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddEtcdConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增memcached连接
     *
     * @param group 分组
     */
    public static void addMemcachedConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddMemcachedConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增MQTT连接
     *
     * @param group 分组
     */
    public static void addMqttConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddMqttConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增zk连接
     *
     * @param group 分组
     */
    public static void addZKConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddZKConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增rdp连接
     *
     * @param group 分组
     */
    public static void addRDPConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddRDPConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增webdav连接
     *
     * @param group 分组
     */
    public static void addWebdavConnect(ShellGroup group) {
        try {
            // 旧实现直接 parseStage 控制器类，共享类常量池会钉住 Webdav 模块加载器
            //StageAdapter adapter = StageManager.parseStage(ShellAddWebdavConnectController.class, StageManager.getPrimaryStage());
            //adapter.setProp("group", group);
            //adapter.display();
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.WEBDAV,
                    "cn.oyzh.easyshell.controller.connect.webdav.ShellAddWebdavConnectController",
                    StageManager.getPrimaryStage(), "group", group);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增IPMI连接
     *
     * @param group 分组
     */
    public static void addIpmiConnect(ShellGroup group) {
        try {
            // IPMI 连接编辑窗口由模块加载器打开，共享类不直接引用模块窗口控制器类
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.IPMI,
                    "cn.oyzh.easyshell.controller.connect.ipmi.ShellAddIpmiConnectController",
                    StageManager.getPrimaryStage(), "group", group);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增mysql连接
     *
     * @param group 分组
     */
    public static void addMysqlConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddMysqlConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增TiDB连接
     *
     * @param group 分组
     */
    public static void addTidbConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddTidbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增GreatSQL连接
     *
     * @param group 分组
     */
    public static void addGreatsqlConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddGreatsqlConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Jdbc连接
     *
     * @param group 分组
     */
    public static void addJdbcConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddJdbcConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增SQLite连接
     *
     * @param group 分组
     */
    public static void addSqliteConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddSqliteConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Access连接
     *
     * @param group 分组
     */
    public static void addAccessConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddAccessConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增ClickHouse连接
     *
     * @param group 分组
     */
    public static void addClickhouseConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddClickhouseConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增TDengine连接
     *
     * @param group 分组
     */
    public static void addTdengineConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddTdengineConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
    /**
     * 新增CrateDB连接
     *
     * @param group 分组
     */
    public static void addCrateDBConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddCrateDBConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增DuckDB连接
     *
     * @param group 分组
     */
    public static void addDuckdbConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddDuckdbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增QuestDB连接
     *
     * @param group 分组
     */
    public static void addQuestdbConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddQuestdbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增InfluxDB连接
     *
     * @param group 分组
     */
    public static void addInfluxdbConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddInfluxdbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增 Phoenix 连接
     *
     * @param group 分组
     */
    public static void addPhoenixConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddPhoenixConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Hive连接
     *
     * @param group 分组
     */
    public static void addHiveConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddHiveConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Hive连接
     *
     * @param connect 连接
     */
    public static void updateHiveConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateHiveConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Trino连接
     *
     * @param group 分组
     */
    public static void addTrinoConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddTrinoConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Trino连接
     *
     * @param connect 连接
     */
    public static void updateTrinoConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateTrinoConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增H2连接
     *
     * @param group 分组
     */
    public static void addH2Connect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddH2ConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增HSQLDB连接
     *
     * @param group 分组
     */
    public static void addHsqldbConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddHsqldbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("open HSQLDB connect dialog failed", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Apache Derby连接
     *
     * @param group 分组
     */
    public static void addDerbyConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddDerbyConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("open Derby connect dialog failed", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增PolarDB-X连接
     *
     * @param group 分组
     */
    public static void addPolardbxConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddPolardbxConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增MariaDB连接
     *
     * @param group 分组
     */
    public static void addMariadbConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddMariadbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增OceanBase连接
     *
     * @param group 分组
     */
    public static void addOceanbaseConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddOceanbaseConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增dameng连接
     *
     * @param group 分组
     */
    public static void addDamengConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddDamengConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
    /**
     * 新增Firebird连接
     *
     * @param group 分组
     */
    public static void addFirebirdConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddFirebirdConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
    public static void addIrisConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddIrisConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Oracle连接
     *
     * @param group 分组
     */
    public static void addOracleConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddOracleConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增DB2连接
     *
     * @param group 分组
     */
    public static void addDb2Connect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddDb2ConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增PostgreSQL连接
     *
     * @param group 分组
     */
    public static void addPostgresqlConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddPostgresqlConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增OpenGauss连接
     *
     * @param group 分组
     */
    public static void addOpenGaussConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddOpenGaussConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Kingbase连接
     *
     * @param group 分组
     */
    public static void addKingbaseConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddKingbaseConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增CockroachDB连接
     *
     * @param group 分组
     */
    public static void addCockroachDBConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddCockroachDBConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增SQL Server连接
     *
     * @param group 分组
     */
    public static void addSqlServerConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellAddSqlServerConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增mongodb连接
     *
     * @param group 分组
     */
    public static void addMongoConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddMongoConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增mosh连接
     *
     * @param group 分组
     */
    public static void addMoshConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddMoshConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增 HTTP 工作区
     *
     * @param group 分组
     */
    public static void addHttpConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellAddHttpConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改ssh连接
     *
     * @param connect 连接
     */
    public static void updateSSHConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateSSHConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改本地连接
     *
     * @param connect 连接
     */
    public static void updateLocalConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateLocalConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改通用连接
     *
     * @param connect 连接
     */
    public static void updateGenericConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateGenericConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("open generic connect dialog failed", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改WSL连接
     *
     * @param connect 连接
     */
    public static void updateWslConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateWslConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("open WSL connect dialog failed", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改telnet连接
     *
     * @param connect 连接
     */
    public static void updateTelnetConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateTelnetConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改串口连接
     *
     * @param connect 连接
     */
    public static void updateSerialConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateSerialConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改sftp连接
     *
     * @param connect 连接
     */
    public static void updateSFTPConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateSFTPConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改ftp连接
     *
     * @param connect 连接
     */
    public static void updateFTPConnect(ShellConnect connect) {
        try {
            // 旧实现直接 parseStage 控制器类，共享类常量池会钉住 FTP 模块加载器
            //StageAdapter adapter = StageManager.parseStage(ShellUpdateFTPConnectController.class, StageManager.getPrimaryStage());
            //adapter.setProp("shellConnect", connect);
            //adapter.display();
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.FTP,
                    "cn.oyzh.easyshell.controller.connect.ftp.ShellUpdateFTPConnectController",
                    StageManager.getPrimaryStage(), "shellConnect", connect);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改s3连接
     *
     * @param connect 连接
     */
    public static void updateS3Connect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateS3ConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改vnc连接
     *
     * @param connect 连接
     */
    public static void updateVNCConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateVNCConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改RLogin连接
     *
     * @param connect 连接
     */
    public static void updateRLoginConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateRLoginConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Rsh连接
     *
     * @param connect 连接
     */
    public static void updateRshConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateRshConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改smb连接
     *
     * @param connect 连接
     */
    public static void updateSMBConnect(ShellConnect connect) {
        try {
            // 旧实现直接 parseStage 控制器类，共享类常量池会钉住 SMB 模块加载器
            //StageAdapter adapter = StageManager.parseStage(ShellUpdateSMBConnectController.class, StageManager.getPrimaryStage());
            //adapter.setProp("shellConnect", connect);
            //adapter.display();
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.SMB,
                    "cn.oyzh.easyshell.controller.connect.smb.ShellUpdateSMBConnectController",
                    StageManager.getPrimaryStage(), "shellConnect", connect);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改redis连接
     *
     * @param connect 连接
     */
    public static void updateRedisConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateRedisConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改valkey连接
     *
     * @param connect 连接
     */
    public static void updateValkeyConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateValkeyConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改tendis连接
     *
     * @param connect 连接
     */
    public static void updateTendisConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateTendisConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改garnet连接
     *
     * @param connect 连接
     */
    public static void updateGarnetConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateGarnetConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改kvrocks连接
     *
     * @param connect 连接
     */
    public static void updateKVRocksConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateKVRocksConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改dragonfly连接
     *
     * @param connect 连接
     */
    public static void updateDragonflyConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateDragonflyConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改etcd连接
     *
     * @param connect 连接
     */
    public static void updateEtcdConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateEtcdConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改memcached连接
     *
     * @param connect 连接
     */
    public static void updateMemcachedConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateMemcachedConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改MQTT连接
     *
     * @param connect 连接
     */
    public static void updateMqttConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateMqttConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改zk连接
     *
     * @param connect 连接
     */
    public static void updateZKConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateZKConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改rdp连接
     *
     * @param connect 连接
     */
    public static void updateRDPConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateRDPConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改webdav连接
     *
     * @param connect 连接
     */
    public static void updateWebdavConnect(ShellConnect connect) {
        try {
            // 旧实现直接 parseStage 控制器类，共享类常量池会钉住 Webdav 模块加载器
            //StageAdapter adapter = StageManager.parseStage(ShellUpdateWebdavConnectController.class, StageManager.getPrimaryStage());
            //adapter.setProp("shellConnect", connect);
            //adapter.display();
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.WEBDAV,
                    "cn.oyzh.easyshell.controller.connect.webdav.ShellUpdateWebdavConnectController",
                    StageManager.getPrimaryStage(), "shellConnect", connect);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改IPMI连接
     *
     * @param connect 连接
     */
    public static void updateIpmiConnect(ShellConnect connect) {
        try {
            // IPMI 连接编辑窗口由模块加载器打开，共享类不直接引用模块窗口控制器类
            ShellProtocolModules.displayConnectStage(ShellProtocolModules.IPMI,
                    "cn.oyzh.easyshell.controller.connect.ipmi.ShellUpdateIpmiConnectController",
                    StageManager.getPrimaryStage(), "shellConnect", connect);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改mysql连接
     *
     * @param connect 连接
     */
    public static void updateMysqlConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateMysqlConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增Dolt连接
     *
     * @param group 分组
     */
    public static void addDoltConnect(ShellGroup group) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddDoltConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("group", group);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改TiDB连接
     *
     * @param connect 连接
     */
    public static void updateTidbConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateTidbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Dolt连接
     *
     * @param connect 连接
     */
    public static void updateDoltConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateDoltConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改GreatSQL连接
     *
     * @param connect 连接
     */
    public static void updateGreatsqlConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateGreatsqlConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Jdbc连接
     *
     * @param connect 连接
     */
    public static void updateJdbcConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateJdbcConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改SQLite连接
     *
     * @param connect 连接
     */
    public static void updateSqliteConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateSqliteConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Access连接
     *
     * @param connect 连接
     */
    public static void updateAccessConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateAccessConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改ClickHouse连接
     *
     * @param connect 连接
     */
    public static void updateClickhouseConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateClickhouseConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改CrateDB连接
     *
     * @param connect 连接
     */
    public static void updateCrateDBConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateCrateDBConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改TDengine连接
     *
     * @param connect 连接
     */
    public static void updateTdengineConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateTdengineConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
    /**
     * 修改DuckDB连接
     *
     * @param connect 连接
     */
    public static void updateDuckdbConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateDuckdbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改QuestDB连接
     *
     * @param connect 连接
     */
    public static void updateQuestdbConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateQuestdbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改InfluxDB连接
     *
     * @param connect 连接
     */
    public static void updateInfluxdbConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateInfluxdbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改 Phoenix 连接
     *
     * @param connect 连接
     */
    public static void updatePhoenixConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdatePhoenixConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改H2连接
     *
     * @param connect 连接
     */
    public static void updateH2Connect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateH2ConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改HSQLDB连接
     *
     * @param connect 连接
     */
    public static void updateHsqldbConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateHsqldbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("open HSQLDB connect edit dialog failed", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Apache Derby连接
     *
     * @param connect 连接
     */
    public static void updateDerbyConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateDerbyConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("open Derby connect edit dialog failed", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改PolarDB-X连接
     *
     * @param connect 连接
     */
    public static void updatePolardbxConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdatePolardbxConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改MariaDB连接
     *
     * @param connect 连接
     */
    public static void updateMariadbConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateMariadbConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改OceanBase连接
     *
     * @param connect 连接
     */
    public static void updateOceanbaseConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateOceanbaseConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改dameng连接
     *
     * @param connect 连接
     */
    public static void updateDamengConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateDamengConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
    /**
     * 修改Firebird连接
     *
     * @param connect 连接
     */
    public static void updateFirebirdConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateFirebirdConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
    public static void updateIrisConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateIrisConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Oracle连接
     *
     * @param connect 连接
     */
    public static void updateOracleConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateOracleConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改DB2连接
     *
     * @param connect 连接
     */
    public static void updateDb2Connect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateDb2ConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改PostgreSQL连接
     *
     * @param connect 连接
     */
    public static void updatePostgresqlConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdatePostgresqlConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改OpenGauss连接
     *
     * @param connect 连接
     */
    public static void updateOpenGaussConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateOpenGaussConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改Kingbase连接
     *
     * @param connect 连接
     */
    public static void updateKingbaseConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateKingbaseConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改CockroachDB连接
     *
     * @param connect 连接
     */
    public static void updateCockroachDBConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateCockroachDBConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改SQL Server连接
     *
     * @param connect 连接
     */
    public static void updateSqlServerConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellUpdateSqlServerConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改mongo连接
     *
     * @param connect 连接
     */
    public static void updateMongoConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateMongoConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改mosh连接
     *
     * @param connect 连接
     */
    public static void updateMoshConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateMoshConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 修改 HTTP 工作区
     *
     * @param connect 连接
     */
    public static void updateHttpConnect(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellUpdateHttpConnectController.class, StageManager.getPrimaryStage());
            adapter.setProp("shellConnect", connect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 主页
     */
    public static void shellMain() {
        try {
            Class<?> clazz = MainController.class;
            if (StageManager.frontStage(clazz)) {
                return;
            }
            StageManager.showStage(clazz);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 设置
     */
    public static void setting() {
        setting(null);
    }

    /**
     * 设置，并打开指定设置项
     *
     * @param item 设置项
     */
    public static void setting(String item) {
        setting(item, false);
    }

    /**
     * 设置，并打开指定设置项
     *
     * @param item          设置项
     * @param updateNotice  是否提示发现新版本
     */
    private static void setting(String item, boolean updateNotice) {
        try {
            StageAdapter adapter = StageManager.getStage(SettingController.class);
            if (adapter != null) {
                if (JulLog.isInfoEnabled()) {
                    JulLog.info("front setting.");
                }
                adapter.front();
                if (item != null && adapter.controller() instanceof SettingController controller) {
                    controller.selectSettingItem(item);
                    if (updateNotice) {
                        controller.refreshUpdateResult();
                        controller.showUpdateNotice();
                    }
                }
            } else {
                if (JulLog.isInfoEnabled()) {
                    JulLog.info("show setting.");
                }
                if (item != null) {
                    SettingController.requestSettingItem(item);
                }
                if (updateNotice) {
                    SettingController.requestUpdateNotice();
                }
                StageManager.showStage(SettingController.class, StageManager.getPrimaryStage());
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 打开发布更新设置页
     */
    public static void settingUpdate() {
        setting("update_box", true);
    }

    /**
     * 工具
     */
    public static void tool() {
        try {
            StageManager.showStage(ShellToolController.class, StageManager.getPrimaryStage());
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 关于
     */
    public static void about() {
        try {
            StageManager.showStage(AboutController.class, StageManager.getPrimaryStage());
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 数据导出
     */
    public static void dataExport() {
        try {
            StageManager.showStage(ShellDataExportController.class);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 数据导入
     *
     */
    public static void dataImport() {
        dataImport(null);
    }

    /**
     * 数据导入
     *
     * @param file 文件
     */
    public static void dataImport(File file) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDataImportController.class);
            adapter.setProp("file", file);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * ssh认证
     *
     * @param connect 连接
     * @return 页面
     */
    public static StageAdapter sshAuth(ShellConnect connect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellSSHAuthController.class, StageManager.resolveDialogOwner());
            adapter.setProp("connect", connect);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 文件传输
     *
     * @param sourceConnect 来源连接
     */
    public static void fileTransport(ShellConnect sourceConnect) {
        Class<?> clazz = ShellFileTransportController.class;
        if (StageManager.frontStage(clazz, "sourceConnect", sourceConnect)) {
            return;
        }
        try {
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("sourceConnect", sourceConnect);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    //    public static void ftpManage(ShellFTPClient client) {
    //        try {
    //            StageAdapter adapter = StageManager.parseStage(ShellFTPManageController.class);
    //            adapter.setProp("client", client);
    //            adapter.display();
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            MessageBox.exception(ex, StageManager.getFrontWindow());
    //        }
    //    }

    //    public static void ftpFilePermission(ShellFile file, ShellFTPClient client) {
    //        try {
    //            StageAdapter adapter = StageManager.parseStage(ShellFTPFilePermissionController.class);
    //            adapter.setProp("file", file);
    //            adapter.setProp("client", client);
    //            adapter.display();
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            MessageBox.exception(ex, StageManager.getFrontWindow());
    //        }
    //    }
    //
    //    public static void sftpFilePermission(ShellFile file, ShellSFTPClient client) {
    //        try {
    //            StageAdapter adapter = StageManager.parseStage(ShellSFTPFilePermissionController.class);
    //            adapter.setProp("file", file);
    //            adapter.setProp("client", client);
    //            adapter.display();
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            MessageBox.exception(ex, StageManager.getFrontWindow());
    //        }
    //    }

    //    public static void ftpFileEdit(ShellFile file, ShellFTPClient client) {
    //        try {
    //            StageAdapter adapter = StageManager.parseStage(ShellFTPFileEditController.class);
    //            adapter.setProp("file", file);
    //            adapter.setProp("client", client);
    //            adapter.showAndWait();
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            MessageBox.exception(ex, StageManager.getFrontWindow());
    //        }
    //    }

    //    public static void sftpManage(ShellSFTPClient client) {
    //        try {
    //            StageAdapter adapter = StageManager.parseStage(ShellSFTPManageController.class);
    //            adapter.setProp("client", client);
    //            adapter.display();
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            MessageBox.exception(ex, StageManager.getFrontWindow());
    //        }
    //    }

    //    public static void sftpFileEdit(ShellFile file, ShellSFTPClient client) {
    //        try {
    //            StageAdapter adapter = StageManager.parseStage(ShellSFTPFileEditController.class);
    //            adapter.setProp("file", file);
    //            adapter.setProp("client", client);
    //            adapter.showAndWait();
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            MessageBox.exception(ex, StageManager.getFrontWindow());
    //        }
    //    }

    /**
     * 上传/下载管理
     *
     * @param client 文件客户端
     */
    public static void fileManage(ShellFileClient<?> client) {
        try {
            Class<?> clazz = ShellFileManageController.class;
            if (StageManager.frontStage(clazz, "client", client)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("client", client);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 文件信息
     *
     * @param file  文件
     * @param owner 父窗口
     */
    public static void fileInfo(ShellFile file, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellFileInfoController.class, owner);
            adapter.setProp("file", file);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 文件编辑
     *
     * @param file   文件
     * @param client 文件客户端
     */
    public static void fileEdit(ShellFile file, ShellFileClient<?> client) {
        try {
            Class<?> clazz = ShellFileEditController.class;
            if (StageManager.frontStage(clazz, "file", file)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("file", file);
            adapter.setProp("client", client);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 文件查看
     *
     * @param file   文件
     * @param client 文件客户端
     * @param type   类型
     */
    public static void fileView(ShellFile file, ShellFileClient<?> client, String type) {
        try {
            Class<?> clazz = ShellFileViewController.class;
            if (StageManager.frontStage(clazz, "file", file)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("file", file);
            adapter.setProp("type", type);
            adapter.setProp("client", client);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * LLM 聊天附件的本地文件查看。
     *
     * <p>直接读取本地文件，不依赖操作系统对扩展名的关联程序，
     * 因此 SVG、PDF 等在系统里没有默认打开方式的附件也能在应用内查看。</p>
     *
     * @param file  本地文件
     * @param owner 父窗口
     */
    public static void llmFileView(File file, Window owner) {
        if (file == null || !file.isFile()) {
            return;
        }
        // 不在此处吞掉异常：由聊天附件的两个调用点统一回退到系统打开，
        // 避免查看器初始化失败时既不弹窗也不回退，表现为“点击没反应”。
        // 与原版 fileView 一致使用模态 showAndWait：非模态 show 会在图片异步加载完成后
        // 被聊天主窗口的 requestFocus 抢回前台，表现为“打开 1-2 秒后跳回聊天页”。
        Class<?> clazz = ShellLLMFileViewController.class;
        StageAdapter adapter = StageManager.parseStage(clazz, owner);
        adapter.setProp("file", file);
        adapter.showAndWait();
    }

    /**
     * 文件权限
     *
     * @param file   文件
     * @param client 文件客户端
     * @param owner  父窗口
     */
    public static void filePermission(ShellFile file, ShellFileClient<?> client, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellFilePermissionController.class, owner);
            adapter.setProp("file", file);
            adapter.setProp("client", client);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 打包上传
     *
     * @param dest   目标路径
     * @param files  文件
     * @param client 文件客户端
     * @return 窗口
     */
    public static StageAdapter filePkgUpload(String dest, List<File> files, ShellSFTPClient client) {
        try {
            Class<?> clazz = ShellFilePkgUploadController.class;
            if (StageManager.frontStage(clazz, "client", client)) {
                return StageManager.getStage(clazz, "client", client);
            }
            StageAdapter adapter = StageManager.parseStage(ShellFilePkgUploadController.class);
            adapter.setProp("dest", dest);
            adapter.setProp("files", files);
            adapter.setProp("client", client);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * docker信息
     *
     * @param info 信息
     */
    public static void dockerInfo(String info) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("info", info);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * docker版本
     *
     * @param version 版本
     */
    public static void dockerVersion(String version) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerVersionController.class, StageManager.getPrimaryStage());
            adapter.setProp("version", version);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * docker历史
     *
     * @param histories 历史
     */
    public static void dockerHistory(List<ShellDockerImageHistory> histories) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerImageHistoryController.class, StageManager.getPrimaryStage());
            adapter.setProp("histories", histories);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * docker审查
     *
     * @param inspect 审查信息
     * @param image   是否镜像
     */
    public static void dockerInspect(String inspect, boolean image) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerInspectController.class, StageManager.getPrimaryStage());
            adapter.setProp("inspect", inspect);
            adapter.setProp("image", image);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * docker资源
     *
     * @param exec     执行器
     * @param resource 资源
     * @param id       id
     */
    public static void dockerResource(AbstractShellContainerExec exec, ShellDockerResource resource, String id) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerResourceController.class, StageManager.getPrimaryStage());
            adapter.setProp("exec", exec);
            adapter.setProp("resource", resource);
            adapter.setProp("id", id);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * docker日志
     *
     * @param logs 日志
     */
    public static void dockerLogs(String logs) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerLogsController.class, StageManager.getPrimaryStage());
            adapter.setProp("logs", logs);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * docker端口
     *
     * @param ports 端口
     */
    public static void dockerPort(List<ShellDockerPort> ports) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerPortController.class, StageManager.getPrimaryStage());
            adapter.setProp("ports", ports);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 复制密钥到主机
     *
     * @param keys  密钥
     * @param owner 父窗口
     */
    public static void copyKeysToHost(List<ShellKey> keys, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellCopyIdKeyController.class, owner);
            adapter.setProp("keys", keys);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 修改密钥
     *
     * @param key 密钥
     */
    public static void updateKey(ShellKey key) {
        try {
            if (key == null) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(ShellUpdateKeyController.class, StageManager.getPrimaryStage());
            adapter.setProp("key", key);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加密钥
     */
    public static void addKey() {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddKeyController.class, StageManager.getPrimaryStage());
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 导入密钥
     */
    public static void importKey() {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellImportKeyController.class, StageManager.getPrimaryStage());
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加隧道
     */
    public static StageAdapter addTunneling() {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddTunnelingController.class, StageManager.getPrimaryStage());
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 编辑隧道
     *
     * @param config 配置
     */
    public static StageAdapter updateTunneling(ShellTunnelingConfig config) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateTunnelingController.class, StageManager.getPrimaryStage());
            adapter.setProp("config", config);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 分屏引导
     */
    public static void splitGuid() {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellSplitGuidController.class, StageManager.getPrimaryStage());
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 终端历史
     *
     * @param parent    父节点
     * @param client    ssh客户端
     * @param histories 历史
     * @param callback  回调函数
     */
    public static void termHistory(Node parent, ShellSSHClient client, List<String> histories, Consumer<String> callback) {
        try {
            PopupAdapter adapter = PopupManager.parsePopup(ShellTermHistoryPopupController.class);
            adapter.setProp("client", client);
            adapter.setProp("histories", histories);
            adapter.setSubmitHandler(callback);
            adapter.showPopup(parent);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 片段列表
     *
     * @param parent   历史
     * @param callback 回调函数
     */
    public static void snippetList(Node parent, Consumer<ShellSnippet> callback) {
        try {
            PopupAdapter adapter = PopupManager.parsePopup(ShellSnippetPopupController.class);
            adapter.setSubmitHandler(callback);
            adapter.showPopup(parent);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 片段
     */
    public static void snippet() {
        try {
            Class<?> clazz = ShellSnippetController.class;
            if (StageManager.frontStage(clazz)) {
                return;
            }
            StageManager.showStage(clazz);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * JDBC 驱动管理
     */
    public static void driver() {
        driver(null);
    }

    /**
     * 打开驱动管理页，并把关键字预填到搜索框。
     *
     * <p>连接表单的「管理」按钮用它带上当前协议/数据库类型，省得用户进页面再找一遍。
     * 页面已经开着时只前置窗口并替换关键字，不再新建实例。</p>
     *
     * @param keyword 搜索关键字，可为空
     */
    public static void driver(String keyword) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDriverController.class);
            if (adapter.isShowing()) {
                adapter.front();
                if (adapter.controller() instanceof ShellDriverController controller) {
                    controller.applyKeyword(keyword);
                }
            } else {
                adapter.setProp(ShellDriverController.PROP_KEYWORD, keyword);
                adapter.display();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加bucket
     *
     * @param client 客户端
     */
    public static StageAdapter addS3Bucket(ShellS3ClientV2 client) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellS3AddBucketController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 修改bucket
     *
     * @param client 客户端
     * @param bucket 参数
     */
    public static StageAdapter updateS3Bucket(ShellS3ClientV2 client, ShellS3Bucket bucket) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellS3UpdateBucketController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("bucket", bucket);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 文件错误信息
     *
     * @param task  任务
     * @param owner 父窗口
     */
    public static void fileError(ShellFileTask task, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellFileErrorController.class, owner);
            adapter.setProp("task", task);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 添加跳板机业务
     *
     * @param connect 连接
     * @param owner   父窗口
     * @return StageAdapter
     */
    public static StageAdapter addHost(ShellConnect connect, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddHostController.class, owner);
            adapter.setProp("connect", connect);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 运行镜像业务
     *
     * @param exec  执行器
     * @param image 镜像
     */
    public static void runImage(AbstractShellContainerExec exec, ShellDockerImage image) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerRunController.class, StageManager.getPrimaryStage());
            adapter.setProp("exec", exec);
            adapter.setProp("image", image);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 保存镜像业务
     *
     * @param exec  执行器
     * @param image 镜像
     */
    public static void saveImage(AbstractShellContainerExec exec, ShellDockerImage image) {
        try {
            Class<?> clazz = ShellDockerSaveController.class;
            if (StageManager.frontStage(clazz, "image", image)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("exec", exec);
            adapter.setProp("image", image);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 镜像标签业务
     *
     * @param exec  执行器
     * @param image 镜像
     */
    public static void tagImage(AbstractShellContainerExec exec, ShellDockerImage image) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDockerTagController.class, StageManager.getPrimaryStage());
            adapter.setProp("exec", exec);
            adapter.setProp("image", image);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 保存容器业务
     *
     * @param exec      执行器
     * @param container 容器
     */
    public static void commitContainer(AbstractShellContainerExec exec, ShellDockerContainer container) {
        try {
            Class<?> clazz = ShellDockerCommitController.class;
            if (StageManager.frontStage(clazz, "container", container)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("exec", exec);
            adapter.setProp("container", container);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 分享文件业务
     *
     * @param client 客户端
     * @param file   文件
     */
    public static void shareFile(ShellS3ClientV2 client, ShellS3File file) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellS3ShareFileController.class, StageManager.getPrimaryStage());
            adapter.setProp("s3File", file);
            adapter.setProp("client", client);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加跳板机
     *
     * @param owner 父窗口
     * @return 页面
     */
    public static StageAdapter addJump(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddJumpController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 修改跳板机
     *
     * @param owner  父窗口
     * @param config 配置
     * @return 页面
     */
    public static StageAdapter updateJump(ShellJumpConfig config, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateJumpController.class, owner);
            adapter.setProp("config", config);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 添加登录脚本
     *
     * @param owner 父窗口
     * @return 页面
     */
    public static StageAdapter addLoginScript(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellAddLoginScriptController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 修改登录脚本
     *
     * @param script 登录脚本
     * @param owner  父窗口
     * @return 页面
     */
    public static StageAdapter updateLoginScript(ShellLoginScript script, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellUpdateLoginScriptController.class, owner);
            adapter.setProp("loginScript", script);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 添加LLMProvider
     *
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter addLLMProvider(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMAddProviderController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 更新LLMProvider
     *
     * @param provider 参数
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter updateLLMProvider(LLMProvider provider, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMUpdateProviderController.class, owner);
            adapter.setProp("provider", provider);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 执行llmProviders处理
     *
     * @param owner 参数
     */
    public static void llmProviders(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMProviderListController.class, owner);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 执行llmModels处理
     *
     * @param owner 参数
     */
    public static void llmModels(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMModelListController.class, owner);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 添加LLM模型
     *
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter addLLMModel(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMAddModelController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 更新LLM模型
     *
     * @param model 模型
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter updateLLMModel(LLMCustomModel model, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMUpdateModelController.class, owner);
            adapter.setProp("model", model);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 执行llmMcpServers处理
     *
     * @param owner 参数
     */
    public static void llmMcpServers(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMMcpServerListController.class, owner);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 执行llmPrompts处理
     *
     * @param owner 参数
     */
    public static void llmPrompts(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMPromptListController.class, owner);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 添加LLMPrompt
     *
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter addLLMPrompt(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMAddPromptController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 更新LLMPrompt
     *
     * @param prompt 参数
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter updateLLMPrompt(LLMPrompt prompt, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMUpdatePromptController.class, owner);
            adapter.setProp("prompt", prompt);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 执行llmSkills处理
     *
     * @param owner 参数
     */
    public static void llmSkills(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMSkillListController.class, owner);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 添加LLMSkill
     *
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter addLLMSkill(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMAddSkillController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 更新LLMSkill
     *
     * @param skill 参数
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter updateLLMSkill(LLMSkill skill, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMUpdateSkillController.class, owner);
            adapter.setProp("skill", skill);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 添加LLMMcp服务端
     *
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter addLLMMcpServer(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMAddMcpServerController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 获取importLLMMcpServers
     *
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter importLLMMcpServers(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMMcpImportController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * 更新LLMMcp服务端
     *
     * @param server 服务端
     * @param owner 参数
     * @return 处理结果
     */
    public static StageAdapter updateLLMMcpServer(LLMMcpServer server, Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMUpdateMcpServerController.class, owner);
            adapter.setProp("server", server);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }

    /**
     * LLM会话历史
     *
     * @param owner 父窗口
     * @return 页面
     */
    public static StageAdapter llmSessions(Window owner) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellLLMSessionListController.class, owner);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, owner);
        }
        return null;
    }
}
