package com.example.judge.config;

/**
 * Feign 配置已迁移至 oj-api 模块的 InternalFeignConfig，
 * 通过 @FeignClient(configuration = InternalFeignConfig.class) 显式引用。
 * <p>
 * 参见 {@link com.example.api.client.SystemClient} 和 {@link com.example.api.config.InternalFeignConfig}
 */
// 此类保留为空配置占位，后续如需 oj-judge 特有的 Feign 配置可在此扩展
public class FeignConfig {
}
