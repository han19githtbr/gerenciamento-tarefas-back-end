package com.desafio.departamento;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class DepartamentoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DepartamentoApplication.class, args);
    }
}
