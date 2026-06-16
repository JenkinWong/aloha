package com.aloha;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.aloha.mapper")
public class AlohaApplication {

    public static void main(String[] args) {
        SpringApplication.run(AlohaApplication.class, args);
    }
}
