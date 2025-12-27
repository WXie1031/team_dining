package com.example.teamdining.service;

import com.example.teamdining.domain.team.entity.TeamApplicationEntity;
import com.example.teamdining.domain.team.entity.TeamEntity;
import com.example.teamdining.domain.team.entity.TeamInvitationEntity;
import com.example.teamdining.domain.team.entity.TeamMemberEntity;
import com.example.teamdining.domain.team.model.Team;
import com.example.teamdining.domain.team.repository.TeamApplicationRepository;
import com.example.teamdining.domain.team.repository.TeamInvitationRepository;
import com.example.teamdining.domain.team.repository.TeamMemberRepository;
import com.example.teamdining.domain.team.repository.TeamRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 团队服务。
 * 负责团队管理和成员管理。
 */
@Service
public class TeamService {
    
    private static final Logger logger = LoggerFactory.getLogger(TeamService.class);
    
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TeamInvitationRepository invitationRepository;
    private final TeamApplicationRepository applicationRepository;
    private final UserFeatureService userFeatureService;
    
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;
    
    @Value("${app.invitation.expire-hours:168}") // 默认7天
    private int invitationExpireHours;
    
    public TeamService(
            TeamRepository teamRepository,
            TeamMemberRepository teamMemberRepository,
            TeamInvitationRepository invitationRepository,
            TeamApplicationRepository applicationRepository,
            UserFeatureService userFeatureService
    ) {
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.invitationRepository = invitationRepository;
        this.applicationRepository = applicationRepository;
        this.userFeatureService = userFeatureService;
    }
    
    /**
     * 创建团队。
     */
    @Transactional
    public Team createTeam(String name, String creatorId) {
        TeamEntity entity = new TeamEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setName(name);
        entity.setCreatorId(creatorId);
        
        teamRepository.save(entity);
        
        // 添加创建者为成员
        addMember(entity.getId(), creatorId);
        
        // 触发创建者的用户特征爬虫
        userFeatureService.ensureUserFeature(creatorId, false);
        
        return entityToModel(entity);
    }
    
    /**
     * 邀请用户入队。
     * 
     * @param teamId 团队ID
     * @param inviteeId 被邀请用户ID
     * @param currentLat 用户当前纬度（入队时获取）
     * @param currentLng 用户当前经度（入队时获取）
     * @param tasteVector 用户口味向量（可选）
     */
    @Transactional
    public Optional<Team> inviteMember(String teamId, String inviteeId, 
            Double currentLat, Double currentLng, com.example.teamdining.domain.user.model.TasteVector tasteVector) {
        Optional<TeamEntity> teamOpt = teamRepository.findById(teamId);
        if (!teamOpt.isPresent()) {
            return Optional.empty();
        }
        
        TeamEntity team = teamOpt.get();
        
        // 检查是否已是成员
        if (teamMemberRepository.existsByTeamIdAndUserId(teamId, inviteeId)) {
            logger.info("用户已是团队成员，teamId: {}, userId: {}", teamId, inviteeId);
            return Optional.of(entityToModel(team));
        }
        
        // 添加成员
        addMember(teamId, inviteeId);
        
        // 更新用户当前地理位置和口味向量（如果提供）
        userFeatureService.updateUserLocationAndTaste(inviteeId, currentLat, currentLng, tasteVector);
        
        // 触发用户特征爬虫（异步，如果不存在或需要更新）
        userFeatureService.ensureUserFeature(inviteeId, false);
        
        logger.info("成功邀请用户入队，teamId: {}, userId: {}", teamId, inviteeId);
        
        return Optional.of(entityToModel(team));
    }
    
    /**
     * 移除团队成员（用户自己离开团队）。
     * 
     * @param teamId 团队ID
     * @param userId 用户ID
     * @return 是否成功移除
     */
    @Transactional
    public boolean removeMember(String teamId, String userId) {
        Optional<TeamEntity> teamOpt = teamRepository.findById(teamId);
        if (!teamOpt.isPresent()) {
            logger.warn("团队不存在，teamId: {}", teamId);
            return false;
        }
        
        TeamEntity team = teamOpt.get();
        
        // 检查是否是创建者（创建者不能自己离开）
        if (team.getCreatorId().equals(userId)) {
            logger.warn("创建者不能离开团队，teamId: {}, userId: {}", teamId, userId);
            return false;
        }
        
        // 检查是否是成员
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            logger.warn("用户不是团队成员，teamId: {}, userId: {}", teamId, userId);
            return false;
        }
        
