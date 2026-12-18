package com.example.mes.ws;

import com.example.mes.common.BusinessException;
import com.example.mes.entity.WorkOrder;
import com.example.mes.service.WorkOrderService;
import jakarta.jws.WebService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@WebService(serviceName = "WorkOrderWebService", targetNamespace = "http://mes.example.com/ws",
        endpointInterface = "com.example.mes.ws.WorkOrderWebService")
public class WorkOrderWebServiceImpl implements WorkOrderWebService {

    private final WorkOrderService workOrderService;

    @Override
    public String queryWorkOrder(String orderNo) {
        WorkOrder order = workOrderService.findByOrderNo(orderNo);
        if (order == null) {
            return "NOT_FOUND";
        }
        int plan = order.getPlanQty() == null ? 0 : order.getPlanQty();
        int completed = order.getCompletedQty() == null ? 0 : order.getCompletedQty();
        double progress = plan == 0 ? 0.0 : Math.round(completed * 10000.0 / plan) / 100.0;
        return order.getOrderNo() + "|" + order.getStatus() + "|" + plan + "|" + completed + "|" + progress;
    }

    @Override
    public String syncWorkOrder(String orderNo, String productCode, Integer planQty, String processNames) {
        try {
            Map<String, Object> result = workOrderService.createFromErp(orderNo, productCode, planQty, processNames);
            return "OK:" + result.get("orderNo");
        } catch (BusinessException e) {
            return "ERROR:" + e.getMessage();
        } catch (Exception e) {
            return "ERROR:" + e.getMessage();
        }
    }
}
