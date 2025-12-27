package com.example.teamdining.domain.team.repository;

import com.example.teamdining.domain.team.entity.TeamMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMemberEntity, Long> {
    
    /**
     * 查询团队的所有成员
     * Spring自动实现：SELECT * FROM team_member WHERE team_id = ?
     */
    List<TeamMemberEntity> findByTeamId(String teamId);
    
    /**
     * 检查用户是否是团队成员
     * Spring自动实现：SELECT COUNT(*) > 0 FROM team_member WHERE team_id = ? AND user_id = ?
     */
    boolean existsByTeamIdAndUserId(String teamId, String userId);
    
    /**
     * 查询用户参与的所有团队
     * Spring自动实现：SELECT * FROM team_member WHERE user_id = ?
     */
    List<TeamMemberEntity> findByUserId(String userId);
    
    /**
     * 查询团队成员数量
     * Spring自动实现：SELECT COUNT(*) FROM team_member WHERE team_id = ?
     */
    long countByTeamId(String teamId);
    
    /**
     * 查询指定时间后加入的团队成员
     * 自定义JPQL查询
     */
    @Query("SELECT tm FROM TeamMemberEntity tm WHERE tm.teamId = :teamId AND tm.joinedAt >= :since ORDER BY tm.joinedAt DESC")
    List<TeamMemberEntity> findRecentMembersByTeam(@Param("teamId") String teamId, @Param("since") LocalDateTime since);
    
    /**
     * 查询用户最近加入的团队
     * 自定义JPQL查询
     */
    @Query("SELECT tm FROM TeamMemberEntity tm WHERE tm.userId = :userId ORDER BY tm.joinedAt DESC")
    List<TeamMemberEntity> findRecentTeamsByUser(@Param("userId") String userId);
    
    /**
     * 统计各团队的成员数量
     * 自定义JPQL查询，用于团队活跃度分析
     */
    @Query("SELECT tm.teamId, COUNT(tm) FROM TeamMemberEntity tm GROUP BY tm.teamId ORDER BY COUNT(tm) DESC")
    List<Object[]> getTeamMemberCounts();
    
    /**
     * 查询活跃用户（参与多个团队的用户）
     * 自定义JPQL查询
     */
    @Query("SELECT tm.userId, COUNT(tm) as teamCount FROM TeamMemberEntity tm GROUP BY tm.userId HAVING COUNT(tm) > :minTeams ORDER BY COUNT(tm) DESC")
    List<Object[]> findActiveUsers(@Param("minTeams") int minTeams);
    
    /**
     * 删除团队成员关系
     * Spring自动实现：DELETE FROM team_member WHERE team_id = ? AND user_id = ?
     */
    void deleteByTeamIdAndUserId(String teamId, String userId);
    
    /**
     * 删除团队的所有成员
     * Spring自动实现：DELETE FROM team_member WHERE team_id = ?
     */
    void deleteByTeamId(String teamId);
}