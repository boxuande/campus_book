package com.bx.enums;

import com.bx.common.BusinessException;

import java.util.EnumSet;
import java.util.Set;

/**
 * 订单状态机
 * UNPAID(0,待付款) → TO_PICKUP(1,待自提) / CANCELLED(3,已取消)
 * TO_PICKUP(1,待自提) → FINISHED(2,已完成) / CANCELLED(3,已取消)
 * FINISHED / CANCELLED 为终态
 */
public enum OrderStatus {

    UNPAID(0, "待付款") {
        @Override
        public Set<OrderStatus> nextStates() {
            return EnumSet.of(TO_PICKUP, CANCELLED);
        }
    },
    TO_PICKUP(1, "待自提") {
        @Override
        public Set<OrderStatus> nextStates() {
            return EnumSet.of(FINISHED, CANCELLED);
        }
    },
    FINISHED(2, "已完成") {
        @Override
        public Set<OrderStatus> nextStates() {
            return EnumSet.noneOf(OrderStatus.class); // 终态
        }
    },
    CANCELLED(3, "已取消") {
        @Override
        public Set<OrderStatus> nextStates() {
            return EnumSet.noneOf(OrderStatus.class); // 终态
        }
    };

    private final int code;

    private final String desc;

    OrderStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /** 本状态允许流转到的目标状态集合 */
    public abstract Set<OrderStatus> nextStates();

    /** 按 code 取枚举，取不到抛业务异常 */
    public static OrderStatus of(Integer code) {
        if (code != null) {
            for (OrderStatus status : values()) {
                if (status.code == code) {
                    return status;
                }
            }
        }
        throw new BusinessException("非法订单状态");
    }

    /** 判断能否流转到目标状态 */
    public boolean canTransferTo(OrderStatus target) {
        return nextStates().contains(target);
    }

    /** 统一流转校验：不允许则抛 400 业务异常 */
    public static void checkTransfer(OrderStatus from, OrderStatus to) {
        if (from == null || to == null) {
            throw new BusinessException("非法订单状态");
        }
        if (!from.canTransferTo(to)) {
            throw new BusinessException(400,
                    "订单当前为【" + from.getDesc() + "】，不能变更为【" + to.getDesc() + "】");
        }
    }
}
