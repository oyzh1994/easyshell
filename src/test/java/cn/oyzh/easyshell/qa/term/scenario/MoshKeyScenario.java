package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.mosh.ShellMoshHelper;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Mosh 专有场景：按键到 ANSI 序列的映射。
 *
 * <p>mosh 不走本地 tty 的 termios 模式切换，方向键/Home/End 必须使用 SS3
 * (ESC O) 序列。本场景固定这些边界；其他协议记 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class MoshKeyScenario implements TermScenario {

    private static final String NAME = "mosh-keys";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsMoshKeys()) {
            TermAssert.skip(driver, matrix, NAME, "mosh-key-map", "协议不通过按键映射转发输入");
            return;
        }
        TermAssert.check(driver, matrix, NAME, "mosh-key-map", () -> {
            TermAssert.arrayEquals(new byte[]{0x7f},
                    ShellMoshHelper.mapKeyToAnsiSequence(this.event(KeyCode.BACK_SPACE)),
                    "BACK_SPACE 应映射为 DEL");
            TermAssert.arrayEquals(new byte[]{'\t'},
                    ShellMoshHelper.mapKeyToAnsiSequence(this.event(KeyCode.TAB)),
                    "TAB 映射错误");
            TermAssert.arrayEquals(new byte[]{0x1b, 'O', 'A'},
                    ShellMoshHelper.mapKeyToAnsiSequence(this.event(KeyCode.UP)),
                    "UP 应为 SS3 A");
            TermAssert.arrayEquals(new byte[]{0x1b, 'O', 'H'},
                    ShellMoshHelper.mapKeyToAnsiSequence(this.event(KeyCode.HOME)),
                    "HOME 应为 SS3 H");
            TermAssert.arrayEquals(new byte[]{0x1b, '[', '5', '~'},
                    ShellMoshHelper.mapKeyToAnsiSequence(this.event(KeyCode.PAGE_UP)),
                    "PAGE_UP 应为 CSI 5~");
            TermAssert.equals(null,
                    ShellMoshHelper.mapKeyToAnsiSequence(this.event(KeyCode.A)),
                    "普通字符不应产生转义序列");
        });
    }

    /**
     * 构造测试按键事件。
     *
     * @param code 键码
     * @return 事件
     */
    private KeyEvent event(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }
}
