package com.family.resource.controller;

import com.family.resource.entity.Resource;
import com.family.resource.service.ResourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
@CrossOrigin(origins = "*")
public class ResourceSearchController {

    @Autowired
    private ResourceService resourceService;

    /**
     * 全局资源搜索接口
     * 支持关键词、分类、文件大小、日期范围等多条件搜索
     * 
     * @param keyword 搜索关键词（文件名、文件类型、上传者等）
     * @param category 文件分类（PICTURE, MUSIC, MOVIE, FILE, UNDEFINED）
     * @param size 文件大小条件（small: <1MB, medium: 1-10MB, large: >10MB）
     * @param dateRange 日期范围（today, week, month, year, custom）
     * @param startDate 自定义开始日期（当dateRange为custom时使用）
     * @param endDate 自定义结束日期（当dateRange为custom时使用）
     * @return 搜索结果
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchResources(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String dateRange,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate) {
        
        try {
            boolean hasValidSearchCondition = 
                (keyword != null && !keyword.trim().isEmpty()) ||
                (category != null && !category.trim().isEmpty()) ||
                (size != null && !size.trim().isEmpty()) ||
                (dateRange != null && !dateRange.trim().isEmpty());
            
            if (!hasValidSearchCondition) {
                return ResponseEntity.badRequest().body(createErrorResponse("请至少提供一个搜索条件"));
            }

            // 执行搜索
            List<Resource> searchResults = resourceService.searchResources(
                    keyword, category, size, dateRange, startDate, endDate);

            // 构建响应
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "搜索成功");
            response.put("data", searchResults);
            response.put("total", searchResults.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("搜索失败: " + e.getMessage()));
        }
    }

    /**
     * 高级搜索接口 - 支持更复杂的搜索条件
     */
    @PostMapping("/advanced-search")
    public ResponseEntity<?> advancedSearch(@RequestBody Map<String, Object> searchParams) {
        try {
            // 提取搜索参数
            String keyword = (String) searchParams.get("keyword");
            String category = (String) searchParams.get("category");
            String size = (String) searchParams.get("size");
            String dateRange = (String) searchParams.get("dateRange");
            String startDateStr = (String) searchParams.get("startDate");
            String endDateStr = (String) searchParams.get("endDate");

        
            // 目前简化处理，直接调用基础搜索
            List<Resource> searchResults = resourceService.searchResources(
                    keyword, category, size, dateRange, null, null);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "高级搜索成功");
            response.put("data", searchResults);
            response.put("total", searchResults.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("高级搜索失败: " + e.getMessage()));
        }
    }

    /**
     * 获取搜索建议（自动完成）
     */
    @GetMapping("/suggestions")
    public ResponseEntity<?> getSearchSuggestions(@RequestParam String query) {
        try {
            if (query == null || query.trim().isEmpty()) {
                return ResponseEntity.ok(createSuccessResponse("请输入搜索关键词", new HashMap<>()));
            }

            // 获取搜索建议（文件名、分类等）
            Map<String, Object> suggestions = resourceService.getSearchSuggestions(query.trim());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取搜索建议成功");
            response.put("data", suggestions);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取搜索建议失败: " + e.getMessage()));
        }
    }

    /**
     * 热门搜索关键词
     */
    @GetMapping("/hot-keywords")
    public ResponseEntity<?> getHotKeywords() {
        try {
            List<String> hotKeywords = resourceService.getHotKeywords();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取热门关键词成功");
            response.put("data", hotKeywords);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("获取热门关键词失败: " + e.getMessage()));
        }
    }

    /**
     * 创建成功响应
     */
    private Map<String, Object> createSuccessResponse(String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("data", data);
        return response;
    }

    /**
     * 创建错误响应
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}