package com.education;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * education-server 启动类。
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class EducationApplication {

    /**
     * 应用入口。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(EducationApplication.class, args);
    }
}
