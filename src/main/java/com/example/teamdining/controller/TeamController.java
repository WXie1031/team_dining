package com.example.teamdining.controller;

import com.example.teamdining.domain.team.entity.TeamApplicationEntity;
import com.example.teamdining.domain.team.model.InviteRequest;
import com.example.teamdining.domain.team.model.JoinInvitationRequest;
import com.example.teamdining.domain.team.model.Team;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.service.TeamService;
import com.example.teamdining.service.UserFeatureDataSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/team")
public class TeamController {

    private final TeamService teamService;
    private final UserFeatureDataSource userFeatureDataSource;

    public TeamController(TeamService teamService, UserFeatureDataSource userFeatureDataSource) {
        this.teamService = teamService;
        this.userFeatureDataSource = userFeatureDataSource;
    }

    @PostMapping
    public ResponseEntity<Team> createTeam(@RequestBody Map<String, String> payload) {
        String creatorId = payload.getOrDefault("creatorId", "anonymous");
        String name = payload.getOrDefault("name", "New Team");
        Team team = teamService.createTeam(name, creatorId);
        return ResponseEntity.ok(team);
    }

    /**
     * 邀请用户入队。
     * 入队时会自动触发用户特征爬虫（如果不存在或需要更新）。
     * 同时保存用户当前地理位置信息。
     */
    @PostMapping("/{teamId}/invite")
    public ResponseEntity<?> invite(@PathVariable String teamId, @RequestBody InviteRequest request) {
        if (request == null || request.getInviteeId() == null || request.getInviteeId().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        return teamService.inviteMember(teamId, request.getInviteeId(), 
                request.getCurrentLat(), request.getCurrentLng(), request.getTasteVector())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{teamId}/users")
    public ResponseEntity<?> listUsers(@PathVariable String teamId) {
        return teamService.findTeam(teamId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{teamId}/users/features")
    public ResponseEntity<List<UserFeature>> features(@PathVariable String teamId) {
        List<UserFeature> features = userFeatureDataSource.getFeaturesForTeam(teamId);
        return ResponseEntity.ok(features);
    }
    
    /**
     * 生成团队邀请链接。
     * 
     * @param teamId 团队ID
     * @param creatorId 创建者ID（从请求参数获取，或从认证信息获取）
     * @return 邀请链接URL
     */
    @PostMapping("/{teamId}/invite/link")
    public ResponseEntity<?> generateInvitationLink(
            @PathVariable String teamId,
            @RequestParam String creatorId) {
        return teamService.generateInvitationLink(teamId, creatorId)
                .map(url -> {
                    java.util.Map<String, String> result = new java.util.HashMap<>();
                    result.put("inviteUrl", url);
                    result.put("teamId", teamId);
                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.badRequest().build());
    }
    
    /**
     * 通过邀请链接加入团队。
     * 
     * @param token 邀请token（从URL参数获取）
     * @param request 加入请求（包含用户ID等信息）
     * @return 团队信息
     */
    @PostMapping("/invite/join")
    public ResponseEntity<?> joinByInvitation(
            @RequestParam String token,
            @RequestBody(required = false) JoinInvitationRequest request) {
        
        if (request == null || request.getUserId() == null || request.getUserId().trim().isEmpty()) {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "用户ID不能为空");
            return ResponseEntity.badRequest().body(error);
        }
        
        Optional<Team> teamOpt = teamService.joinTeamByInvitation(
                token,
                request.getUserId(),
                request.getCurrentLat(),
                request.getCurrentLng(),
                request.getTasteVector());
        
        if (teamOpt.isPresent()) {
            return ResponseEntity.ok(teamOpt.get());
        } else {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "邀请链接无效或已过期");
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * GET方式通过邀请链接加入团队（用于浏览器直接访问）。
     * 重定向到授权页面，让用户进行美团授权。
     * 
     * @param token 邀请token
     * @return 重定向到前端授权页面
     */
    @GetMapping("/invite/join")
    public ResponseEntity<?> joinByInvitationGet(@RequestParam String token) {
        // 创建授权会话并重定向到前端授权页面
        // 这里返回JSON，前端根据sessionToken跳转到授权页面
        java.util.Map<String, Object> response = new java.util.HashMap<>();
        response.put("redirect", true);
        response.put("message", "请进行美团授权");
        response.put("inviteToken", token);
        // 前端应该调用 /api/auth/session 创建会话并获取授权页面URL
        return ResponseEntity.ok(response);
    }
    
    /**
     * 离开团队（用户自己离开）。
     * 
     * @param teamId 团队ID
     * @param userId 用户ID（从请求参数获取）
     * @return 操作结果
     */
    @DeleteMapping("/{teamId}/member/{userId}")
    public ResponseEntity<?> leaveTeam(
            @PathVariable String teamId,
            @PathVariable String userId) {
        boolean success = teamService.removeMember(teamId, userId);
        if (success) {
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("success", true);
            result.put("message", "已成功离开团队");
            return ResponseEntity.ok(result);
        } else {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "离开团队失败：用户不是团队成员、是创建者或团队不存在");
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 创建者踢掉团队成员。
     * 
     * @param teamId 团队ID
     * @param creatorId 创建者ID（从请求参数获取）
     * @param targetUserId 被踢的用户ID
     * @return 操作结果
     */
    @DeleteMapping("/{teamId}/member/{targetUserId}/kick")
    public ResponseEntity<?> kickMember(
            @PathVariable String teamId,
            @PathVariable String targetUserId,
            @RequestParam String creatorId) {
        boolean success = teamService.kickMember(teamId, creatorId, targetUserId);
        if (success) {
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("success", true);
            result.put("message", "已成功移除成员");
            return ResponseEntity.ok(result);
        } else {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "踢人失败：只有创建者可以踢人，且不能踢自己");
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 获取所有活跃的团队列表。
     */
    @GetMapping("/list")
    public ResponseEntity<List<Team>> listActiveTeams() {
        return ResponseEntity.ok(teamService.listActiveTeams());
    }
    
    /**
     * 申请加入团队。
     * 
     * @param teamId 团队ID
     * @param request 申请请求（包含userId和message）
     * @return 申请结果
     */
    @PostMapping("/{teamId}/apply")
    public ResponseEntity<?> applyToJoin(
            @PathVariable String teamId,
            @RequestBody Map<String, String> request) {
        String userId = request.get("userId");
        String message = request.get("message");
        
        if (userId == null || userId.trim().isEmpty()) {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "用户ID不能为空");
            return ResponseEntity.badRequest().body(error);
        }
        
        return teamService.applyToJoinTeam(teamId, userId, message)
                .map(app -> {
                    java.util.Map<String, Object> result = new java.util.HashMap<>();
                    result.put("success", true);
                    result.put("message", "申请已提交，等待创建者审批");
                    result.put("applicationId", app.getId());
                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.badRequest().body(java.util.Map.of("error", "申请失败：团队不存在、已解散、已是成员或已有待审批申请")));
    }
    
    /**
     * 获取团队的待审批申请列表（创建者查看）。
     * 
     * @param teamId 团队ID
     * @param creatorId 创建者ID
     * @return 申请列表
     */
    @GetMapping("/{teamId}/applications")
    public ResponseEntity<?> getPendingApplications(
            @PathVariable String teamId,
            @RequestParam String creatorId) {
        List<TeamApplicationEntity> applications = teamService.getPendingApplications(teamId, creatorId);
        return ResponseEntity.ok(applications);
    }
    
    /**
     * 审批申请（创建者操作）。
     * 
     * @param applicationId 申请ID
     * @param request 审批请求（包含creatorId和approved）
     * @return 审批结果
     */
    @PostMapping("/application/{applicationId}/review")
    public ResponseEntity<?> reviewApplication(
            @PathVariable Long applicationId,
            @RequestBody Map<String, Object> request) {
        String creatorId = (String) request.get("creatorId");
        Boolean approved = (Boolean) request.get("approved");
        
        if (creatorId == null || approved == null) {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "创建者ID和审批结果不能为空");
            return ResponseEntity.badRequest().body(error);
        }
        
        boolean success = teamService.reviewApplication(applicationId, creatorId, approved);
        if (success) {
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("success", true);
            result.put("message", approved ? "申请已通过" : "申请已拒绝");
            return ResponseEntity.ok(result);
        } else {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "审批失败：申请不存在、已处理或您不是创建者");
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 解散团队（创建者操作）。
     * 
     * @param teamId 团队ID
     * @param creatorId 创建者ID
     * @return 操作结果
     */
    @PostMapping("/{teamId}/dissolve")
    public ResponseEntity<?> dissolveTeam(
            @PathVariable String teamId,
            @RequestParam String creatorId) {
        boolean success = teamService.dissolveTeam(teamId, creatorId);
        if (success) {
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("success", true);
            result.put("message", "团队已解散");
            return ResponseEntity.ok(result);
        } else {
            java.util.Map<String, String> error = new java.util.HashMap<>();
            error.put("error", "解散失败：团队不存在、已解散或您不是创建者");
            return ResponseEntity.badRequest().body(error);
        }
    }
}

