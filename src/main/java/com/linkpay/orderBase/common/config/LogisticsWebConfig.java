package com.linkpay.orderBase.common.config;

import com.alibaba.cloud.nacos.discovery.NacosDiscoveryClient;
import com.linkpay.commonModule.exception.ServiceNotFoundException;
import com.linkpay.logisticsBase.api.DeliveryFeeApi;
import com.linkpay.logisticsBase.model.DeliveryFeeGetRequest;
import com.linkpay.logisticsBase.model.DeliveryFeeGetResponse;
import javax.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
@AutoConfigureAfter(WebConfig.class)
@Slf4j
public class LogisticsWebConfig {

  @Autowired
  private WebClient.Builder webClientBuilder;

  @Resource
  private NacosDiscoveryClient nacosDiscoveryClient;

  @SneakyThrows
  @Bean
  DeliveryFeeApi deliveryFeeApi() {
    return new LazyDeliveryFeeApi();
  }

  private class LazyDeliveryFeeApi implements DeliveryFeeApi {

    @SneakyThrows
    private DeliveryFeeApi getDeliveryFeeApi() {
      var instance = nacosDiscoveryClient.getInstances("linkpay-logistics-base");

      var count = 0;
      while (instance.size() == 0 && count < 10) {
        log.info("wait for service logistics-base ready...");
        Thread.sleep(100);
        instance = nacosDiscoveryClient.getInstances("linkpay-logistics-base");
      }

      if (instance.size() == 0) {
        log.error("fail to start service due to logistics-base not ready");
        throw new ServiceNotFoundException();
      }

      HttpServiceProxyFactory httpServiceProxyFactory =
          HttpServiceProxyFactory.builder(
                  WebClientAdapter.forClient(webClientBuilder.baseUrl(
                      "http://" + instance.get(0).getHost() + ":" + instance.get(0).getPort()).build()))
              .build();
      return httpServiceProxyFactory.createClient(DeliveryFeeApi.class);
    }

    @Override
    public ResponseEntity<DeliveryFeeGetResponse> deliveryFeeGet(
        DeliveryFeeGetRequest deliveryFeeGetRequest) {
      return getDeliveryFeeApi().deliveryFeeGet(deliveryFeeGetRequest);
    }
  }
}
