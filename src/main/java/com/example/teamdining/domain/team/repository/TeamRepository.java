package com.example.teamdining.domain.team.repository;

import com.example.teamdining.domain.team.entity.TeamEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TeamRepository extends JpaRepository<TeamEntity, String> {
    
    /**
     * 根据创建者查询团队
     * Spring自动实现：SELECT * FROM team WHERE creator_id = ?
     */
    List<TeamEntity> findByCreatorId(String creatorId);
    
    /**
     * 根据团队名称模糊查询
     * Spring自动实现：SELECT * FROM team WHERE name LIKE %?%
     */
    List<TeamEntity> findByNameContaining(String name);
    
    /**
     * 查询指定时间后创建的团队
     * 自定义JPQL查询
     */
    @Query("SELECT t FROM TeamEntity t WHERE t.createdAt >= :since ORDER BY t.createdAt DESC")
    List<TeamEntity> findRecentTeams(@Param("since") LocalDateTime since);
    
    /**
     * 查询活跃团队（有一定成员数量的团队）
     * 自定义JPQL查询，关联团队成员表
     */
    @Query("SELECT t FROM TeamEntity t WHERE SIZE(t.members) >= :minMembers ORDER BY SIZE(t.members) DESC")
    List<TeamEntity> findActiveTeams(@Param("minMembers") int minMembers);
    
    /**
     * 统计团队创建趋势
     * 自定义JPQL查询，按日期统计
     */
    @Query("SELECT DATE(t.createdAt), COUNT(t) FROM TeamEntity t WHERE t.createdAt >= :since GROUP BY DATE(t.createdAt) ORDER BY DATE(t.createdAt)")
    List<Object[]> getTeamCreationTrend(@Param("since") LocalDateTime since);
    
    /**
     * 查询用户创建的团队数量
     * 自定义JPQL查询
     */
    @Query("SELECT COUNT(t) FROM TeamEntity t WHERE t.creatorId = :creatorId")
    long countByCreatorId(@Param("creatorId") String creatorId);
    
    /**
     * 查询最受欢迎的团队（按成员数量排序）
     * 自定义JPQL查询
     */
    @Query("SELECT t, SIZE(t.members) as memberCount FROM TeamEntity t ORDER BY SIZE(t.members) DESC")
    List<Object[]> findPopularTeams();
}