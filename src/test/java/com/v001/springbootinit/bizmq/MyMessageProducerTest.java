package com.v001.springbootinit.bizmq;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 测试类：用于测试消息生产者的功能
 * 使用Spring Boot的测试框架，通过@SpringBootTest注解标记为测试类
 */
@SpringBootTest
class MyMessageProducerTest {

    /**
     * 使用@Resource注解注入MyMessageProducer实例
     * 这里的private修饰符表示该成员变量只能在当前类内部访问
     */
    @Resource
    private MyMessageProducer myMessageProducer;

    /**
     * 测试方法：用于测试发送消息的功能
     * 使用@Test注解标记为测试方法
     */
    @Test
    void sendMessage() {
        // 调用myMessageProducer的sendMessage方法发送消息
        // 参数说明：
        // 1. "code_exchange" - 交换机名称
        // 2. "my_routing_key" - 路由键
        // 3. "你好呀！" - 要发送的消息内容
        myMessageProducer.sendMessage("code_exchange", "my_routingKey", "你好呀！");
    }
}