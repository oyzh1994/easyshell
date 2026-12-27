package cn.oyzh.easyshell.controller.llm;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.llm.LLMFileContentType;
import cn.oyzh.easyshell.llm.LLMFileContentUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.EditorUtil;
import cn.oyzh.fx.editor.incubator.control.EditorFormatTypeTextField;
import cn.oyzh.fx.plus.gui.media.MediaControlBox;
import cn.oyzh.fx.plus.gui.svg.glyph.MusicSVGGlyph;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.hex.HexStatusLabel;
import cn.oyzh.fx.plus.controls.hex.HexView;
import cn.oyzh.fx.plus.controls.image.FXImageView;
import cn.oyzh.fx.plus.controls.media.FXMediaView;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.font.FontSizeComboBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.io.File;

/**
 * LLM 聊天附件的本地文件查看器。
 *
 * <p>界面与交互完全对齐远程文件查看器 {@code ShellFileViewController} / {@code shellFileView.fxml}，
 * 区别仅在于：本查看器直接读取本地文件、不依赖任何远程文件客户端，并且文件为只读
 * （不提供保存、不监听文本变更、Ctrl+S 仅消费默认行为）。</p>
 *
 * <p>不使用任何浏览器控件。SVG 本质是 XML 文本，按原版设计走文本视图查看。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@StageAttribute(
        modality = Modality.WINDOW_MODAL,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "llm/shellLLMFileView.fxml"
)
/**
 * LLM File View 控制器。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ShellLLMFileViewController extends StageController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 文本编辑器（只读）
     */
    @FXML
    private ShellDataEditor txt;

    /**
     * 过滤工具条
     */
    @FXML
    private FXHBox filterBox;

    /**
     * 格式下拉
     */
    @FXML
    private EditorFormatTypeTextField format;

    /**
     * 字体大小下拉
     */
    @FXML
    private FontSizeComboBox fontSize;

    /**
     * 搜索框
     */
    @FXML
    private HighlightTextField filter;

    /**
     * 图片视图
     */
    @FXML
    private FXImageView img;

    /**
     * 视频视图
     */
    @FXML
    private FXMediaView video;

    /**
     * 音频视图
     */
    @FXML
    private FXMediaView audio;

    /**
     * 音乐图标
     */
    @FXML
    private MusicSVGGlyph music;

    /**
     * 媒体控制条
     */
    @FXML
    private MediaControlBox mediaControl;

    /**
     * HEX tab
     */
    @FXML
    private FXTab hexTab;

    /**
     * HEX 视图
     */
    @FXML
    private HexView hexView;

    /**
     * HEX 状态
     */
    @FXML
    private HexStatusLabel statusLabel;

    /**
     * 当前文件
     */
    private File file;

    /**
     * 查看类型：txt/img/video/audio/unknown
     */
    private String type;

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        // 与原版一致：过滤工具条跟随文本编辑器可见性
        if (this.filterBox != null && this.txt != null) {
            this.filterBox.visibleProperty().bind(this.txt.visibleProperty());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.hideOnEscape();
        this.file = this.getProp("file");
        if (this.file == null || !this.file.isFile()) {
            MessageBox.warn(ShellI18nHelper.fileNotExists(this.file == null ? "" : this.file.getName()),
                    this.getWindow());
            return;
        }
        this.setTitle(this.getViewTitle() + "-" + this.file.getName());
        this.type = this.resolveType(this.file);
        this.initView();
    }

    /**
     * 根据本地文件决定查看方式，与原版 shellFileView 的类型取值保持一致
     * （txt / img / video / audio / unknown）。二进制、PDF、SVG 等都归入文本类
     * 或未知类，由文本视图与 HEX tab 承载，不依赖任何浏览器控件。
     */
    private String resolveType(File file) {
        LLMFileContentType contentType = LLMFileContentUtil.contentType(file);
        return switch (contentType) {
            case IMAGE -> "img";
            case AUDIO -> "audio";
            case VIDEO -> "video";
            // TEXT / PDF / 二进制统一走文本或未知类型；文本视图只读展示，HEX tab 可看字节
            case TEXT, PDF -> isBinary(file) ? "unknown" : "txt";
        };
    }

    /**
     * 判断文件是否为二进制（含空字节或大量控制字符）。
     */
    private boolean isBinary(File file) {
        try {
            long size = file.length();
            int len = (int) Math.min(size, 8192);
            if (len <= 0) {
                return false;
            }
            byte[] head = new byte[len];
            try (java.io.InputStream in = java.nio.file.Files.newInputStream(file.toPath())) {
                int read = in.read(head);
                if (read <= 0) {
                    return false;
                }
                int controls = 0;
                for (int i = 0; i < read; i++) {
                    int v = head[i] & 0xFF;
                    if (v == 0) {
                        return true;
                    }
                    if (v < 0x20 && v != '\t' && v != '\n' && v != '\r'
                            && v != '\b' && v != '\f') {
                        controls++;
                    }
                }
                return controls > read * 0.3;
            }
        } catch (Exception ex) {
            return true;
        }
    }

    /**
     * 按类型初始化视图，结构对齐原版 shellFileView。
     */
    private void initView() {
        if (this.isTxtType() || this.isUnknownType()) {
            this.initText();
        } else if (this.isImageType()) {
            this.initImage();
        } else if (this.isVideoType()) {
            this.initVideo();
        } else if (this.isAudioType()) {
            this.initAudio();
        } else {
            this.initHex();
        }
    }

    /**
     * 文本/代码视图（只读）。
     */
    private void initText() {
        // 绑定搜索/格式/字体（与原版一致，但这些仅影响查看，不写回文件）
        EditorUtil.bindHighlight(this.txt, this.filter);
        this.txt.formatTypeProperty().addListener((observable, old, value) -> {
            if (value != null) {
                this.format.select(value);
            }
        });
        this.format.selectedItemChanged((observable, old, value) -> {
            if (value != null) {
                this.txt.setFormatType(value);
            }
        });
        this.fontSize.selectedItemChanged((observable, old, value) -> {
            if (value != null) {
                this.txt.setFontSize(value);
            }
        });
        this.fontSize.selectSize((byte) 14);
        String extName = this.extName(this.file);
        EditorFormatType formatType = StringUtil.isBlank(extName)
                ? null : EditorFormatType.ofExtension(extName);
        if (formatType != null) {
            this.txt.showData(this.getData(), formatType);
        } else {
            this.txt.showDetectData(this.getData());
        }
        this.txt.showLineNum();
        this.txt.scrollToTop();
        this.txt.display();
    }

    /**
     * 读取本地文本（带 BOM/编码探测，复用与 LLM 附件一致的策略）。
     */
    private String getData() {
        try {
            byte[] bytes = java.nio.file.Files.readAllBytes(this.file.toPath());
            String text = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
            // UTF-8 解码出现替换字符时，退化为系统默认编码
            if (text.indexOf('\uFFFD') >= 0) {
                text = new String(bytes, java.nio.charset.Charset.defaultCharset());
            }
            return text;
        } catch (Exception ex) {
            JulLog.warn("read llm attachment text failed: " + this.file, ex);
            return "";
        }
    }

    /**
     * 位图视图。对齐原版：setUrl + display + 按图片实际尺寸布局窗口。
     */
    private void initImage() {
        this.img.setUrl(this.file.getAbsolutePath());
        this.img.display();
        this.layoutRoot();
    }

    /**
     * 视频视图。
     */
    private void initVideo() {
        this.video.setUrl(this.file.getAbsolutePath());
        this.mediaControl.setup(this.video.getMediaPlayer());
        this.video.play();
        this.video.display();
        this.mediaControl.display();
        this.layoutRoot();
    }

    /**
     * 音频视图。
     */
    private void initAudio() {
        this.root.widthProperty().addListener((observable, old, value) -> this.layoutRoot());
        this.root.heightProperty().addListener((observable, old, value) -> this.layoutRoot());
        this.layoutRoot();
        this.audio.setUrl(this.file.getAbsolutePath());
        this.mediaControl.setup(this.audio.getMediaPlayer());
        this.audio.play();
        this.music.display();
        this.mediaControl.display();
    }

    /**
     * 对 root 重新布局，对齐原版 shellFileView。
     */
    private void layoutRoot() {
        if (this.isImageType()) {
            FXUtil.runPulse(() -> {
                double w = this.img.getRealWidth();
                if (OSUtil.isWindows()) {
                    w += 35;
                } else {
                    w += 20;
                }
                this.stage.setWidth(w);
            });
        } else if (this.isVideoType()) {
            FXUtil.runTimer(() -> {
                double w = this.video.getRealWidth();
                w += 20;
                this.stage.setWidth(Math.max(300, w));
            }, 20);
        } else if (this.isAudioType()) {
            double width = this.root.getRealWidth();
            double height = this.root.getRealHeight();
            double size = height - 165;
            this.music.setSize(size);
            VBox.setMargin(this.music, new Insets(10, 0, 0, (width - size) / 2));
        }
    }

    /**
     * HEX 视图（二进制、PDF、未知类型兜底）。
     */
    private void initHex() {
        try {
            this.hexView.enable();
            this.hexView.openFile(this.file);
            this.statusLabel.init(this.hexView);
        } catch (Exception ex) {
            JulLog.warn("open llm attachment hex failed: " + this.file, ex);
            MessageBox.warn(ex.getMessage(), this.getWindow());
        }
    }

    private boolean isAudioType() {
        return "audio".equalsIgnoreCase(this.type);
    }

    private boolean isVideoType() {
        return "video".equalsIgnoreCase(this.type);
    }

    private boolean isImageType() {
        return "img".equalsIgnoreCase(this.type);
    }

    private boolean isTxtType() {
        return "txt".equalsIgnoreCase(this.type);
    }

    private boolean isUnknownType() {
        return "unknown".equalsIgnoreCase(this.type);
    }

    /**
     * 搜索下一个（仅查看，不编辑）。
     */
    @FXML
    private void searchNext() {
        EditorUtil.searchNextHighlight(this.txt, this.filter);
    }

    /**
     * 过滤框回车搜索。
     */
    @FXML
    private void onFilterKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            this.searchNext();
        }
    }

    /**
     * 获取文件扩展名。
     */
    private String extName(File file) {
        String name = file.getName();
        int index = name.lastIndexOf('.');
        return index < 0 || index == name.length() - 1 ? "" : name.substring(index + 1);
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.view1File();
    }
}
