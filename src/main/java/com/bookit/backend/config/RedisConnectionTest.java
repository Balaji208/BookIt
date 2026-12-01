package com.bookit.backend.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisConnectionTest implements CommandLineRunner {
    private final StringRedisTemplate stringRedisTemplate;

    public RedisConnectionTest(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }
    public void testMethod() {
        String key = "bookit:learning:test";

        stringRedisTemplate.opsForValue().set(key, "Hello Bookit");
        System.out.println("Value : " + stringRedisTemplate.opsForValue().get(key));
        stringRedisTemplate.delete(key);
    }

    @Override
    public void run(String... args) throws Exception {
        testMethod();
    }
}
