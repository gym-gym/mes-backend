package com.example.mes.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.mes.annotation.OperationLog;
import com.example.mes.common.Result;
import com.example.mes.entity.Equipment;
import com.example.mes.service.EquipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/equipments")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;

    @GetMapping
    public Result<IPage<Equipment>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String workshop) {
        return Result.success(equipmentService.page(page, size, workshop));
    }

    @PostMapping
    @OperationLog("新增设备")
    public Result<Equipment> create(@Valid @RequestBody Equipment equipment) {
        return Result.success(equipmentService.create(equipment));
    }

    @PutMapping("/{id}")
    @OperationLog("修改设备")
    public Result<Equipment> update(@PathVariable Long id, @Valid @RequestBody Equipment equipment) {
        return Result.success(equipmentService.update(id, equipment));
    }

    @DeleteMapping("/{id}")
    @OperationLog("删除设备")
    public Result<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return Result.success("删除成功", null);
    }
}
