package cn.oyzh.easyshell.webdav;

import cn.oyzh.common.exception.ExceptionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.Competitor;
import cn.oyzh.common.util.HttpUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.file.ShellFileClient;
import cn.oyzh.easyshell.file.ShellFileDeleteTask;
import cn.oyzh.easyshell.file.ShellFileDownloadTask;
import cn.oyzh.easyshell.file.ShellFileProgressMonitor;
import cn.oyzh.easyshell.file.ShellFileTransportTask;
import cn.oyzh.easyshell.file.ShellFileUploadTask;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.internal.ShellClientActionUtil;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.module.ModuleLease;
import cn.oyzh.easyshell.module.ModuleManaged;
import com.github.sardine.DavResource;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import cn.oyzh.common.file.FileNameUtil;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * webdav客户端
 *
 * @author oyzh
 * @since 2025-10-09
 */
public class ShellWebdavClient implements ShellFileClient<ShellWebdavFile>, ModuleManaged {

    /**
     * 模块租约：客户端存活期间保持 Webdav 模块加载器存活
     */
    private ModuleLease moduleLease;

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    /**
     * 当前状态监听器
     */
    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellFileClient.super.onStateChanged(state3);

    /**
     * 延迟处理的文件
     */
    private final List<InputStream> delayInputStreams = new ArrayList<>();

    /**
     * 操作客户端
     */
    private ShellWebdavSardine sardine;

    /**
     * 连接
     */
    private final ShellConnect connect;

    /**
     * 构造webdav客户端
     *
     * @param connect 连接
     */
    public ShellWebdavClient(ShellConnect connect) {
        this.connect = connect;
        this.state.set(ShellConnState.NOT_INITIALIZED);
        this.addStateListener(this.stateListener);
    }

    /**
     * 初始化客户端
     */
    private void initClient() {
        // HttpClientBuilder builder = HttpClients.custom();
        // builder.setDefaultRequestConfig(RequestConfig.custom()
        //         .setSocketTimeout(this.connectTimeout())
        //         .setConnectTimeout(this.connectTimeout())
        //         .setConnectionRequestTimeout(this.connectTimeout())
        //         .build());
        if (this.connect.isEnableProxy()) {
            this.sardine = new ShellWebdavSardine(
                    this.connectTimeout(),
                    this.connect.getUser(),
                    this.connect.getPassword(),
                    this.connect.getProxyConfig()
            );
        } else {
            this.sardine = new ShellWebdavSardine(
                    this.connectTimeout(),
                    this.connect.getUser(),
                    this.connect.getPassword()
            );
        }
        // this.sardine.setAuthorization(this.getAuthorization());
    }

