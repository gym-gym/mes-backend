package com.example.mes.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mes.common.BusinessException;
import com.example.mes.entity.Equipment;
import com.example.mes.mapper.EquipmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EquipmentService {

    private final EquipmentMapper equipmentMapper;

    public IPage<Equipment> page(long page, long size, String workshop) {
        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<Equipment>()
                .eq(workshop != null && !workshop.isBlank(), Equipment::getWorkshop, workshop)
                .orderByAsc(Equipment::getId);
        return equipmentMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public Equipment create(Equipment equipment) {
        if (equipment.getStatus() == null) {
            equipment.setStatus(1);
        }
        equipmentMapper.insert(equipment);
        return equipment;
    }

    public Equipment update(Long id, Equipment equipment) {
        if (equipmentMapper.selectById(id) == null) {
            throw new BusinessException(404, "设备不存在");
        }
        equipment.setId(id);
        equipmentMapper.updateById(equipment);
        return equipmentMapper.selectById(id);
    }

    public void delete(Long id) {
        if (equipmentMapper.deleteById(id) == 0) {
            throw new BusinessException(404, "设备不存在");
        }
    }
}
