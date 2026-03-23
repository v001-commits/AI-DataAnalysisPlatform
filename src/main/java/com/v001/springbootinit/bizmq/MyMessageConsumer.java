package com.v001.springbootinit.bizmq;

import com.rabbitmq.client.Channel;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 消息消费者组件
 * 使用@Slf4j注解自动生成日志对象
 * 使用@Component注解将此类标记为Spring组件
 */
@Component
@Slf4j
public class MyMessageConsumer {

    /**
     * 消息接收方法
     * @RabbitListener注解监听RabbitMQ队列
     * @SneakyThrows注解简化异常处理
     *
     * @param message 接收到的消息内容
     * @param channel RabbitMQ通道对象，用于手动确认消息
     * @param deliveryTag 消息的投递标签，用于唯一标识消息
     * @throws Exception 可能抛出的异常（由@SneakyThrows处理）
     */
    @SneakyThrows
    @RabbitListener(queues = {"code_queue"},ackMode = "MANUAL") //指定程序监听的消息队列和确认机制
    public void receiveMessage(String message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {

        // 记录接收到的消息
        log.info("接收到消息:{}", message);
        // 手动确认消息，deliveryTag为消息标识，false表示不批量确认
        channel.basicAck(deliveryTag, false);
    }
}
