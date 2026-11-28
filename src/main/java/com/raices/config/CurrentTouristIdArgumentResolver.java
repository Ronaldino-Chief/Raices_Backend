package com.raices.config;

import com.raices.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Resolves controller parameters annotated with {@link CurrentTouristId}.
 */
@Component
public class CurrentTouristIdArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentTouristId.class)
                && Long.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Token de sesión ausente o inválido");
        }
        Object touristId = request.getAttribute(TouristAuthInterceptor.TOURIST_ID_ATTRIBUTE);
        if (!(touristId instanceof Long id)) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Token de sesión ausente o inválido");
        }
        return id;
    }
}
