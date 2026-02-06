package com.family.resource.service;

import com.family.resource.entity.Resource;
import com.family.resource.entity.User;
import com.family.resource.repository.ResourceRepository;
import com.family.resource.repository.UserRepository;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ResourceService {    

     @Autowired
    private ResourceRepository resourceRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${file.upload-dir}")
    private String uploadDir; // 从配置文件读取


    // 确保上传目录存在
    @PostConstruct
    public void init() {
        try {
            // 创建上传目录和子目录
            String[] categories = {"MOVIE", "MUSIC", "PICTURE", "FILE", "UNDEFINED"};
            for (String category : categories) {
                File dir = new File(uploadDir + category);
                if (!dir.exists()) {
                    dir.mkdirs();
                }
            }
            log.info("上传目录初始化完成: {}", uploadDir);
        } catch (Exception e) {
            log.error("上传目录初始化失败: {}", e.getMessage());
        }
    }

   
    // 获取资源详情
    public Resource getResourceById(Integer id) {
        if (id == null) {
            return null; 
        }
        Optional<Resource> resource = resourceRepository.findById(id);
        return resource.orElse(null);
    }

    // 获取我的资源
    public List<Resource> getMyResources(String username) {
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isPresent()) {
            return resourceRepository.findMyResources(username, user.get().getId());
        }
        return new ArrayList<>();
    }

    // 获取所有资源（共享资源）
    public List<Resource> getAllResources() {
        return resourceRepository.findAll();
    }

    public List<Resource> getResources(String category){
        return resourceRepository.findByCategory(category);
    }

    // 上传文件
    public Map<String, Object> uploadFile(MultipartFile file, String category, String username) throws IOException {
        Map<String, Object> response = new HashMap<>();

        // 确保上传根目录存在
        File uploadRootDir = new File(uploadDir);
        if (!uploadRootDir.exists()) {
            boolean created = uploadRootDir.mkdirs();
            System.out.println("创建上传根目录 " + uploadDir + ": " + (created ? "成功" : "失败"));
            if (!created) {
                throw new IOException("无法创建上传根目录: " + uploadDir);
            }
        }

        // 创建分类目录
        String categoryDir = uploadDir + File.separator + category.toUpperCase();
        File categoryDirFile = new File(categoryDir);
        if (!categoryDirFile.exists()) {
            boolean created = categoryDirFile.mkdirs();
            System.out.println("创建分类目录 " + categoryDir + ": " + (created ? "成功" : "失败"));
            if (!created) {
                throw new IOException("无法创建分类目录: " + categoryDir);
            }
        }

        // 获取原始文件名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.trim().isEmpty()) {
            throw new RuntimeException("文件名不能为空");
        }

        // 生成唯一文件名
        String fileExtension = "";
        if (originalFilename.contains(".")) {
            fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String fileName = UUID.randomUUID().toString() + fileExtension;

        // 保存文件 - 使用完整的路径
        Path filePath = Paths.get(categoryDir, fileName);
        Files.copy(file.getInputStream(), filePath);

        // 获取用户信息
        Optional<User> user = userRepository.findByUsername(username);
        Integer ownerId = user.map(User::getId).orElse(0);

        // 手动检测文件类型
        String fileType = detectFileType(originalFilename, file.getContentType());

        // 创建资源对象
        Resource resource = new Resource();
        resource.setOriginalName(originalFilename);
        resource.setFileName(fileName);
        resource.setFileSize(file.getSize());
        resource.setFileType(fileType);
        resource.setCategory(category.toUpperCase());
        resource.setOwnerId(ownerId);
        resource.setOwnerName(username);
        resource.setUploadDate(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));

        // 保存到数据库
        Resource savedResource = resourceRepository.save(resource);

        response.put("success", true);
        response.put("message", "上传成功");
        response.put("filename", originalFilename);
        response.put("resourceId", savedResource.getId());
        response.put("filePath", filePath.toString());

        return response;
    }

    // 手动检测文件类型的方法
    private String detectFileType(String fileName, String contentType) {
        if (contentType != null && !contentType.equals("application/octet-stream")) {
            return contentType;
        }

        // 根据文件扩展名判断
        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();

        Map<String, String> fileTypeMap = new HashMap<>();
        fileTypeMap.put("doc", "application/msword");
        fileTypeMap.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        fileTypeMap.put("xls", "application/vnd.ms-excel");
        fileTypeMap.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        fileTypeMap.put("ppt", "application/vnd.ms-powerpoint");
        fileTypeMap.put("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        fileTypeMap.put("pdf", "application/pdf");
        fileTypeMap.put("txt", "text/plain");
        fileTypeMap.put("zip", "application/zip");
        fileTypeMap.put("rar", "application/x-rar-compressed");
        fileTypeMap.put("jpg", "image/jpeg");
        fileTypeMap.put("jpeg", "image/jpeg");
        fileTypeMap.put("png", "image/png");
        fileTypeMap.put("gif", "image/gif");
        fileTypeMap.put("mp4", "video/mp4");
        fileTypeMap.put("mp3", "audio/mpeg");

        return fileTypeMap.getOrDefault(extension, "application/octet-stream");
    }

    // 下载文件信息
    public Map<String, Object> downloadFile(Integer id) {
        if (id == null) {
            return null; 
        }
        Optional<Resource> resource = resourceRepository.findById(id);
        Map<String, Object> response = new HashMap<>();

        if (resource.isPresent()) {
            Resource res = resource.get();
            File file = new File(uploadDir + File.separator + res.getCategory().toUpperCase() + File.separator + res.getFileName());

            if (file.exists()) {
                response.put("success", true);
                response.put("filename", res.getOriginalName());
                response.put("filepath", file.getAbsolutePath());
                response.put("filesize", res.getFileSize());
                response.put("filetype", res.getFileType());
                return response;
            }
        }

        response.put("success", false);
        response.put("message", "文件不存在");
        return response;
    }

    // 删除资源
    public Map<String, Object> deleteResource(Integer id) {
        Map<String, Object> response = new HashMap<>();
           if (id == null) {
            return null; 
        }
        Optional<Resource> resource = resourceRepository.findById(id);
        if (resource.isPresent()) {
            // 删除文件
            Resource res = resource.get();
            File file = new File(uploadDir + File.separator + res.getCategory() + File.separator + res.getFileName());
            if (file.exists()) {
                boolean deleted = file.delete();
                System.out.println("删除文件 " + file.getAbsolutePath() + ": " + (deleted ? "成功" : "失败"));
            }

            resourceRepository.deleteById(id);

            response.put("success", true);
            response.put("message", "删除成功");
        } else {
            response.put("success", false);
            response.put("message", "资源不存在");
        }

        return response;
    }


    // 分享资源（简化版）
    public Map<String, Object> shareResource(Integer resourceId, List<Integer> sharedWithUsers) {
        // 简化实现：这里只是演示
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "分享成功");
        response.put("sharedCount", sharedWithUsers.size());
        return response;
    }

    // 获取按分类的资源
    public List<Resource> getResourcesByCategory(String category) {
        return resourceRepository.findByCategory(category.toUpperCase());
    }

    // 获取用户上传的资源
    public List<Resource> getResourcesByOwner(String ownerName) {
        return resourceRepository.findByOwnerName(ownerName);
    }

