package com.family.resource;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


@SpringBootApplication
public class App {
    public static void main(String[] args) {
      /*  SpringApplication.run(App.class,args);
        System.out.println("家庭资源管理系统后端启动成功！");
        System.out.println("访问地址: http://localhost:8080");*/

        try {
            System.out.println("尝试启动Spring Boot应用...");
            SpringApplication.run(App.class, args);
            System.out.println("Spring Boot应用启动成功！");
        } catch (Exception e) {
            System.err.println("启动失败，错误信息：");
            e.printStackTrace();
            System.exit(1);
        }
    }

    }

