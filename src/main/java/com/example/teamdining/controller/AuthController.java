package com.example.teamdining.controller;

import com.example.teamdining.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

/**
 * 授权控制器。
 * 处理用户授权相关请求。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    
    private final AuthService authService;
    
    public AuthController(AuthService authService) {
        this.authService = authService;
    }
    
    /**
     * 创建授权会话。
     * 当用户访问邀请链接时调用。
     * 
     * @param inviteToken 邀请token
     * @return 授权会话信息
     */
    @PostMapping("/session")
    public ResponseEntity<?> createSession(@RequestParam String inviteToken) {
        return authService.createAuthSession(inviteToken)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.badRequest().body(Map.of("error", "邀请链接无效或已过期")));
    }
    
    /**
     * 提交美团授权。
     * 用户提供美团Cookie后调用。
     * 
     * @param sessionToken 会话token
     * @param request 授权请求（包含meituanCookie）
     * @return 用户信息
     */
    @PostMapping("/meituan")
    public ResponseEntity<?> submitMeituanAuth(
            @RequestParam String sessionToken,
            @RequestBody Map<String, String> request) {
        
        String meituanCookie = request.get("meituanCookie");
        if (meituanCookie == null || meituanCookie.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "美团Cookie不能为空"));
        }
        
        return authService.submitMeituanAuth(sessionToken, meituanCookie)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.badRequest().body(Map.of("error", "授权失败")));
    }
    
    /**
     * 确认订单爬取。
     * 用户确认是否同意获取历史订单信息。
     * 
     * @param sessionToken 会话token
     * @param request 确认请求（包含consent）
     * @return 确认结果
     */
    @PostMapping("/order-consent")
    public ResponseEntity<?> confirmOrderCrawl(
            @RequestParam String sessionToken,
            @RequestBody Map<String, Boolean> request) {
        
        Boolean consent = request.get("consent");
        if (consent == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "consent参数不能为空"));
        }
        
        return authService.confirmOrderCrawl(sessionToken, consent)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.badRequest().body(Map.of("error", "确认失败")));
    }
    
    /**
     * 完成授权流程并加入团队。
     * 
     * @param sessionToken 会话token
     * @return 团队信息
     */
    @PostMapping("/complete")
    public ResponseEntity<?> completeAuth(@RequestParam String sessionToken) {
        return authService.completeAuthAndJoinTeam(sessionToken)
                .map(result -> {
                    // 这里需要调用TeamService将用户加入团队
                    // 暂时返回结果，后续需要集成
                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.badRequest().body(Map.of("error", "完成授权失败")));
    }
    
    /**
     * 获取授权会话信息。
     */
    @GetMapping("/session")
    public ResponseEntity<?> getSession(@RequestParam String sessionToken) {
        return authService.getAuthSession(sessionToken)
                .map(session -> {
                    Map<String, Object> result = Map.of(
                            "sessionToken", session.getSessionToken(),
                            "status", session.getStatus(),
                            "teamId", session.getTeamId() != null ? session.getTeamId() : "",
                            "userId", session.getUserId() != null ? session.getUserId() : ""
                    );
                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.badRequest().body(Map.of("error", "会话不存在或已过期")));
    }
}

