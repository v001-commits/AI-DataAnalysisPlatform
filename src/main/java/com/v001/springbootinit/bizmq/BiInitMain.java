package com.v001.springbootinit.bizmq;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

/**
 * RabbitMQ消息队列初始化主类
 * 用于创建连接、通道、交换器和队列，并进行绑定
 */
public class BiInitMain {

    /**
     * 程序入口方法
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        try {
            // 创建连接工厂
            ConnectionFactory factory = new ConnectionFactory();
            // 设置RabbitMQ服务器主机地址
            factory.setHost("192.168.44.99");
            // 设置RabbitMQ服务器端口号
            factory.setPort(5672);
            // 设置用户名
            factory.setUsername("itheima");
            // 设置密码
            factory.setPassword("123321");
            // 创建连接
            Connection connection = factory.newConnection();
            // 创建通道
            Channel channel = connection.createChannel();
            // 定义交换器名称
            String EXCHANGE_NAME = BiMqConstant.BI_EXCHANGE_NAME;
            // 声明交换器，类型为direct
            channel.exchangeDeclare(EXCHANGE_NAME, "direct");

            // 定义队列名称
            String queueName = BiMqConstant.BI_QUEUE_NAME;
            // 声明队列，设置为持久化
            channel.queueDeclare(queueName, true, false, false, null);
            // 将队列与交换器通过routing key绑定
            channel.queueBind(queueName, EXCHANGE_NAME, BiMqConstant.BI_ROUTING_KEY);
        }catch (Exception e){

            // 异常处理（空实现，实际应用中应记录日志或进行其他处理）
        }
    }
}