    @Override
    public void lsFileDynamic(String filePath, Consumer<ShellWebdavFile> fileCallback) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "ls " + filePath);
        String fullPath = this.getFullDirPath(filePath);
        try {
            List<DavResource> resources = this.sardine.list(fullPath);
            if (resources != null) {
                for (DavResource resource : resources) {
                    if (ShellWebdavUtil.isSalf(resource, filePath) || ShellWebdavUtil.isJianguoYunRoot(resource)) {
                        continue;
                    }
                    ShellWebdavFile ftpFile = new ShellWebdavFile(filePath, resource);
                    fileCallback.accept(ftpFile);
                }
            }
        } catch (Exception ex) {
            if (!ExceptionUtil.hasMessage(ex, "404")) {
                throw ex;
            }
        }
    }

    @Override
    public void delete(String file) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "rm " + file);
        String fullPath = this.getFullFilePath(file);
        this.sardine.delete(fullPath);
    }

    @Override
    public void deleteDir(String dir) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "rm " + dir);
        String fullPath = this.getFullDirPath(dir);
        this.sardine.delete(fullPath);
    }

    @Override
    public void deleteDirRecursive(String dir) throws Exception {
        // ShellClientActionUtil.forAction(this.connectName(), "rm " + dir);
        // List<ShellWebdavFile> files = this.lsFile(dir);
        // for (ShellWebdavFile file : files) {
        //     if (file.isDirectory()) {
        //         this.deleteDirRecursive(file.getFilePath());
        //     } else {
        //         this.delete(file.getFilePath());
        //     }
        // }
        // this.deleteDir(dir);
        this.deleteDir(dir);
    }

    @Override
    public boolean rename(ShellWebdavFile file, String newName) throws Exception {
        String filePath = this.getFullFilePath(file.getFilePath());
        String pPath = FileNameUtil.parent(filePath);
        String newPath = FileNameUtil.concat(pPath, newName);
        ShellClientActionUtil.forAction(this.connectName(), "rename " + filePath + " " + newPath);
        this.sardine.copy(filePath, newPath);
        this.sardine.delete(filePath);
        return true;
    }

    @Override
    public boolean exist(String filePath) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "exist " + filePath);
        return this.existFile(filePath) || this.existDir(filePath);
    }

    /**
     * 文件是否存在
     *
     * @param filePath 路径
     * @return 结果
     * @throws Exception 异常
     */
    private boolean existFile(String filePath) throws Exception {
        String fullPath = this.getFullFilePath(filePath);
        try {
            return this.sardine.exists(fullPath);
        } catch (Exception ignore) {
        }
        try {
            this.sardine.list(fullPath);
            return true;
        } catch (Exception ex) {
            if (!ExceptionUtil.hasMessage(ex, "301", "401", "404")) {
                throw ex;
            } else {
                JulLog.error("Exception caught", ex);
            }
        }
        return false;
    }

    /**
     * 文件夹是否存在
     *
     * @param filePath 路径
     * @return 结果
     * @throws Exception 异常
     */
    private boolean existDir(String filePath) throws Exception {
        String fullPath = this.getFullFilePath(filePath);
        try {
            return this.sardine.exists(fullPath);
        } catch (Exception ignore) {
        }
        try {
            this.sardine.list(fullPath);
            return true;
        } catch (Exception ex) {
            if (!ExceptionUtil.hasMessage(ex, "301", "401", "404")) {
                throw ex;
            } else {
                JulLog.error("Exception caught", ex);
            }
        }
        return false;
    }

    @Override
    public String realpath(String filePath) throws Exception {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isRealpathSupport() {
        return false;
    }

    @Override
    public void touch(String filePath) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "touch " + filePath);
        String fullPath = this.getFullFilePath(filePath);
        this.sardine.put(fullPath, new byte[0]);
    }

    @Override
    public boolean createDir(String filePath) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "mkdir " + filePath);
        String fullPath = this.getFullDirPath(filePath);
        this.sardine.createDirectory(fullPath);
        return true;
    }

    @Override
    public String workDir() throws Exception {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isWorkDirSupport() {
        return false;
    }

    @Override
    public void cd(String filePath) throws Exception {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isCdSupport() {
        return false;
    }

    @Override
    public void get(ShellWebdavFile remoteFile, String localFile, Function<Long, Boolean> callback) throws Exception {
        String fPath = remoteFile.getFilePath();
        ShellClientActionUtil.forAction(this.connectName(), "get " + fPath);
        String fullPath = this.getFullFilePath(fPath);
        InputStream in = this.sardine.get(fullPath);
        FileOutputStream fOut = new FileOutputStream(localFile);
        if (callback != null) {
            OutputStream out = ShellFileProgressMonitor.of(fOut, callback);
            IOUtil.saveToStream(in, out);
            IOUtil.close(out);
        } else {
            IOUtil.saveToStream(in, fOut);
        }
        IOUtil.close(fOut);
        IOUtil.close(in);
    }

    @Override
    public InputStream getStream(ShellWebdavFile remoteFile, Function<Long, Boolean> callback) throws Exception {
        String fPath = remoteFile.getFilePath();
        InputStream stream = null;
        try {
            ShellClientActionUtil.forAction(this.connectName(), "get " + fPath);
            String fullPath = this.getFullFilePath(fPath);
            if (callback == null) {
                stream = this.sardine.get(fullPath);
            } else {
                stream = ShellFileProgressMonitor.of(this.sardine.get(fullPath), callback);
            }
        } finally {
            this.delayInputStreams.add(stream);
        }
        return stream;
    }

    @Override
    public void put(InputStream localFile, String remoteFile, Function<Long, Boolean> callback) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "put " + remoteFile);
        String fullPath = this.getFullFilePath(remoteFile);
        // 先把输入流读成字节数组：put1（Sardine 原生认证，覆盖 Basic/Digest）与
        // put2（注入 Basic 头，兜底坚果云等原生认证失效服务）可能需要依次尝试，
        // 而失败的第一次会消费掉不可重复的流。旧实现 put2 优先，Digest 服务端对其
        // 注入的 Basic 头发 401 挑战，HttpClient 用不可重复流重试抛 non-repeatable，
        // 回退 put1 时上传内容为空；put1 优先则坚果云回退 put2 时同样为空。
        // 缓冲字节后每次尝试都用全新流，保证两种认证顺序都拿到完整内容。
        byte[] content;
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            localFile.transferTo(buffer);
            content = buffer.toByteArray();
        } finally {
            IOUtil.close(localFile);
        }
        if (!this.put1(fullPath, this.progressStream(content, callback))) {
            this.put2(fullPath, this.progressStream(content, callback));
        }
    }

    /**
     * 为缓冲字节构造上传流，带进度回调时包装进度监听器。
     */
    private InputStream progressStream(byte[] content, Function<Long, Boolean> callback) throws IOException {
        InputStream stream = new ByteArrayInputStream(content);
        return callback == null ? stream : ShellFileProgressMonitor.of(stream, callback);
    }

    /**
     * 上传1
     *
     * @param fullPath 完整路径
     * @param stream   流
     * @return 结果
     * @throws Exception 异常
     */
    private boolean put1(String fullPath, InputStream stream) throws Exception {
        try {
            this.sardine.put(fullPath, stream);
            return true;
        } catch (Exception ex) {
            if (!ExceptionUtil.hasMessage(ex, "400", "401", "non-repeatable")) {
                throw ex;
            } else {
                JulLog.error("Exception caught", ex);
            }
        }
        return false;
    }

    /**
     * 上传2
     *
     * @param fullPath 完整路径
     * @param stream   流
     * @return 结果
     * @throws Exception 异常
     */
    private boolean put2(String fullPath, InputStream stream) throws Exception {
        try {
            this.sardine.put(fullPath, stream, Map.of("Authorization", this.getAuthorization()));
            return true;
        } catch (Exception ex) {
            // Digest 认证下 put2 注入的 Basic 授权头会触发服务端 401 挑战，HttpClient
            // 用不可重复的流重试时抛 non-repeatable 异常；旧实现只吞 400/401，导致异常
            // 直接外抛、不再回退到 put1（Sardine 原生认证）。与 put1 的捕获口径对齐。
            // if (!ExceptionUtil.hasMessage(ex, "400", "401")) {
            if (!ExceptionUtil.hasMessage(ex, "400", "401", "non-repeatable")) {
                throw ex;
            } else {
                JulLog.error("Exception caught", ex);
            }
        }
        return false;
    }

    @Override
    public OutputStream putStream(String remoteFile, Function<Long, Boolean> callback) throws Exception {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isPutStreamSupport() {
        return false;
    }

    /**
     * 删除竞争器
     */
    private final Competitor deleteCompetitor = new Competitor(5);

    @Override
    public Competitor deleteCompetitor() {
        return this.deleteCompetitor;
    }

    /**
     * 删除任务列表
     */
    private final ObservableList<ShellFileDeleteTask> deleteTasks = FXCollections.observableArrayList();

    @Override
    public ObservableList<ShellFileDeleteTask> deleteTasks() {
        return this.deleteTasks;
    }

    /**
     * 上传竞争器
     */
    private final Competitor uploadCompetitor = new Competitor(5);

    @Override
    public Competitor uploadCompetitor() {
        return uploadCompetitor;
    }

    /**
     * 上传任务列表
     */
    private final ObservableList<ShellFileUploadTask> uploadTasks = FXCollections.observableArrayList();

    @Override
    public ObservableList<ShellFileUploadTask> uploadTasks() {
        return this.uploadTasks;
    }

    /**
     * 下载竞争器
     */
    private final Competitor downloadCompetitor = new Competitor(5);

    @Override
    public Competitor downloadCompetitor() {
        return downloadCompetitor;
    }

    /**
     * 下载任务列表
     */
    private final ObservableList<ShellFileDownloadTask> downloadTasks = FXCollections.observableArrayList();

    @Override
    public ObservableList<ShellFileDownloadTask> downloadTasks() {
        return this.downloadTasks;
    }

    /**
     * 传输竞争器
     */
    private final Competitor transportCompetitor = new Competitor(5);

    @Override
    public Competitor transportCompetitor() {
        return transportCompetitor;
    }

    /**
     * 传输任务列表
     */
    private final ObservableList<ShellFileTransportTask> transportTasks = FXCollections.observableArrayList();

    @Override
    public ObservableList<ShellFileTransportTask> transportTasks() {
        return this.transportTasks;
    }

    @Override
    public void closeDelayResources() {
        for (InputStream stream : this.delayInputStreams) {
            IOUtil.close(stream);
        }
    }

    @Override
    public boolean chmod(int permissions, String filePath) throws Exception {
        return false;
    }

    @Override
    public boolean isChmodSupport() {
        return false;
    }

    @Override
    public ShellWebdavFile fileInfo(String filePath) throws Exception {
        ShellClientActionUtil.forAction(this.connectName(), "fileInfo " + filePath);
        ShellWebdavFile fileInfo = this.fileInfoFile(filePath);
        if (fileInfo == null) {
            fileInfo = this.fileInfoDir(filePath);
        }
        return fileInfo;
    }

    /**
     * 文件信息，文件类型
     *
     * @param filePath 文件路径
     * @return 文件
     */
    private ShellWebdavFile fileInfoFile(String filePath) {
        String fullPath = this.getFullFilePath(filePath);
        try {
            List<DavResource> resources = this.sardine.list(fullPath);
            if (CollectionUtil.isNotEmpty(resources)) {
                String pPath = FileNameUtil.parent(filePath);
                return new ShellWebdavFile(pPath, resources.getFirst());
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * 文件信息，文件夹类型
     *
     * @param filePath 文件路径
     * @return 文件
     */
    private ShellWebdavFile fileInfoDir(String filePath) {
        String fullPath = this.getFullDirPath(filePath);
        try {
            List<DavResource> resources = this.sardine.list(fullPath);
            if (CollectionUtil.isNotEmpty(resources)) {
                String pPath = FileNameUtil.parent(filePath);
                return new ShellWebdavFile(pPath, resources.getFirst());
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public void start(int timeout) throws Throwable {
        try {
            this.initClient();
            this.state.set(ShellConnState.CONNECTING);
            // 列举文件，以测试连接是否可用
            this.lsFile("/");
            this.state.set(ShellConnState.CONNECTED);
            // 添加到状态监听器队列
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Webdav client start error.", ex);
            this.state.set(ShellConnState.FAILED);
            throw ex;
        } finally {
            // 执行一次gc，快速回收内存
            SystemUtil.gc();
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.connect;
    }

    @Override
    public boolean isConnected() {
        return this.sardine != null && ShellFileClient.super.getState().isConnected();
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    @Override
    public void close() throws Exception {
        try {
            if (this.sardine != null) {
                IOUtil.close(this.sardine);
                this.sardine = null;
            }
            this.closeDelayResources();
            this.state.set(ShellConnState.CLOSED);
            this.removeStateListener(this.stateListener);
            this.stateProperty().unbind();
            this.uploadTasks.clear();
            this.deleteTasks.clear();
            this.downloadTasks.clear();
            this.transportTasks.clear();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Webdav client close error.", ex);
        } finally {
            // 连接关闭后归还模块租约，空闲宽限期满由加载器池回收类元数据
            ModuleLease lease = this.moduleLease;
            this.moduleLease = null;
            if (lease != null) {
                lease.close();
            }
        }
    }

    /**
     * 获取完整文件夹路径
     *
     * @param path 路径
     * @return 结果
     */
    private String getFullDirPath(String path) {
        // 旧实现直接拼接裸路径，文件名含空格等非 URI 字符时 Sardine/HttpClient 抛
        // IllegalArgumentException: Illegal character in path；统一做 URI 路径编码。
        // String pPath = FileNameUtil.concat(this.connect.getHost(), path);
        // return FileNameUtil.concat(pPath, "/");
        String pPath = FileNameUtil.concat(this.connect.getHost(), path);
        return this.encodeUriPath(FileNameUtil.concat(pPath, "/"));
    }

    /**
     * 获取完整文件路径
     *
     * @param path 路径
     * @return 结果
     */
    private String getFullFilePath(String path) {
        // 旧实现：return FileNameUtil.concat(this.connect.getHost(), path);
        return this.encodeUriPath(FileNameUtil.concat(this.connect.getHost(), path));
    }

    /**
     * 对完整 URL 的路径部分做 URI 编码：空格转 %20，非 ASCII 转 UTF-8 百分号编码，
     * 保留 "/" 分隔与合法的子定界符，避免重复编码已有 %XX。
     */
    private String encodeUriPath(String url) {
        try {
            return new URI(null, null, url, null).toASCIIString();
        } catch (URISyntaxException ex) {
            // 理论上 host/path 拼接不会产生非法 URI；异常时退回原值，交由 HttpClient 报错。
            return url;
        }
    }

    /**
     * 获取认证信息
     *
     * @return 认证信息
     */
    private String getAuthorization() {
        return HttpUtil.basic(this.connect.getUser(), this.connect.getPassword());
    }

    @Override
    public void onModuleLease(ModuleLease lease) {
        this.moduleLease = lease;
    }
}
