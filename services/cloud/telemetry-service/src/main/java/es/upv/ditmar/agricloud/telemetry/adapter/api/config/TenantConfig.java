package es.upv.ditmar.agricloud.telemetry.adapter.api.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class TenantConfig implements WebMvcConfigurer {

    @Value("${tenant.header:X-Tenant-ID}")
    private String tenantHeader;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new TenantInterceptor(tenantHeader));
    }

    private static class TenantInterceptor implements HandlerInterceptor {

        private final String tenantHeader;

        TenantInterceptor(String tenantHeader) {
            this.tenantHeader = tenantHeader;
        }

        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            String tenantId = request.getHeader(tenantHeader);
            if (tenantId == null || tenantId.isBlank()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return false;
            }
            TenantContext.setTenantId(tenantId);
            return true;
        }

        @Override
        public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                    Object handler, Exception ex) {
            TenantContext.clear();
        }
    }
}
