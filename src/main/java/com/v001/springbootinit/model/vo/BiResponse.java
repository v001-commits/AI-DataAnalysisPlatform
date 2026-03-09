package com.v001.springbootinit.model.vo;

import lombok.Data;

/**
 * BI响应对象
 * 该类用于封装BI（商业智能）系统的响应数据，包含生成的图表和结果信息
 */
@Data  // 使用Lombok的@Data注解，自动生成getter、setter、toString等方法
public class BiResponse {
    /**
     * 存储生成的前端数据代码
     */
    private String genChart;
    /**
     * 存储生成的AI分析结果
     */
    private String genResult;
    /**
     * 存储生成的图表ID
     */
    private Long chartId;
}
