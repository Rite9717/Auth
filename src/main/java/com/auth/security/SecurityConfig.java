package com.auth.security;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.auth.repository.UserRepository;
import com.auth.util.JwtUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig 
{
	@Autowired
	private UserRepository userrepo;

	@Autowired
	private JwtUtil jwt;
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception
    {
		return config.getAuthenticationManager();
    	
    }
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf-> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
            		.requestMatchers("/api/auth/**").permitAll()
            		.anyRequest().authenticated()
            )
            .oauth2Login(oauth2 -> oauth2
            		.userInfoEndpoint(userInfo -> userInfo.userService(oAuth2UserService()))
            		.successHandler(oAuth2AuthenticationSuccessHandler())
            );
        return http.build();
    }

    @Bean
    public OAuth2UserService<OAuth2UserRequest, OAuth2User> oAuth2UserService() {
		return request -> {
			DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
			return delegate.loadUser(request);
		};
	}

	@Bean
    public AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler() {
		
		return new AuthenticationSuccessHandler()
				{

					@Override
					public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
							Authentication authentication) throws IOException, ServletException {
						OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
						String email = oAuth2User.getAttribute("email");
						String name = oAuth2User.getAttribute("name");
						Optional<com.auth.entity.User> optional=userrepo.findByEmail(email);
						com.auth.entity.User user=new com.auth.entity.User();
						if(optional.isPresent())
						{
							user=optional.get();
						}
						else
						{
							user.setEmail(email);
							user.setName(name);
							user.setPassword("");
							userrepo.save(user);
						}
						user.setToken(null);
						String token=jwt.generateToken(email, user.getId(), name);
						user.setToken(token);
						userrepo.save(user);
						
						response.setContentType("application/json");
						response.getWriter().write("{\"token\":\"" + token + "\",\"email\":\"" + email + "\",\"name\":\"" + name + "\"}");
						 
					}
			
				};
	}

	@Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:3000"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}