//资源搜索
    public List<Resource> searchResources(String keyword, String category, String size, 
                                         String dateRange, Date startDate, Date endDate) {
        // 获取所有资源作为基础数据集
        List<Resource> allResources = resourceRepository.findAll();
        
        return allResources.stream()
                .filter(resource -> filterByKeyword(resource, keyword))
                .filter(resource -> filterByCategory(resource, category))
                .filter(resource -> filterBySize(resource, size))
                .filter(resource -> filterByDateRange(resource, dateRange, startDate, endDate))
                .collect(Collectors.toList());
    }

    private boolean filterByKeyword(Resource resource, String keyword) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return true;
        }
        
        String searchTerm = keyword.toLowerCase();
        return resource.getOriginalName().toLowerCase().contains(searchTerm) ||
               resource.getFileName().toLowerCase().contains(searchTerm) ||
               resource.getFileType().toLowerCase().contains(searchTerm) ||
               resource.getOwnerName().toLowerCase().contains(searchTerm) ||
               resource.getCategory().toLowerCase().contains(searchTerm);
    }

    private boolean filterByCategory(Resource resource, String category) {
        // 前端传递的是空字符串，不是null
        if (category == null || category.trim().isEmpty()) {
            return true;
        }
        return resource.getCategory().equalsIgnoreCase(category);
    }


    private boolean filterBySize(Resource resource, String size) {
        // 前端传递的是空字符串，不是null
        if (size == null || size.trim().isEmpty()) {
            return true;
        }
        
        Long fileSize = resource.getFileSize();
        if (fileSize == null) return false;
        
        switch (size.toLowerCase()) {
            case "small":
                return fileSize < 1024 * 1024; // < 1MB
            case "medium":
                return fileSize >= 1024 * 1024 && fileSize <= 10 * 1024 * 1024; // 1-10MB
            case "large":
                return fileSize > 100 * 1024 * 1024; // > 100MB
            default:
                return true;
        }
    }

    /**
     * 日期范围过滤 - 修改为检查空字符串而不是null
     */
    private boolean filterByDateRange(Resource resource, String dateRange, Date startDate, Date endDate) {
        // 前端传递的是空字符串，不是null
        if (dateRange == null || dateRange.trim().isEmpty()) {
            return true;
        }
        
        try {
            String uploadDateStr = resource.getUploadDate();
            if (uploadDateStr == null) return false;
            
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date uploadDate = sdf.parse(uploadDateStr);
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(uploadDate);
            
            Calendar now = Calendar.getInstance();
            
            switch (dateRange.toLowerCase()) {
                case "today":
                    return isSameDay(calendar, now);
                case "week":
                    Calendar weekAgo = Calendar.getInstance();
                    weekAgo.add(Calendar.DAY_OF_YEAR, -7);
                    return calendar.after(weekAgo);
                case "month":
                    Calendar monthAgo = Calendar.getInstance();
                    monthAgo.add(Calendar.MONTH, -1);
                    return calendar.after(monthAgo);
                case "year":
                    Calendar yearAgo = Calendar.getInstance();
                    yearAgo.add(Calendar.YEAR, -1);
                    return calendar.after(yearAgo);
                case "custom":
                    if (startDate != null && endDate != null) {
                        return uploadDate.after(startDate) && uploadDate.before(endDate);
                    }
                    return true;
                default:
                    return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断是否为同一天
     */
    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    /**
     * 获取搜索建议
     */
    public Map<String, Object> getSearchSuggestions(String query) {
        Map<String, Object> suggestions = new HashMap<>();
        List<Resource> allResources = resourceRepository.findAll();
        
        // 文件名建议
        List<String> filenameSuggestions = allResources.stream()
                .map(Resource::getOriginalName)
                .filter(name -> name.toLowerCase().contains(query.toLowerCase()))
                .distinct()
                .limit(5)
                .collect(Collectors.toList());
        
        // 分类建议
        List<String> categorySuggestions = allResources.stream()
                .map(Resource::getCategory)
                .filter(cat -> cat.toLowerCase().contains(query.toLowerCase()))
                .distinct()
                .limit(3)
                .collect(Collectors.toList());
        
        // 上传者建议
        List<String> ownerSuggestions = allResources.stream()
                .map(Resource::getOwnerName)
                .filter(owner -> owner.toLowerCase().contains(query.toLowerCase()))
                .distinct()
                .limit(3)
                .collect(Collectors.toList());
        
        suggestions.put("filenames", filenameSuggestions);
        suggestions.put("categories", categorySuggestions);
        suggestions.put("owners", ownerSuggestions);
        
        return suggestions;
    }

    /**
     * 获取热门搜索关键词
     */
    public List<String> getHotKeywords() {
        // 这里可以返回一些预设的热门关键词
        // 在实际项目中，可以从搜索日志中动态获取
        return Arrays.asList(
            "文档", "图片", "音乐", "视频", "PDF", 
            "Word", "Excel", "PPT", "压缩包", "代码"
        );
    }

    public boolean hasPermission(String username, Integer resourceId) {
        // 1. 获取资源
        Resource resource = resourceRepository.findById(resourceId).orElse(null);
        if (resource == null) {
            return false;
        }

        // 2. 检查是否是资源所有者
        if (resource.getOwnerName() != null && resource.getOwnerName().equals(username)) {
            return true;
        }

        // 3. 检查是否被分享给该用户
        // 注意：这里假设您有一个ResourceShare实体类，用于记录分享关系
        // 如果没有，可以暂时只验证所有者权限

        // 临时方案：如果用户是资源所有者，则有权限
        // 未来可以扩展分享功能

        return false;
    }

    /**
     * 获取用户有权限访问的资源（包括自己创建的和被分享的）
     */
    public List<Resource> getAccessibleResources(String username) {
        List<Resource> accessibleResources = new ArrayList<>();
    
        // 获取自己创建的资源
        List<Resource> ownResources = resourceRepository.findByOwnerName(username);
        accessibleResources.addAll(ownResources);
    
        // 获取被分享给自己的资源
        // 这里需要实现分享逻辑
    
        return accessibleResources;
    }
    
    /**
     * 获取用户有权限访问的指定分类资源
     */
    public List<Resource> getAccessibleResourcesByCategory(String username, String category) {
         log.info("===== ResourceService.getAccessibleResourcesByCategory开始 =====");
    log.info("参数: username={}, category={}", username, category);

        List<Resource> accessibleResources = new ArrayList<>();
    try{
             log.info("查询数据库: findByOwnerNameAndCategory");
        // 获取自己创建的指定分类资源
        List<Resource> ownResources = resourceRepository.findByOwnerNameAndCategory(username, category);
        accessibleResources.addAll(ownResources);
    
         log.info("查询结果: {} 条记录", ownResources.size());
          log.info("===== ResourceService.getAccessibleResourcesByCategory结束 =====");
        return accessibleResources;
    } catch (Exception e) {
        log.error("获取用户有权限访问的指定分类资源时出错: {}", e.getMessage(), e);
        throw e;
    }

}

}