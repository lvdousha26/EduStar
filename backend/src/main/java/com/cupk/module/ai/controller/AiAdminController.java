package com.cupk.module.ai.controller;

import com.cupk.common.infrastructure.PageResult;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.ai.entity.AiPaymentOrder;
import com.cupk.module.ai.service.AiPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/ai")
@RequiredArgsConstructor
public class AiAdminController {

    private final AiPaymentService paymentService;

    @GetMapping("/orders")
    public Result<PageResult<AiPaymentOrder>> orders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) Integer status) {
        return Result.page(paymentService.getAllOrders(page, size, orderNo, status));
    }
}
