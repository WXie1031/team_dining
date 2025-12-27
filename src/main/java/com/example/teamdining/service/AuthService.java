package com.example.teamdining.service;

import com.example.teamdining.domain.team.entity.TeamEntity;
import com.example.teamdining.domain.team.entity.TeamInvitationEntity;
import com.example.teamdining.domain.team.entity.TeamMemberEntity;
import com.example.teamdining.domain.team.model.Team;
import com.example.teamdining.domain.team.repository.TeamInvitationRepository;
import com.example.teamdining.domain.team.repository.TeamMemberRepository;
import com.example.teamdining.domain.team.repository.TeamRepository;
import com.example.teamdining.domain.user.entity.AuthSessionEntity;
import com.example.teamdining.domain.user.entity.UserEntity;
import com.example.teamdining.domain.user.repository.AuthSessionRepository;
import com.example.teamdining.domain.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 授权服务。
 * 管理用户授权流程，包括美团授权、用户创建、订单爬取确认等。
 */
@Service
public class AuthService {
    
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    
    private final AuthSessionRepository authSessionRepository;
    private final TeamInvitationRepository invitationRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final MeituanAuthService meituanAuthService;
    private final UserRepository userRepository;
    private final UserFeatureService userFeatureService;
    
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;
    
    @Value("${app.auth.session-expire-hours:1}")
    private int sessionExpireHours;
    
    public AuthService(
            AuthSessionRepository authSessionRepository,
            TeamInvitationRepository invitationRepository,
            TeamRepository teamRepository,
            TeamMemberRepository teamMemberRepository,
            MeituanAuthService meituanAuthService,
            UserRepository userRepository,
            UserFeatureService userFeatureService) {
        this.authSessionRepository = authSessionRepository;
        this.invitationRepository = invitationRepository;
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.meituanAuthService = meituanAuthService;
        this.userRepository = userRepository;
        this.userFeatureService = userFeatureService;
    }
    
    /**
     * 创建授权会话。
     * 当用户访问邀请链接时，创建一个授权会话。
     * 
     * @param inviteToken 邀请token
     * @return 授权会话信息（包含sessionToken和前端授权页面URL）
     */
    @Transactional
    public Optional<Map<String, Object>> createAuthSession(String inviteToken) {
        // 验证邀请token
        Optional<TeamInvitationEntity> invitationOpt = invitationRepository
                .findValidInvitation(inviteToken, LocalDateTime.now());
        
        if (!invitationOpt.isPresent()) {
            logger.warn("邀请链接无效或已过期，token: {}", inviteToken);
            return Optional.empty();
        }
        
        TeamInvitationEntity invitation = invitationOpt.get();
        
        // 检查是否已有会话
        Optional<AuthSessionEntity> existingSession = authSessionRepository.findByInviteToken(inviteToken);
        if (existingSession.isPresent() && existingSession.get().isValid()) {
            AuthSessionEntity session = existingSession.get();
            Map<String, Object> result = new HashMap<>();
            result.put("sessionToken", session.getSessionToken());
            result.put("authUrl", String.format("%s/auth?sessionToken=%s", baseUrl, session.getSessionToken()));
            result.put("teamId", session.getTeamId());
            return Optional.of(result);
        }
        
        // 创建新会话
        AuthSessionEntity session = new AuthSessionEntity();
        session.setSessionToken(UUID.randomUUID().toString().replace("-", ""));
        session.setInviteToken(inviteToken);
        session.setTeamId(invitation.getTeamId());
        session.setStatus("PENDING");
        session.setExpiresAt(LocalDateTime.now().plusHours(sessionExpireHours));
        
        authSessionRepository.save(session);
        
        Map<String, Object> result = new HashMap<>();
        result.put("sessionToken", session.getSessionToken());
        result.put("authUrl", String.format("%s/auth?sessionToken=%s", baseUrl, session.getSessionToken()));
        result.put("teamId", invitation.getTeamId());
        
        logger.info("创建授权会话，sessionToken: {}, inviteToken: {}, teamId: {}", 
                session.getSessionToken(), inviteToken, invitation.getTeamId());
        
        return Optional.of(result);
    }
    
