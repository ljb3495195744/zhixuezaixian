package com.zhixue.pay.sdk.config;


import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableFeignClients(basePackages = "com.zhixue.pay.sdk.client")
public class PayApiImportConfiguration {

}