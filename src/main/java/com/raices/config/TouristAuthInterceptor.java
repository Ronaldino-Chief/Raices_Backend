package com.raices.config;

import com.raices.entity.Tourist;
import com.raices.exception.ApiException;
import com.raices.repository.TouristRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Validates Bearer session tokens for endpoints annotated with {@link RequireTouristAuth}.
 */
@Component
public class TouristAuthInterceptor implements HandlerInterceptor {

    public static final String TOURIST_ID_ATTRIBUTE = "raices.authenticatedTouristId";
    private static final String BEARER_PREFIX = "Bearer ";

    private final TouristRepository touristRepository;

    public TouristAuthInterceptor(TouristRepository touristRepository) {
        this.touristRepository = touristRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        boolean requiresAuth = handlerMethod.hasMethodAnnotation(RequireTouristAuth.class)
                || handlerMethod.getBeanType().isAnnotationPresent(RequireTouristAuth.class);
        if (!requiresAuth) {
            return true;
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Token de sesión ausente o inválido");
        }
        String rawToken = header.substring(BEARER_PREFIX.length()).trim();
        if (rawToken.isEmpty()) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Token de sesión ausente o inválido");
        }

        String tokenHash = TokenHasher.sha256Hex(rawToken);
        Tourist tourist = touristRepository.findBySessionTokenHash(tokenHash)
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "Token de sesión ausente o inválido"));

        request.setAttribute(TOURIST_ID_ATTRIBUTE, tourist.getId());
        return true;
    }
}
