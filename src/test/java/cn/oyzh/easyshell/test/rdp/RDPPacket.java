package cn.oyzh.easyshell.test.rdp;

/**
 * RDP 数据包类
 *
 * @author oyzh
 * @since 2026-02-25
 */
public class RDPPacket {
    private byte flags;
    private short securityFlags;
    private byte[] pduData;
    
    // Getters and Setters
    public byte getFlags() { return flags; }
    /**
     * 设置Flags
     *
     * @param flags 参数
     */
    public void setFlags(byte flags) { this.flags = flags; }
    
    /**
     * 获取SecurityFlags
     *
     * @return 获取到的SecurityFlags
     */
    public short getSecurityFlags() { return securityFlags; }
    /**
     * 设置SecurityFlags
     *
     * @param securityFlags securityFlags
     */
    public void setSecurityFlags(short securityFlags) { this.securityFlags = securityFlags; }
    
    /**
     * 获取Pdu数据
     *
     * @return 获取到的Pdu数据
     */
    public byte[] getPduData() { return pduData; }
    /**
     * 设置Pdu数据
     *
     * @param pduData pdu数据
     */
    public void setPduData(byte[] pduData) { this.pduData = pduData; }
}

