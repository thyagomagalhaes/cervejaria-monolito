package com.algaworks.brewer.config;

import java.util.concurrent.TimeUnit;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.github.benmanes.caffeine.cache.Caffeine;

@Configuration
@EnableCaching
public class WebConfig implements WebMvcConfigurer {

	@Bean
	CacheManager cacheManager() {
		CaffeineCacheManager cacheManager = new CaffeineCacheManager("cidades");
		cacheManager.setCaffeine(Caffeine.newBuilder()
				.maximumSize(500)
				.expireAfterAccess(20, TimeUnit.MINUTES));
		return cacheManager;
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/fotos/**")
				.addResourceLocations("file:" + System.getProperty("user.home") + "/.brewerfotos/");
	}

}