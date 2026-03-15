package com.v001.springbootinit.manager;

import com.v001.springbootinit.common.ErrorCode;
import com.v001.springbootinit.exception.BusinessException;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 专门提供 RedisLimiter 限流基础服务（提供了一个通用能力）
 */
@Service
public class RedisLimiterManager {

    @Resource
    private RedissonClient redissonClient;

    /**
     * 限流方法
     *
     * @param key        限流标识，用于区分不同的限流器，比如不同用户 id 应该分别统计
     */
    public void doRateLimiter(String key) {
        RRateLimiter rateLimiter = redissonClient.getRateLimiter(key);
        // 设置每秒2次请求的限流器
        rateLimiter.trySetRate(RateType.OVERALL,2,1, RateIntervalUnit.SECONDS ); // 设置每秒1次请求的限流器

        //每当一个操作来了之后，请求一个令牌
        boolean canOp = rateLimiter.tryAcquire(1);
        if(!canOp){
            throw new BusinessException(ErrorCode.YOO_TOO_MANY_REQUESTS);
        }


    }
}
