package com.adap.interceptor;

import com.adap.common.JwtUtil;
import com.adap.common.LoginUser;
import com.adap.common.UserContext;
import com.adap.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.adap.common.Result;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * 登录拦截器：解析 Authorization 令牌并写入 UserContext
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AppProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthInterceptor(AppProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : header;
        Map<String, Object> payload = JwtUtil.parse(token, properties.getJwtSecret());
        if (payload == null) {
            writeUnauthorized(response);
            return false;
        }
        LoginUser user = new LoginUser(
                ((Number) payload.get("uid")).longValue(),
                String.valueOf(payload.get("username")),
                null,
                String.valueOf(payload.get("role"))
        );
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(401, "登录已失效，请重新登录")));
    }
}
