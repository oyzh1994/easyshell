package cn.oyzh.easyshell.test.rdp;

/**
 * 位图数据
 *
 * @author oyzh
 * @since 2026-02-25
 */
public class BitmapData {
    private int x, y, width, height;
    private int bitsPerPixel;
    private short flags;
    private byte[] data;
    
    // Getters and Setters
    public int getX() { return x; }
    /**
     * 设置X
     *
     * @param x 参数
     */
    public void setX(int x) { this.x = x; }
    
    /**
     * 获取Y
     *
     * @return 获取到的Y
     */
    public int getY() { return y; }
    /**
     * 设置Y
     *
     * @param y 参数
     */
    public void setY(int y) { this.y = y; }
    
    /**
     * 获取宽度
     *
     * @return 获取到的宽度
     */
    public int getWidth() { return width; }
    /**
     * 设置宽度
     *
     * @param width 宽度
     */
    public void setWidth(int width) { this.width = width; }
    
    /**
     * 获取高度
     *
     * @return 获取到的高度
     */
    public int getHeight() { return height; }
    /**
     * 设置高度
     *
     * @param height 高度
     */
    public void setHeight(int height) { this.height = height; }
    
    /**
     * 获取BitsPerPixel
     *
     * @return 获取到的BitsPerPixel
     */
    public int getBitsPerPixel() { return bitsPerPixel; }
    /**
     * 设置BitsPerPixel
     *
     * @param bitsPerPixel bitsPerPixel
     */
    public void setBitsPerPixel(int bitsPerPixel) { this.bitsPerPixel = bitsPerPixel; }
    
    /**
     * 获取Flags
     *
     * @return 获取到的Flags
     */
    public short getFlags() { return flags; }
    /**
     * 设置Flags
     *
     * @param flags 参数
     */
    public void setFlags(short flags) { this.flags = flags; }
    
    /**
     * 获取数据
     *
     * @return 获取到的数据
     */
    public byte[] getData() { return data; }
    /**
     * 设置数据
     *
     * @param data 数据
     */
    public void setData(byte[] data) { this.data = data; }
}
