package com.example.mes.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.mes.annotation.OperationLog;
import com.example.mes.common.Result;
import com.example.mes.dto.WorkOrderCreateDTO;
import com.example.mes.entity.WorkOrder;
import com.example.mes.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    @PostMapping
    @OperationLog("新建生产工单")
    public Result<Map<String, Object>> create(@Valid @RequestBody WorkOrderCreateDTO dto,
                                              @RequestHeader(value = "X-Operator", defaultValue = "system") String operator) {
        return Result.success(workOrderService.create(dto, operator));
    }

    @GetMapping
    public Result<IPage<WorkOrder>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) Long productId,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) String keyword) {
        return Result.success(workOrderService.page(page, size, productId, status, keyword));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(workOrderService.detail(id));
    }

    @PostMapping("/{id}/release")
    @OperationLog("下达生产工单")
    public Result<Void> release(@PathVariable Long id) {
        workOrderService.release(id);
        return Result.success("下达成功", null);
    }

    @PostMapping("/{id}/close")
    @OperationLog("关闭生产工单")
    public Result<Void> close(@PathVariable Long id) {
        workOrderService.close(id);
        return Result.success("关闭成功", null);
    }
}
