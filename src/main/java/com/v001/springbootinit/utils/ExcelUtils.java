package com.v001.springbootinit.utils;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.support.ExcelTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Excel 相关工具类
 */
@Slf4j
public class ExcelUtils {
    /**
     * excel 转换为 csv
     * @param multipartFile
     * @return
     */
    public static String excelToCsv(MultipartFile multipartFile) {
/*        File file = null;
        try {
            file = ResourceUtils.getFile("classpath:网站数据.xlsx");
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }*/
        //读取数据
        List<Map<Integer, String>> list = null;
        try {
            list = EasyExcel.read(multipartFile.getInputStream())
                        .excelType(ExcelTypeEnum.XLSX)
                        .sheet()
                        .headRowNumber(0)
                        .doReadSync();
        } catch (IOException e) {
            log.error("excel 转换为 csv 失败", e);
//            throw new RuntimeException(e);
        }
        if (CollUtil.isEmpty(list)){
            return "";
        }
        //转换为csv
        StringBuilder stringBuilder = new StringBuilder();
        //读取表头
        // 从列表中获取第一个元素，并将其转换为LinkedHashMap，作为表头映射
        LinkedHashMap<Integer, String> headerMap = (LinkedHashMap) list.get(0);
        // 提取表头映射中的值，过滤掉空字符串，然后转换为List
        List<String> headerList = headerMap.values().stream().filter(StringUtils::isNotBlank).collect(Collectors.toList());
        // 将处理后的表头列表用逗号连接，并添加到stringBuilder中，最后换行
        stringBuilder.append(StringUtils.join(headerList, ",")).append("\n");
//        System.out.println(StringUtils.join(headerList, ",")); // 被注释掉的打印表头代码

        // 遍历列表中从第二个元素开始的所有元素（即数据行）
        for (int i = 1; i < list.size(); i++) {
            // 获取当前数据行，并将其转换为LinkedHashMap
            LinkedHashMap<Integer, String> dataMap = (LinkedHashMap) list.get(i);
            // 提取数据映射中的值，过滤掉空字符串，然后转换为List
            List<String> dataList = dataMap.values().stream().filter(StringUtils::isNotEmpty).collect(Collectors.toList());
            // 将处理后的数据列表用逗号连接，并添加到stringBuilder中，最后换行
            stringBuilder.append(StringUtils.join(dataList, ",")).append("\n");
//            System.out.println(StringUtils.join(dataList, ",")); // 被注释掉的打印数据行代码

        }

//        System.out.println(stringBuilder.toString());

//        System.out.println(list);
            return stringBuilder.toString();
    }

    public static void main(String[] args) {

            excelToCsv(null);

    }
}
