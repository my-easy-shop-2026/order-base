package com.linkpay.orderBase.common.config;

import com.alibaba.cloud.nacos.discovery.NacosDiscoveryClient;
import com.linkpay.commonModule.util.apiUtil.ApiClient;
import com.linkpay.userBase.api.UserAgencyApi;
import com.linkpay.userBase.api.UserApi;
import com.linkpay.userBase.api.UserCardOrderApi;
import com.linkpay.userBase.api.UserPlatformApi;
import com.linkpay.userBase.model.*;

import javax.annotation.Resource;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;

@Configuration
@AutoConfigureAfter(WebConfig.class)
@Slf4j
public class UserWebConfig {

  @Autowired
  @Getter
  private WebClient.Builder webClientBuilder;

  @Resource
  @Getter
  private NacosDiscoveryClient nacosDiscoveryClient;

  @Getter
  @Value("${linkpay.web.user-service-name:linkpay-user-base}")
  private String serviceName;

  @SneakyThrows
  @Bean
  UserAgencyApi userAgencyApi() {
    return new LazyUserAgencyApi(webClientBuilder, nacosDiscoveryClient, serviceName);
  }

  private class LazyUserAgencyApi extends ApiClient<UserAgencyApi> implements UserAgencyApi {

    protected LazyUserAgencyApi(Builder webClientBuilder,
        NacosDiscoveryClient nacosDiscoveryClient, String serviceName) {
      super(webClientBuilder, nacosDiscoveryClient, serviceName);
    }

    @Override
    public ResponseEntity<UserAgencyAddResponse> userAgencyAdd(UserAgency userAgency) {
      return getApiClient().userAgencyAdd(userAgency);
    }

    @Override
    public ResponseEntity<UserAgencyGetResponse> userAgencyGet(UserAgencyQuery userAgencyQuery) {
      return getApiClient().userAgencyGet(userAgencyQuery);
    }
  }

  @SneakyThrows
  @Bean
  UserPlatformApi userPlatformApi() {
    return new LazyUserPlatformApi(webClientBuilder, nacosDiscoveryClient, serviceName);
  }

  private class LazyUserPlatformApi extends ApiClient<UserPlatformApi> implements UserPlatformApi {

    protected LazyUserPlatformApi(Builder webClientBuilder,
        NacosDiscoveryClient nacosDiscoveryClient, String serviceName) {
      super(webClientBuilder, nacosDiscoveryClient, serviceName);
    }

    @Override
    public ResponseEntity<UserPlatformAddResponse> userPlatformAdd(UserPlatform userPlatform) {
      return getApiClient().userPlatformAdd(userPlatform);
    }

    @Override
    public ResponseEntity<UserPlatformGetResponse> userPlatformGet(
        UserPlatformQuery userPlatformQuery) {
      return getApiClient().userPlatformGet(userPlatformQuery);
    }
  }

  @SneakyThrows
  @Bean
  UserApi userApi() {
    return new LazyUserApi(webClientBuilder, nacosDiscoveryClient, serviceName);
  }

  private class LazyUserApi extends ApiClient<UserApi> implements UserApi {

    protected LazyUserApi(Builder webClientBuilder, NacosDiscoveryClient nacosDiscoveryClient,
        String serviceName) {
      super(webClientBuilder, nacosDiscoveryClient, serviceName);
    }

    @Override
    public ResponseEntity<UserBindResponse> userBind(Long userId, UserBindRequest userBindRequest) {
      return getApiClient().userBind(userId, userBindRequest);
    }

    @Override
    public ResponseEntity<UserForgetPasswordResponse> userForgetPassword(
        UserForgetPasswordRequest userForgetPasswordRequest) {
      return getApiClient().userForgetPassword(userForgetPasswordRequest);
    }

    @Override
    public ResponseEntity<UserGetResponse> userGet(UserQuery userQuery) {
      return getApiClient().userGet(userQuery);
    }

    @Override
    public ResponseEntity<UserGetByIdResponse> userGetById(Long userId, UserQuery userQuery) {
      return getApiClient().userGetById(userId, userQuery);
    }

    @Override
    public ResponseEntity<UserInfoGetResponse> userInfoGet(UserInfoGetRequest userInfoGetRequest) {
      return getApiClient().userInfoGet(userInfoGetRequest);
    }

    @Override
    public ResponseEntity<UserPageResponse> userPageGet(UserPageRequest userPageRequest) {
      return getApiClient().userPageGet(userPageRequest);
    }

    @Override
    public ResponseEntity<UserRegisterResponse> userRegister(
        UserRegisterRequest userRegisterRequest) {
      return getApiClient().userRegister(userRegisterRequest);
    }

    @Override
    public ResponseEntity<UserResetEmailResponse> userResetEmail(Long userId,
        UserResetEmailRequest userResetEmailRequest) {
      return getApiClient().userResetEmail(userId, userResetEmailRequest);
    }

    @Override
    public ResponseEntity<UserResetPasswordResponse> userResetPassword(Long userId,
        UserResetPasswordRequest userResetPasswordRequest) {
      return getApiClient().userResetPassword(userId, userResetPasswordRequest);
    }

    @Override
    public ResponseEntity<UserUpdateResponse> userUpdate(Long userId,
        UserUpdateRequest userUpdateRequest) {
      return getApiClient().userUpdate(userId, userUpdateRequest);
    }
  }


  @SneakyThrows
  @Bean
  UserCardOrderApi userCardOrderApi() {
    return new LazyUserCardOrderApi(webClientBuilder, nacosDiscoveryClient, serviceName);
  }

  private class LazyUserCardOrderApi extends ApiClient<UserCardOrderApi> implements UserCardOrderApi {

    protected LazyUserCardOrderApi(Builder webClientBuilder,
                                NacosDiscoveryClient nacosDiscoveryClient, String serviceName) {
      super(webClientBuilder, nacosDiscoveryClient, serviceName);
    }

    @Override
    public ResponseEntity<UserCardOrderAddResponse> userCardOrderAdd(UserCardOrder userCardOrder) {
      return getApiClient().userCardOrderAdd(userCardOrder);
    }
  }
}
