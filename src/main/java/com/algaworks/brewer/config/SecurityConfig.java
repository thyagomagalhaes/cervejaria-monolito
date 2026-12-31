package com.algaworks.brewer.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import com.algaworks.brewer.security.AppUserDetailsService;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@ComponentScan(basePackageClasses = AppUserDetailsService.class)
public class SecurityConfig {

	@Bean
	WebSecurityCustomizer webSecurityCustomizer() {
		return web -> web.ignoring()
				.requestMatchers("/layout/**", "/images/**");
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, UserDetailsService userDetailsService)
			throws Exception {
		http
				.userDetailsService(userDetailsService)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/cidades/nova").hasRole("CADASTRAR_CIDADE")
						.requestMatchers("/usuarios/**").hasRole("CADASTRAR_USUARIO")
						.anyRequest().authenticated())
				.formLogin(form -> form
						.loginPage("/login")
						.permitAll())
				.logout(logout -> logout
				        .logoutRequestMatcher(
				                PathPatternRequestMatcher
				                .withDefaults()
				                .matcher("/logout")))
				.sessionManagement(session -> session
						.invalidSessionUrl("/login"));

		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

}