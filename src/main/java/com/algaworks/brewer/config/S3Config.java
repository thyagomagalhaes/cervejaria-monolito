package com.algaworks.brewer.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Profile("prod")
@Configuration
@PropertySource(value = { "file:${user.home}/.brewer-s3.properties" }, ignoreResourceNotFound = true)
public class S3Config {

	private final Environment env;

	S3Config(Environment env) {
		this.env = env;
	}

	@Bean
	S3Client s3Client() {
		String accessKey = env.getProperty("AWS_ACCESS_KEY_ID");
		String secretKey = env.getProperty("AWS_SECRET_ACCESS_KEY");

		var builder = S3Client.builder().region(Region.US_WEST_2);

		if (accessKey != null && secretKey != null) {
			builder.credentialsProvider(
					StaticCredentialsProvider.create(AwsBasicCredentials
							.create(accessKey, secretKey)));
		} else {
			builder.credentialsProvider(DefaultCredentialsProvider
					.builder()
					.build());		}

		return builder.build();
	}
}