    /**
     * 提交美团授权。
     * 用户提供美团Cookie后，提取用户信息并创建/查找用户。
     * 
     * @param sessionToken 会话token
     * @param meituanCookie 美团Cookie
     * @return 用户信息和授权状态
     */
    @Transactional
    public Optional<Map<String, Object>> submitMeituanAuth(String sessionToken, String meituanCookie) {
        Optional<AuthSessionEntity> sessionOpt = authSessionRepository
                .findValidSession(sessionToken, LocalDateTime.now());
        
        if (!sessionOpt.isPresent()) {
            logger.warn("授权会话无效或已过期，sessionToken: {}", sessionToken);
            return Optional.empty();
        }
        
        AuthSessionEntity session = sessionOpt.get();
        
        // 提取用户信息
        MeituanAuthService.MeituanUserInfo userInfo = meituanAuthService.extractUserInfoFromCookie(meituanCookie);
        if (userInfo == null) {
            logger.warn("无法从Cookie提取用户信息");
            return Optional.empty();
        }
        
        // 创建或查找用户
        UserEntity user = meituanAuthService.createOrFindUser(userInfo);
        if (user == null) {
            logger.warn("创建用户失败");
            return Optional.empty();
        }
        
        // 更新会话
        session.setUserId(user.getUserId());
        session.setMeituanCookie(meituanCookie);
        session.setStatus("AUTHORIZED");
        authSessionRepository.save(session);
        
        Map<String, Object> result = new HashMap<>();
        result.put("userId", user.getUserId());
        result.put("username", user.getUsername());
        result.put("avatarUrl", user.getAvatarUrl());
        result.put("meituanAuthorized", true);
        result.put("isNewUser", user.getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(1)));
        
        logger.info("美团授权成功，userId: {}, username: {}", user.getUserId(), user.getUsername());
        
