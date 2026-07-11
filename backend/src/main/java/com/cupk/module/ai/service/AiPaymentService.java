package com.cupk.module.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.PageResult;
import com.cupk.module.ai.entity.AiPaymentOrder;
import com.cupk.module.ai.mapper.AiPaymentOrderMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiPaymentService {

    private final AiPaymentOrderMapper orderMapper;
    private final UserMapper userMapper;

    public AiPaymentOrder createOrder(Integer userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getAiUnlocked() != null && user.getAiUnlocked() == 1) {
            throw new BusinessException(ErrorCode.AI_ALREADY_UNLOCKED);
        }
        String orderNo = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + String.format("%07d", (int) (Math.random() * 10000000));
        AiPaymentOrder order = new AiPaymentOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setProductName("AI助手");
        order.setAmount(new BigDecimal("9.90"));
        order.setStatus(0);
        orderMapper.insert(order);
        return order;
    }

    @Transactional
    public void mockPay(String orderNo, Integer userId) {
        AiPaymentOrder order = orderMapper.selectOne(new LambdaQueryWrapper<AiPaymentOrder>()
                .eq(AiPaymentOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(ErrorCode.AI_ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (order.getStatus() == 1) {
            return;
        }
        order.setStatus(1);
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);
        User user = new User();
        user.setId(userId);
        user.setAiUnlocked(1);
        userMapper.updateById(user);
    }

    public boolean isUnlocked(Integer userId) {
        User user = userMapper.selectById(userId);
        return user.getAiUnlocked() != null && user.getAiUnlocked() == 1;
    }

    public List<AiPaymentOrder> getUserOrders(Integer userId) {
        return orderMapper.selectList(new LambdaQueryWrapper<AiPaymentOrder>()
                .eq(AiPaymentOrder::getUserId, userId)
                .orderByDesc(AiPaymentOrder::getCreateTime));
    }

    public PageResult<AiPaymentOrder> getAllOrders(int page, int size, String orderNo, Integer status) {
        LambdaQueryWrapper<AiPaymentOrder> wrapper = new LambdaQueryWrapper<AiPaymentOrder>()
                .eq(orderNo != null && !orderNo.isEmpty(), AiPaymentOrder::getOrderNo, orderNo)
                .eq(status != null, AiPaymentOrder::getStatus, status)
                .orderByDesc(AiPaymentOrder::getCreateTime);
        Page<AiPaymentOrder> pageResult = orderMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.from(pageResult);
    }
}
