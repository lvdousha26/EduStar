package com.cupk.module.ai.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.ai.dto.MockPayRequest;
import com.cupk.module.ai.entity.AiPaymentOrder;
import com.cupk.module.ai.service.AiPaymentService;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/payment")
@RequiredArgsConstructor
public class AiPaymentController {

    private final AiPaymentService paymentService;

    @GetMapping("/status")
    public Result<?> status() {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(Map.of("unlocked", paymentService.isUnlocked(userId)));
    }

    @PostMapping("/create-order")
    public Result<AiPaymentOrder> createOrder() {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(paymentService.createOrder(userId));
    }

    @PostMapping("/mock-pay")
    public Result<?> mockPay(@RequestBody MockPayRequest request) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        paymentService.mockPay(request.getOrderNo(), userId);
        return Result.success();
    }

    @GetMapping("/orders")
    public Result<?> orders() {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(paymentService.getUserOrders(userId));
    }
}
