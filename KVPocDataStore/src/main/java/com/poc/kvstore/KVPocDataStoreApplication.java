package com.poc.kvstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling   // required for the TTL purge @Scheduled task in KVRecordService
public class KVPocDataStoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(KVPocDataStoreApplication.class, args);
    }
}
