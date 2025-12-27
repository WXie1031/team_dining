const API_BASE = import.meta.env.VITE_API_BASE || "";

async function apiFetch(path, options = {}) {
  const resp = await fetch(`${API_BASE}${path}`, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {})
    },
    ...options
  });
  if (!resp.ok) {
    const text = await resp.text();
    throw new Error(text || `Request failed: ${resp.status}`);
  }
  return resp.json();
}

// 商户相关API
export function listMerchants() {
  return apiFetch("/api/merchants").then(response => {
    // 处理分页响应格式：如果返回的是 {data: [], total: ...}，则提取 data
    if (response && Array.isArray(response.data)) {
      return response.data;
    }
    // 如果直接返回数组，则直接返回
    if (Array.isArray(response)) {
      return response;
    }
    // 否则返回空数组
    return [];
  });
}

export function scoreTeam(payload) {
  return apiFetch("/api/merchants/score", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

export function filterMerchants(payload) {
  return apiFetch("/api/merchants/filter", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

export function scoreExternal(payload) {
  return apiFetch("/api/merchants/score/external", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

export function refreshMerchants(city, cuisine) {
  const params = new URLSearchParams();
  if (city) params.append("city", city);
  if (cuisine) params.append("cuisine", cuisine);
  
  return apiFetch(`/api/merchants/refresh?${params.toString()}`, {
    method: "POST"
  });
}

// 团队管理API
export function createTeam(payload) {
  return apiFetch("/api/team", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

export function inviteMember(teamId, payload) {
  return apiFetch(`/api/team/${teamId}/invite`, {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

export function getTeamMembers(teamId) {
  return apiFetch(`/api/team/${teamId}/users`);
}

export function getTeamFeatures(teamId) {
  return apiFetch(`/api/team/${teamId}/users/features`);
}

// 生成邀请链接
export function generateInvitationLink(teamId, creatorId) {
  return apiFetch(`/api/team/${teamId}/invite/link?creatorId=${encodeURIComponent(creatorId)}`, {
    method: "POST"
  });
}

// 通过邀请链接加入团队
export function joinTeamByInvitation(token, userId, currentLat, currentLng, tasteVector) {
  return apiFetch(`/api/team/invite/join?token=${encodeURIComponent(token)}`, {
    method: "POST",
    body: JSON.stringify({
      userId,
      currentLat,
      currentLng,
      tasteVector
    })
  });
}

// 离开团队
export function leaveTeam(teamId, userId) {
  return apiFetch(`/api/team/${encodeURIComponent(teamId)}/member/${encodeURIComponent(userId)}`, {
    method: "DELETE"
  });
}

// 创建者踢掉成员
export function kickMember(teamId, creatorId, targetUserId) {
  return apiFetch(`/api/team/${encodeURIComponent(teamId)}/member/${encodeURIComponent(targetUserId)}/kick?creatorId=${encodeURIComponent(creatorId)}`, {
    method: "DELETE"
  });
}

// 获取所有活跃团队列表
export function listActiveTeams() {
  return apiFetch("/api/team/list");
}

// 申请加入团队
export function applyToJoinTeam(teamId, userId, message) {
  return apiFetch(`/api/team/${encodeURIComponent(teamId)}/apply`, {
    method: "POST",
    body: JSON.stringify({ userId, message })
  });
}

// 获取团队的待审批申请列表
export function getPendingApplications(teamId, creatorId) {
  return apiFetch(`/api/team/${encodeURIComponent(teamId)}/applications?creatorId=${encodeURIComponent(creatorId)}`);
}

// 审批申请
export function reviewApplication(applicationId, creatorId, approved) {
  return apiFetch(`/api/team/application/${applicationId}/review`, {
    method: "POST",
    body: JSON.stringify({ creatorId, approved })
  });
}

// 解散团队
export function dissolveTeam(teamId, creatorId) {
  return apiFetch(`/api/team/${encodeURIComponent(teamId)}/dissolve?creatorId=${encodeURIComponent(creatorId)}`, {
    method: "POST"
  });
}

// 地理位置工具函数
export function getCurrentLocation() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error("浏览器不支持地理位置功能"));
      return;
    }
    
    navigator.geolocation.getCurrentPosition(
      (position) => {
        resolve({
          lat: position.coords.latitude,
          lng: position.coords.longitude
        });
      },
      (error) => {
        let message = "无法获取地理位置";
        switch(error.code) {
          case error.PERMISSION_DENIED:
            message = "用户拒绝了地理位置请求";
            break;
          case error.POSITION_UNAVAILABLE:
            message = "位置信息不可用";
            break;
          case error.TIMEOUT:
            message = "获取位置超时";
            break;
        }
        reject(new Error(message));
      },
      {
        enableHighAccuracy: true,
        timeout: 5000,
        maximumAge: 0
      }
    );
  });
}

