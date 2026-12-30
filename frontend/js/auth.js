document.addEventListener('DOMContentLoaded', () => {
  const scheduleBg = window.requestIdleCallback || ((fn) => setTimeout(fn, 80));
  scheduleBg(() => {
    if (typeof SmartBank3D !== 'undefined') {
      SmartBank3D.initAmbientMesh('ambient-bg-canvas');
    }
  });

  const params = new URLSearchParams(window.location.search);
  let isAdminPortal = params.get('portal') === 'admin';

  const errorBox = document.getElementById('auth-error-box');
  const showError = (msg) => {
    if (!errorBox) return;
    errorBox.textContent = msg;
    errorBox.style.display = 'flex';
  };
  const hideError = () => {
    if (errorBox) errorBox.style.display = 'none';
  };

  if (params.get('expired') === '1') {
    SmartBankAPI.showToast('Your session expired. Please sign in again.', 'warning');
  }

  // Login Page Logic
  const loginForm = document.getElementById('login-form');
  if (loginForm) {
    const tabCustomer = document.getElementById('tab-customer-login');
    const tabAdmin = document.getElementById('tab-admin-login');

    const updatePortalTabs = () => {
      if (isAdminPortal) {
        tabAdmin.classList.add('active');
        tabCustomer.classList.remove('active');
      } else {
        tabCustomer.classList.add('active');
        tabAdmin.classList.remove('active');
      }
    };
    updatePortalTabs();

    tabCustomer.addEventListener('click', () => { isAdminPortal = false; hideError(); updatePortalTabs(); });
    tabAdmin.addEventListener('click', () => { isAdminPortal = true; hideError(); updatePortalTabs(); });

    document.getElementById('fill-demo-user').addEventListener('click', () => {
      isAdminPortal = false;
      updatePortalTabs();
      document.getElementById('login-email').value = 'aarav@smartbank.demo';
      document.getElementById('login-password').value = 'Demo@123';
    });

    document.getElementById('fill-demo-admin').addEventListener('click', () => {
      isAdminPortal = true;
      updatePortalTabs();
      document.getElementById('login-email').value = 'admin@smartbank.demo';
      document.getElementById('login-password').value = 'Admin@123';
    });

    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      hideError();
      const btn = document.getElementById('login-submit-btn');
      btn.disabled = true;
      btn.innerHTML = 'Signing In...';
      const slowHintTimer = setTimeout(() => {
        if (btn.disabled) btn.innerHTML = 'Connecting to server...';
      }, 2200);

      try {
        const email = document.getElementById('login-email').value.trim();
        const password = document.getElementById('login-password').value;
        const endpoint = isAdminPortal ? '/auth/admin/login' : '/auth/login';
        const res = await SmartBankAPI.request(endpoint, {
          method: 'POST',
          body: { email, password }
        });
        SmartBankAPI.setSession(res.token, res.user);
        window.location.href = res.user.role === 'ROLE_ADMIN' ? 'admin.html' : 'dashboard.html';
      } catch (err) {
        showError(err.message || 'Login failed. Please check your credentials.');
      } finally {
        clearTimeout(slowHintTimer);
        btn.disabled = false;
        btn.innerHTML = 'Sign In <i class="bi bi-box-arrow-in-right"></i>';
      }
    });
  }

  // Register Page Logic
  const registerForm = document.getElementById('register-form');
  if (registerForm) {
    registerForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      hideError();

      const fullName = document.getElementById('reg-fullname').value.trim();
      const email = document.getElementById('reg-email').value.trim();
      const phone = document.getElementById('reg-phone').value.trim();
      const password = document.getElementById('reg-password').value;
      const confirmPassword = document.getElementById('reg-confirm').value;

      if (password !== confirmPassword) {
        showError('Password and Confirm Password do not match.');
        return;
      }

      const btn = document.getElementById('register-submit-btn');
      btn.disabled = true;
      btn.innerHTML = 'Creating Account...';
      const slowHintTimer = setTimeout(() => {
        if (btn.disabled) btn.innerHTML = 'Connecting to server...';
      }, 2200);

      try {
        const res = await SmartBankAPI.request('/auth/register', {
          method: 'POST',
          body: { fullName, email, phone, password, confirmPassword }
        });
        SmartBankAPI.setSession(res.token, res.user);
        window.location.href = 'dashboard.html';
      } catch (err) {
        showError(err.message || 'Registration failed.');
      } finally {
        clearTimeout(slowHintTimer);
        btn.disabled = false;
        btn.innerHTML = 'Create SmartBank Account <i class="bi bi-person-plus-fill"></i>';
      }
    });
  }
});
