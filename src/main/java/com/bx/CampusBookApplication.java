package com.bx;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.bx.mapper")
public class CampusBookApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusBookApplication.class, args);
    }

}
