package com.v001.springbootinit.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.v001.springbootinit.model.entity.Chart;
import com.v001.springbootinit.service.ChartService;
import com.v001.springbootinit.mapper.ChartMapper;
import org.springframework.stereotype.Service;

/**
* @author ASUS
* @description 针对表【chart(图表信息表)】的数据库操作Service实现
* @createDate 2026-03-05 19:32:46
*/
@Service
public class ChartServiceImpl extends ServiceImpl<ChartMapper, Chart>
    implements ChartService{

}




