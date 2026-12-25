/**
 * Smart Banking & Financial Management System - Shared API & UI Core
 */

const SmartBankAPI = (() => {
  // Automatically connect to configured backend, same origin when served by Spring Boot,
  // or fallback to http://localhost:8080/api when opened via Live Server / file:// / static hosting
  const origin = window.location.origin;
  const metaApi = document.querySelector('meta[name="smartbank-api-base"]');
  const configuredApi = window.SMARTBANK_API_BASE || (metaApi && metaApi.content ? metaApi.content.trim() : '');
  const staticDevPorts = [':5500', ':5501', ':3000', ':5173', ':4200'];
  const isStaticHost = !origin || origin === 'null' || window.location.protocol === 'file:'
    || staticDevPorts.some(p => origin.includes(p)) || origin.includes('github.io');
  const API_BASE = 'https://smart-banking-system-ezos.onrender.com/api';;

  const TOKEN_KEY = 'sb_auth_token';
  const USER_KEY = 'sb_auth_user';

  function getToken() {
    return sessionStorage.getItem(TOKEN_KEY);
  }

  function getUser() {
    try {
      const raw = sessionStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setSession(token, user) {
    sessionStorage.setItem(TOKEN_KEY, token);
    sessionStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function clearSession() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
  }

  async function request(path, options = {}) {
    const token = getToken();
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    let res;
    try {
      res = await fetch(`${API_BASE}${path}`, {
        method: options.method || 'GET',
        headers,
        body: options.body ? JSON.stringify(options.body) : undefined
      });
    } catch {
      throw new Error(`Unable to reach SmartBank server (${API_BASE}). Please verify the backend server and MySQL are running.`);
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
      if (res) return res;
    }
    return request(path);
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

  async function logout() {
    try {
      await request('/auth/logout', { method: 'POST' });
    } catch {
      // Ignore network errors on logout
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

    return user;
  }

  return {
    API_BASE,
    getToken,
    getUser,
    setSession,
    clearSession,
    request,
    consumePrefetch,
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
