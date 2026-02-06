#!/bin/bash
set -e

echo "=== 远程部署开始 ==="

# 1. 解压前端文件
echo "1. 解压前端文件..."
if [ -f "/tmp/frontend-dist.tar.gz" ]; then
    mkdir -p /var/www/family-system
    tar -xzf /tmp/frontend-dist.tar.gz -C /var/www/family-system/
    rm -f /tmp/frontend-dist.tar.gz
    echo "✓ 前端文件解压完成"
else
    echo "✗ 前端压缩包不存在"
fi

# 2. 更新系统和安装软件
echo "2. 更新系统和安装软件..."
sudo apt update
sudo apt install -y nginx php-fpm php-mysql php-mbstring

# 检查是否已安装 phpMyAdmin，如果没有则安装
if [ ! -d "/usr/share/phpmyadmin" ]; then
    echo "安装 phpMyAdmin..."
    echo 'phpmyadmin phpmyadmin/dbconfig-install boolean true' | sudo debconf-set-selections
    echo 'phpmyadmin phpmyadmin/app-password-confirm password $DB_PASSWORD' | sudo debconf-set-selections
    echo 'phpmyadmin phpmyadmin/mysql/admin-pass password $DB_PASSWORD' | sudo debconf-set-selections
    echo 'phpmyadmin phpmyadmin/mysql/app-pass password $DB_PASSWORD' | sudo debconf-set-selections
    echo 'phpmyadmin phpmyadmin/reconfigure-webserver multiselect nginx' | sudo debconf-set-selections
    sudo apt install -y phpmyadmin
fi

# 3. 配置 nginx
echo "3. 配置 nginx..."
sudo tee /etc/nginx/sites-available/family-system > /dev/null << 'NGINX_EOF'
server {
    listen 80;
    server_name _;
    
    root /var/www/family-system;
    index index.html;
    
    location / {
        try_files $uri $uri/ /index.html;
    }
    
    location /phpmyadmin {
        alias /usr/share/phpmyadmin;
        index index.php;
        
        location ~ \.php$ {
            include fastcgi_params;
            fastcgi_pass unix:/var/run/php/php-fpm.sock;
            fastcgi_param SCRIPT_FILENAME $request_filename;
        }
    }
    
    location /api {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
NGINX_EOF

sudo ln -sf /etc/nginx/sites-available/family-system /etc/nginx/sites-enabled/
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t && sudo systemctl restart nginx
echo "✓ nginx 配置完成"

# 4. 设置数据库
echo "4. 设置数据库..."
sudo mysql -e "CREATE DATABASE IF NOT EXISTS family_resource_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;" 2>/dev/null || true
sudo mysql -e "CREATE USER IF NOT EXISTS 'user'@'localhost' IDENTIFIED BY '$DB_PASSWORD';" 2>/dev/null || true
sudo mysql -e "CREATE USER IF NOT EXISTS 'user'@'%' IDENTIFIED BY '$DB_PASSWORD';" 2>/dev/null || true
sudo mysql -e "GRANT ALL PRIVILEGES ON family_resource_db.* TO 'user'@'localhost';" 2>/dev/null || true
sudo mysql -e "GRANT ALL PRIVILEGES ON family_resource_db.* TO 'user'@'%';" 2>/dev/null || true
sudo mysql -e "FLUSH PRIVILEGES;" 2>/dev/null || true
echo "✓ 数据库设置完成"

# 5. 停止旧服务
echo "5. 停止旧服务..."
sudo systemctl stop family-resource.service 2>/dev/null || true
sudo pkill -9 java 2>/dev/null || true
sleep 2

# 6. 创建 systemd 服务
echo "6. 创建 systemd 服务..."
sudo tee /etc/systemd/system/family-resource.service > /dev/null << 'SERVICE_EOF'
[Unit]
Description=Family Resource Management System
After=network.target mysql.service

[Service]
Type=simple
User=h
WorkingDirectory=/home/h/projects/backend
ExecStart=/usr/bin/java -Xmx512m -Xms256m -jar /home/h/projects/backend/family-resource.jar --spring.config.location=file:/home/h/projects/backend/application-prod.properties
SuccessExitStatus=143
Restart=always
RestartSec=10
TimeoutStartSec=120
Environment="TZ=Asia/Shanghai"

[Install]
WantedBy=multi-user.target
SERVICE_EOF

sudo systemctl daemon-reload
sudo systemctl enable family-resource.service
sudo systemctl restart family-resource.service
sleep 5

# 7. 检查状态
echo "7. 检查部署状态..."
echo "后端服务状态:"
sudo systemctl status family-resource.service --no-pager | head -5

echo -e "\n端口检查:"
if sudo netstat -tlnp | grep :8080; then
    echo "✓ 端口 8080 正在监听"
else
    echo "✗ 端口 8080 未监听"
    echo "查看日志: sudo journalctl -u family-resource.service -n 20"
fi

IP=$(hostname -I | awk '{print $1}')
echo -e "\n=== 部署完成 ==="
echo "前端: http://$IP"
echo "phpMyAdmin: http://$IP/phpmyadmin"
echo "后端API: http://$IP/api"
