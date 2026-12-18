package com.example.mes.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.mes.annotation.OperationLog;
import com.example.mes.common.Result;
import com.example.mes.dto.ReportCreateDTO;
import com.example.mes.entity.Report;
import com.example.mes.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @OperationLog("生产报工")
    public Result<Map<String, Object>> create(@Valid @RequestBody ReportCreateDTO dto,
                                              @RequestHeader(value = "X-Operator", defaultValue = "system") String operator) {
        return Result.success(reportService.create(dto, operator));
    }

    @GetMapping
    public Result<IPage<Report>> page(@RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "10") long size,
                                      @RequestParam(required = false) Long workOrderId,
                                      @RequestParam(required = false) Long processId) {
        return Result.success(reportService.page(page, size, workOrderId, processId));
    }
}
