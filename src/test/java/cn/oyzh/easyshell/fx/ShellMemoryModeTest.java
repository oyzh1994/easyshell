package cn.oyzh.easyshell.fx;

import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellMemoryUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * 内存模式（标准/压缩加交换/压缩）配置与文案、FXML 绑定测试。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellMemoryModeTest {

    /**
     * 初始化 JavaFX 运行时，用于验证真实下拉控件与选项单元格。
     *
     * @throws Exception 初始化异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 验证未设置时默认内存模式为标准（0），三档取值与非法值归一正确，且 copy 保留字段。
     */
    @Test
    public void settingMemoryModeDefaultsAndCopy() {
        ShellSetting setting = new ShellSetting();
        assertEquals(0, setting.getMemoryMode());
        setting.setMemoryMode(0);
        assertEquals(0, setting.getMemoryMode());
        setting.setMemoryMode(1);
        assertEquals(1, setting.getMemoryMode());
        setting.setMemoryMode(2);
        assertEquals(2, setting.getMemoryMode());
        ShellSetting copied = new ShellSetting();
        copied.copy(setting);
        assertEquals(2, copied.getMemoryMode());
        setting.setMemoryMode(9);
        assertEquals(0, setting.getMemoryMode());
        setting.setMemoryMode(-1);
        assertEquals(0, setting.getMemoryMode());
        ShellMemoryUtil.applyOnStartup(ShellMemoryUtil.STANDARD_MODE, 5000, 15000);
    }

    /**
     * 验证三档 Tooltip 均非空、互不相同且与纯映射一致。
     */
    @Test
    public void modeTooltipsAreSpecificAndLocalized() {
        String standardTip = ShellMemoryUtil.tipForIndex(ShellMemoryUtil.STANDARD_MODE);
        String swapTip = ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_SWAP_MODE);
        String compressionTip = ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_MODE);
        assertTrue(standardTip != null && !standardTip.isBlank());
        assertTrue(swapTip != null && !swapTip.isBlank());
        assertTrue(compressionTip != null && !compressionTip.isBlank());
        assertEquals(ShellI18nHelper.memoryModeStandardTip(), standardTip);
        assertEquals(ShellI18nHelper.memoryModeCompressionSwapTip(), swapTip);
        assertEquals(ShellI18nHelper.memoryModeCompressionTip(), compressionTip);
        assertNotEquals(standardTip, swapTip);
        assertNotEquals(standardTip, compressionTip);
        assertNotEquals(swapTip, compressionTip);
        assertEquals(swapTip, ShellMemoryUtil.tipForIndex(99));
    }

    /**
     * 验证 setting.fxml 中存在内存模式控件与对应标签 key，且默认索引为 0。
     *
     * @throws Exception XML 解析异常
     */
    @Test
    public void settingFxmlBindsMemoryModeControl() throws Exception {
        File fxml = new File("src/main/resources/fxml/setting.fxml");
        assertTrue(fxml.exists());
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        Document doc = factory.newDocumentBuilder().parse(fxml);
        NodeList nodes = doc.getElementsByTagName("*");
        boolean found = false;
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            NamedNodeMap attrs = node.getAttributes();
            if (attrs != null && "memoryMode".equals(attrs.getNamedItem("fx:id") == null
                    ? null : attrs.getNamedItem("fx:id").getNodeValue())) {
                assertEquals("ShellMemoryModeComboBox", node.getNodeName());
                assertEquals("0", attrs.getNamedItem("initIndex").getNodeValue());
                found = true;
            }
        }
        assertTrue("setting.fxml missing memoryMode control", found);
    }

    /**
     * 验证下拉列表三个选项单元格及收起后的下拉框本身在悬停时显示对应模式的 Tooltip。
     */
    @Test
    public void comboBoxCellsAndSelectionShowTooltips() {
        FXUtil.runWait(() -> {
            ShellMemoryModeComboBox combo = new ShellMemoryModeComboBox();
            assertEquals(3, combo.getItems().size());
            assertEquals(ShellI18nHelper.memoryModeStandard(), combo.getItems().get(0));
            assertEquals(ShellI18nHelper.memoryModeCompression(), combo.getItems().get(1));
            assertEquals(ShellI18nHelper.memoryModeCompressionSwap(), combo.getItems().get(2));

            ShellMemoryModeComboBox.MemoryModeCell standardCell = new ShellMemoryModeComboBox.MemoryModeCell();
            standardCell.updateItem(combo.getItems().get(0), false);
            assertEquals(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.STANDARD_MODE), standardCell.getTooltip().getText());

            ShellMemoryModeComboBox.MemoryModeCell compressionCell = new ShellMemoryModeComboBox.MemoryModeCell();
            compressionCell.updateItem(combo.getItems().get(1), false);

            ShellMemoryModeComboBox.MemoryModeCell swapCell = new ShellMemoryModeComboBox.MemoryModeCell();
            swapCell.updateItem(combo.getItems().get(2), false);
            assertEquals(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_SWAP_MODE), swapCell.getTooltip().getText());
            assertEquals(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_MODE), compressionCell.getTooltip().getText());
            assertEquals(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_MODE), compressionCell.getTooltip().getText());

            combo.select(ShellMemoryUtil.STANDARD_MODE);
            assertEquals(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.STANDARD_MODE), combo.getTooltip().getText());
            combo.select(ShellMemoryUtil.COMPRESSION_SWAP_MODE);
            assertEquals(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_SWAP_MODE), combo.getTooltip().getText());
            combo.select(ShellMemoryUtil.COMPRESSION_MODE);
            assertEquals(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_MODE), combo.getTooltip().getText());
        });
    }
}
