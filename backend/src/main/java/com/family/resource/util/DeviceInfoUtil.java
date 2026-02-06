package com.family.resource.util;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;

@Slf4j
@Component
public class DeviceInfoUtil {
    
    private DeviceInfoUtil() {
        // 工具类，防止实例化
    }
    
    /**
     * 获取客户端IP地址
     */
    public static String getClientIp(HttpServletRequest request) {
        String ipAddress = request.getHeader("X-Forwarded-For");
        
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getRemoteAddr();
        }
        
        // 对于多个IP的情况，取第一个IP
        if (ipAddress != null && ipAddress.contains(",")) {
            ipAddress = ipAddress.split(",")[0].trim();
        }
        
        // 处理本地IP
        if ("0:0:0:0:0:0:0:1".equals(ipAddress) || "127.0.0.1".equals(ipAddress)) {
            try {
                ipAddress = InetAddress.getLocalHost().getHostAddress();
            } catch (UnknownHostException e) {
                log.warn("获取本地IP失败: {}", e.getMessage());
            }
        }
        
        return ipAddress;
    }
    
    /**
     * 获取设备信息
     */
    public static String getDeviceInfo(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        String ipAddress = getClientIp(request);
        
        StringBuilder deviceInfo = new StringBuilder();
        
        // 解析User-Agent获取设备信息
        if (userAgent != null) {
            if (userAgent.toLowerCase().contains("mobile")) {
                deviceInfo.append("Mobile");
            } else if (userAgent.toLowerCase().contains("tablet")) {
                deviceInfo.append("Tablet");
            } else {
                deviceInfo.append("Desktop");
            }
            
            // 添加浏览器信息
            if (userAgent.toLowerCase().contains("chrome")) {
                deviceInfo.append("/Chrome");
            } else if (userAgent.toLowerCase().contains("firefox")) {
                deviceInfo.append("/Firefox");
            } else if (userAgent.toLowerCase().contains("safari")) {
                deviceInfo.append("/Safari");
            } else if (userAgent.toLowerCase().contains("edge")) {
                deviceInfo.append("/Edge");
            }
        } else {
            deviceInfo.append("Unknown");
        }
        
        deviceInfo.append(" [").append(ipAddress).append("]");
        
        return deviceInfo.toString();
    }
    
    /**
     * 获取请求来源信息
     */
    public static String getRequestSource(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        String origin = request.getHeader("Origin");
        
        if (origin != null && !origin.isEmpty()) {
            return origin;
        } else if (referer != null && !referer.isEmpty()) {
            return referer;
        } else {
            return "Direct";
        }
    }
}