        // 移除成员
        teamMemberRepository.deleteByTeamIdAndUserId(teamId, userId);
        logger.info("用户离开团队，teamId: {}, userId: {}", teamId, userId);
        
        return true;
    }
    
    /**
     * 创建者踢掉团队成员。
     * 
     * @param teamId 团队ID
     * @param creatorId 创建者ID（操作者）
     * @param targetUserId 被踢的用户ID
     * @return 是否成功移除
     */
    @Transactional
    public boolean kickMember(String teamId, String creatorId, String targetUserId) {
        Optional<TeamEntity> teamOpt = teamRepository.findById(teamId);
        if (!teamOpt.isPresent()) {
            logger.warn("团队不存在，teamId: {}", teamId);
            return false;
        }
        
        TeamEntity team = teamOpt.get();
        
        // 检查操作者是否是创建者
        if (!team.getCreatorId().equals(creatorId)) {
            logger.warn("只有创建者可以踢人，teamId: {}, creatorId: {}", teamId, creatorId);
            return false;
        }
        
        // 不能踢自己
        if (creatorId.equals(targetUserId)) {
            logger.warn("创建者不能踢自己，teamId: {}, userId: {}", teamId, targetUserId);
            return false;
        }
        
        // 检查目标用户是否是成员
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, targetUserId)) {
            logger.warn("目标用户不是团队成员，teamId: {}, userId: {}", teamId, targetUserId);
            return false;
        }
        
        // 移除成员
        teamMemberRepository.deleteByTeamIdAndUserId(teamId, targetUserId);
        logger.info("创建者踢掉成员，teamId: {}, creatorId: {}, targetUserId: {}", teamId, creatorId, targetUserId);
        
        return true;
    }
    
    /**
     * 获取所有活跃的团队。
     */
    public List<Team> listActiveTeams() {
        return teamRepository.findAll().stream()
                .filter(team -> team.getStatus() == TeamEntity.TeamStatus.ACTIVE)
                .map(this::entityToModel)
                .collect(Collectors.toList());
    }
    
    /**
     * 申请加入团队。
     * 
     * @param teamId 团队ID
     * @param userId 申请者ID
     * @param message 申请理由（可选）
     * @return 申请记录
     */
    @Transactional
    public Optional<TeamApplicationEntity> applyToJoinTeam(String teamId, String userId, String message) {
        Optional<TeamEntity> teamOpt = teamRepository.findById(teamId);
        if (!teamOpt.isPresent()) {
            logger.warn("团队不存在，teamId: {}", teamId);
            return Optional.empty();
        }
        
        TeamEntity team = teamOpt.get();
        
        // 检查团队是否活跃
        if (team.getStatus() != TeamEntity.TeamStatus.ACTIVE) {
            logger.warn("团队已解散，无法申请加入，teamId: {}", teamId);
            return Optional.empty();
        }
        
        // 检查是否已是成员
        if (teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            logger.warn("用户已是团队成员，teamId: {}, userId: {}", teamId, userId);
            return Optional.empty();
        }
        
        // 检查是否已有待审批的申请
        Optional<TeamApplicationEntity> existingApp = applicationRepository.findByUserIdAndTeamId(userId, teamId);
        if (existingApp.isPresent() && existingApp.get().getStatus() == TeamApplicationEntity.ApplicationStatus.PENDING) {
            logger.warn("用户已有待审批的申请，teamId: {}, userId: {}", teamId, userId);
            return Optional.empty();
        }
        
        // 创建申请
        TeamApplicationEntity application = new TeamApplicationEntity();
        application.setTeamId(teamId);
        application.setUserId(userId);
        application.setStatus(TeamApplicationEntity.ApplicationStatus.PENDING);
        application.setMessage(message);
        
        applicationRepository.save(application);
        logger.info("用户申请加入团队，teamId: {}, userId: {}", teamId, userId);
        
        return Optional.of(application);
    }
    
    /**
     * 审批申请（创建者操作）。
     * 
     * @param applicationId 申请ID
     * @param creatorId 创建者ID
     * @param approved 是否通过
     * @return 是否成功
     */
    @Transactional
    public boolean reviewApplication(Long applicationId, String creatorId, boolean approved) {
        Optional<TeamApplicationEntity> appOpt = applicationRepository.findById(applicationId);
        if (!appOpt.isPresent()) {
            logger.warn("申请不存在，applicationId: {}", applicationId);
            return false;
        }
        
        TeamApplicationEntity application = appOpt.get();
        
        // 检查申请状态
        if (application.getStatus() != TeamApplicationEntity.ApplicationStatus.PENDING) {
            logger.warn("申请已处理，applicationId: {}, status: {}", applicationId, application.getStatus());
            return false;
        }
        
        // 检查操作者是否是创建者
        Optional<TeamEntity> teamOpt = teamRepository.findById(application.getTeamId());
        if (!teamOpt.isPresent() || !teamOpt.get().getCreatorId().equals(creatorId)) {
            logger.warn("只有创建者可以审批申请，applicationId: {}, creatorId: {}", applicationId, creatorId);
            return false;
        }
        
        // 更新申请状态
        if (approved) {
            application.setStatus(TeamApplicationEntity.ApplicationStatus.APPROVED);
            // 添加成员
            addMember(application.getTeamId(), application.getUserId());
            // 触发用户特征爬虫
            userFeatureService.ensureUserFeature(application.getUserId(), false);
            logger.info("申请已通过，用户加入团队，applicationId: {}, userId: {}", applicationId, application.getUserId());
        } else {
            application.setStatus(TeamApplicationEntity.ApplicationStatus.REJECTED);
            logger.info("申请已拒绝，applicationId: {}, userId: {}", applicationId, application.getUserId());
        }
        
        application.setReviewerId(creatorId);
        application.setReviewedAt(LocalDateTime.now());
        applicationRepository.save(application);
        
        return true;
    }
    
    /**
     * 解散团队（创建者操作）。
     * 
     * @param teamId 团队ID
     * @param creatorId 创建者ID
     * @return 是否成功
     */
    @Transactional
    public boolean dissolveTeam(String teamId, String creatorId) {
        Optional<TeamEntity> teamOpt = teamRepository.findById(teamId);
        if (!teamOpt.isPresent()) {
            logger.warn("团队不存在，teamId: {}", teamId);
            return false;
        }
        
        TeamEntity team = teamOpt.get();
        
        // 检查是否是创建者
        if (!team.getCreatorId().equals(creatorId)) {
            logger.warn("只有创建者可以解散团队，teamId: {}, creatorId: {}", teamId, creatorId);
            return false;
        }
        
        // 检查团队状态
        if (team.getStatus() == TeamEntity.TeamStatus.DISSOLVED) {
            logger.warn("团队已解散，teamId: {}", teamId);
            return false;
        }
        
        // 更新团队状态
        team.setStatus(TeamEntity.TeamStatus.DISSOLVED);
        teamRepository.save(team);
        
        logger.info("团队已解散，teamId: {}, creatorId: {}", teamId, creatorId);
        
        return true;
    }
    
    /**
     * 获取团队的待审批申请列表。
     */
    public List<TeamApplicationEntity> getPendingApplications(String teamId, String creatorId) {
        Optional<TeamEntity> teamOpt = teamRepository.findById(teamId);
        if (!teamOpt.isPresent()) {
            return List.of();
        }
        
        TeamEntity team = teamOpt.get();
        if (!team.getCreatorId().equals(creatorId)) {
            logger.warn("只有创建者可以查看申请列表，teamId: {}, creatorId: {}", teamId, creatorId);
            return List.of();
        }
        
        return applicationRepository.findPendingApplications(teamId);
    }
    
    /**
     * 生成团队邀请链接。
     * 
     * @param teamId 团队ID
     * @param creatorId 创建者ID（必须是团队成员）
     * @return 邀请链接URL
     */
    @Transactional
    public Optional<String> generateInvitationLink(String teamId, String creatorId) {
        Optional<TeamEntity> teamOpt = teamRepository.findById(teamId);
        if (!teamOpt.isPresent()) {
            logger.warn("团队不存在，teamId: {}", teamId);
            return Optional.empty();
        }
        
        // 验证创建者是否是团队成员
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, creatorId)) {
            logger.warn("用户不是团队成员，无法生成邀请链接，teamId: {}, userId: {}", teamId, creatorId);
            return Optional.empty();
        }
        
        // 生成唯一token
        String token = UUID.randomUUID().toString().replace("-", "");
        
        // 创建邀请记录
        TeamInvitationEntity invitation = new TeamInvitationEntity();
        invitation.setTeamId(teamId);
        invitation.setToken(token);
        invitation.setCreatorId(creatorId);
        invitation.setExpiresAt(LocalDateTime.now().plusHours(invitationExpireHours));
        invitation.setUsed(false);
        
        invitationRepository.save(invitation);
        
        // 生成邀请链接
        String inviteUrl = String.format("%s/api/team/invite/join?token=%s", baseUrl, token);
        
        logger.info("生成邀请链接，teamId: {}, creatorId: {}, token: {}", teamId, creatorId, token);
        
        return Optional.of(inviteUrl);
    }
    
    /**
     * 通过邀请链接加入团队。
     * 
     * @param token 邀请token
     * @param userId 加入的用户ID
     * @param currentLat 用户当前纬度（可选）
     * @param currentLng 用户当前经度（可选）
     * @param tasteVector 用户口味向量（可选）
     * @return 团队信息
     */
    @Transactional
    public Optional<Team> joinTeamByInvitation(String token, String userId,
            Double currentLat, Double currentLng, 
            com.example.teamdining.domain.user.model.TasteVector tasteVector) {
        
        // 查找有效的邀请
        Optional<TeamInvitationEntity> invitationOpt = invitationRepository
                .findValidInvitation(token, LocalDateTime.now());
        
        if (!invitationOpt.isPresent()) {
            logger.warn("邀请链接无效或已过期，token: {}", token);
            return Optional.empty();
        }
        
        TeamInvitationEntity invitation = invitationOpt.get();
        String teamId = invitation.getTeamId();
        
        // 检查是否已是成员
        if (teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            logger.info("用户已是团队成员，teamId: {}, userId: {}", teamId, userId);
            // 标记邀请为已使用（即使已经是成员）
            invitation.setUsed(true);
            invitation.setUsedAt(LocalDateTime.now());
            invitation.setUsedBy(userId);
            invitationRepository.save(invitation);
            
            return teamRepository.findById(teamId).map(this::entityToModel);
        }
        
        // 添加成员
        addMember(teamId, userId);
        
        // 更新用户当前地理位置和口味向量（如果提供）
        userFeatureService.updateUserLocationAndTaste(userId, currentLat, currentLng, tasteVector);
        
        // 触发用户特征爬虫（异步，如果不存在或需要更新）
        userFeatureService.ensureUserFeature(userId, false);
        
        // 标记邀请为已使用
        invitation.setUsed(true);
        invitation.setUsedAt(LocalDateTime.now());
        invitation.setUsedBy(userId);
        invitationRepository.save(invitation);
        
        logger.info("用户通过邀请链接加入团队，teamId: {}, userId: {}, token: {}", teamId, userId, token);
        
        return teamRepository.findById(teamId).map(this::entityToModel);
    }
    
    /**
     * 添加团队成员。
     */
    private void addMember(String teamId, String userId) {
        TeamMemberEntity member = new TeamMemberEntity();
        member.setTeamId(teamId);
        member.setUserId(userId);
        teamMemberRepository.save(member);
    }
    
    /**
     * 查询团队。
     */
    public Optional<Team> findTeam(String teamId) {
        return teamRepository.findById(teamId)
                .map(this::entityToModel);
    }
    
    /**
     * 查询团队成员ID列表。
     */
    public List<String> getMemberIds(String teamId) {
        return teamMemberRepository.findByTeamId(teamId).stream()
                .map(TeamMemberEntity::getUserId)
                .collect(Collectors.toList());
    }
    
    /**
     * Entity转Model。
     */
    private Team entityToModel(TeamEntity entity) {
        Team team = new Team(entity.getName(), entity.getCreatorId());
        team.setId(entity.getId());
        
        // 设置成员列表
        List<String> memberIds = entity.getMembers().stream()
                .map(TeamMemberEntity::getUserId)
                .collect(Collectors.toList());
        team.getMemberIds().clear();
        team.getMemberIds().addAll(memberIds);
        
        return team;
    }
}

