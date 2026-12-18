package com.example.mes.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.mes.entity.Report;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ReportMapper extends BaseMapper<Report> {

    @Select("SELECT DATE_FORMAT(report_time, '%Y-%m-%d') AS reportDate, " +
            "       SUM(total_qty) AS totalQty, SUM(good_qty) AS goodQty, SUM(defect_qty) AS defectQty " +
            "FROM mes_report WHERE report_time >= #{start} AND report_time < #{end} " +
            "GROUP BY DATE_FORMAT(report_time, '%Y-%m-%d') ORDER BY reportDate")
    List<Map<String, Object>> daily(@Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);
}
