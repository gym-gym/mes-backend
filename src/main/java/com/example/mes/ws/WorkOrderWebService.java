package com.example.mes.ws;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;

@WebService(targetNamespace = "http://mes.example.com/ws")
public interface WorkOrderWebService {

    @WebMethod
    String queryWorkOrder(@WebParam(name = "orderNo") String orderNo);

    @WebMethod
    String syncWorkOrder(@WebParam(name = "orderNo") String orderNo,
                         @WebParam(name = "productCode") String productCode,
                         @WebParam(name = "planQty") Integer planQty,
                         @WebParam(name = "processNames") String processNames);
}
