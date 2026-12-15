package com.lifeos;

import com.lifeos.desktop.DesktopBootstrap;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.lifeos.**.mapper")
public class LifeOsApplication {
    public static void main(String[] args) {
        DesktopBootstrap.prepareIfDesktop(args);
        SpringApplication.run(LifeOsApplication.class, args);
    }
}
