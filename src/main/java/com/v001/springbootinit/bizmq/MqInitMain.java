package com.v001.springbootinit.bizmq;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

/**
 * 消息队列初始化主类
 * 用于创建测试程序用到的连接、通道、交换器和队列，并进行绑定
 */
public class MqInitMain {

    public static void main(String[] args) {
        try {
            // 创建连接工厂
            ConnectionFactory factory = new ConnectionFactory();
            // 设置RabbitMQ服务器主机地址
            factory.setHost("192.168.44.99");
            // 设置RabbitMQ服务器端口号
            factory.setPort(5672);
            // 设置连接RabbitMQ的用户名
            factory.setUsername("itheima");
            // 设置连接RabbitMQ的密码
            factory.setPassword("123321");
            // 创建连接
            Connection connection = factory.newConnection();
            // 创建通道
            Channel channel = connection.createChannel();

            // 定义交换器名称
            String EXCHANGE_NAME = "code_exchange";
            // 声明交换器，类型为direct
            channel.exchangeDeclare(EXCHANGE_NAME, "direct");

            // 定义队列名称
            String queueName = "code_queue";
            // 声明队列，设置为持久化
            channel.queueDeclare(queueName, true, false, false, null);
            // 将队列与交换器绑定，并指定路由键
            channel.queueBind(queueName, EXCHANGE_NAME, "my_routingKey");
        }catch (Exception e){

            // 异常处理（当前为空，实际应用中应该记录日志或进行其他处理）
        }
    }
}
