package com.v001.springbootinit.config;

import lombok.Data;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Redisson配置类
 * 用于配置Redisson客户端连接Redis服务器
 */
@Configuration // 标记为配置类，让Spring容器管理
@ConfigurationProperties(prefix = "spring.redis") // 绑定配置文件中以"spring.redis"为前缀的属性
@Data // Lombok注解，自动生成getter、setter等方法
public class RedissonConfig {

    private Integer database; // Redis数据库索引
    private String host;     // Redis服务器主机
    private Integer port;    // Redis服务器端口
    private String password; // Redis服务器密码



    /**
     * 创建并配置Redisson客户端Bean
     * @return 配置好的RedissonClient实例
     */
    @Bean // 将此方法返回的对象注册为Spring Bean
    public RedissonClient redissonClient() {
        // 创建Redisson配置对象
        Config config = new Config();
        // 配置单服务器模式
        config.useSingleServer()
                .setDatabase(database)     // 设置数据库索引
                .setAddress("redis://" + host + ":" + port) // 设置Redis服务器地址
                .setPassword(password);    // 设置密码
        // 创建Redisson客户端实例
        RedissonClient redisson = Redisson.create(config);
        return redisson;
    }
}
