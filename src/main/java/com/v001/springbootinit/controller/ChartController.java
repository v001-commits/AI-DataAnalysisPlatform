package com.v001.springbootinit.controller;

import cn.hutool.core.io.FileUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.v001.springbootinit.annotation.AuthCheck;
import com.v001.springbootinit.bizmq.BiMessageConsumer;
import com.v001.springbootinit.bizmq.BiMessageProducer;
import com.v001.springbootinit.common.BaseResponse;
import com.v001.springbootinit.common.DeleteRequest;
import com.v001.springbootinit.common.ErrorCode;
import com.v001.springbootinit.common.ResultUtils;
import com.v001.springbootinit.constant.CommonConstant;
import com.v001.springbootinit.constant.UserConstant;
import com.v001.springbootinit.exception.BusinessException;
import com.v001.springbootinit.exception.ThrowUtils;
import com.v001.springbootinit.manager.RedisLimiterManager;
import com.v001.springbootinit.model.dto.chart.*;
import com.v001.springbootinit.model.entity.Chart;
import com.v001.springbootinit.model.entity.User;
import com.v001.springbootinit.model.vo.BiResponse;
import com.v001.springbootinit.service.ChartService;
import com.v001.springbootinit.service.UserService;
import com.v001.springbootinit.utils.ExcelUtils;
import com.v001.springbootinit.utils.SqlUtils;
import com.v001.springbootinit.utils.Ultra;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 帖子接口
 *
 * @author V001
 * @from
 */
@RestController
@RequestMapping("/chart")
@Slf4j
public class ChartController {

    @Resource
    private ChartService chartService;

    @Resource
    private UserService userService;

    @Resource
    private RedisLimiterManager redisLimiterManager;

    @Resource
    private ThreadPoolExecutor threadPoolExecutor;

    @Resource
    private BiMessageProducer biMessageProducer;

    // region 增删改查

