package com.example.mes.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mes.annotation.Idempotent;
import com.example.mes.common.BusinessException;
import com.example.mes.dto.ReportCreateDTO;
import com.example.mes.entity.Equipment;
import com.example.mes.entity.Report;
import com.example.mes.entity.WorkOrder;
import com.example.mes.entity.WorkOrderProcess;
import com.example.mes.mapper.EquipmentMapper;
import com.example.mes.mapper.ReportMapper;
import com.example.mes.mapper.WorkOrderMapper;
import com.example.mes.mapper.WorkOrderProcessMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderProcessMapper processMapper;
    private final ReportMapper reportMapper;
    private final EquipmentMapper equipmentMapper;

    /**
     * 生产报工：防重复（AOP 幂等 + 唯一索引）、防超报（条件更新）、同步工单进度。
     */
    @Idempotent(prefix = "mes:report", key = "#dto.reportNo", ttlSeconds = 60)
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(ReportCreateDTO dto, String operator) {
        int total = dto.getTotalQty();
        int good = dto.getGoodQty();
        int defect = dto.getDefectQty();
        if (total <= 0 || good < 0 || defect < 0 || good + defect != total) {
            throw new BusinessException(400, "报工数量不合法：良品数 + 不良品数必须等于报工总数");
        }
        WorkOrder order = workOrderMapper.selectById(dto.getWorkOrderId());
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        if (!Integer.valueOf(1).equals(order.getStatus()) && !Integer.valueOf(2).equals(order.getStatus())) {
            throw new BusinessException(400, "只有已下达或生产中的工单可以报工");
        }
        WorkOrderProcess process = processMapper.selectById(dto.getProcessId());
        if (process == null || !process.getWorkOrderId().equals(order.getId())) {
            throw new BusinessException(400, "工序不属于该工单");
        }
        if (dto.getEquipmentId() != null) {
            Equipment equipment = equipmentMapper.selectById(dto.getEquipmentId());
            if (equipment == null) {
                throw new BusinessException(400, "设备不存在");
            }
        }
        if (reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getReportNo, dto.getReportNo())) > 0) {
            throw new BusinessException(409, "报工单号已存在");
        }
        // 工序顺序校验：后道工序的累计完成数不能超过前道工序
        if (process.getSeqNo() != null && process.getSeqNo() > 1) {
            WorkOrderProcess previous = processMapper.selectOne(new LambdaQueryWrapper<WorkOrderProcess>()
                    .eq(WorkOrderProcess::getWorkOrderId, order.getId())
                    .eq(WorkOrderProcess::getSeqNo, process.getSeqNo() - 1));
            int currentAfter = (process.getCompletedQty() == null ? 0 : process.getCompletedQty()) + total;
            int previousDone = previous == null || previous.getCompletedQty() == null ? 0 : previous.getCompletedQty();
            if (currentAfter > previousDone) {
                throw new BusinessException(400, "前一道工序完成数量不足，请先完成前置工序");
            }
        }

        // 条件更新：超过计划数或已完工的工序不会被更新
        int rows = processMapper.addCompleted(process.getId(), order.getId(), total);
        if (rows == 0) {
            throw new BusinessException(400, "报工数量超过计划数，或工序已完工");
        }

        Report report = new Report();
        report.setReportNo(dto.getReportNo());
        report.setWorkOrderId(order.getId());
        report.setProcessId(process.getId());
        report.setOperator(normalize(operator));
        report.setEquipmentId(dto.getEquipmentId());
        report.setTotalQty(total);
        report.setGoodQty(good);
        report.setDefectQty(defect);
        report.setWorkHours(dto.getWorkHours());
        report.setReportTime(dto.getReportTime() == null ? LocalDateTime.now() : dto.getReportTime());
        report.setRemark(dto.getRemark());
        reportMapper.insert(report);

        WorkOrderProcess reported = processMapper.selectById(process.getId());

        // 工单完成数取最后一道工序的完成数
        WorkOrderProcess finalProcess = processMapper.selectOne(new LambdaQueryWrapper<WorkOrderProcess>()
                .eq(WorkOrderProcess::getWorkOrderId, order.getId())
                .orderByDesc(WorkOrderProcess::getSeqNo)
                .last("LIMIT 1"));
        int completed = finalProcess == null ? 0 : finalProcess.getCompletedQty();
        int newStatus = completed >= order.getPlanQty() ? 3 : 2;
        int updated = workOrderMapper.update(null, new LambdaUpdateWrapper<WorkOrder>()
                .eq(WorkOrder::getId, order.getId())
                .in(WorkOrder::getStatus, 1, 2)
                .set(WorkOrder::getCompletedQty, completed)
                .set(WorkOrder::getStatus, newStatus));
        if (updated == 0) {
            throw new BusinessException(409, "工单状态已变化，请刷新后重试");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reportId", report.getId());
        result.put("reportNo", report.getReportNo());
        result.put("processCompletedQty", reported == null ? null : reported.getCompletedQty());
        result.put("processStatus", reported == null ? null : reported.getStatus());
        result.put("workOrderCompletedQty", completed);
        result.put("workOrderStatus", newStatus);
        return result;
    }

    public IPage<Report> page(long page, long size, Long workOrderId, Long processId) {
        LambdaQueryWrapper<Report> wrapper = new LambdaQueryWrapper<Report>()
                .eq(workOrderId != null, Report::getWorkOrderId, workOrderId)
                .eq(processId != null, Report::getProcessId, processId)
                .orderByDesc(Report::getId);
        return reportMapper.selectPage(new Page<>(page, size), wrapper);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "system" : value;
    }
}
