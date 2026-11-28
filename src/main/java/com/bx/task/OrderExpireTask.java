package com.bx.task;

import com.bx.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单超时定时任务：扫描超时未付款订单自动取消并释放商品
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpireTask {

    private final OrderService orderService;

    /** 启动 1 分钟后首跑，之后每 10 分钟扫一轮；失败由日志记录，下轮重试 */
    @Scheduled(initialDelay = 60_000, fixedDelay = 600_000)
    public void cancelExpiredOrders() {
        try {
            int cancelled = orderService.autoCancelExpiredOrders();
            if (cancelled > 0) {
                log.info("定时任务取消超时未付款订单: {} 单", cancelled);
            }
        } catch (Exception e) {
            log.warn("定时取消超时订单失败，下轮重试", e);
        }
    }
}