    /**
     * 创建
     *
     * @param chartAddRequest
     * @param request
     * @return
     */
    @PostMapping("/add")
    public BaseResponse<Long> addchart(@RequestBody ChartAddRequest chartAddRequest, HttpServletRequest request) {
        if (chartAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Chart chart = new Chart();
        BeanUtils.copyProperties(chartAddRequest, chart);

        User loginUser = userService.getLoginUser(request);
        chart.setUserId(loginUser.getId());
        boolean result = chartService.save(chart);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        long newchartId = chart.getId();
        return ResultUtils.success(newchartId);
    }

    /**
     * 删除
     *
     * @param deleteRequest
     * @param request
     * @return
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deletechart(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.getLoginUser(request);
        long id = deleteRequest.getId();
        // 判断是否存在
        Chart oldchart = chartService.getById(id);
        ThrowUtils.throwIf(oldchart == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人或管理员可删除
        if (!oldchart.getUserId().equals(user.getId()) && !userService.isAdmin(request)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        boolean b = chartService.removeById(id);
        return ResultUtils.success(b);
    }

    /**
     * 更新（仅管理员）
     *
     * @param chartUpdateRequest
     * @return
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updatechart(@RequestBody ChartUpdateRequest chartUpdateRequest) {
        if (chartUpdateRequest == null || chartUpdateRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Chart chart = new Chart();
        BeanUtils.copyProperties(chartUpdateRequest, chart);
        long id = chartUpdateRequest.getId();
        // 判断是否存在
        Chart oldchart = chartService.getById(id);
        ThrowUtils.throwIf(oldchart == null, ErrorCode.NOT_FOUND_ERROR);
        boolean result = chartService.updateById(chart);
        return ResultUtils.success(result);
    }

    /**
     * 根据 id 获取
     *
     * @param id
     * @return
     */
    @GetMapping("/get")
    public BaseResponse<Chart> getchartById(long id, HttpServletRequest request) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Chart chart = chartService.getById(id);
        if (chart == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return ResultUtils.success(chart);
    }

    /**
     * 分页获取列表（封装类）
     *
     * @param chartQueryRequest
     * @param request
     * @return
     */
    @PostMapping("/list/page")
    public BaseResponse<Page<Chart>> listchartByPage(@RequestBody ChartQueryRequest chartQueryRequest,
                                                     HttpServletRequest request) {
        long current = chartQueryRequest.getCurrent();
        long size = chartQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<Chart> chartPage = chartService.page(new Page<>(current, size),
                getQueryWrapper(chartQueryRequest));
        return ResultUtils.success(chartPage);
    }

    /**
     * 分页获取当前用户创建的资源列表
     * 该接口用于获取当前用户创建的资源列表，支持分页查询
     *
     * @param chartQueryRequest 分页查询条件封装对象，包含查询参数和分页信息
     * @param request           HTTP请求对象，用于获取当前登录用户信息
     * @return 返回分页查询结果，包含资源列表和分页信息
     */
    @PostMapping("/my/list/page")
    public BaseResponse<Page<Chart>> listMychartByPage(@RequestBody ChartQueryRequest chartQueryRequest,
                                                       HttpServletRequest request) {
        // 参数校验：查询请求对象不能为空
        if (chartQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 获取当前登录用户信息
        User loginUser = userService.getLoginUser(request);
        // 设置查询条件中的用户ID为当前登录用户ID
        chartQueryRequest.setUserId(loginUser.getId());


        // 获取分页参数
        long current = chartQueryRequest.getCurrent();  // 当前页码
        long size = chartQueryRequest.getPageSize();    // 每页大小
        // 限制爬虫：每页大小不能超过20条记录
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        // 执行分页查询
        Page<Chart> chartPage = chartService.page(new Page<>(current, size),
                getQueryWrapper(chartQueryRequest));
        // 返回查询结果
        return ResultUtils.success(chartPage);
    }

    // endregion


    /**
     * 编辑（用户）
     *
     * @param chartEditRequest
     * @param request
     * @return
     */
    @PostMapping("/edit")
    public BaseResponse<Boolean> editchart(@RequestBody ChartEditRequest chartEditRequest, HttpServletRequest request) {
        if (chartEditRequest == null || chartEditRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Chart chart = new Chart();

        // 参数校验

        User loginUser = userService.getLoginUser(request);
        long id = chartEditRequest.getId();
        // 判断是否存在
        Chart oldchart = chartService.getById(id);
        ThrowUtils.throwIf(oldchart == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人或管理员可编辑
        if (!oldchart.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        boolean result = chartService.updateById(chart);
        return ResultUtils.success(result);
    }

    /**
     * 智能分析（同步）
     *
     * @param multipartFile
     * @param genChartByAiRequest
     * @param request
     * @return
     */
    @PostMapping("/gen")
    public BaseResponse<BiResponse> genChartByAi(@RequestPart("file") MultipartFile multipartFile,
                                                 GenChartByAiRequest genChartByAiRequest, HttpServletRequest request) {

        //获取当前用户
        User loginUser = userService.getLoginUser(request);
        String name = genChartByAiRequest.getName();
        String goal = genChartByAiRequest.getGoal();
        String chartType = genChartByAiRequest.getChartType();

        //校验
        ThrowUtils.throwIf(StringUtils.isBlank(goal), ErrorCode.PARAMS_ERROR, "目标为空");
        ThrowUtils.throwIf(StringUtils.isBlank(name) && name.length() > 100, ErrorCode.PARAMS_ERROR, "名字过长");

        //校验文件
        //校验文件名
        String originalFilename = multipartFile.getOriginalFilename();
        String suffix = FileUtil.getSuffix(originalFilename);
        final List<String> validFileSuffixList = Arrays.asList("xls", "xlsx", "png", "jpg", "svg", "webp", "jpeg", "doc", "docx");
        ThrowUtils.throwIf(!validFileSuffixList.contains(suffix), ErrorCode.PARAMS_ERROR, "文件格式不支持");
        //校验文件大小
        long size = multipartFile.getSize();
        final long maxSize = 1024 * 1024L;
        ThrowUtils.throwIf(size > maxSize, ErrorCode.PARAMS_ERROR, "文件大小不能超过1MB");

        //限流判断，每个用户一个限流器
        redisLimiterManager.doRateLimiter("genChartByAI_" + loginUser.getId());

        final String prompt = "你是一个数据分析师和前端开发专家，接下来我会按照以下格式给你提供内容：\n" +
                "分析需求：\n" +
                "{数据分析的需求或目标}\n" +
                "原始数据：\n" +
                "{csv格式的原始数据，用,作为分隔符}\n" +
                "请根据这两部分内容，按照以下指定格式生成内容（此外不要输出任何如```json等的多余的开头、结尾、注释！！！）\n" +
                "【【【【【\n" +
                "{前端Echarts V5的option配置对象的json代码，合理地将数据进行可视化，对于图表要有图例，不要生成任何多余的内容，比如注释}\n" +
                "【【【【【\n" +
                "{明确的数据分析结论、越详细越好，不要生成多余的注释}";


        //用户输入
        StringBuilder userInput = new StringBuilder();
        userInput.append(prompt).append("\n");
        userInput.append("分析需求：").append("\n");

        //拼接分析目标
        String userGoal = goal;
        if (StringUtils.isNotBlank(chartType)) {
            {
                userGoal += "请使用" + chartType;
            }
        }
        if (StringUtils.isNotBlank(name)) {
            userGoal += "并将图表命名为" + name;
        }
        userInput.append(userGoal).append("\n");
        userInput.append("原始数据：").append("\n");
        //压缩后的数据
        String csvData = ExcelUtils.excelToCsv(multipartFile);
        userInput.append(csvData).append("\n");


        //用户输入
        //StringBuilder userInput = new StringBuilder();
        //userInput.append("你是一个数据分析师接下来我会给你我的目标和原始数据。").append("\n");
        //userInput.append("分析目标：").append(goal).append("\n");

        //压缩后的数据
        //String result = ExcelUtils.excelToCsv(multipartFile);
        //userInput.append("数据：").append(result).append("\n");

        String result = Ultra.doChart(userInput.toString());
        String[] splits = result.split("【【【【【");
        if (splits.length < 3) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI生成错误");
        }
        String genChart = splits[1];
        String genResult = splits[2];

        //保存到数据库中
        Chart chart = new Chart();
        chart.setName(name);
        chart.setGoal(goal);
        chart.setChartData(csvData);
        chart.setChartType(chartType);
        chart.setGenChart(genChart);
        chart.setGenResult(genResult);
        chart.setUserId(loginUser.getId());

        boolean saveResult = chartService.save(chart);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "保存失败");

        BiResponse biResponse = new BiResponse();
        biResponse.setGenChart(genChart);
        biResponse.setGenResult(genResult);
        biResponse.setChartId(chart.getId());

        return ResultUtils.success(biResponse);
//
//        User loginUser = userService.getLoginUser(request);
//        // 文件目录：根据业务、用户来划分
//        String uuid = RandomStringUtils.randomAlphanumeric(8);
//        String filename = uuid + "-" + multipartFile.getOriginalFilename();
//        File file = null;
//        try {
//
//            // 返回可访问地址
//            return ResultUtils.success("1");
//        } catch (Exception e) {
////            log.error("file upload error, filepath = " + filepath, e);
//            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
//        } finally {
//            if (file != null) {
//                // 删除临时文件
//                boolean delete = file.delete();
//                if (!delete) {
////                    log.error("file delete error, filepath = {}", filepath);
//                }
//            }
//        }
    }

    /**
     * 智能分析（异步消息队列）
     * 该接口用于接收用户上传的文件和智能分析需求，通过AI生成图表和分析结果
     *
     * @param multipartFile       用户上传的文件，支持多种格式
     * @param genChartByAiRequest 包含图表名称、分析目标和图表类型的请求对象
     * @param request             HTTP请求对象，用于获取当前登录用户信息
     * @return 返回包含图表ID的响应对象
     */
    @PostMapping("/gen/async/mq")
    public BaseResponse<BiResponse> genChartByAiAsyncMq(@RequestPart("file") MultipartFile multipartFile,
                                                      GenChartByAiRequest genChartByAiRequest, HttpServletRequest request) {

        //获取当前用户
        User loginUser = userService.getLoginUser(request);
        String name = genChartByAiRequest.getName();
        String goal = genChartByAiRequest.getGoal();
        String chartType = genChartByAiRequest.getChartType();

        //校验
        ThrowUtils.throwIf(StringUtils.isBlank(goal), ErrorCode.PARAMS_ERROR, "目标为空");
        ThrowUtils.throwIf(StringUtils.isBlank(name) && name.length() > 100, ErrorCode.PARAMS_ERROR, "名字过长");

        //校验文件
        //校验文件名
        String originalFilename = multipartFile.getOriginalFilename();
        String suffix = FileUtil.getSuffix(originalFilename);
        final List<String> validFileSuffixList = Arrays.asList("xls", "xlsx", "png", "jpg", "svg", "webp", "jpeg", "doc", "docx");
        ThrowUtils.throwIf(!validFileSuffixList.contains(suffix), ErrorCode.PARAMS_ERROR, "文件格式不支持");
        //校验文件大小
        long size = multipartFile.getSize();
        final long maxSize = 1024 * 1024L;
        ThrowUtils.throwIf(size > maxSize, ErrorCode.PARAMS_ERROR, "文件大小不能超过1MB");

        //限流判断，每个用户一个限流器
        redisLimiterManager.doRateLimiter("genChartByAI_" + loginUser.getId());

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
        String csvData = ExcelUtils.excelToCsv(multipartFile);
        userInput.append(csvData).append("\n");


        //保存到数据库中
        Chart chart = new Chart();
        chart.setName(name);
        chart.setGoal(goal);
        chart.setChartData(csvData);
        chart.setChartType(chartType);
        chart.setStatus("wait");

        chart.setUserId(loginUser.getId());

        boolean saveResult = chartService.save(chart);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "保存失败");

        long newChartId = chart.getId();
        // todo 处理任务队列满了后抛异常的情况
        CompletableFuture.runAsync(() -> {
            /*Chart updateChart = new Chart();
            updateChart.setId(chart.getId());
            updateChart.setStatus("running");
            boolean b = chartService.updateById(updateChart);
            if (!b) {
//                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
                handleChartUpdateError(chart.getId(), "更新图表执行状态失败");
                return;
            }

            //调用AI
            String result = Ultra.doChart(userInput.toString());
            String[] splits = result.split("【【【【【");
            if (splits.length < 3) {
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
//                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
                handleChartUpdateError(chart.getId(), "更新图表成功状态失败");
                return;
            }*/
        }, threadPoolExecutor);
        biMessageProducer.sendMessage(String.valueOf(newChartId));

        BiResponse biResponse = new BiResponse();
//        biResponse.setGenChart(genChart);
//        biResponse.setGenResult(genResult);
        biResponse.setChartId(newChartId);

        return ResultUtils.success(biResponse);


//
//        User loginUser = userService.getLoginUser(request);
//        // 文件目录：根据业务、用户来划分
//        String uuid = RandomStringUtils.randomAlphanumeric(8);
//        String filename = uuid + "-" + multipartFile.getOriginalFilename();
//        File file = null;
//        try {
//
//            // 返回可访问地址
//            return ResultUtils.success("1");
//        } catch (Exception e) {
////            log.error("file upload error, filepath = " + filepath, e);
//            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
//        } finally {
//            if (file != null) {
//                // 删除临时文件
//                boolean delete = file.delete();
//                if (!delete) {
////                    log.error("file delete error, filepath = {}", filepath);
//                }
//            }
//        }
    }


    /**
     * 智能分析（异步）
     * 该接口用于接收用户上传的文件和智能分析需求，通过AI生成图表和分析结果
     *
     * @param multipartFile       用户上传的文件，支持多种格式
     * @param genChartByAiRequest 包含图表名称、分析目标和图表类型的请求对象
     * @param request             HTTP请求对象，用于获取当前登录用户信息
     * @return 返回包含图表ID的响应对象
     */
    @PostMapping("/gen/async")
    public BaseResponse<BiResponse> genChartByAiAsync(@RequestPart("file") MultipartFile multipartFile,
                                                      GenChartByAiRequest genChartByAiRequest, HttpServletRequest request) {

        //获取当前用户
        User loginUser = userService.getLoginUser(request);
        String name = genChartByAiRequest.getName();
        String goal = genChartByAiRequest.getGoal();
        String chartType = genChartByAiRequest.getChartType();

        //校验
        ThrowUtils.throwIf(StringUtils.isBlank(goal), ErrorCode.PARAMS_ERROR, "目标为空");
        ThrowUtils.throwIf(StringUtils.isBlank(name) && name.length() > 100, ErrorCode.PARAMS_ERROR, "名字过长");

        //校验文件
        //校验文件名
        String originalFilename = multipartFile.getOriginalFilename();
        String suffix = FileUtil.getSuffix(originalFilename);
        final List<String> validFileSuffixList = Arrays.asList("xls", "xlsx", "png", "jpg", "svg", "webp", "jpeg", "doc", "docx");
        ThrowUtils.throwIf(!validFileSuffixList.contains(suffix), ErrorCode.PARAMS_ERROR, "文件格式不支持");
        //校验文件大小
        long size = multipartFile.getSize();
        final long maxSize = 1024 * 1024L;
        ThrowUtils.throwIf(size > maxSize, ErrorCode.PARAMS_ERROR, "文件大小不能超过1MB");

        //限流判断，每个用户一个限流器
        redisLimiterManager.doRateLimiter("genChartByAI_" + loginUser.getId());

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
        String csvData = ExcelUtils.excelToCsv(multipartFile);
        userInput.append(csvData).append("\n");


        //用户输入
        //StringBuilder userInput = new StringBuilder();
        //userInput.append("你是一个数据分析师接下来我会给你我的目标和原始数据。").append("\n");
        //userInput.append("分析目标：").append(goal).append("\n");

        //压缩后的数据
        //String result = ExcelUtils.excelToCsv(multipartFile);
        //userInput.append("数据：").append(result).append("\n");

        //保存到数据库中
        Chart chart = new Chart();
        chart.setName(name);
        chart.setGoal(goal);
        chart.setChartData(csvData);
        chart.setChartType(chartType);
        chart.setStatus("wait");

        chart.setUserId(loginUser.getId());

        boolean saveResult = chartService.save(chart);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "保存失败");

        // todo 处理任务队列满了后抛异常的情况
        CompletableFuture.runAsync(() -> {
            Chart updateChart = new Chart();
            updateChart.setId(chart.getId());
            updateChart.setStatus("running");
            boolean b = chartService.updateById(updateChart);
            if (!b) {
//                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
                handleChartUpdateError(chart.getId(), "更新图表执行状态失败");
                return;
            }

            //调用AI
            String result = Ultra.doChart(userInput.toString());
            String[] splits = result.split("【【【【【");
            if (splits.length < 3) {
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
//                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
                handleChartUpdateError(chart.getId(), "更新图表成功状态失败");
                return;
            }
        }, threadPoolExecutor);

        BiResponse biResponse = new BiResponse();
//        biResponse.setGenChart(genChart);
//        biResponse.setGenResult(genResult);
        biResponse.setChartId(chart.getId());

        return ResultUtils.success(biResponse);


//
//        User loginUser = userService.getLoginUser(request);
//        // 文件目录：根据业务、用户来划分
//        String uuid = RandomStringUtils.randomAlphanumeric(8);
//        String filename = uuid + "-" + multipartFile.getOriginalFilename();
//        File file = null;
//        try {
//
//            // 返回可访问地址
//            return ResultUtils.success("1");
//        } catch (Exception e) {
////            log.error("file upload error, filepath = " + filepath, e);
//            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
//        } finally {
//            if (file != null) {
//                // 删除临时文件
//                boolean delete = file.delete();
//                if (!delete) {
////                    log.error("file delete error, filepath = {}", filepath);
//                }
//            }
//        }
    }

    private void handleChartUpdateError(long chartId, String execMessage) {
        Chart updateChart = new Chart();
        updateChart.setId(chartId);
        updateChart.setStatus("failed");
        updateChart.setExecMessage(execMessage);
        boolean updateResult = chartService.updateById(updateChart);
        if (!updateResult) {
//            throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新状态失败");
            log.error("更新状态失败" + chartId + "，" + execMessage);
        }
    }

    /**
     * 获取查询包装类
     * 根据查询请求参数构建QueryWrapper对象，用于数据库查询条件的封装
     *
     * @param chartQueryRequest 图表查询请求对象，包含查询条件
     * @return QueryWrapper<Chart> 构建好的查询包装类，用于后续数据库查询操作
     */
    private QueryWrapper<Chart> getQueryWrapper(ChartQueryRequest chartQueryRequest) {
        // 创建一个新的QueryWrapper对象，用于构建查询条件
        QueryWrapper<Chart> queryWrapper = new QueryWrapper<>();
        // 如果查询请求为空，直接返回空的QueryWrapper
        if (chartQueryRequest == null) {
            return queryWrapper;
        }
        // 从查询请求中获取各个查询条件的值
        Long id = chartQueryRequest.getId();
        String name = chartQueryRequest.getName();
        String goal = chartQueryRequest.getGoal();
        String chartType = chartQueryRequest.getChartType();
        Long userId = chartQueryRequest.getUserId();
        String sortField = chartQueryRequest.getSortField();
        String sortOrder = chartQueryRequest.getSortOrder();

        // 添加ID查询条件，只有当ID不为空且大于0时才添加
        queryWrapper.eq(id != null && id > 0, "id", id);
        // 添加名称模糊查询条件，只有当名称不为空时才添加
        queryWrapper.like(StringUtils.isNotBlank(name), "name", name);
        // 添加目标查询条件，只有当目标不为空时才添加
        queryWrapper.eq(StringUtils.isNotBlank(goal), "goal", goal);
        // 添加图表类型查询条件，只有当图表类型不为空时才添加
        queryWrapper.eq(StringUtils.isNotBlank(chartType), "chartType", chartType);
        // 添加用户ID查询条件，只有当用户ID不为空时才添加
        queryWrapper.eq(ObjectUtils.isNotEmpty(userId), "userId", userId);
        // 添加未删除条件，查询未被标记为删除的记录
        queryWrapper.eq("isDelete", false);
        // 添加排序条件，根据指定的字段和排序方式进行排序
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC), sortField);
        // 返回构建好的QueryWrapper对象
        return queryWrapper;
    }

}
