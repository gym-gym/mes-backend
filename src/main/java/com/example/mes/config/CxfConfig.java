package com.example.mes.config;

import com.example.mes.ws.WorkOrderWebServiceImpl;
import org.apache.cxf.Bus;
import org.apache.cxf.jaxws.EndpointImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.xml.ws.Endpoint;

@Configuration
public class CxfConfig {

    @Bean
    public Endpoint workOrderEndpoint(Bus bus, WorkOrderWebServiceImpl workOrderWebService) {
        EndpointImpl endpoint = new EndpointImpl(bus, workOrderWebService);
        endpoint.publish("/work-order");
        return endpoint;
    }
}
