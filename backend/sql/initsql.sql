-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS family_resource_db
DEFAULT CHARACTER SET utf8mb4
DEFAULT COLLATE utf8mb4_unicode_ci;

USE family_resource_db;

-- 2. 创建用户表
CREATE TABLE IF NOT EXISTS users (
    id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50) NOT NULL,
    created_at VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 创建资源表
CREATE TABLE IF NOT EXISTS resources (
    id INT PRIMARY KEY AUTO_INCREMENT,
    original_name VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_size BIGINT NOT NULL,
    file_type VARCHAR(100) NOT NULL,
    category VARCHAR(20) NOT NULL,
    owner_id INT NOT NULL,
    owner_name VARCHAR(50),
    upload_date VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 插入初始用户数据
INSERT INTO users (username, password, nickname, created_at) VALUES
('admin', '123456', '管理员', '2024-01-01 00:00:00'),
('user_one', '123456', '一号用户', '2024-01-01 00:00:00'),
('user_two', '123456', '二号用户', '2024-01-01 00:00:00'),
('user_three', '123456', '三号用户', '2024-01-01 00:00:00'),
('user_four', '123456', '四号用户', '2024-01-01 00:00:00');

-- 5. 插入示例资源数据
INSERT INTO resources (original_name, file_name, file_size, file_type, category, owner_id, owner_name, upload_date) VALUES
('电影示例.mp4', 'movie_sample.mp4', 1048576, 'video/mp4', 'MOVIE', 1, 'admin', '2024-01-15 10:30:00'),
('音乐示例.mp3', 'music_sample.mp3', 524288, 'audio/mp3', 'MUSIC', 2, 'user_one', '2024-01-16 14:20:00'),
('图片示例.jpg', 'picture_sample.jpg', 209715, 'image/jpeg', 'PICTURE', 3, 'user_two', '2024-01-17 09:15:00'),
('文档示例.pdf', 'document_sample.pdf', 314572, 'application/pdf', 'FILE', 4, 'user_three', '2024-01-18 16:45:00'),
('家庭照片.jpg', 'family_photo.jpg', 102400, 'image/jpeg', 'PICTURE', 1, 'admin', '2024-01-19 11:00:00'),
('学习资料.pdf', 'study_material.pdf', 512000, 'application/pdf', 'FILE', 2, 'user_one', '2024-01-20 15:30:00');

-- 6. 查看数据
SELECT '用户表数据:' AS '';
SELECT * FROM users;

SELECT '资源表数据:' AS '';
SELECT * FROM resources;




--定时清垃圾：
ALTER TABLE resources
ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE',
ADD COLUMN expires_at TIMESTAMP NULL,
ADD INDEX idx_status_expires (status, expires_at);


SET GLOBAL event_scheduler = ON;


DELIMITER $$
CREATE EVENT cleanup_expired_resources
ON SCHEDULE EVERY 1 DAY
STARTS CURRENT_DATE + INTERVAL 1 DAY
DO
BEGIN

    UPDATE resources
    SET status = 'EXPIRED'
    WHERE expires_at < NOW()
      AND status = 'ACTIVE';


END$$
DELIMITER ;

--限制：

ALTER TABLE resources
-- 文件大小不能超过2GB
ADD CONSTRAINT chk_file_size CHECK (file_size <= 2147483648),
-- 分类只能是固定值
ADD CONSTRAINT chk_category CHECK (category IN ('MOVIE', 'MUSIC', 'PICTURE', 'FILE', 'DOCUMENT')),
-- 上传日期只能是过去式
ADD CONSTRAINT chk_upload_date CHECK (upload_date <= NOW());

-- 定期备份
DELIMITER $$
CREATE EVENT daily_data_backup
ON SCHEDULE EVERY 1 DAY
STARTS CURRENT_TIMESTAMP
DO
BEGIN
    -- 备份表
    CREATE TABLE IF NOT EXISTS resources_backup LIKE resources;

    -- 备份用户
    CREATE TABLE IF NOT EXISTS users_backup LIKE users;
    TRUNCATE TABLE users_backup;
    INSERT INTO users_backup SELECT * FROM users;
END$$
DELIMITER ;