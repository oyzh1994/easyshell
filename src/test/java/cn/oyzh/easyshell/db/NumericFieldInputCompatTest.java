package cn.oyzh.easyshell.db;

import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;

/**
 * 数字输入框对中文输入法全角标点、数字键盘逗号的兼容测试。
 *
 * <p>中文输入法在「中文标点」状态下，小数点会输出全角句号「。」，全角状态下的数字是「１２３」，
 * 数字键盘还可能送出逗号。这些字符过不了数字校验，被过滤器静默丢弃，
 * 用户看到的现象是「数字能输入、小数点输不进去」。输入过滤必须在校验前折算成半角。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class NumericFieldInputCompatTest {

    /**
     * 初始化 JavaFX 工具包
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void initFx() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException ex) {
            latch.countDown();
        }
        latch.await(10, TimeUnit.SECONDS);
    }

    /**
     * 小数输入框：全角句号、全角逗号、半角逗号、全角数字都要能落成半角小数
     */
    @Test
    public void decimalFieldAcceptsChinesePunctuation() {
        assertEquals("1111.", this.type(new DecimalTextField(), "1", "1", "1", "1", "。"));
        assertEquals("1111.", this.type(new DecimalTextField(), "1", "1", "1", "1", "．"));
        assertEquals("1111.", this.type(new DecimalTextField(), "1", "1", "1", "1", "，"));
        assertEquals("1111.", this.type(new DecimalTextField(), "1", "1", "1", "1", ","));
        assertEquals("1111.5", this.type(new DecimalTextField(), "1", "1", "1", "1", "。", "5"));
        // 全角数字折算成半角
        assertEquals("12.5", this.type(new DecimalTextField(), "１", "２", "。", "５"));
        // 负号同样兼容全角
        assertEquals("-12", this.type(new DecimalTextField(), "－", "１", "２"));
    }

    /**
     * 整数输入框：全角数字可以输入，小数点仍然被拒绝
     */
    @Test
    public void numberFieldNormalizesDigitsOnly() {
        assertEquals("12", this.type(new NumberTextField(), "１", "２"));
        // 整数框里小数点被丢弃，数字照常追加
        assertEquals("125", this.type(new NumberTextField(), "1", "2", "。", "5"));
    }

    /**
     * 逐字输入
     *
     * @param field 输入框
     * @param chars 待输入字符
     * @return 输入后的文本
     */
    private String type(javafx.scene.control.TextField field, String... chars) {
        for (String c : chars) {
            field.insertText(field.getLength(), c);
        }
        return field.getText();
    }
}
