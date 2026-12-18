package com.example.mes.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.mes.entity.WorkOrderProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface WorkOrderProcessMapper extends BaseMapper<WorkOrderProcess> {

    /**
     * 条件更新工序完成数：不能超过计划数，已完工(2)不再更新。
     */
    @Update("UPDATE mes_work_order_process " +
            "SET status = CASE WHEN completed_qty + #{qty} >= plan_qty THEN 2 ELSE 1 END, " +
            "    completed_qty = completed_qty + #{qty}, " +
            "    updated_at = NOW() " +
            "WHERE id = #{processId} AND work_order_id = #{workOrderId} " +
            "  AND status <> 2 AND completed_qty + #{qty} <= plan_qty")
    int addCompleted(@Param("processId") Long processId,
                     @Param("workOrderId") Long workOrderId,
                     @Param("qty") Integer qty);
}
