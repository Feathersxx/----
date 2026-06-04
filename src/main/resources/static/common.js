(function () {
  const TOKEN_KEY = "jwt_token";
  const LAST_LOGIN_KEY = "last_login_info";

  function getToken() {
    return localStorage.getItem(TOKEN_KEY);
  }

  function setToken(token) {
    localStorage.setItem(TOKEN_KEY, token);
  }

  function setLastLoginInfo(data) {
    localStorage.setItem(LAST_LOGIN_KEY, JSON.stringify(data || {}));
  }

  function getLastLoginInfo() {
    try {
      return JSON.parse(localStorage.getItem(LAST_LOGIN_KEY) || "{}");
    } catch (e) {
      return {};
    }
  }

  function clearAuth() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(LAST_LOGIN_KEY);
  }

  function getErrorMessage(payload, fallback, status) {
    if (payload && typeof payload === "object") {
      const parts = [];
      if (payload.message) {
        parts.push(payload.message);
      }
      if (payload.data && payload.data.reason) {
        parts.push("reason: " + payload.data.reason);
      }
      if (payload.data && payload.data.error) {
        parts.push("error: " + payload.data.error);
      }
      if (parts.length > 0) {
        return parts.join(" | ");
      }
    }
    return "HTTP " + status + ": " + (fallback || "Request failed");
  }

  async function apiFetch(path, options) {
    const opts = Object.assign({ method: "GET" }, options || {});
    const headers = Object.assign({}, opts.headers || {});
    const body = opts.body;
    const token = getToken();
    headers["Accept"] = "application/json";
    if (token) {
      headers["Authorization"] = "Bearer " + token;
    }
    if (body && !(body instanceof FormData)) {
      headers["Content-Type"] = "application/json";
    }

    const response = await fetch(path, Object.assign({}, opts, { headers }));
    const text = await response.text();
    let payload = null;
    if (text) {
      try {
        payload = JSON.parse(text);
      } catch (e) {
        payload = { message: text };
      }
    }

    if (!response.ok || (payload && payload.success === false)) {
      const message = getErrorMessage(payload, response.statusText, response.status);
      const err = new Error(message);
      err.status = response.status;
      err.payload = payload;
      if (response.status === 401) {
        clearAuth();
      }
      throw err;
    }

    return payload;
  }

  function ensureLoggedIn() {
    if (!getToken()) {
      window.location.href = "login.html";
      return false;
    }
    return true;
  }

  function logout() {
    clearAuth();
    window.location.href = "login.html";
  }

  function byId(id) {
    return document.getElementById(id);
  }

  function showStatus(el, text, isError) {
    if (!el) return;
    if (!text) {
      el.style.display = "none";
      el.textContent = "";
      el.className = "status";
      return;
    }
    el.style.display = "block";
    el.textContent = text;
    el.className = "status " + (isError ? "err" : "ok");
  }

  function formatJson(value) {
    if (value === null || value === undefined) {
      return "";
    }
    if (typeof value === "string") {
      try {
        const parsed = JSON.parse(value);
        return JSON.stringify(parsed, null, 2);
      } catch (e) {
        return value;
      }
    }
    return JSON.stringify(value, null, 2);
  }

  window.App = {
    apiFetch,
    byId,
    clearAuth,
    ensureLoggedIn,
    formatJson,
    getLastLoginInfo,
    getToken,
    logout,
    setLastLoginInfo,
    setToken,
    showStatus
  };
})();
