package com.cupk.module.usercenter.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.usercenter.dto.FavoriteRequest;
import com.cupk.module.usercenter.dto.ViewHistoryItemVO;
import com.cupk.module.usercenter.service.ViewHistoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户浏览记录接口控制器
 *
 * @author edu-star
 * @since 1.1
 */
@RestController
@RequestMapping("/api/user-center")
public class ViewHistoryController {

    private final ViewHistoryService viewHistoryService;

    public ViewHistoryController(ViewHistoryService viewHistoryService) {
        this.viewHistoryService = viewHistoryService;
    }

    /**
     * 记录浏览
     */
    @PostMapping("/history/record")
    public Result<Void> record(@Valid @RequestBody FavoriteRequest request) {
        viewHistoryService.recordView(request.getTargetType(), request.getTargetId());
        return Result.success();
    }

    /**
     * 查询浏览历史
     */
    @GetMapping("/history")
    public Result<List<ViewHistoryItemVO>> list(@RequestParam(required = false) String type) {
        List<ViewHistoryItemVO> history = viewHistoryService.getHistory(type);
        return Result.success(history);
    }
}
