package com.v001.springbootinit.bizmq;

import com.rabbitmq.client.Channel;
import com.v001.springbootinit.common.ErrorCode;
import com.v001.springbootinit.exception.BusinessException;
import com.v001.springbootinit.model.entity.Chart;
import com.v001.springbootinit.service.ChartService;
import com.v001.springbootinit.utils.ExcelUtils;
import com.v001.springbootinit.utils.Ultra;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 图表消息消费者类，用于处理与图表相关的消息队列请求
 * 通过RabbitMQ接收消息，处理图表生成和状态更新
 */
@Component
@Slf4j
public class BiMessageConsumer {

    @Resource
    private ChartService chartService; // 图表服务，用于数据库操作


    /**
     * 接收并处理图表生成请求的监听方法
     *
     * @param message 接收到的消息内容，包含图表ID
     * @param channel RabbitMQ通道，用于消息确认
     * @param deliveryTag 消息的投递标签，用于消息确认或拒绝
     * @throws BusinessException 业务异常，用于处理各种错误情况
     */
    @SneakyThrows
    @RabbitListener(queues = {BiMqConstant.BI_QUEUE_NAME}, ackMode = "MANUAL")
    public void receiveMessage(String message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        // 检查消息是否为空
        if (StringUtils.isBlank(message)) {
            channel.basicNack(deliveryTag, false, false); // 拒绝消息
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "消息为空");
        }
        // 解析图表ID并查询图表信息
        long chartId = Long.parseLong(message);
        Chart chart = chartService.getById(chartId);
        if (chart == null) {
            channel.basicNack(deliveryTag, false, false); // 拒绝消息
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图表不存在");
        }

        // 更新图表状态为运行中
        Chart updateChart = new Chart();
        updateChart.setId(chart.getId());
        updateChart.setStatus("running");
        boolean b = chartService.updateById(updateChart);
        if (!b) {
            channel.basicNack(deliveryTag, false, false); // 拒绝消息

//                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
            handleChartUpdateError(chart.getId(), "更新图表执行状态失败");
            return;
        }

        //调用AI
        String result = Ultra.doChart(buildUserInput(chart));
        String[] splits = result.split("【【【【【");
        if (splits.length < 3) {
            channel.basicNack(deliveryTag, false, false);

//                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI生成错误");
            handleChartUpdateError(chart.getId(), "AI生成错误");
            return;
        }
        String genChart = splits[1];
        String genResult = splits[2];
        //防止生成的json代码中含有"```json"，导致前端解析错误
        genChart.replace("```json", "");

        //更新状态
        Chart updateChartResult = new Chart();
        updateChartResult.setId(chart.getId());
        updateChartResult.setGenChart(genChart);
        updateChartResult.setGenResult(genResult);
        updateChartResult.setStatus("succeed");
        boolean bResult = chartService.updateById(updateChartResult);
        if (!bResult) {
            channel.basicNack(deliveryTag, false, false);
//                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
            handleChartUpdateError(chart.getId(), "更新图表成功状态失败");
            return;
        }

        //确认消息
        log.info("接收到消息: {}", message);
        channel.basicAck(deliveryTag, false);

    }

    /**
     * 构建用户输入的提示信息，用于生成图表配置和分析结论
     *
     * @param chart 包含图表相关信息的对象，包括目标、类型、名称和数据
     * @return 格式化后的用户输入字符串，用于提示AI生成图表配置和分析结论
     */
    private String buildUserInput(Chart chart) {
        // 获取图表的基本信息
        String goal = chart.getGoal();
        String chartType = chart.getChartType();
        String name = chart.getName();
        String csvData = chart.getChartData();

        // 定义基础提示模板，包含数据分析和前端开发的指导说明
        final String prompt = "你是一个数据分析师和前端开发专家，接下来我会按照以下格式给你提供内容：\n" +
                "分析需求：\n" +
                "{数据分析的需求或目标}\n" +
                "原始数据：\n" +
                "{csv格式的原始数据，用,作为分隔符}\n" +
                "请根据这两部分内容，按照以下指定格式生成内容，所生成的内容不要包含任何如```json等的多余的开头、结尾、注释！！！\n" +
                "【【【【【\n" +
                "{前端Echarts V5的option配置对象的json代码，合理地将数据进行可视化，对于图表要有图例，不要生成任何如```json等的多余的开头、结尾以及多余的内容，比如注释}\n" +
                "【【【【【\n" +
                "{明确的数据分析结论、越详细越好，不要生成多余的注释，如大标题、分标题不要出现#、*等，输出符合正常书写文字}";


        //用户输入
        StringBuilder userInput = new StringBuilder();
        userInput.append(prompt).append("\n");
        userInput.append("分析需求：").append("\n");

        //拼接分析目标
        String userGoal = goal;
        if (StringUtils.isNotBlank(chartType)) {
            userGoal += "请使用" + chartType;
        }
        if (StringUtils.isNotBlank(name)) {
            userGoal += "并将图表命名为" + name;
        }
        userInput.append(userGoal).append("\n");
        userInput.append("原始数据：").append("\n");
        //压缩后的数据
        userInput.append(csvData).append("\n");

        return userInput.toString();
    }

    /**
     * 处理图表更新错误的方法
     *
     * @param chartId     图表的ID
     * @param execMessage 执行消息，包含错误信息
     */
    private void handleChartUpdateError(long chartId, String execMessage) {
        // 创建一个新的Chart对象用于更新
        Chart updateChart = new Chart();
        // 设置图表ID
        updateChart.setId(chartId);
        // 将图表状态设置为失败
        updateChart.setStatus("failed");
        // 设置执行消息
        updateChart.setExecMessage(execMessage);
        // 调用chartService的updateById方法更新图表
        boolean updateResult = chartService.updateById(updateChart);
        // 如果更新失败，记录错误日志（注释部分为抛出业务异常的代码）
        if (!updateResult) {
//            throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
            // 记录错误日志，包含图表ID和执行消息
            log.error("更新状态失败" + chartId + "，" + execMessage);
        }
    }
}
