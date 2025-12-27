import { useEffect, useMemo, useState } from "react";
import {
  createTeam,
  inviteMember,
  getTeamMembers,
  getTeamFeatures,
  filterMerchants,
  listMerchants,
  scoreExternal,
  scoreTeam,
  refreshMerchants,
  getCurrentLocation,
  generateInvitationLink,
  joinTeamByInvitation,
  leaveTeam,
  kickMember,
  listActiveTeams,
  applyToJoinTeam,
  getPendingApplications,
  reviewApplication,
  dissolveTeam
} from "./api";

function prettyJson(value) {
  return JSON.stringify(value, null, 2);
}

function parseJson(text, fallback) {
  try {
    return JSON.parse(text);
  } catch (e) {
    return fallback;
  }
}

export default function App() {
  // 检查是否是授权页面
  const urlParams = new URLSearchParams(window.location.search);
  const urlInviteToken = urlParams.get("token");
  const isAuthPage = window.location.pathname === "/auth" || urlInviteToken !== null;
  
  if (isAuthPage) {
    return <AuthPage />;
  }
  // 团队管理状态
  const [allTeams, setAllTeams] = useState([]); // 所有活跃团队列表
  const [currentTeam, setCurrentTeam] = useState(null);
  const [teamMembers, setTeamMembers] = useState([]);
  const [teamFeatures, setTeamFeatures] = useState([]);
  const [pendingApplications, setPendingApplications] = useState([]); // 待审批申请
  const [newTeamName, setNewTeamName] = useState("");
  const [newTeamCreator, setNewTeamCreator] = useState("");
  const [currentUserId, setCurrentUserId] = useState(""); // 当前用户ID
  const [applyUserId, setApplyUserId] = useState(""); // 申请加入的用户ID
  const [applyMessage, setApplyMessage] = useState(""); // 申请理由
  const [inviteUrl, setInviteUrl] = useState("");
  
  // 商户数据状态
  const [merchants, setMerchants] = useState([]);
  const [refreshCity, setRefreshCity] = useState("");
  const [refreshCuisine, setRefreshCuisine] = useState("");
  
  // 评分相关状态
  const [teamId, setTeamId] = useState("Friday Dinner");
  const [merchantIds, setMerchantIds] = useState("");
  const [timeSlot, setTimeSlot] = useState("2025-12-24T19:00/2025-12-24T21:00");
  const [originLat, setOriginLat] = useState("31.2300");
  const [originLng, setOriginLng] = useState("121.4800");
  const [scores, setScores] = useState([]);

  // 筛选相关状态
  const [filterReq, setFilterReq] = useState({
    maxBudget: "",
    maxDistanceKm: "",
    avoidMerchants: "",
    avoidCuisines: "",
    needPrivateRoom: "",
    timeSlot: "",
    originLat: "",
    originLng: ""
  });
  
  // 外部数据打分状态
  const [externalUsersText, setExternalUsersText] = useState(
    prettyJson([
      {
        userId: "u_ext_1",
        cuisinePrefs: ["Sichuan", "BBQ"],
        tasteVector: { sweetness: 0.3, spiciness: 0.8, saltiness: 0.5 },
        avgSpend: 120,
        location: "downtown",
        recentVisits: []
      }
    ])
  );
  const [externalMerchantsText, setExternalMerchantsText] = useState(
    prettyJson([
      {
        id: "m_ext_1",
        name: "Spicy Hotpot Pro",
        cuisineTags: ["Sichuan", "Hotpot"],
        tasteVector: { sweetness: 0.3, spiciness: 0.9, saltiness: 0.7 },
        priceAvg: 135,
        location: "downtown",
        lat: 31.23,
        lng: 121.48,
        tasteRating: 4.6,
        serviceRating: 4.4,
        hasPrivateRoom: true,
        openHours: "10:00-22:00"
      }
    ])
  );
  const [externalTimeSlot, setExternalTimeSlot] = useState("2025-12-24T19:00/2025-12-24T21:00");
  const [externalOriginLat, setExternalOriginLat] = useState("31.2300");
  const [externalOriginLng, setExternalOriginLng] = useState("121.4800");
  
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  // 加载所有活跃团队列表
  async function loadAllTeams() {
    try {
      const teams = await listActiveTeams();
      console.log("加载到的团队列表:", teams);
      setAllTeams(teams || []);
      
      // 如果有保存的团队ID，尝试恢复
      const savedTeamId = localStorage.getItem('currentTeamId');
      if (savedTeamId && teams && teams.length > 0) {
        const team = teams.find(t => t.id === savedTeamId);
        if (team) {
          await handleSelectTeam(team);
        }
      }
    } catch (e) {
      console.error("加载团队列表失败:", e);
      setError(`加载团队列表失败: ${e.message}`);
    }
  }

  useEffect(() => {
    listMerchants()
      .then(data => {
        // 确保 merchants 是数组
        if (Array.isArray(data)) {
          setMerchants(data);
        } else {
          console.warn("API 返回的数据格式不正确:", data);
          setMerchants([]);
        }
      })
      .catch((e) => {
        console.error("加载商户列表失败:", e);
        setError(`加载商户列表失败: ${e.message}`);
        setMerchants([]); // 设置为空数组，避免后续 map 报错
      });
    
    // 加载所有活跃团队列表
    loadAllTeams();
  }, []);
  
  async function handleSelectTeam(team) {
    setCurrentTeam(team);
    setTeamId(team.id);
    // 保存到localStorage
    localStorage.setItem('currentTeamId', team.id);
    await loadTeamMembers(team.id);
    // 如果是创建者，加载待审批申请
    if (team.creatorId === currentUserId) {
      await loadPendingApplications(team.id);
    }
  }
  
  async function loadPendingApplications(teamId) {
    if (!currentTeam || !currentTeam.creatorId) return;
    try {
      const applications = await getPendingApplications(teamId, currentTeam.creatorId);
      setPendingApplications(applications);
    } catch (e) {
      console.error("加载待审批申请失败:", e);
    }
  }
  
  async function handleApplyToJoin(teamId) {
    if (!applyUserId) {
      setError("请填写您的用户ID");
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      await applyToJoinTeam(teamId, applyUserId, applyMessage);
      setSuccess("申请已提交，等待创建者审批");
      setApplyUserId("");
      setApplyMessage("");
      // 重新加载团队列表
      await loadAllTeams();
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }
  
  async function handleReviewApplication(applicationId, approved) {
    if (!currentTeam || !currentTeam.creatorId) {
      setError("无法确定创建者ID");
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      await reviewApplication(applicationId, currentTeam.creatorId, approved);
      setSuccess(approved ? "申请已通过" : "申请已拒绝");
      // 重新加载申请列表和团队成员
      await loadPendingApplications(currentTeam.id);
      await loadTeamMembers(currentTeam.id);
      await loadAllTeams();
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }
  
  async function handleDissolveTeam() {
    if (!currentTeam || !currentTeam.creatorId) {
      setError("无法确定创建者ID");
      return;
    }
    
    if (!window.confirm(`确定要解散团队 "${currentTeam.name}" 吗？解散后无法恢复！`)) {
      return;
    }
    
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      await dissolveTeam(currentTeam.id, currentTeam.creatorId);
      setSuccess("团队已解散");
      // 清空当前团队信息
      setCurrentTeam(null);
      setTeamId("");
      setTeamMembers([]);
      setTeamFeatures([]);
      setInviteUrl("");
      setPendingApplications([]);
      localStorage.removeItem('currentTeamId');
      // 重新加载团队列表
      await loadAllTeams();
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  const merchantIdArray = useMemo(
    () =>
      merchantIds
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean),
    [merchantIds]
  );

  const avoidMerchantsArray = useMemo(
    () =>
      (filterReq.avoidMerchants || "")
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean),
    [filterReq.avoidMerchants]
  );

  const avoidCuisinesArray = useMemo(
    () =>
      (filterReq.avoidCuisines || "")
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean),
    [filterReq.avoidCuisines]
  );

  // 团队管理函数
  async function handleCreateTeam() {
    if (!newTeamName || !newTeamCreator) {
      setError("请填写团队名称和创建者ID");
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const team = await createTeam({
        name: newTeamName,
        creatorId: newTeamCreator
      });
      setCurrentTeam(team);
      setTeamId(team.id);
      // 保存到localStorage
      localStorage.setItem('currentTeamId', team.id);
      setSuccess(`团队创建成功！`);
      setNewTeamName("");
      setNewTeamCreator("");
      // 重新加载团队列表
      await loadAllTeams();
      // 加载团队成员
      await loadTeamMembers(team.id);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleGenerateInviteLink(creatorId) {
    if (!currentTeam || !currentTeam.id) {
      setError("请先选择或创建团队");
      return;
    }
    if (!creatorId) {
      // 如果没有提供创建者ID，使用团队创建者ID
      creatorId = currentTeam.creatorId;
    }
    if (!creatorId) {
      setError("无法确定创建者ID，请手动指定");
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const result = await generateInvitationLink(currentTeam.id, creatorId);
      setInviteUrl(result.inviteUrl || "");
      setSuccess("邀请链接生成成功！");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleJoinByInvitation() {
    if (!inviteToken || !inviteeId) {
      setError("请填写邀请Token和用户ID");
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      // 尝试获取当前位置
      let currentLocation = null;
      try {
        currentLocation = await getCurrentLocation();
      } catch (locError) {
        console.warn("无法获取地理位置:", locError.message);
      }
      
      const result = await joinTeamByInvitation(
        inviteToken,
        inviteeId,
        currentLocation?.lat,
        currentLocation?.lng,
        inviteeTasteVector
      );
      
      setSuccess(`成功加入团队：${result.name || result.id}`);
      setInviteToken("");
      setInviteeId("");
      // 如果返回了团队ID，更新当前团队
      if (result.id) {
        setTeamId(result.id);
        await loadTeamMembers(result.id);
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleInviteMember() {
    if (!teamId || !inviteeId) {
      setError("请填写团队ID和被邀请用户ID");
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      // 尝试获取当前位置
      let currentLocation = null;
      try {
        currentLocation = await getCurrentLocation();
      } catch (locError) {
        console.warn("无法获取地理位置:", locError.message);
      }
      
      const payload = {
        inviteeId,
        tasteVector: inviteeTasteVector
      };
      
      if (currentLocation) {
        payload.currentLat = currentLocation.lat;
        payload.currentLng = currentLocation.lng;
      }
      
      await inviteMember(teamId, payload);
      setSuccess(`成功邀请用户 ${inviteeId} 加入团队`);
      setInviteeId("");
      // 重新加载团队成员
      await loadTeamMembers(teamId);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function loadTeamMembers(tid) {
    try {
      const members = await getTeamMembers(tid);
      setTeamMembers(members.memberIds || []);
      const features = await getTeamFeatures(tid);
      setTeamFeatures(features);
    } catch (e) {
      console.error("加载团队成员失败:", e);
    }
  }

  async function handleLeaveTeam() {
    if (!currentTeam || !currentTeam.id) {
      setError("请先选择团队");
      return;
    }
    if (!currentUserId) {
      setError("请先输入您的用户ID");
      return;
    }
    
    // 确认对话框
    if (!window.confirm(`确定要离开团队 "${currentTeam.name}" 吗？`)) {
      return;
    }
    
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      await leaveTeam(currentTeam.id, currentUserId);
      setSuccess("已成功离开团队");
      // 清空当前团队信息
      setCurrentTeam(null);
      setTeamId("");
      setTeamMembers([]);
      setTeamFeatures([]);
      setInviteUrl("");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleKickMember(targetUserId) {
    if (!currentTeam || !currentTeam.id) {
      setError("请先选择团队");
      return;
    }
    if (!currentTeam.creatorId) {
      setError("无法确定创建者ID");
      return;
    }
    
    // 确认对话框
    if (!window.confirm(`确定要踢掉用户 "${targetUserId}" 吗？`)) {
      return;
    }
    
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      await kickMember(currentTeam.id, currentTeam.creatorId, targetUserId);
      setSuccess(`已成功移除成员 ${targetUserId}`);
      // 重新加载团队成员
      await loadTeamMembers(currentTeam.id);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  // 地理位置获取函数
  async function handleGetCurrentLocation() {
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const location = await getCurrentLocation();
      setOriginLat(location.lat.toFixed(6));
      setOriginLng(location.lng.toFixed(6));
      setSuccess(`成功获取当前位置: ${location.lat.toFixed(6)}, ${location.lng.toFixed(6)}`);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleGetFilterLocation() {
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const location = await getCurrentLocation();
      setFilterReq(prev => ({
        ...prev,
        originLat: location.lat.toFixed(6),
        originLng: location.lng.toFixed(6)
      }));
      setSuccess(`成功获取当前位置: ${location.lat.toFixed(6)}, ${location.lng.toFixed(6)}`);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  // 商户刷新函数
  async function handleRefreshMerchants() {
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const result = await refreshMerchants(refreshCity, refreshCuisine);
      setSuccess(result.message || "商户数据刷新任务已启动");
      // 等待一会儿后重新加载商户列表
      setTimeout(() => {
        listMerchants().then(setMerchants).catch(console.error);
      }, 2000);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  // 评分函数
  async function handleScoreTeam() {
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const data = await scoreTeam({
        teamId,
        merchantIds: merchantIdArray.length ? merchantIdArray : undefined,
        timeSlot: timeSlot || undefined,
        originLocation:
          originLat && originLng
            ? { lat: Number(originLat), lng: Number(originLng) }
            : undefined
      });
      setScores(data);
      setSuccess("评分计算完成");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleFilter() {
    const activeTeamId = currentTeam?.id || teamId;
    if (!activeTeamId) {
      setError("请先创建或选择团队");
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const data = await filterMerchants({
        teamId: activeTeamId,
        maxBudget: filterReq.maxBudget ? Number(filterReq.maxBudget) : null,
        maxDistanceKm: filterReq.maxDistanceKm
          ? Number(filterReq.maxDistanceKm)
          : null,
        avoidMerchants: avoidMerchantsArray.length ? avoidMerchantsArray : null,
        avoidCuisines: avoidCuisinesArray.length ? avoidCuisinesArray : null,
        needPrivateRoom:
          filterReq.needPrivateRoom === ""
            ? null
            : filterReq.needPrivateRoom === "true",
        timeSlot: filterReq.timeSlot || null,
        originLocation:
          filterReq.originLat && filterReq.originLng
            ? { lat: Number(filterReq.originLat), lng: Number(filterReq.originLng) }
            : null
      });
      setMerchants(data);
      setSuccess(`筛选完成，找到 ${data.length} 个商户`);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleScoreExternal() {
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const users = parseJson(externalUsersText, null);
      const merch = parseJson(externalMerchantsText, null);
      if (!users || !merch) {
        throw new Error("用户或商户 JSON 解析失败");
      }
      const data = await scoreExternal({
        users,
        merchants: merch,
        timeSlot: externalTimeSlot || undefined,
        originLocation:
          externalOriginLat && externalOriginLng
            ? { lat: Number(externalOriginLat), lng: Number(externalOriginLng) }
            : undefined
      });
      setScores(data);
      setSuccess("外部数据评分计算完成");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="page">
      <h1>团餐推荐系统 </h1>
      <p>
        支持团队管理、智能评分、地理位置和商户数据刷新。
      </p>

      {error && <div className="error">❌ {error}</div>}
      {success && <div className="success">✅ {success}</div>}

      {/* 团队管理 */}
      <div className="card">
        <h3 className="section-title">🏢 团队管理</h3>
        
        {/* 所有团队列表 - 始终显示 */}
        {allTeams.length > 0 && (
          <div className="subsection">
            <h4>📋 所有团队 ({allTeams.length}个) - 点击选择</h4>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8, maxHeight: 200, overflowY: 'auto', marginBottom: 16, border: '1px solid #e0e0e0', borderRadius: 4, padding: 8 }}>
              {allTeams.map(team => (
                <div 
                  key={team.id} 
                  style={{ 
                    padding: 10, 
                    border: currentTeam?.id === team.id ? '2px solid #3498db' : '1px solid #ddd',
                    borderRadius: 4,
                    cursor: 'pointer',
                    backgroundColor: currentTeam?.id === team.id ? '#e3f2fd' : '#fff',
                    transition: 'all 0.2s'
                  }}
                  onClick={() => handleSelectTeam(team)}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <div>
                      <strong style={{ fontSize: 15 }}>{team.name}</strong>
                      <div style={{ fontSize: 12, color: '#666', marginTop: 4 }}>
                        ID: {team.id} | 创建者: {team.creatorId} | 成员: {team.memberIds?.length || 0}人
                      </div>
                    </div>
                    {currentTeam?.id === team.id && <span style={{ color: '#3498db', fontWeight: 'bold', fontSize: 14 }}>✓ 当前</span>}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
        
        {!currentTeam ? (
          <>
            <div className="subsection">
              <h4>创建新团队</h4>
              <div className="row">
                <div style={{ flex: 1 }}>
                  <div className="label">团队名称</div>
                  <input
                    className="input"
                    value={newTeamName}
                    onChange={(e) => setNewTeamName(e.target.value)}
                    placeholder="例如：周五聚餐团"
                  />
                </div>
                <div style={{ flex: 1 }}>
                  <div className="label">创建者ID</div>
                  <input
                    className="input"
                    value={newTeamCreator}
                    onChange={(e) => setNewTeamCreator(e.target.value)}
                    placeholder="例如：user001"
                  />
                </div>
                <div style={{ flex: 0, display: 'flex', alignItems: 'flex-end' }}>
                  <button className="btn" onClick={handleCreateTeam} disabled={loading}>
                    创建团队
                  </button>
                </div>
              </div>
            </div>
            
            {/* 申请加入团队 */}
            {allTeams.length > 0 && (
              <div className="subsection">
                <h4>申请加入已有团队</h4>
                <div className="row">
                  <div style={{ flex: 1 }}>
                    <div className="label">选择团队</div>
                    <select
                      className="input"
                      value={teamId}
                      onChange={(e) => setTeamId(e.target.value)}
                    >
                      <option value="">请选择团队</option>
                      {allTeams.map(team => (
                        <option key={team.id} value={team.id}>{team.name} ({team.memberIds?.length || 0}人)</option>
                      ))}
                    </select>
                  </div>
                  <div style={{ flex: 1 }}>
                    <div className="label">您的用户ID</div>
                    <input
                      className="input"
                      value={applyUserId}
                      onChange={(e) => setApplyUserId(e.target.value)}
                      placeholder="例如：user002"
                    />
                  </div>
                </div>
                <div style={{ marginTop: 8 }}>
                  <div className="label">申请理由（可选）</div>
                  <textarea
                    className="input"
                    value={applyMessage}
                    onChange={(e) => setApplyMessage(e.target.value)}
                    placeholder="简单介绍一下自己..."
                    rows={2}
                  />
                </div>
                <div style={{ marginTop: 8 }}>
                  <button 
                    className="btn" 
                    onClick={() => handleApplyToJoin(teamId)} 
                    disabled={loading || !teamId || !applyUserId}
                  >
                    {loading ? "提交中..." : "提交申请"}
                  </button>
                </div>
              </div>
            )}
          </>
        ) : (
          <>
            <div className="subsection">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
                <div>
                  <h4 style={{ margin: 0 }}>{currentTeam.name}</h4>
                  <p style={{ margin: '4px 0 0 0', fontSize: 13, color: '#666' }}>
                    团队ID: {currentTeam.id} | 创建者: {currentTeam.creatorId}
                  </p>
                </div>
                <div style={{ display: 'flex', gap: 8 }}>
                  <button 
                    className="btn" 
                    onClick={() => handleGenerateInviteLink(currentTeam.creatorId)} 
                    disabled={loading}
                    style={{ display: 'flex', alignItems: 'center', gap: 6 }}
                  >
                    📤 分享邀请链接
                  </button>
                  {currentTeam.creatorId === currentUserId && (
                    <button 
                      className="btn" 
                      onClick={handleDissolveTeam} 
                      disabled={loading}
                      style={{ 
                        backgroundColor: '#dc3545', 
                        color: 'white',
                        borderColor: '#dc3545'
                      }}
                    >
                      🗑️ 解散团队
                    </button>
                  )}
                </div>
              </div>
              
              {inviteUrl && (
                <div style={{ marginTop: 12, padding: 12, background: '#f0f9ff', borderRadius: 8 }}>
                  <div className="label" style={{ marginBottom: 8 }}>邀请链接：</div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <input
                      className="input"
                      value={inviteUrl}
                      readOnly
                      style={{ flex: 1, fontFamily: 'monospace', fontSize: 12 }}
                    />
                    <button
                      className="btn secondary"
                      onClick={() => {
                        navigator.clipboard.writeText(inviteUrl);
                        setSuccess('邀请链接已复制到剪贴板');
                      }}
                    >
                      复制
                    </button>
                  </div>
                  <p style={{ fontSize: 12, color: '#666', marginTop: 8, marginBottom: 0 }}>
                    💡 分享此链接给好友，好友点击后会进行美团授权并加入团队
                  </p>
                </div>
              )}
              
              {/* 离开团队 */}
              <div style={{ marginTop: 16, padding: 12, background: '#fff3cd', borderRadius: 8, border: '1px solid #ffc107' }}>
                <h4 style={{ margin: '0 0 8px 0', fontSize: 14, color: '#856404' }}>离开团队</h4>
                <div className="row" style={{ marginBottom: 8 }}>
                  <div style={{ flex: 1 }}>
                    <div className="label">您的用户ID</div>
                    <input
                      className="input"
                      value={currentUserId}
                      onChange={(e) => setCurrentUserId(e.target.value)}
                      placeholder="输入您的用户ID以离开团队"
                      style={{ fontSize: 13 }}
                    />
                  </div>
                </div>
                <button 
                  className="btn" 
                  onClick={handleLeaveTeam} 
                  disabled={loading || !currentUserId}
                  style={{ 
                    backgroundColor: '#dc3545', 
                    color: 'white',
                    borderColor: '#dc3545'
                  }}
                >
                  {loading ? "处理中..." : "离开团队"}
                </button>
                <p style={{ fontSize: 12, color: '#856404', marginTop: 8, marginBottom: 0 }}>
                  ⚠️ 注意：创建者不能离开团队。离开后需要重新加入才能使用团队功能。
                </p>
              </div>
            </div>

            {teamMembers.length > 0 && (
              <div className="subsection">
                <h4>团队成员 ({teamMembers.length}人)</h4>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                  {teamMembers.map(memberId => (
                    <div key={memberId} style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                      <span className="badge" style={{ 
                        display: 'inline-flex', 
                        alignItems: 'center',
                        gap: 4
                      }}>
                        {memberId}
                        {memberId === currentTeam.creatorId && (
                          <span style={{ fontSize: 10, color: '#ffc107' }}>👑</span>
                        )}
                      </span>
                      {/* 创建者可以踢掉其他成员（但不能踢自己） */}
                      {currentTeam.creatorId && 
                       currentTeam.creatorId !== memberId && (
                        <button
                          className="btn"
                          onClick={() => handleKickMember(memberId)}
                          disabled={loading}
                          style={{
                            padding: '2px 8px',
                            fontSize: 11,
                            backgroundColor: '#dc3545',
                            color: 'white',
                            borderColor: '#dc3545',
                            minWidth: 'auto'
                          }}
                          title={`踢掉 ${memberId}`}
                        >
                          ✕
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              </div>
            )}

            {teamFeatures.length > 0 && (
              <div className="subsection">
                <h4>成员特征</h4>
                <div className="list">
                  {teamFeatures.map(feature => (
                    <div key={feature.userId} className="list-item">
                      <strong>{feature.userId}</strong>
                      {feature.tasteVector && (
                        <span style={{ marginLeft: 10 }}>
                          口味: 甜{feature.tasteVector.sweetness?.toFixed(1)} 
                          辣{feature.tasteVector.spiciness?.toFixed(1)} 
                          咸{feature.tasteVector.saltiness?.toFixed(1)}
                        </span>
                      )}
                      {feature.currentLat && (
                        <span style={{ marginLeft: 10 }}>
                          位置: ({feature.currentLat.toFixed(4)}, {feature.currentLng.toFixed(4)})
                        </span>
                      )}
                    </div>
                  ))}
                </div>
              </div>
            )}
          </>
        )}
      </div>

      {/* 商户数据刷新 */}
      <div className="card">
        <h3 className="section-title">🔄 商户数据刷新</h3>
        <div className="row">
          <div style={{ flex: 1 }}>
            <div className="label">城市（可选）</div>
            <input
              className="input"
              value={refreshCity}
              onChange={(e) => setRefreshCity(e.target.value)}
              placeholder="例如：北京"
            />
          </div>
          <div style={{ flex: 1 }}>
            <div className="label">菜系（可选）</div>
            <input
              className="input"
              value={refreshCuisine}
              onChange={(e) => setRefreshCuisine(e.target.value)}
              placeholder="例如：川菜"
            />
          </div>
          <div style={{ flex: 0, display: 'flex', alignItems: 'flex-end' }}>
            <button className="btn secondary" onClick={handleRefreshMerchants} disabled={loading}>
              刷新商户数据
            </button>
          </div>
        </div>
        <p style={{ fontSize: 13, color: '#666', marginTop: 8 }}>
          💡 提示：刷新任务会异步执行，约2秒后自动重新加载商户列表
        </p>
      </div>

      {/* 队伍打分 */}
      <div className="card">
        <h3 className="section-title">📊 队伍数据打分</h3>
        <div className="row">
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">Team ID</div>
            <input
              className="input"
              value={currentTeam?.id || teamId}
              onChange={(e) => {
                setTeamId(e.target.value);
                if (!e.target.value && currentTeam) {
                  setCurrentTeam(null);
                }
              }}
              placeholder={currentTeam ? currentTeam.id : "teamId，例如: Friday Dinner"}
              disabled={!!currentTeam}
              style={currentTeam ? { backgroundColor: '#f0f0f0', cursor: 'not-allowed' } : {}}
            />
            {currentTeam && (
              <p style={{ fontSize: 12, color: '#666', marginTop: 4, marginBottom: 0 }}>
                当前团队: {currentTeam.name}
              </p>
            )}
          </div>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">Merchant IDs（可选，逗号分隔）</div>
            <input
              className="input"
              value={merchantIds}
              onChange={(e) => setMerchantIds(e.target.value)}
              placeholder="如 m1,m2。不填则使用全部商户"
            />
          </div>
        </div>
        <div className="row" style={{ marginTop: 10 }}>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">用餐时间段（开始/结束）</div>
            <input
              className="input"
              value={timeSlot}
              onChange={(e) => setTimeSlot(e.target.value)}
              placeholder="例如 2025-12-24T19:00/2025-12-24T21:00 或 19:00/21:00"
            />
          </div>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">起点纬度 (lat)</div>
            <input
              className="input"
              value={originLat}
              onChange={(e) => setOriginLat(e.target.value)}
              placeholder="例如 31.2300"
            />
          </div>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">起点经度 (lng)</div>
            <input
              className="input"
              value={originLng}
              onChange={(e) => setOriginLng(e.target.value)}
              placeholder="例如 121.4800"
            />
          </div>
          <div style={{ flex: 0, display: 'flex', alignItems: 'flex-end' }}>
            <button className="btn secondary" onClick={handleGetCurrentLocation} disabled={loading}>
              📍 获取当前位置
            </button>
          </div>
        </div>
        <div className="row" style={{ marginTop: 10 }}>
          <button className="btn" onClick={handleScoreTeam} disabled={loading}>
            {loading ? "计算中..." : "计算队伍推荐分"}
          </button>
        </div>
      </div>

      {/* 筛选 */}
      <div className="card">
        <h3 className="section-title">🔍 筛选（预算/避雷/包间等）</h3>
        <div className="columns">
          <div>
            <div className="label">最高预算 (¥)</div>
            <input
              className="input"
              value={filterReq.maxBudget}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, maxBudget: e.target.value }))
              }
              placeholder="如 150"
            />
          </div>
          <div>
            <div className="label">最高距离 (km)</div>
            <input
              className="input"
              value={filterReq.maxDistanceKm}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, maxDistanceKm: e.target.value }))
              }
              placeholder="如 5"
            />
          </div>
          <div>
            <div className="label">避雷商户 ID（逗号分隔）</div>
            <input
              className="input"
              value={filterReq.avoidMerchants}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, avoidMerchants: e.target.value }))
              }
              placeholder="如 m1,m2"
            />
          </div>
          <div>
            <div className="label">避雷菜系（逗号分隔）</div>
            <input
              className="input"
              value={filterReq.avoidCuisines}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, avoidCuisines: e.target.value }))
              }
              placeholder="如 Sichuan,Cantonese"
            />
          </div>
          <div>
            <div className="label">是否需要包间</div>
            <select
              className="input"
              value={filterReq.needPrivateRoom}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, needPrivateRoom: e.target.value }))
              }
            >
              <option value="">不限</option>
              <option value="true">需要</option>
              <option value="false">不需要</option>
            </select>
          </div>
          <div>
            <div className="label">用餐时间段</div>
            <input
              className="input"
              value={filterReq.timeSlot}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, timeSlot: e.target.value }))
              }
              placeholder="如 2025-12-24T19:00/2025-12-24T21:00"
            />
          </div>
          <div>
            <div className="label">起点纬度 (lat)</div>
            <input
              className="input"
              value={filterReq.originLat}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, originLat: e.target.value }))
              }
              placeholder="如 31.2300"
            />
          </div>
          <div>
            <div className="label">起点经度 (lng)</div>
            <input
              className="input"
              value={filterReq.originLng}
              onChange={(e) =>
                setFilterReq((s) => ({ ...s, originLng: e.target.value }))
              }
              placeholder="如 121.4800"
            />
          </div>
        </div>
        <div className="row" style={{ marginTop: 10 }}>
          <button className="btn secondary" onClick={handleGetFilterLocation} disabled={loading}>
            📍 获取当前位置
          </button>
          <button className="btn secondary" onClick={handleFilter} disabled={loading} style={{ marginLeft: 10 }}>
            {loading ? "过滤中..." : "按条件过滤商户列表"}
          </button>
        </div>
      </div>

      {/* 外部数据打分 */}
      <div className="card">
        <h3 className="section-title">🌐 外部数据打分（示例：美团抓取 + 用户自填）</h3>
        <div className="columns">
          <div>
            <div className="label">用户特征 JSON 数组</div>
            <textarea
              className="textarea"
              value={externalUsersText}
              onChange={(e) => setExternalUsersText(e.target.value)}
            />
          </div>
          <div>
            <div className="label">商户 JSON 数组（从美团/点评等获取后贴入）</div>
            <textarea
              className="textarea"
              value={externalMerchantsText}
              onChange={(e) => setExternalMerchantsText(e.target.value)}
            />
          </div>
        </div>
        <div className="row" style={{ marginTop: 10 }}>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">用餐时间段</div>
            <input
              className="input"
              value={externalTimeSlot}
              onChange={(e) => setExternalTimeSlot(e.target.value)}
              placeholder="如 2025-12-24T19:00/2025-12-24T21:00 或 19:00/21:00"
            />
          </div>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">起点纬度 (lat)</div>
            <input
              className="input"
              value={externalOriginLat}
              onChange={(e) => setExternalOriginLat(e.target.value)}
            />
          </div>
          <div style={{ flex: 1, minWidth: 260 }}>
            <div className="label">起点经度 (lng)</div>
            <input
              className="input"
              value={externalOriginLng}
              onChange={(e) => setExternalOriginLng(e.target.value)}
            />
          </div>
        </div>
        <div className="row" style={{ marginTop: 10 }}>
          <button className="btn" onClick={handleScoreExternal} disabled={loading}>
            {loading ? "计算中..." : "计算外部数据推荐分"}
          </button>
        </div>
      </div>

      {/* 商户列表 */}
      <div className="card">
        <h3 className="section-title">🏪 商户列表 / 过滤结果 ({merchants.length}个)</h3>
        <div className="list">
          {merchants.map((m) => (
            <div className="merchant-card" key={m.id}>
              {/* 商户图片 */}
              {m.imageUrl && (
                <img 
                  src={m.imageUrl} 
                  alt={m.name}
                  className="merchant-image"
                  onError={(e) => { e.target.style.display = 'none'; }}
                />
              )}
              
              <div className="merchant-info">
                <div className="merchant-header">
                  <h3>{m.name}</h3>
                  <span className="badge">{m.id}</span>
                  
                  {/* 平台标识 */}
                  {m.sourcePlatform && (
                    <span className={`platform-badge ${m.sourcePlatform}`}>
                      {m.sourcePlatform === 'meituan' ? '美团' : '大众点评'}
                    </span>
                  )}
                </div>
                
                <div className="merchant-details">
                  <div>菜系：{(m.cuisineTags || []).join(", ")}</div>
                  <div>¥{(m.priceAvg || 0).toFixed(0)} · {m.location || "未知"}</div>
                  <div>口味 {(m.tasteRating || 0).toFixed(1)} · 服务 {(m.serviceRating || 0).toFixed(1)} | 包间：{m.hasPrivateRoom ? "有" : "无"}</div>
                  
                  {/* 商户描述 */}
                  {m.description && (
                    <div style={{ marginTop: 6, fontSize: 13, color: '#666' }}>
                      {m.description}
                    </div>
                  )}
                  
                  {/* 口味向量展示 */}
                  {m.tasteVector && (
                    <div className="taste-vector-display">
                      <span>口味: </span>
                      <span className="taste-badge">甜{m.tasteVector.sweetness.toFixed(1)}</span>
                      <span className="taste-badge">辣{m.tasteVector.spiciness.toFixed(1)}</span>
                      <span className="taste-badge">咸{m.tasteVector.saltiness.toFixed(1)}</span>
                    </div>
                  )}
                </div>
                
                {/* 查看详情链接 */}
                {m.sourceUrl && (
                  <div className="merchant-actions">
                    <a 
                      href={m.sourceUrl} 
                      target="_blank" 
                      rel="noopener noreferrer"
                      className="btn-link"
                    >
                      在{m.sourcePlatform === 'meituan' ? '美团' : '大众点评'}查看 →
                    </a>
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* 打分结果 */}
      <div className="card">
        <h3 className="section-title">⭐ 打分结果（按综合分降序）</h3>
        <div className="list">
          {scores.map((s) => (
            <div className="list-item" key={s.merchantId}>
              <div style={{ display: "flex", justifyContent: "space-between" }}>
                <div>
                  <strong>{s.merchantId}</strong>
                </div>
                <div style={{ fontWeight: 700 }}>综合分：{s.totalScore.toFixed(3)}</div>
              </div>
              <div className="factor-row">
                {Object.entries(s.factorScores || {}).map(([k, v]) => (
                  <span className="badge" key={k}>
                    {k}:{v.toFixed(2)}
                  </span>
                ))}
              </div>
              {s.boredomRisk && <div className="error">⚠️ 吃腻风险：近期到访次数偏高</div>}
              <div style={{ marginTop: 6, fontSize: 13, color: "#4b5563" }}>
                {s.explanation}
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
