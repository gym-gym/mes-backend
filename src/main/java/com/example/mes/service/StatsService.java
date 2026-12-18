package com.example.mes.service;

import com.example.mes.common.BusinessException;
import com.example.mes.mapper.ReportMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final ReportMapper reportMapper;

    public List<Map<String, Object>> daily(LocalDate start, LocalDate end) {
        LocalDate actualEnd = end == null ? LocalDate.now() : end;
        LocalDate actualStart = start == null ? actualEnd.minusDays(6) : start;
        if (actualStart.isAfter(actualEnd)) {
            throw new BusinessException(400, "开始日期不能晚于结束日期");
        }
        List<Map<String, Object>> rows = reportMapper.daily(
                actualStart.atStartOfDay(), actualEnd.plusDays(1).atStartOfDay());
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            int good = toInt(row.get("goodQty"));
            int defect = toInt(row.get("defectQty"));
            int sum = good + defect;
            double yieldRate = sum == 0 ? 0.0 : Math.round(good * 10000.0 / sum) / 100.0;
            item.put("yieldRate", yieldRate);
            result.add(item);
        }
        return result;
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        return value instanceof Number n ? n.intValue() : Integer.parseInt(value.toString());
    }
}
