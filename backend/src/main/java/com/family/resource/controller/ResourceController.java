package com.family.resource.controller;

import com.family.resource.entity.Resource;
import com.family.resource.entity.User;
import com.family.resource.service.PreviewTokenService;
import com.family.resource.service.ResourceService;
import com.family.resource.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;
import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/resources")
@CrossOrigin(origins = "*")
public class ResourceController {


    @Autowired
    private ResourceService resourceService;

    @Value("${file.upload-dir}")
    private String uploadDir; // 从配置文件读取

    @Autowired
    private UserService userService;

    @Autowired
    private PreviewTokenService previewTokenService;


    // 获取我的资源
    @GetMapping("/my")
    public ResponseEntity<?> getMyResources(@RequestParam String username) {
        try {
            List<Resource> resources = resourceService.getMyResources(username);
            return ResponseEntity.ok(resources);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取资源失败: " + e.getMessage()));
        }
    }

    // 获取共享资源
    @GetMapping("/shared")
    public ResponseEntity<?> getSharedResources() {
        try {
            List<Resource> allResources = resourceService.getAllResources();
            return ResponseEntity.ok(allResources);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取共享资源失败: " + e.getMessage()));
        }
    }

    
    @GetMapping("/getResource")
    public ResponseEntity<?> getResources(@RequestParam String category, HttpServletRequest request) {
        log.info(category);
        try {
            // 从请求属性中获取JWT验证过的username（由JwtAuthenticationFilter设置）
            String username = (String) request.getAttribute("username");
            
            if (username == null || username.isEmpty()) {
                log.warn("JWT认证失败: 无法获取用户名");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(createErrorResponse("未授权访问"));
            }
            
            log.info("用户 {} 请求获取 {} 分类资源", username, category);
            
            // 使用JWT中的username，按分类获取用户有权限访问的资源
            List<Resource> accessibleResources = resourceService.getAccessibleResourcesByCategory(username, category);
            
            log.info("返回 {} 个资源给用户 {}", accessibleResources.size(), username);
            return ResponseEntity.ok(accessibleResources);
            
        } catch (Exception e) {
            log.error("获取资源失败: category={}, error={}", category, e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("获取资源失败: " + e.getMessage()));
        }
    }

    // 上传文件
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("category") String category,
            @RequestParam("username") String username) {

        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(createErrorResponse("文件不能为空"));
            }

            Map<String, Object> result = resourceService.uploadFile(file, category, username);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("上传失败: " + e.getMessage()));
        }
    }



    // 下载文件 - 添加权限验证
    @GetMapping("/download/{id}")
    public ResponseEntity<?> downloadFile(@PathVariable Integer id,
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

            String contentType = resource.getFileType();
            if (contentType == null || contentType.isEmpty()) {
                contentType = "application/octet-stream";
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + resource.getOriginalName() + "\"")
                    .body(new FileSystemResource(file));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("下载失败: " + e.getMessage()));
        }
    }


    // 删除资源
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteResource(@PathVariable Integer id) {
        try {
            Map<String, Object> result = resourceService.deleteResource(id);

            if ((Boolean) result.get("success")) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("删除失败: " + e.getMessage()));
        }
    }

    // 分享资源
    @PostMapping("/share")
    public ResponseEntity<?> shareResource(@RequestBody Map<String, Object> request) {
        try {
            Integer resourceId = (Integer) request.get("resourceId");
            @SuppressWarnings("unchecked")
            List<Integer> sharedWith = (List<Integer>) request.get("sharedWith");

            if (resourceId == null || sharedWith == null || sharedWith.isEmpty()) {
                return ResponseEntity.badRequest().body(createErrorResponse("参数不完整"));
            }

            Map<String, Object> result = resourceService.shareResource(resourceId, sharedWith);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("分享失败: " + e.getMessage()));
        }
    }

    // 按分类获取资源
    @GetMapping("/category/{category}")
    public ResponseEntity<?> getByCategory(@PathVariable String category) {
        try {
            List<Resource> resources = resourceService.getResourcesByCategory(category);
            return ResponseEntity.ok(resources);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取分类资源失败: " + e.getMessage()));
        }
    }

    // 获取用户资源
    @GetMapping("/owner/{ownerName}")
    public ResponseEntity<?> getByOwner(@PathVariable String ownerName) {
        try {
            List<Resource> resources = resourceService.getResourcesByOwner(ownerName);
            return ResponseEntity.ok(resources);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取用户资源失败: " + e.getMessage()));
        }
    }

    // 获取资源详情
    @GetMapping("/{id}")
    public ResponseEntity<?> getResourceById(@PathVariable Integer id) {
        try {
            Resource resource = resourceService.getResourceById(id);
            if (resource != null) {
                return ResponseEntity.ok(resource);
            } else {
                return ResponseEntity.badRequest().body(createErrorResponse("资源不存在"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取资源失败: " + e.getMessage()));
        }
    }

    // 获取所有用户（用于分享选择）
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(@RequestParam(required = false) String currentUser) {
        try {
            List<User> users;
            if (currentUser != null && !currentUser.isEmpty()) {
                users = userService.getAllUsersExceptCurrent(currentUser);
            } else {
                users = userService.getAllUsers();
            }
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取用户列表失败: " + e.getMessage()));
        }
    }

        // 测试接口
    @GetMapping("/test")
    public ResponseEntity<?> test() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "ok");
        response.put("message", "资源服务正常");
        response.put("timestamp", new Date());
        return ResponseEntity.ok(response);
    }
    @GetMapping("/preview-token/{id}")
    public ResponseEntity<?> getPreviewToken(@PathVariable Integer id, HttpServletRequest request) {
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

            // 生成预览令牌
            String token = previewTokenService.generatePreviewToken(id, username);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("token", token);
            response.put("expiresIn", 1800); // 30分钟，单位秒

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取预览令牌失败: " + e.getMessage()));
        }
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}