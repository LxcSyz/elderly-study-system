package com.elderly.security;

import com.elderly.entity.SysRole;
import com.elderly.entity.SysUser;
import com.elderly.mapper.SysRoleMapper;
import com.elderly.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * JWT 认证过滤器：解析 Authorization: Bearer xxx，
 * 并校验用户当前启用状态与最新角色（禁用/删号/降权即时生效），
 * 将 userId 放入 principal、ROLE_{roleKey} 放入 authorities。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwtUtil.parseToken(header.substring(7));
                Long userId = Long.valueOf(claims.getSubject());
                SysUser user = sysUserMapper.selectById(userId);
                if (user == null || (user.getStatus() != null && user.getStatus() == 0)) {
                    log.debug("JWT 对应用户不存在或已禁用: userId={}", userId);
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }
                String username = user.getUsername() != null ? user.getUsername() : claims.get("username", String.class);
                SysRole role = user.getRoleId() == null ? null : sysRoleMapper.selectById(user.getRoleId());
                String roleKey = role != null && role.getRoleKey() != null
                        ? role.getRoleKey()
                        : claims.get("role", String.class);

                List<GrantedAuthority> authorities = new ArrayList<>();
                if (roleKey != null && !roleKey.isEmpty()) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + roleKey.toUpperCase()));
                }
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, authorities);
                authentication.setDetails(username);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception e) {
                // token 无效/过期：清空上下文，交由后续 401 处理器返回
                log.debug("JWT 解析失败: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
