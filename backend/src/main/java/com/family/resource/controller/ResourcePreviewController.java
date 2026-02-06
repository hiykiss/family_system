package com.family.resource.controller;

import com.family.resource.entity.Resource;
import com.family.resource.service.PreviewTokenService;
import com.family.resource.service.ResourceService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;


import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/resources")
@CrossOrigin(origins = "*")
public class ResourcePreviewController {

    @Autowired
    private ResourceService resourceService;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Value("${jwt.secret}")
    private String jwtSecret; // 从配置文件读取JWT密钥

    @Autowired
    private PreviewTokenService previewTokenService;

    @GetMapping("/preview/{id}")
    public ResponseEntity<?> previewFile(@PathVariable Integer id,
                                         HttpServletRequest request) {
        try {
            // 从请求头获取Authorization信息
            String authHeader = request.getHeader("Authorization");
            String username = null;
            
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                try {
                    // 解析token获取用户名 - 使用配置文件中的密钥
                    Claims claims = Jwts.parserBuilder()
                            .setSigningKey(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                            .build()
                            .parseClaimsJws(token)
                            .getBody();
                    username = claims.getSubject();
                } catch (Exception e) {
                    log.warn("Token解析失败: {}", e.getMessage());
                }
            }
            
            if (username == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(createErrorResponse("未授权访问"));
            }

            Resource resource = resourceService.getResourceById(id);
            if (resource == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("资源不存在"));
            }

            // 权限验证：用户是否是资源的所有者或有权限访问
            boolean hasPermission = resourceService.hasPermission(username, id);
            if (!hasPermission) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(createErrorResponse("无权限访问此资源"));
            }

            // 构建文件路径
            String filePath = uploadDir + resource.getCategory() + File.separator + resource.getFileName();
            File file = new File(filePath);

            if (!file.exists()) {
                return ResponseEntity.badRequest().body(createErrorResponse("文件不存在"));
            }

            // 根据文件类型设置Content-Type
            String contentType = resource.getFileType();
            if (contentType == null || contentType.isEmpty()) {
                contentType = "application/octet-stream";
            }

            // 返回文件流
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + resource.getOriginalName() + "\"")
                    .body(new FileSystemResource(file));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("预览失败: " + e.getMessage()));
        }
    }

    @GetMapping("/text/{id}")
    public ResponseEntity<?> getTextContent(@PathVariable Integer id,
                                            HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute("username");
            if (username == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(createErrorResponse("未授权访问"));
            }

            Resource resource = resourceService.getResourceById(id);
            if (resource == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("资源不存在"));
            }

            // 权限验证
            boolean hasPermission = resourceService.hasPermission(username, id);
            if (!hasPermission) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(createErrorResponse("无权限访问此资源"));
            }

            // 检查文件类型是否为文本文件
            String fileName = resource.getOriginalName().toLowerCase();
            boolean isTextFile = fileName.endsWith(".txt") || fileName.endsWith(".md") ||
                    fileName.endsWith(".js") || fileName.endsWith(".html") ||
                    fileName.endsWith(".css") || fileName.endsWith(".json") ||
                    fileName.endsWith(".xml") || fileName.endsWith(".java") ||
                    fileName.endsWith(".py") || fileName.endsWith(".cpp");

            if (!isTextFile) {
                return ResponseEntity.badRequest().body(createErrorResponse("不是文本文件"));
            }

            // 构建文件路径
            String filePath = uploadDir + resource.getCategory() + File.separator + resource.getFileName();
            Path path = Path.of(filePath);

            if (!Files.exists(path)) {
                return ResponseEntity.badRequest().body(createErrorResponse("文件不存在"));
            }

            // 读取文件内容
            String content = Files.readString(path);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("filename", resource.getOriginalName());
            response.put("content", content);
            response.put("size", resource.getFileSize());
            response.put("encoding", "UTF-8");

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.badRequest().body(createErrorResponse("读取文件失败: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取文本内容失败: " + e.getMessage()));
        }
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}