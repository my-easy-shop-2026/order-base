package com.linkpay.orderBase.common.config;

import com.alibaba.cloud.nacos.discovery.NacosDiscoveryClient;
import com.linkpay.agencyBase.api.AgencyApi;
import com.linkpay.agencyBase.api.AgencyPlanApi;
import com.linkpay.agencyBase.model.*;
import com.linkpay.commonModule.exception.ServiceNotFoundException;
import com.linkpay.commonModule.util.apiUtil.ApiClient;
import javax.annotation.Resource;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;


@Configuration
@AutoConfigureAfter(WebConfig.class)
@Slf4j
public class AgencyWebConfig {

    @Autowired
    public WebClient.Builder webClientBuilder;

    @Resource
    private NacosDiscoveryClient nacosDiscoveryClient;

    @Getter
    @Value("${linkpay.web.agency-service-name:linkpay-agency-base}")
    private String serviceName;

    @SneakyThrows
    @Bean
    AgencyPlanApi agencyPlanApi() {
        return new LazyAgencyPlanApi(webClientBuilder, nacosDiscoveryClient, serviceName);
    }

    private class LazyAgencyPlanApi extends ApiClient<AgencyPlanApi> implements AgencyPlanApi {

        protected LazyAgencyPlanApi(Builder webClientBuilder,
            NacosDiscoveryClient nacosDiscoveryClient,
            String serviceName) {
            super(webClientBuilder, nacosDiscoveryClient, serviceName);
        }

        @Override
        public ResponseEntity<AgencyPlanAddResponse> agencyPlanAdd(AgencyPlan agencyPlan) {
            return getApiClient().agencyPlanAdd(agencyPlan);
        }

        @Override
        public ResponseEntity<AgencyPlanBatchUpdateResponse> agencyPlanBatchUpdate(AgencyPlanBatchUpdateRequest agencyPlanBatchUpdateRequest) {
            return getApiClient().agencyPlanBatchUpdate(agencyPlanBatchUpdateRequest);
        }

        @Override
        public ResponseEntity<AgencyPlanGetResponse> agencyPlanGet(AgencyPlanQuery agencyPlanQuery) {
            return getApiClient().agencyPlanGet(agencyPlanQuery);
        }

        @Override
        public ResponseEntity<AgencyPlanGetByReferralCodeResponse> agencyPlanGetByReferralCode(
            AgencyPlanGetByReferralCodeRequest agencyPlanGetByReferralCodeRequest) {
            return getApiClient().agencyPlanGetByReferralCode(agencyPlanGetByReferralCodeRequest);
        }

        @Override
        public ResponseEntity<AgencyPlanUpdateResponse> agencyPlanUpdate(Long agencyPlanId,
            AgencyPlanUpdateRequest agencyPlanUpdateRequest) {
            return getApiClient().agencyPlanUpdate(agencyPlanId, agencyPlanUpdateRequest);
        }
    }

    @SneakyThrows
    @Bean
    AgencyApi agencyApi() {
        return new LazyAgencyApi(webClientBuilder, nacosDiscoveryClient, serviceName);
    }

    private class LazyAgencyApi extends ApiClient<AgencyApi> implements AgencyApi {

        protected LazyAgencyApi(Builder webClientBuilder,
                                    NacosDiscoveryClient nacosDiscoveryClient,
                                    String serviceName) {
            super(webClientBuilder, nacosDiscoveryClient, serviceName);
        }

        @Override
        public ResponseEntity<AgencyAddResponse> agencyAdd(Agency agency) {
            return getApiClient().agencyAdd(agency);
        }

        @Override
        public ResponseEntity<AgencyBatchUpdateResponse> agencyBatchUpdate(AgencyBatchUpdateRequest agencyBatchUpdateRequest) {
            return getApiClient().agencyBatchUpdate(agencyBatchUpdateRequest);
        }

        @Override
        public ResponseEntity<AgencyGetResponse> agencyGet(AgencyQuery agencyQuery) {
            return getApiClient().agencyGet(agencyQuery);
        }

        @Override
        public ResponseEntity<AgencyPageResponse> agencyPageGet(AgencyPageRequest agencyPageRequest) {
            return getApiClient().agencyPageGet(agencyPageRequest);
        }

        @Override
        public ResponseEntity<AgencyUpdateResponse> agencyUpdate(Long agencyId, AgencyUpdateRequest agencyUpdateRequest) {
            return getApiClient().agencyUpdate(agencyId, agencyUpdateRequest);
        }
    }
}