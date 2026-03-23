package com.v001.springbootinit.bizmq;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 消息生产者组件类
 * 用于向RabbitMQ发送消息
 */
@Component
public class MyMessageProducer {

    /**
     * RabbitMQ模板类
     * 用于执行实际的消息发送操作
     */
    @Resource
    private RabbitTemplate rabbitTemplate;

    /**
     * 发送消息方法
     * @param exchangeName 交换机名称
     * @param routingKey 路由键
     * @param message 要发送的消息内容
     */
    public void sendMessage(String exchangeName, String routingKey, Object message){
        // 使用RabbitTemplate的convertAndSend方法发送消息
        rabbitTemplate.convertAndSend(exchangeName, routingKey, message);
    }
}
