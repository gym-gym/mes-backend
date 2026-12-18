package com.example.mes.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mes.common.BusinessException;
import com.example.mes.dto.ProcessDTO;
import com.example.mes.dto.WorkOrderCreateDTO;
import com.example.mes.entity.Product;
import com.example.mes.entity.WorkOrder;
import com.example.mes.entity.WorkOrderProcess;
import com.example.mes.mapper.ProductMapper;
import com.example.mes.mapper.WorkOrderMapper;
import com.example.mes.mapper.WorkOrderProcessMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderProcessMapper processMapper;
    private final ProductMapper productMapper;

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(WorkOrderCreateDTO dto, String operator) {
        return createInternal(nextOrderNo(), dto.getProductId(), dto.getPlanQty(),
                dto.getPriority(), dto.getPlanStartDate(), dto.getPlanEndDate(),
                dto.getProcesses(), operator);
    }

    /**
     * 模拟 ERP 推送工单：按产品编码 + 工序名称串自动建工单。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createFromErp(String orderNo, String productCode, Integer planQty, String processNamesCsv) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException(400, "工单号不能为空");
        }
        if (planQty == null || planQty <= 0) {
            throw new BusinessException(400, "计划数量必须大于 0");
        }
        Product product = productMapper.selectOne(
                new LambdaQueryWrapper<Product>().eq(Product::getCode, productCode));
        if (product == null) {
            throw new BusinessException(400, "产品不存在: " + productCode);
        }
        List<String> names = processNamesCsv == null ? List.of()
                : Arrays.stream(processNamesCsv.split("[,，]"))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
        if (names.isEmpty()) {
            names = List.of("生产");
        }
        List<ProcessDTO> processes = new ArrayList<>();
        for (String name : names) {
            ProcessDTO p = new ProcessDTO();
            p.setProcessName(name);
            p.setPlanQty(planQty);
            processes.add(p);
        }
        return createInternal(orderNo, product.getId(), planQty, 2, null, null, processes, "erp");
    }

    private Map<String, Object> createInternal(String orderNo, Long productId, Integer planQty, Integer priority,
                                               LocalDate planStartDate, LocalDate planEndDate,
                                               List<ProcessDTO> processes, String operator) {
        if (productMapper.selectById(productId) == null) {
            throw new BusinessException(400, "产品不存在");
        }
        if (planQty == null || planQty <= 0) {
            throw new BusinessException(400, "计划数量必须大于 0");
        }
        if (processes == null || processes.isEmpty()) {
            throw new BusinessException(400, "工序不能为空");
        }
        if (planStartDate != null && planEndDate != null && planEndDate.isBefore(planStartDate)) {
            throw new BusinessException(400, "计划完工日期不能早于计划开工日期");
        }
        WorkOrder order = new WorkOrder();
        order.setOrderNo(orderNo);
        order.setProductId(productId);
        order.setPlanQty(planQty);
        order.setCompletedQty(0);
        order.setStatus(0);
        order.setPriority(priority == null ? 2 : priority);
        order.setPlanStartDate(planStartDate);
        order.setPlanEndDate(planEndDate);
        order.setCreatedBy(normalize(operator));
        order.setVersion(0);
        workOrderMapper.insert(order);

        int seq = 1;
        for (ProcessDTO processDTO : processes) {
            WorkOrderProcess process = new WorkOrderProcess();
            process.setWorkOrderId(order.getId());
            process.setSeqNo(seq++);
            process.setProcessName(processDTO.getProcessName());
            process.setWorkstation(processDTO.getWorkstation());
            // 同一工单各道工序按相同计划数量流转，避免工序计划数与工单不一致
            process.setPlanQty(planQty);
            process.setCompletedQty(0);
            process.setStatus(0);
            processMapper.insert(process);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("status", order.getStatus());
        return result;
    }

    public IPage<WorkOrder> page(long page, long size, Long productId, Integer status, String keyword) {
        LambdaQueryWrapper<WorkOrder> wrapper = new LambdaQueryWrapper<WorkOrder>()
                .eq(productId != null, WorkOrder::getProductId, productId)
                .eq(status != null, WorkOrder::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), WorkOrder::getOrderNo, keyword)
                .orderByDesc(WorkOrder::getId);
        return workOrderMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public Map<String, Object> detail(Long id) {
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        List<WorkOrderProcess> processes = processMapper.selectList(
                new LambdaQueryWrapper<WorkOrderProcess>()
                        .eq(WorkOrderProcess::getWorkOrderId, id)
                        .orderByAsc(WorkOrderProcess::getSeqNo));
        double progress = order.getPlanQty() == null || order.getPlanQty() == 0
                ? 0.0
                : Math.round(order.getCompletedQty() * 10000.0 / order.getPlanQty()) / 100.0;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("processes", processes);
        result.put("progress", progress);
        return result;
    }

    public void release(Long id) {
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        if (!Integer.valueOf(0).equals(order.getStatus())) {
            throw new BusinessException(400, "只有待下达状态的工单可以下达");
        }
        int rows = workOrderMapper.update(null, new LambdaUpdateWrapper<WorkOrder>()
                .eq(WorkOrder::getId, id)
                .eq(WorkOrder::getStatus, 0)
                .set(WorkOrder::getStatus, 1));
        if (rows == 0) {
            throw new BusinessException(400, "工单状态已变化，请刷新后重试");
        }
    }

    public void close(Long id) {
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        if (!Integer.valueOf(3).equals(order.getStatus())) {
            throw new BusinessException(400, "只有已完工状态的工单可以关闭");
        }
        int rows = workOrderMapper.update(null, new LambdaUpdateWrapper<WorkOrder>()
                .eq(WorkOrder::getId, id)
                .eq(WorkOrder::getStatus, 3)
                .set(WorkOrder::getStatus, 4));
        if (rows == 0) {
            throw new BusinessException(400, "工单状态已变化，请刷新后重试");
        }
    }

    public WorkOrder findByOrderNo(String orderNo) {
        return workOrderMapper.selectOne(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getOrderNo, orderNo));
    }

    private String nextOrderNo() {
        return "WO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "system" : value;
    }
}
