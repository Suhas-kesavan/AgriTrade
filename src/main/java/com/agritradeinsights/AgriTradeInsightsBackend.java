package com.agritradeinsights;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

@SpringBootApplication
@EnableAsync
@EnableScheduling
@EnableCaching
public class AgriTradeInsightsBackend {

    public static void main(String[] args) {
        SpringApplication.run(AgriTradeInsightsBackend.class, args);
        System.out.println("\n*** AgriTradeInsights Backend Application Started ***\n");
        System.out.println("Access API base at: http://localhost:8080/api"); // Adjust port/context if changed
    }

}
