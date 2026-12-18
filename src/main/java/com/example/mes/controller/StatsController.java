package com.example.mes.controller;

import com.example.mes.common.BusinessException;
import com.example.mes.common.Result;
import com.example.mes.service.StatsService;
import com.example.mes.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;
    private final WorkOrderService workOrderService;

    @GetMapping("/daily")
    public Result<List<Map<String, Object>>> daily(@RequestParam(required = false) String start,
                                                   @RequestParam(required = false) String end) {
        try {
            LocalDate startDate = start == null || start.isBlank() ? null : LocalDate.parse(start);
            LocalDate endDate = end == null || end.isBlank() ? null : LocalDate.parse(end);
            return Result.success(statsService.daily(startDate, endDate));
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "日期格式应为 yyyy-MM-dd");
        }
    }

    @GetMapping("/work-orders/{id}")
    public Result<Map<String, Object>> workOrder(@PathVariable Long id) {
        return Result.success(workOrderService.detail(id));
    }
}
