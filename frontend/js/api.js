/**
 * Smart Banking & Financial Management System - Shared API & UI Core
 */

const SmartBankAPI = (() => {
  // Automatically use same-origin / localhost backend locally, and Render backend on Vercel / GitHub Pages
  const RENDER_API_BASE = 'https://smart-banking-system-ezos.onrender.com/api';
  const origin = window.location.origin;
  const metaApi = document.querySelector('meta[name="smartbank-api-base"]');
  const configuredApi = window.SMARTBANK_API_BASE || (metaApi && metaApi.content ? metaApi.content.trim() : '');
  const staticDevPorts = [':5500', ':5501', ':3000', ':5173', ':4200'];
  const isLocalFile = !origin || origin === 'null' || window.location.protocol === 'file:';
  const isStaticDevPort = staticDevPorts.some(p => origin.includes(p));
  const isStaticProdHost = origin.includes('github.io') || origin.includes('vercel.app');
  const API_BASE = configuredApi || (
    (isLocalFile || isStaticDevPort) ? 'http://localhost:8080/api'
    : isStaticProdHost ? RENDER_API_BASE
    : `${origin}/api`
  );

  const TOKEN_KEY = 'sb_auth_token';
  const USER_KEY = 'sb_auth_user';
  const CACHE_PREFIX = 'sb_api_cache_';
  const CACHE_TTL_MS = 180000;
  const loadedScripts = {};
  const prefetchedUrls = new Set();
  const inFlightRequests = {};
  const lastWarmedAt = {};

  function getToken() {
    return sessionStorage.getItem(TOKEN_KEY);
  }

  function getTokenUid() {
    const t = getToken();
    return t ? t.slice(-12) : '';
  }

  function getUser() {
    try {
      const raw = sessionStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function clearApiCache() {
    try {
      for (let i = sessionStorage.length - 1; i >= 0; i--) {
        const k = sessionStorage.key(i);
        if (k && k.startsWith(CACHE_PREFIX)) {
          sessionStorage.removeItem(k);
        }
      }
    } catch {
      // Ignore storage errors
    }
  }

  function getCachedEntry(path) {
    try {
      const uid = getTokenUid();
      if (!uid) return null;
      const rawItem = sessionStorage.getItem(CACHE_PREFIX + path);
      if (!rawItem) return null;
      const parsed = JSON.parse(rawItem);
      if (!parsed || parsed.uid !== uid || (Date.now() - parsed.ts) > CACHE_TTL_MS) {
        sessionStorage.removeItem(CACHE_PREFIX + path);
        return null;
      }
      return parsed;
    } catch {
      return null;
    }
  }

  function setCachedEntry(path, data) {
    try {
      const uid = getTokenUid();
      if (!uid) return;
      const serialized = JSON.stringify(data);
      sessionStorage.setItem(CACHE_PREFIX + path, JSON.stringify({
        uid,
        ts: Date.now(),
        raw: serialized,
        data
      }));
    } catch {
      // Ignore quota / storage errors
    }
  }

  function setSession(token, user) {
    clearApiCache();
    sessionStorage.setItem(TOKEN_KEY, token);
    sessionStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function clearSession() {
    clearApiCache();
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
  }

  function warmUpBackend() {
    if (!API_BASE.startsWith('http') || API_BASE.startsWith(origin)) return;
    try {
      const targetOrigin = new URL(API_BASE).origin;
      if (!document.querySelector(`link[rel="preconnect"][href="${targetOrigin}"]`)) {
        const link = document.createElement('link');
        link.rel = 'preconnect';
        link.href = targetOrigin;
        link.crossOrigin = 'anonymous';
        document.head.appendChild(link);
      }
      const lastPing = Number(sessionStorage.getItem('sb_warmup_ts') || 0);
      if (Date.now() - lastPing > 45000) {
        sessionStorage.setItem('sb_warmup_ts', String(Date.now()));
        fetch(`${API_BASE}/health`, { method: 'GET', cache: 'no-store' }).catch(() => {});
      }
    } catch {
      // Ignore warm-up errors
    }
  }

  warmUpBackend();

  function loadScript(src) {
    if (loadedScripts[src]) return loadedScripts[src];
    const existing = document.querySelector(`script[src="${src}"]`);
    if (existing) {
      loadedScripts[src] = Promise.resolve();
      return loadedScripts[src];
    }
    loadedScripts[src] = new Promise((resolve, reject) => {
      const s = document.createElement('script');
      s.src = src;
      s.async = true;
      s.onload = () => resolve();
      s.onerror = () => {
        delete loadedScripts[src];
        reject(new Error(`Failed to load script: ${src}`));
      };
      document.head.appendChild(s);
    });
    return loadedScripts[src];
  }

  async function request(path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    if (method !== 'GET') {
      clearApiCache();
    }

    const token = getToken();
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const controller = typeof AbortController !== 'undefined' ? new AbortController() : null;
    const timeoutMs = options.timeoutMs || (path.startsWith('/auth/') ? 65000 : 25000);
    const timeoutId = controller ? setTimeout(() => controller.abort(), timeoutMs) : null;

    let res;
    try {
      res = await fetch(`${API_BASE}${path}`, {
        method,
        headers,
        body: options.body ? JSON.stringify(options.body) : undefined,
        signal: controller ? controller.signal : undefined
      });
    } catch (err) {
      if (err && err.name === 'AbortError') {
        throw new Error('Server request timed out. If the server is waking up, please retry in a moment.');
      }
      throw new Error(`Unable to reach SmartBank server (${API_BASE}). Please verify the backend server is running.`);
    } finally {
      if (timeoutId) clearTimeout(timeoutId);
    }

    if (res.status === 401 && !path.startsWith('/auth/')) {
      clearSession();
      window.location.href = 'login.html?expired=1';
      throw new Error('Session expired. Please log in again.');
    }

    if (res.status === 204) {
      return null;
    }

    const contentType = res.headers.get('content-type') || '';
    const data = contentType.includes('application/json') ? await res.json() : await res.text();

    if (!res.ok) {
      const message = (data && data.message) ? data.message : `Request failed (${res.status})`;
      const err = new Error(message);
      err.status = res.status;
      err.data = data;
      throw err;
    }
    return data;
  }

  async function consumePrefetch(path) {
    if (window.__sbPrefetch && window.__sbPrefetch.path === path && window.__sbPrefetch.promise) {
      const p = window.__sbPrefetch.promise;
      delete window.__sbPrefetch;
      const res = await p;
      if (res) {
        setCachedEntry(path, res);
        return res;
      }
    }
    if (inFlightRequests[path]) {
      return inFlightRequests[path];
    }
    const p = request(path).then(data => {
      setCachedEntry(path, data);
      delete inFlightRequests[path];
      return data;
    }).catch(err => {
      delete inFlightRequests[path];
      throw err;
    });
    inFlightRequests[path] = p;
    return p;
  }

  async function fetchFast(path, onData) {
    const cached = getCachedEntry(path);
    let lastRaw = null;
    if (cached) {
      lastRaw = cached.raw;
      try {
        onData(cached.data, true);
      } catch {
        // Continue to fresh fetch even if cached render throws
      }
    }

    try {
      const fresh = await consumePrefetch(path);
      const freshRaw = JSON.stringify(fresh);
      if (freshRaw !== lastRaw) {
        onData(fresh, false);
      }
      return fresh;
    } catch (err) {
      if (!cached) {
        throw err;
      }
      return cached.data;
    }
  }

  function warmEndpoint(path) {
    const now = Date.now();
    if (lastWarmedAt[path] && (now - lastWarmedAt[path]) < 10000) return;
    lastWarmedAt[path] = now;
    if (getToken() && !inFlightRequests[path]) {
      consumePrefetch(path).catch(() => {});
    }
  }

  function prefetchRoute(href) {
    if (!href) return;
    const cleanHref = href.split('#')[0].split('?')[0];
    if (!cleanHref.endsWith('.html')) return;
    if (!prefetchedUrls.has(cleanHref)) {
      prefetchedUrls.add(cleanHref);
      const link = document.createElement('link');
      link.rel = 'prefetch';
      link.href = cleanHref;
      link.as = 'document';
      document.head.appendChild(link);
    }
    const today = new Date();
    const pad = (n) => String(n).padStart(2, '0');
    const todayStr = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-${pad(today.getDate())}`;
    const monthStartStr = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-01`;

    if (cleanHref === 'dashboard.html') {
      warmEndpoint('/dashboard');
    } else if (cleanHref === 'accounts.html') {
      warmEndpoint('/accounts');
      warmEndpoint('/complaints');
    } else if (cleanHref === 'transactions.html') {
      warmEndpoint('/accounts');
      warmEndpoint('/transactions?');
    } else if (cleanHref === 'expenses.html') {
      warmEndpoint('/finance/expenses');
      warmEndpoint('/finance/income');
    } else if (cleanHref === 'budgets.html') {
      warmEndpoint(`/budgets?month=${today.getMonth() + 1}&year=${today.getFullYear()}`);
    } else if (cleanHref === 'savings.html') {
      warmEndpoint('/savings');
      warmEndpoint('/accounts');
    } else if (cleanHref === 'reports.html') {
      warmEndpoint(`/reports?startDate=${monthStartStr}&endDate=${todayStr}`);
    } else if (cleanHref === 'admin.html') {
      warmEndpoint('/admin/stats');
    }
  }

  function seedFromDashboard(data) {
    if (!data || !getToken()) return;
    const now = new Date();
    const budgetPath = `/budgets?month=${now.getMonth() + 1}&year=${now.getFullYear()}`;
    if (Array.isArray(data.accounts)) setCachedEntry('/accounts', data.accounts);
    if (Array.isArray(data.budgets)) setCachedEntry(budgetPath, data.budgets);
    if (Array.isArray(data.savingsGoals)) setCachedEntry('/savings', data.savingsGoals);
  }

  function warmUserPages() {
    const user = getUser();
    if (!user || !getToken() || user.role === 'ROLE_ADMIN') return;
    try {
      const uid = getTokenUid();
      const key = `sb_pages_warmed_${uid}`;
      const prev = Number(sessionStorage.getItem(key) || 0);
      if (Date.now() - prev < 60000) return;
      sessionStorage.setItem(key, String(Date.now()));
    } catch {
      // Ignore storage errors
    }

    const pages = ['accounts.html', 'transactions.html', 'expenses.html', 'budgets.html', 'savings.html', 'reports.html'];
    pages.forEach(p => {
      if (!prefetchedUrls.has(p)) {
        prefetchedUrls.add(p);
        const link = document.createElement('link');
        link.rel = 'prefetch';
        link.href = p;
        link.as = 'document';
        document.head.appendChild(link);
      }
    });

    const today = new Date();
    const pad = (n) => String(n).padStart(2, '0');
    const todayStr = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-${pad(today.getDate())}`;
    const monthStartStr = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-01`;
    const endpoints = [
      '/complaints',
      '/transactions?',
      '/finance/income',
      '/finance/expenses',
      '/finance/summary',
      `/reports?startDate=${monthStartStr}&endDate=${todayStr}`
    ];
    endpoints.forEach(ep => {
      if (!getCachedEntry(ep)) warmEndpoint(ep);
    });
  }

  async function downloadFile(path, filename) {
    const token = getToken();
    const res = await fetch(`${API_BASE}${path}`, {
      headers: token ? { 'Authorization': `Bearer ${token}` } : {}
    });
    if (!res.ok) {
      throw new Error('Failed to download report.');
    }
    const blob = await res.blob();
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
  }

  function requireAuth(requiredRole = null) {
    const token = getToken();
    const user = getUser();
    if (!token || !user) {
      window.location.href = requiredRole === 'ROLE_ADMIN' ? 'login.html?portal=admin' : 'login.html';
      return null;
    }
    if (requiredRole && user.role !== requiredRole) {
      window.location.href = user.role === 'ROLE_ADMIN' ? 'admin.html' : 'dashboard.html';
      return null;
    }
    return user;
  }

  function logout() {
    const token = getToken();
    if (token) {
      try {
        fetch(`${API_BASE}/auth/logout`, {
          method: 'POST',
          keepalive: true,
          headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${token}` }
        }).catch(() => {});
      } catch {
        // Ignore network errors on logout
      }
    }
    clearSession();
    window.location.href = 'login.html';
  }

  function formatCurrency(val) {
    const num = Number(val || 0);
    return '₹' + num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  }

  function formatDate(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    if (isNaN(d.getTime())) return iso;
    return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  function formatDateTime(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    if (isNaN(d.getTime())) return iso;
    return d.toLocaleString('en-IN', {
      day: '2-digit', month: 'short', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }

  function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function ensureToastContainer() {
    let el = document.getElementById('sb-toast-container');
    if (!el) {
      el = document.createElement('div');
      el.id = 'sb-toast-container';
      el.className = 'toast-container';
      document.body.appendChild(el);
    }
    return el;
  }

  function showToast(message, type = 'success') {
    const container = ensureToastContainer();
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    const icon = type === 'success' ? 'bi-check-circle-fill text-success'
      : type === 'error' ? 'bi-x-circle-fill text-danger'
      : 'bi-exclamation-triangle-fill text-warning';
    toast.innerHTML = `
      <i class="bi ${icon}" style="font-size:1.15rem;margin-top:2px;"></i>
      <div style="flex:1;">${escapeHtml(message)}</div>
    `;
    container.appendChild(toast);
    setTimeout(() => {
      toast.style.opacity = '0';
      toast.style.transform = 'translateX(20px)';
      toast.style.transition = 'all 0.25s ease';
      setTimeout(() => toast.remove(), 260);
    }, 3800);
  }

  function confirmDialog({ title = 'Confirm Action', message = 'Are you sure?', confirmText = 'Confirm', danger = true } = {}) {
    return new Promise((resolve) => {
      let backdrop = document.getElementById('sb-confirm-modal');
      if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.id = 'sb-confirm-modal';
        backdrop.className = 'modal-backdrop';
        backdrop.innerHTML = `
          <div class="modal-card" style="max-width:420px;">
            <div class="modal-header">
              <h3 id="sb-confirm-title" style="font-size:1.05rem;"></h3>
              <button type="button" class="btn btn-sm btn-outline" id="sb-confirm-close"><i class="bi bi-x-lg"></i></button>
            </div>
            <div class="modal-body">
              <p id="sb-confirm-msg" style="color:var(--slate-600);font-size:0.94rem;"></p>
            </div>
            <div class="modal-footer">
              <button type="button" class="btn btn-outline btn-sm" id="sb-confirm-cancel">Cancel</button>
              <button type="button" class="btn btn-sm" id="sb-confirm-ok"></button>
            </div>
          </div>`;
        document.body.appendChild(backdrop);
      }

      document.getElementById('sb-confirm-title').textContent = title;
      document.getElementById('sb-confirm-msg').textContent = message;
      const okBtn = document.getElementById('sb-confirm-ok');
      okBtn.textContent = confirmText;
      okBtn.className = `btn btn-sm ${danger ? 'btn-danger' : 'btn-primary'}`;

      const cleanup = (result) => {
        backdrop.classList.remove('open');
        resolve(result);
      };

      document.getElementById('sb-confirm-cancel').onclick = () => cleanup(false);
      document.getElementById('sb-confirm-close').onclick = () => cleanup(false);
      okBtn.onclick = () => cleanup(true);
      backdrop.classList.add('open');
    });
  }

  function initAppShell(activeKey, title, subtitle) {
    const user = requireAuth(activeKey === 'admin' ? 'ROLE_ADMIN' : null);
    if (!user) return null;

    const isAdmin = user.role === 'ROLE_ADMIN';
    const userNav = [
      { key: 'dashboard', href: 'dashboard.html', icon: 'bi-grid-1x2-fill', label: 'Dashboard' },
      { key: 'accounts', href: 'accounts.html', icon: 'bi-bank2', label: 'Accounts & Cards' },
      { key: 'transactions', href: 'transactions.html', icon: 'bi-arrow-left-right', label: 'Transactions' },
      { key: 'expenses', href: 'expenses.html', icon: 'bi-wallet2', label: 'Income & Expenses' },
      { key: 'budgets', href: 'budgets.html', icon: 'bi-pie-chart-fill', label: 'Monthly Budgets' },
      { key: 'savings', href: 'savings.html', icon: 'bi-piggy-bank-fill', label: 'Savings Goals' },
      { key: 'reports', href: 'reports.html', icon: 'bi-bar-chart-line-fill', label: 'Reports & Analytics' }
    ];

    const navItemsHtml = isAdmin
      ? `<div class="sidebar-section-label">Administration</div>
         <a class="nav-item ${activeKey === 'admin' ? 'active' : ''}" href="admin.html"><i class="bi bi-shield-lock-fill"></i><span>Admin Console</span></a>`
      : `<div class="sidebar-section-label">Banking & Finance</div>
         ${userNav.map(n => `
           <a class="nav-item ${activeKey === n.key ? 'active' : ''}" href="${n.href}">
             <i class="bi ${n.icon}"></i><span>${n.label}</span>
           </a>`).join('')}`;

    const initials = (user.fullName || 'U').split(' ').map(s => s[0]).join('').substring(0, 2).toUpperCase();

    const sidebarEl = document.getElementById('app-sidebar');
    if (sidebarEl) {
      sidebarEl.innerHTML = `
        <div class="sidebar-header">
          <a href="home.html" class="brand-lockup">
            <img src="assets/logo.svg" alt="SmartBank Logo" />
            <div>
              <div class="brand-title">SmartBank</div>
              <div class="brand-sub">FinTech Suite</div>
            </div>
          </a>
          <button type="button" id="sb-sidebar-close" class="sidebar-close-btn" aria-label="Close navigation"><i class="bi bi-x-lg"></i></button>
        </div>
        <nav class="sidebar-nav">
          ${navItemsHtml}
          <div class="sidebar-section-label">Quick Links</div>
          <a class="nav-item" href="home.html"><i class="bi bi-house-door"></i><span>Landing Page</span></a>
        </nav>
        <div class="sidebar-footer">
          <div class="demo-pill"><i class="bi bi-shield-check"></i> SmartBank Secure Session</div>
          <button type="button" id="sb-logout-btn" class="btn btn-glass" style="width:100%;">
            <i class="bi bi-box-arrow-right"></i> Logout
          </button>
        </div>`;
    }

    const topbarEl = document.getElementById('app-topbar');
    if (topbarEl) {
      topbarEl.innerHTML = `
        <div class="topbar-left">
          <button type="button" id="sb-sidebar-toggle" class="sidebar-toggle-btn" aria-label="Toggle navigation">
            <i class="bi bi-list"></i>
          </button>
          <div>
            <div class="page-title">${escapeHtml(title)}</div>
            <div class="page-subtitle">${escapeHtml(subtitle)}</div>
          </div>
        </div>
        <div class="topbar-right">
          <div class="user-chip">
            <div class="user-avatar">${escapeHtml(initials)}</div>
            <div style="line-height:1.2;">
              <div style="font-size:0.84rem;font-weight:700;color:var(--navy-900);">${escapeHtml(user.fullName)}</div>
              <div style="font-size:0.72rem;color:var(--slate-500);">${user.role === 'ROLE_ADMIN' ? 'Administrator' : 'Customer'}</div>
            </div>
          </div>
        </div>`;
    }

    const logoutBtn = document.getElementById('sb-logout-btn');
    if (logoutBtn) logoutBtn.addEventListener('click', logout);

    const toggleBtn = document.getElementById('sb-sidebar-toggle');
    const closeBtn = document.getElementById('sb-sidebar-close');
    let backdropEl = document.getElementById('sb-sidebar-backdrop');
    if (!backdropEl && sidebarEl) {
      backdropEl = document.createElement('div');
      backdropEl.id = 'sb-sidebar-backdrop';
      backdropEl.className = 'sidebar-backdrop';
      document.body.appendChild(backdropEl);
    }
    const closeDrawer = () => {
      if (sidebarEl) sidebarEl.classList.remove('open');
      if (backdropEl) backdropEl.classList.remove('open');
    };
    if (toggleBtn && sidebarEl) {
      toggleBtn.addEventListener('click', () => {
        const opening = !sidebarEl.classList.contains('open');
        sidebarEl.classList.toggle('open', opening);
        if (backdropEl) backdropEl.classList.toggle('open', opening);
      });
    }
    if (closeBtn) closeBtn.addEventListener('click', closeDrawer);
    if (backdropEl) backdropEl.addEventListener('click', closeDrawer);

    // Prefetch target documents & API payloads on pointer/touch intent
    const bindPrefetch = (root) => {
      if (!root) return;
      const onIntent = (e) => {
        const a = e.target && e.target.closest ? e.target.closest('a[href]') : null;
        if (a) prefetchRoute(a.getAttribute('href'));
      };
      root.addEventListener('pointerover', onIntent, { passive: true });
      root.addEventListener('touchstart', onIntent, { passive: true });
      root.addEventListener('focusin', onIntent, { passive: true });
    };
    bindPrefetch(sidebarEl);
    bindPrefetch(document.querySelector('.main-workspace'));

    return user;
  }

  return {
    API_BASE,
    getToken,
    getUser,
    setSession,
    clearSession,
    loadScript,
    request,
    consumePrefetch,
    fetchFast,
    prefetchRoute,
    seedFromDashboard,
    warmUserPages,
    downloadFile,
    requireAuth,
    logout,
    formatCurrency,
    formatDate,
    formatDateTime,
    escapeHtml,
    showToast,
    confirmDialog,
    initAppShell
  };
})();
