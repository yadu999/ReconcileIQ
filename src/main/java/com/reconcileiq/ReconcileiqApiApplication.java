
package com.reconcileiq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ReconcileiqApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReconcileiqApiApplication.class, args);
    }
}
