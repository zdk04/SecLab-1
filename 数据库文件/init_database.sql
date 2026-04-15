-- 创建userservice数据库
CREATE DATABASE IF NOT EXISTS userservice DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE userservice;

-- 创建user表
CREATE TABLE IF NOT EXISTS `user` (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_student_number VARCHAR(13) NOT NULL,
    user_password VARCHAR(255) NOT NULL,
    user_tel VARCHAR(11),
    user_image VARCHAR(255),
    user_name VARCHAR(255),
    user_academy VARCHAR(255),
    user_email VARCHAR(255),
    user_gender INT DEFAULT 2,
    class_id BIGINT NOT NULL,
    is_admin BOOLEAN DEFAULT FALSE,
    is_deleted INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 创建class表
CREATE TABLE IF NOT EXISTS `class` (
    class_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    class_name VARCHAR(255) NOT NULL,
    class_detail TEXT,
    admin_id INT,
    is_end INT DEFAULT 0
);

-- 插入默认班级
INSERT INTO `class` (class_name, class_detail) VALUES 
('默认班级', '系统默认班级'),
('网络安全1班', '网络安全专业1班'),
('网络安全2班', '网络安全专业2班');

-- 插入默认管理员用户
INSERT INTO `user` (user_student_number, user_password, user_name, user_gender, class_id, is_admin) VALUES
('admin', 'e10adc3949ba59abbe56e057f20f883e', '管理员', 1, 1, true); -- 密码: 123456 (MD5加密)

-- 创建experimentmoduleservice数据库
CREATE DATABASE IF NOT EXISTS experimentmoduleservice DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE experimentmoduleservice;

-- 创建course表
CREATE TABLE IF NOT EXISTS `course` (
    id INT AUTO_INCREMENT PRIMARY KEY,
    course_name VARCHAR(255) NOT NULL,
    course_description TEXT,
    difficulty INT,
    type VARCHAR(50),
    tags JSON,
    image_url VARCHAR(255),
    cost_time INT,
    schedule VARCHAR(255),
    course_status INT DEFAULT 1,
    instructor VARCHAR(255)
);

-- 创建module表
CREATE TABLE IF NOT EXISTS `module` (
    id INT AUTO_INCREMENT PRIMARY KEY,
    module_name VARCHAR(255) NOT NULL,
    introduction TEXT,
    difficulty INT,
    image_id INT,
    type JSON,
    task_points JSON
);

-- 创建module_course关联表
CREATE TABLE IF NOT EXISTS `module_course` (
    module_id INT,
    course_id INT,
    PRIMARY KEY (module_id, course_id)
);

-- 插入已有的课程数据
INSERT INTO experimentmoduleservice.course (cost_time, course_description, difficulty, image_url, instructor, course_name, schedule, course_status, tags, `type`) VALUES
(8,'深度解析字符型/数值型注入原理，涵盖联合查询注入、布尔盲注、时间盲注、报错注入等6大攻击类型，实验包含空格绕过、HEX编码绕过、注释符过滤突破等8种防御绕过技术',3,'a9fe8e50-ba21-45ef-abd5-50b717857502-1.SQL注入攻防实战.png','张春华','SQL注入攻防实战','每周一',1,'["SQL注入", "Web安全"]','web'),
(6,'构建反射型XSS钓鱼页面、存储型XSS持久化攻击、DOM型XSS前端漏洞利用三大实验场景，实战演示Cookie窃取、会话劫持、BeEF框架协同攻击',2,'eb678908-4878-4303-94ae-b3434d52612a-2.XSS漏洞深度解析.png','李明轩','XSS漏洞深度解析','每周二',1,'["XSS", "Web安全"]','web'),
(7,'从客户端校验绕过到服务端检测突破，涵盖图片马制作、Content-Type伪造、.htaccess攻击、二次渲染对抗、竞争条件上传等全链条攻击手法',3,'5780e906-42a1-4a88-ad06-d054bbf92735-3.文件上传漏洞突破.png','王伟国','文件上传漏洞突破','每周一',1,'["文件上传", "Web安全"]','web');

-- 插入已有的模块数据
INSERT INTO experimentmoduleservice.module (difficulty, image_id, introduction, module_name, task_points, `type`) VALUES
(2, 101, '网络安全基础入门课程', '网络安全基础', '[]', '["理论","基础"]'),
(3, 102, 'Web安全漏洞实战演练', 'Web安全攻防', '[]', '["实战","攻防"]');

-- 创建模块和课程的关联
INSERT INTO experimentmoduleservice.module_course (module_id, course_id) VALUES
(2, 1),
(2, 2),
(2, 3);

-- 创建imagedb数据库(用于存储图片信息)
CREATE DATABASE IF NOT EXISTS imagedb DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE imagedb;

-- 创建images表
CREATE TABLE IF NOT EXISTS `images` (
    id INT AUTO_INCREMENT PRIMARY KEY,
    content_type VARCHAR(50),
    filename VARCHAR(255),
    original_filename VARCHAR(255),
    path VARCHAR(255),
    size BIGINT,
    upload_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    url VARCHAR(255)
);

-- 插入部分图片数据
INSERT INTO imagedb.images (content_type, filename, original_filename, path, size, upload_time, url) VALUES
('image/png', 'a9fe8e50-ba21-45ef-abd5-50b717857502-1.SQL注入攻防实战.png', '1.SQL注入攻防实战.png', 'upload-dir/a9fe8e50-ba21-45ef-abd5-50b717857502-1.SQL注入攻防实战.png', 302733, '2025-04-03 20:33:33.236599', '/api/images/view/a9fe8e50-ba21-45ef-abd5-50b717857502-1.SQL注入攻防实战.png'),
('image/png', 'eb678908-4878-4303-94ae-b3434d52612a-2.XSS漏洞深度解析.png', '2.XSS漏洞深度解析.png', 'upload-dir/eb678908-4878-4303-94ae-b3434d52612a-2.XSS漏洞深度解析.png', 525008, '2025-04-03 20:38:08.664558', '/api/images/view/eb678908-4878-4303-94ae-b3434d52612a-2.XSS漏洞深度解析.png'),
('image/png', '5780e906-42a1-4a88-ad06-d054bbf92735-3.文件上传漏洞突破.png', '3.文件上传漏洞突破.png', 'upload-dir/5780e906-42a1-4a88-ad06-d054bbf92735-3.文件上传漏洞突破.png', 1350829, '2025-04-03 20:38:16.498729', '/api/images/view/5780e906-42a1-4a88-ad06-d054bbf92735-3.文件上传漏洞突破.png'); 