        return Optional.of(result);
    }
    
    /**
     * 确认订单爬取。
     * 用户确认是否同意获取历史订单信息。
     * 
     * @param sessionToken 会话token
     * @param consent 是否同意
     * @return 确认结果
     */
    @Transactional
    public Optional<Map<String, Object>> confirmOrderCrawl(String sessionToken, Boolean consent) {
        Optional<AuthSessionEntity> sessionOpt = authSessionRepository
                .findValidSession(sessionToken, LocalDateTime.now());
        
        if (!sessionOpt.isPresent()) {
            logger.warn("授权会话无效或已过期，sessionToken: {}", sessionToken);
            return Optional.empty();
        }
        
        AuthSessionEntity session = sessionOpt.get();
        
        if (!"AUTHORIZED".equals(session.getStatus())) {
            logger.warn("会话状态不正确，需要先完成授权，sessionToken: {}, status: {}", 
                    sessionToken, session.getStatus());
            return Optional.empty();
        }
        
        // 更新用户和会话
        Optional<UserEntity> userOpt = userRepository.findById(session.getUserId());
        if (userOpt.isPresent()) {
            UserEntity user = userOpt.get();
            user.setOrderCrawlConsent(consent);
            userRepository.save(user);
        }
        
        session.setOrderCrawlConsent(consent);
        session.setStatus("CONFIRMED");
        authSessionRepository.save(session);
        
        // 如果同意，触发用户特征爬取
        if (Boolean.TRUE.equals(consent) && session.getUserId() != null) {
            try {
                // 使用会话中的Cookie进行爬取
                userFeatureService.ensureUserFeature(session.getUserId(), true);
                logger.info("已触发用户特征爬取，userId: {}", session.getUserId());
            } catch (Exception e) {
                logger.error("用户特征爬取失败", e);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("orderCrawlConsent", consent);
        
        return Optional.of(result);
    }
    
    /**
     * 完成授权流程并加入团队。
     * 
     * @param sessionToken 会话token
     * @return 团队信息
     */
    @Transactional
    public Optional<Map<String, Object>> completeAuthAndJoinTeam(String sessionToken) {
        Optional<AuthSessionEntity> sessionOpt = authSessionRepository
                .findValidSession(sessionToken, LocalDateTime.now());
        
        if (!sessionOpt.isPresent()) {
            logger.warn("授权会话无效或已过期，sessionToken: {}", sessionToken);
            return Optional.empty();
        }
        
        AuthSessionEntity session = sessionOpt.get();
        
        if (!"CONFIRMED".equals(session.getStatus()) && !"AUTHORIZED".equals(session.getStatus())) {
            logger.warn("会话状态不正确，需要先完成授权和确认，sessionToken: {}, status: {}", 
                    sessionToken, session.getStatus());
            return Optional.empty();
        }
        
        String userId = session.getUserId();
        String teamId = session.getTeamId();
        
        if (userId == null || teamId == null) {
            logger.warn("会话信息不完整，无法加入团队，userId: {}, teamId: {}", userId, teamId);
            return Optional.empty();
        }
        
        // 检查团队是否存在
        if (!teamRepository.existsById(teamId)) {
            logger.warn("团队不存在，teamId: {}", teamId);
            return Optional.empty();
        }
        
        // 检查是否已是成员
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            // 添加成员
            TeamMemberEntity member = new TeamMemberEntity();
            member.setTeamId(teamId);
            member.setUserId(userId);
            teamMemberRepository.save(member);
            logger.info("用户加入团队，teamId: {}, userId: {}", teamId, userId);
        } else {
            logger.info("用户已是团队成员，teamId: {}, userId: {}", teamId, userId);
        }
        
        // 触发用户特征爬虫（如果同意获取订单）
        if (Boolean.TRUE.equals(session.getOrderCrawlConsent())) {
            try {
                // 使用会话中的Cookie进行爬取
                userFeatureService.ensureUserFeature(userId, true);
                logger.info("已触发用户特征爬取，userId: {}", userId);
            } catch (Exception e) {
                logger.error("用户特征爬取失败", e);
            }
        }
        
        // 标记会话为已完成
        session.setStatus("COMPLETED");
        authSessionRepository.save(session);
        
        // 标记邀请为已使用
        if (session.getInviteToken() != null) {
            Optional<TeamInvitationEntity> invitationOpt = invitationRepository
                    .findByToken(session.getInviteToken());
            if (invitationOpt.isPresent()) {
                TeamInvitationEntity invitation = invitationOpt.get();
                invitation.setUsed(true);
                invitation.setUsedAt(LocalDateTime.now());
                invitation.setUsedBy(userId);
                invitationRepository.save(invitation);
            }
        }
        
        // 获取团队信息
        Optional<TeamEntity> teamEntityOpt = teamRepository.findById(teamId);
        Optional<Team> teamOpt = teamEntityOpt.map(teamEntity -> {
            Team team = new Team(teamEntity.getName(), teamEntity.getCreatorId());
            team.setId(teamEntity.getId());
            // 设置成员列表
            team.getMemberIds().clear();
            team.getMemberIds().addAll(
                teamMemberRepository.findByTeamId(teamId).stream()
                    .map(TeamMemberEntity::getUserId)
                    .collect(java.util.stream.Collectors.toList())
            );
            return team;
        });
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("userId", userId);
        result.put("teamId", teamId);
        result.put("team", teamOpt.orElse(null));
        result.put("message", "成功加入团队");
        
        logger.info("授权流程完成，用户加入团队，userId: {}, teamId: {}", userId, teamId);
        
        return Optional.of(result);
    }
    
    /**
     * 获取授权会话信息。
     */
    public Optional<AuthSessionEntity> getAuthSession(String sessionToken) {
        return authSessionRepository.findValidSession(sessionToken, LocalDateTime.now());
    }
}

