package com.family.resource.entity;
import jakarta.persistence.*; // 如果是Spring Boot 3.x

import java.util.Objects;


@Entity
@Table(name = "resources")
public class Resource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String originalName;
    private String fileName;
    private Long fileSize;
    private String fileType;
    private String category;
    private Integer ownerId;
    private String ownerName;
    private String uploadDate;

    // 1. 无参构造方法（对应@NoArgsConstructor）
    public Resource() {
    }

    // 2. 全参构造方法（对应@AllArgsConstructor）
    public Resource(Integer id, String originalName, String fileName, Long fileSize,
                    String fileType, String category, Integer ownerId,
                    String ownerName, String uploadDate) {
        this.id = id;
        this.originalName = originalName;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.fileType = fileType;
        this.category = category;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.uploadDate = uploadDate;
    }


    // 3. Getter方法（对应@Data的getter部分）
    public Integer getId() {
        return id;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getFileName() {
        return fileName;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public String getFileType() {
        return fileType;
    }

    public String getCategory() {
        return category;
    }

    public Integer getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getUploadDate() {
        return uploadDate;
    }

    // 4. Setter方法（对应@Data的setter部分）
    public void setId(Integer id) {
        this.id = id;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setOwnerId(Integer ownerId) {
        this.ownerId = ownerId;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public void setUploadDate(String uploadDate) {
        this.uploadDate = uploadDate;
    }

    // 5. toString方法（可选，但建议添加）
    @Override
    public String toString() {
        return "Resource{" +
                "id=" + id +
                ", originalName='" + originalName + '\'' +
                ", fileName='" + fileName + '\'' +
                ", fileSize=" + fileSize +
                ", fileType='" + fileType + '\'' +
                ", category='" + category + '\'' +
                ", ownerId=" + ownerId +
                ", ownerName='" + ownerName + '\'' +
                ", uploadDate='" + uploadDate + '\'' +
                '}';
    }

    // 6. equals和hashCode方法（可选，但对集合操作重要）
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Resource resource = (Resource) o;
        return Objects.equals(id, resource.id) &&
                Objects.equals(fileName, resource.fileName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fileName);
    }
}