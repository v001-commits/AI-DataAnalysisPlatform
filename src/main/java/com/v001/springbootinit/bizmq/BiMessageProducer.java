package com.v001.springbootinit.bizmq;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 消息生产者组件，用于向RabbitMQ发送消息
 * 该类被标记为Spring的组件，将被纳入Spring容器管理
 */
@Component
public class BiMessageProducer {

    /**
     * RabbitTemplate实例，用于执行实际的消息发送操作
     * Spring会自动注入配置好的RabbitTemplate Bean
     */
    @Resource
    private RabbitTemplate rabbitTemplate;


    /**
     * 发送消息的方法
     *
     * @param message 要发送的消息对象，可以是任何可序列化的对象
     *                该方法使用预定义的交换机名称和路由键将消息发送到指定的队列
     */
    public void sendMessage(Object message) {

        // 使用RabbitTemplate的convertAndSend方法发送消息
        // 参数说明：
        // 1. BiMqConstant.BI_EXCHANGE_NAME - 交换机名称
        // 2. BiMqConstant.BI_ROUTING_KEY - 路由键
        // 3. message - 要发送的消息内容
        rabbitTemplate.convertAndSend(BiMqConstant.BI_EXCHANGE_NAME, BiMqConstant.BI_ROUTING_KEY, message);
    }
}
