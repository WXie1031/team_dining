import { useEffect, useState } from "react";

/**
 * 授权页面组件。
 * 处理美团授权和订单爬取确认流程。
 */
export default function AuthPage() {
  // 从URL参数获取token
  const getTokenFromUrl = () => {
    const params = new URLSearchParams(window.location.search);
    return params.get("token");
  };
  
  const [inviteToken] = useState(getTokenFromUrl());
  const [sessionToken, setSessionToken] = useState("");
  const [step, setStep] = useState("init"); // init, auth, consent, complete
  const [meituanCookie, setMeituanCookie] = useState("");
  const [orderConsent, setOrderConsent] = useState(null);
  const [userInfo, setUserInfo] = useState(null);
  const [teamInfo, setTeamInfo] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  // 初始化：创建授权会话
  useEffect(() => {
    if (inviteToken && !sessionToken) {
      initAuthSession();
    }
  }, [inviteToken]);

  async function initAuthSession() {
    if (!inviteToken) {
      setError("缺少邀请token");
      return;
    }

    setLoading(true);
    setError("");
    try {
      const response = await fetch(`/api/auth/session?inviteToken=${encodeURIComponent(inviteToken)}`, {
        method: "POST"
      });

      if (!response.ok) {
        throw new Error("创建授权会话失败");
      }

      const data = await response.json();
      setSessionToken(data.sessionToken);
      setTeamInfo({ teamId: data.teamId });
      setStep("auth");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleSubmitAuth() {
    if (!meituanCookie.trim()) {
      setError("请输入美团Cookie");
      return;
    }

    setLoading(true);
    setError("");
    try {
      const response = await fetch(`/api/auth/meituan?sessionToken=${encodeURIComponent(sessionToken)}`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({ meituanCookie: meituanCookie.trim() })
      });

      if (!response.ok) {
        const errorData = await response.json();
        throw new Error(errorData.error || "授权失败");
      }

      const data = await response.json();
      setUserInfo(data);
      setStep("consent");
      setSuccess("美团授权成功！");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleSubmitConsent() {
    if (orderConsent === null) {
      setError("请选择是否同意获取历史订单信息");
      return;
    }

    setLoading(true);
    setError("");
    try {
      const response = await fetch(`/api/auth/order-consent?sessionToken=${encodeURIComponent(sessionToken)}`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({ consent: orderConsent })
      });

      if (!response.ok) {
        const errorData = await response.json();
        throw new Error(errorData.error || "确认失败");
      }

      setStep("complete");
      setSuccess("确认成功！");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleComplete() {
    setLoading(true);
    setError("");
    try {
      const response = await fetch(`/api/auth/complete?sessionToken=${encodeURIComponent(sessionToken)}`, {
        method: "POST"
      });

      if (!response.ok) {
        const errorData = await response.json();
        throw new Error(errorData.error || "完成授权失败");
      }

      const data = await response.json();
      setSuccess("成功加入团队！");
      
      // 3秒后跳转到主页
      setTimeout(() => {
        window.location.href = "/";
      }, 3000);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }

  if (step === "init") {
    return (
      <div className="page">
        <div className="card">
          <h1>正在初始化授权流程...</h1>
          {loading && <p>加载中...</p>}
          {error && <div className="error">❌ {error}</div>}
        </div>
      </div>
    );
  }

  if (step === "auth") {
    return (
      <div className="page">
        <div className="card">
          <h1>美团账号授权</h1>
          <p>请授权您的美团账号以加入团队</p>

          {error && <div className="error">❌ {error}</div>}
          {success && <div className="success">✅ {success}</div>}

          <div style={{ marginTop: 24 }}>
            <div className="label">美团Cookie</div>
            <p style={{ fontSize: 13, color: "#666", marginBottom: 8 }}>
              💡 如何获取Cookie：
              <br />
              1. 打开美团网站并登录
              <br />
              2. 按F12打开开发者工具
              <br />
              3. 切换到"Network"标签
              <br />
              4. 刷新页面，找到任意请求
              <br />
              5. 在请求头中找到"Cookie"，复制完整内容
            </p>
            <textarea
              className="textarea"
              value={meituanCookie}
              onChange={(e) => setMeituanCookie(e.target.value)}
              placeholder="粘贴您的美团Cookie（格式：key1=value1; key2=value2）"
              rows={6}
            />
          </div>

          <div style={{ marginTop: 16 }}>
            <button className="btn" onClick={handleSubmitAuth} disabled={loading}>
              {loading ? "授权中..." : "提交授权"}
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (step === "consent") {
    return (
      <div className="page">
        <div className="card">
          <h1>订单信息授权</h1>
          {userInfo && (
            <div style={{ marginBottom: 16, padding: 12, background: "#f0f9ff", borderRadius: 8 }}>
              <p>欢迎，<strong>{userInfo.username}</strong>！</p>
              {userInfo.avatarUrl && (
                <img src={userInfo.avatarUrl} alt="头像" style={{ width: 50, height: 50, borderRadius: "50%" }} />
              )}
            </div>
          )}

          {error && <div className="error">❌ {error}</div>}
          {success && <div className="success">✅ {success}</div>}

          <div style={{ marginTop: 24 }}>
            <p>为了提供更好的推荐服务，我们需要分析您的历史订单数据。</p>
            <p style={{ fontSize: 13, color: "#666" }}>
              我们将使用您的订单数据来分析：
              <br />• 您的口味偏好（甜度、辣度、咸度）
              <br />• 您喜欢的菜系
              <br />• 您的消费水平
              <br />• 您常去的区域
            </p>

            <div style={{ marginTop: 16 }}>
              <label style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 12 }}>
                <input
                  type="radio"
                  name="consent"
                  value="true"
                  checked={orderConsent === true}
                  onChange={() => setOrderConsent(true)}
                />
                <span>同意获取我的历史订单信息</span>
              </label>
              <label style={{ display: "flex", alignItems: "center", gap: 8 }}>
                <input
                  type="radio"
                  name="consent"
                  value="false"
                  checked={orderConsent === false}
                  onChange={() => setOrderConsent(false)}
                />
                <span>暂不同意（仍可加入团队，但推荐准确性可能降低）</span>
              </label>
            </div>
          </div>

          <div style={{ marginTop: 24 }}>
            <button className="btn" onClick={handleSubmitConsent} disabled={loading || orderConsent === null}>
              {loading ? "确认中..." : "确认"}
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (step === "complete") {
    return (
      <div className="page">
        <div className="card">
          <h1>完成授权</h1>
          {error && <div className="error">❌ {error}</div>}
          {success && <div className="success">✅ {success}</div>}

          <div style={{ marginTop: 24 }}>
            <p>授权流程已完成！</p>
            <p>点击下方按钮完成加入团队。</p>
          </div>

          <div style={{ marginTop: 24 }}>
            <button className="btn" onClick={handleComplete} disabled={loading}>
              {loading ? "处理中..." : "完成并加入团队"}
            </button>
          </div>
        </div>
      </div>
    );
  }

  return null;
}

