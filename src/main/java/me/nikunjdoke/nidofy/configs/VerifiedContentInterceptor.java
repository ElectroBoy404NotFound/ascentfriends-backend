package me.nikunjdoke.nidofy.configs;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import me.nikunjdoke.nidofy.exceptions.UnprivilagedExpection;
import me.nikunjdoke.nidofy.models.User;

/** Study content is only available once an admin has verified the account. */
@Configuration
public class VerifiedContentInterceptor implements WebMvcConfigurer {

	private static final String[] CONTENT_PATHS = { "/subjects/**", "/chapters/**", "/materials/**", "/testpapers/**", "/drawings/**", "/files/**", "/uploads/**", "/messages/**" };

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new HandlerInterceptor() {
			@Override
			public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
				var auth = SecurityContextHolder.getContext().getAuthentication();
				if (auth != null && auth.getPrincipal() instanceof User u && !u.isVerified() && !u.isAdmin())
					throw new UnprivilagedExpection("Your account is not verified yet. Ask an admin to verify it.");
				return true;
			}
		}).addPathPatterns(CONTENT_PATHS);
	}
}
