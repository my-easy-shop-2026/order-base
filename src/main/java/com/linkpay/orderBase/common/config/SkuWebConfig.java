package com.linkpay.orderBase.common.config;

import com.alibaba.cloud.nacos.discovery.NacosDiscoveryClient;
import com.linkpay.cardBase.api.SkuApi;
import com.linkpay.cardBase.model.*;
import com.linkpay.commonModule.exception.ServiceNotFoundException;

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
public class SkuWebConfig {

  @Autowired
  private WebClient.Builder webClientBuilder;

  @Resource
  private NacosDiscoveryClient nacosDiscoveryClient;

  @SneakyThrows
  @Bean
  SkuApi skuApi() {
    return new LazySkuApi();
  }

  private class LazySkuApi implements SkuApi {

    @SneakyThrows
    private SkuApi getSkuApi() {
      var instance = nacosDiscoveryClient.getInstances("sku-base");

      var count = 0;
      while (instance.size() == 0 && count < 10) {
        log.info("wait for service sku-base ready...");
        Thread.sleep(100);
        instance = nacosDiscoveryClient.getInstances("sku-base");
      }

      if (instance.size() == 0) {
        log.error("fail to start service due to sku-base not ready");
        throw new ServiceNotFoundException();
      }

      HttpServiceProxyFactory httpServiceProxyFactory =
          HttpServiceProxyFactory.builder(
                  WebClientAdapter.forClient(webClientBuilder.baseUrl(
                      "http://" + instance.get(0).getHost() + ":" + instance.get(0).getPort()).build()))
              .build();
      return httpServiceProxyFactory.createClient(SkuApi.class);
    }

    @Override
    public ResponseEntity<SkuProductAddResponse> skuAdd(SkuProduct skuProduct) {
      return getSkuApi().skuAdd(skuProduct);
    }

    @Override
    public ResponseEntity<SkuProductGetResponse> skuGet(SkuProduct skuProduct) {
      return getSkuApi().skuGet(skuProduct);
    }

    @Override
    public ResponseEntity<SkuProductGetByIdResponse> skuGetById(Long cardProductId,
                 SkuProductGetByIdRequest cardProductGetByIdRequest) {
      return getSkuApi().skuGetById(cardProductId, cardProductGetByIdRequest);
    }
  }
}
