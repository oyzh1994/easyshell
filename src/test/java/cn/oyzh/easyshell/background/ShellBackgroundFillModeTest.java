package cn.oyzh.easyshell.background;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * 主窗口背景图片填充模式测试
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellBackgroundFillModeTest {

    /**
     * 空或未知标识回退为默认适合模式
     */
    @Test
    public void defaultsToFitForBlankAndUnknown() {
        assertEquals(ShellBackgroundFillMode.FIT, ShellBackgroundFillMode.of(null));
        assertEquals(ShellBackgroundFillMode.FIT, ShellBackgroundFillMode.of(""));
        assertEquals(ShellBackgroundFillMode.FIT, ShellBackgroundFillMode.of("   "));
        assertEquals(ShellBackgroundFillMode.FIT, ShellBackgroundFillMode.of("unknown"));
        assertEquals("fit", ShellBackgroundFillMode.DEFAULT_ID);
    }

    /**
     * 解析各填充模式标识并忽略大小写
     */
    @Test
    public void resolvesAllModesCaseInsensitively() {
        assertEquals(ShellBackgroundFillMode.STRETCH, ShellBackgroundFillMode.of("stretch"));
        assertEquals(ShellBackgroundFillMode.FIT, ShellBackgroundFillMode.of("FIT"));
        assertEquals(ShellBackgroundFillMode.CENTER, ShellBackgroundFillMode.of("Center"));
        assertEquals(ShellBackgroundFillMode.TILE, ShellBackgroundFillMode.of("tile"));
        assertEquals("stretch", ShellBackgroundFillMode.STRETCH.id());
        assertEquals("fit", ShellBackgroundFillMode.FIT.id());
        assertEquals("center", ShellBackgroundFillMode.CENTER.id());
        assertEquals("tile", ShellBackgroundFillMode.TILE.id());
    }

    /**
     * 枚举顺序与界面下拉展示顺序一致：拉伸、适合、居中、平铺
     */
    @Test
    public void valuesMatchUiOrder() {
        assertArrayEquals(new ShellBackgroundFillMode[]{
                ShellBackgroundFillMode.STRETCH,
                ShellBackgroundFillMode.FIT,
                ShellBackgroundFillMode.CENTER,
                ShellBackgroundFillMode.TILE
        }, ShellBackgroundFillMode.values());
    }
}
