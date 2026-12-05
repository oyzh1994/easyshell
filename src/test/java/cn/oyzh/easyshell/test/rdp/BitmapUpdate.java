package cn.oyzh.easyshell.test.rdp;

import java.util.ArrayList;
import java.util.List; /**
 * 位图更新
 *
 * @author oyzh
 * @since 2026-02-25
 */
public class BitmapUpdate {
    private short updateType;
    private List<BitmapData> bitmaps = new ArrayList<>();
    
    /**
     * 获取更新类型
     *
     * @return 获取到的更新类型
     */
    public short getUpdateType() { return updateType; }
    /**
     * 设置更新类型
     *
     * @param updateType 更新类型
     */
    public void setUpdateType(short updateType) { this.updateType = updateType; }
    
    /**
     * 获取Bitmaps
     *
     * @return 获取到的Bitmaps
     */
    public List<BitmapData> getBitmaps() { return bitmaps; }
    /**
     * 添加Bitmap
     *
     * @param bitmap 参数
     */
    public void addBitmap(BitmapData bitmap) { bitmaps.add(bitmap); }
}
