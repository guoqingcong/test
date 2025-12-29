package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置类：定义 RedisTemplate<String, Object> Bean，解决注入失败问题
 */
@Configuration // 标记为配置类，Spring 会扫描并加载该类中的 Bean
public class RedisConfig {

    /**
     * 自定义 RedisTemplate<String, Object> Bean
     * @param connectionFactory Redis 连接工厂（Spring Boot 自动配置，直接注入即可）
     * @return RedisTemplate<String, Object>
     */
    @Bean // 将方法返回值注册为 Spring 容器中的 Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        // 1. 创建 RedisTemplate 实例
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();

        // 2. 设置 Redis 连接工厂
        redisTemplate.setConnectionFactory(connectionFactory);

        // 3. 配置 Key 序列化方式（String 序列化，避免 Key 乱码）
        StringRedisSerializer stringRedisSerializer = new StringRedisSerializer();
        redisTemplate.setKeySerializer(stringRedisSerializer);
        redisTemplate.setHashKeySerializer(stringRedisSerializer);

        // 4. 配置 Value 序列化方式（JSON 序列化，支持对象存储，避免 Value 乱码）
        GenericJackson2JsonRedisSerializer jsonRedisSerializer = new GenericJackson2JsonRedisSerializer();
        redisTemplate.setValueSerializer(jsonRedisSerializer);
        redisTemplate.setHashValueSerializer(jsonRedisSerializer);

        // 5. 初始化 RedisTemplate
        redisTemplate.afterPropertiesSet();

        return redisTemplate;
    }
}