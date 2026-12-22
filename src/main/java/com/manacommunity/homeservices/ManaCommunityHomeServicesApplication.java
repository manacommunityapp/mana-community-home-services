package com.manacommunity.homeservices;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {
        "com.manacommunity.homeservices",
        "com.manacommunity.common.security",
        "com.manacommunity.common.util"
})
@EntityScan(basePackages = {
        "com.manacommunity.homeservices",
        "com.manacommunity.common.model",
        "com.manacommunity.common.user.model"
})
@EnableJpaRepositories(basePackages = {
        "com.manacommunity.homeservices",
        "com.manacommunity.common.repository",
        "com.manacommunity.common.user.repository"
})
public class ManaCommunityHomeServicesApplication {
    public static void main(String[] args) {
        SpringApplication.run(ManaCommunityHomeServicesApplication.class, args);
    }
}
