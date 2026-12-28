
package com.team4.procurement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PurchaseRequestAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(PurchaseRequestAppApplication.class, args);
    }
}
