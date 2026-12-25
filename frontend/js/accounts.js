document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('accounts', 'Accounts & Virtual Cards', 'Manage your simulated bank accounts and view virtual card previews');
  if (!user) return;

  let accounts = [];
  let revealNumbers = false;

  const renderCard3D = (acc) => {
    if (!acc) return;
    SmartBank3D.initInteractiveCard3D('accounts-3d-card', {
      accountType: acc.accountType,
      maskedNumber: revealNumbers ? acc.accountNumber : acc.maskedAccountNumber,
      holderName: acc.ownerName,
      balanceText: SmartBankAPI.formatCurrency(acc.balance)
    });
  };

  const renderAccounts = () => {
    const grid = document.getElementById('accounts-grid');
    const select = document.getElementById('card-account-select');

    if (!accounts.length) {
      grid.innerHTML = `<div class="empty-state"><p>No bank accounts found.</p></div>`;
      select.innerHTML = '';
      return;
    }

    select.innerHTML = accounts.map((a, i) =>
      `<option value="${i}">${a.accountType} (${a.maskedAccountNumber})</option>`
    ).join('');

    renderCard3D(accounts[0]);

    grid.innerHTML = accounts.map(a => {
      const statusBadge = a.status === 'ACTIVE' ? 'badge-success'
        : a.status === 'FROZEN' ? 'badge-warning' : 'badge-danger';
      const displayNum = revealNumbers ? a.accountNumber : a.maskedAccountNumber;
      return `
        <div class="kpi-card" style="margin-bottom:0;">
          <div class="kpi-top">
            <span class="badge badge-teal">${SmartBankAPI.escapeHtml(a.accountType)}</span>
            <span class="badge ${statusBadge}">${SmartBankAPI.escapeHtml(a.status)}</span>
          </div>
          <div class="mono" style="font-size:1.05rem;font-weight:600;color:var(--navy-900);margin-bottom:10px;">
            ${SmartBankAPI.escapeHtml(displayNum)}
          </div>
          <div style="font-size:0.78rem;color:var(--slate-500);">Available Balance</div>
          <div class="kpi-value" style="color:var(--teal-600);margin-bottom:10px;">${SmartBankAPI.formatCurrency(a.balance)}</div>
          <div style="display:flex;justify-content:space-between;align-items:center;font-size:0.78rem;color:var(--slate-500);border-top:1px solid var(--slate-100);padding-top:10px;">
            <span>Opened ${SmartBankAPI.formatDate(a.createdAt)}</span>
            <a href="transactions.html" style="color:var(--teal-600);font-weight:600;">Transact &rarr;</a>
          </div>
        </div>`;
    }).join('');
  };

  const loadAccounts = async () => {
    try {
      await SmartBankAPI.fetchFast('/accounts', (data) => {
        accounts = data || [];
        renderAccounts();
      });
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  };

  const loadComplaints = async () => {
    const wrap = document.getElementById('my-complaints-wrap');
    try {
      await SmartBankAPI.fetchFast('/complaints', (list) => {
        if (!list.length) {
          wrap.innerHTML = `<div class="empty-state"><p>You have not raised any support complaints.</p></div>`;
          return;
        }
        wrap.innerHTML = `
          <table class="data-table">
            <thead>
              <tr><th>ID</th><th>Subject</th><th>Description</th><th>Status</th><th>Submitted</th></tr>
            </thead>
            <tbody>
              ${list.map(c => {
                const cls = c.status === 'RESOLVED' || c.status === 'CLOSED' ? 'badge-success'
                  : c.status === 'IN_PROGRESS' ? 'badge-info' : 'badge-warning';
                return `
                  <tr>
                    <td class="mono">#${c.id}</td>
                    <td style="font-weight:600;">${SmartBankAPI.escapeHtml(c.subject)}</td>
                    <td style="max-width:340px;">${SmartBankAPI.escapeHtml(c.description)}</td>
                    <td><span class="badge ${cls}">${SmartBankAPI.escapeHtml(c.status)}</span></td>
                    <td>${SmartBankAPI.formatDateTime(c.createdAt)}</td>
                  </tr>`;
              }).join('')}
            </tbody>
          </table>`;
      });
    } catch (err) {
      wrap.innerHTML = `<div class="empty-state"><p>Unable to load support tickets.</p></div>`;
    }
  };

  document.getElementById('card-account-select').addEventListener('change', (e) => {
    const idx = Number(e.target.value);
    if (accounts[idx]) renderCard3D(accounts[idx]);
  });

  document.getElementById('toggle-mask-btn').addEventListener('click', (e) => {
    revealNumbers = !revealNumbers;
    e.currentTarget.innerHTML = revealNumbers
      ? '<i class="bi bi-eye-slash"></i> Mask Account Numbers'
      : '<i class="bi bi-eye"></i> Reveal Account Numbers';
    renderAccounts();
  });

  document.getElementById('open-account-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await SmartBankAPI.request('/accounts', {
        method: 'POST',
        body: {
          accountType: document.getElementById('new-acc-type').value,
          initialDeposit: Number(document.getElementById('new-acc-deposit').value || 0)
        }
      });
      SmartBankAPI.showToast('New simulated account opened successfully!', 'success');
      await loadAccounts();
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  const compModal = document.getElementById('acc-complaint-modal');
  const closeComp = () => compModal.classList.remove('open');
  document.getElementById('acc-open-complaint-btn').addEventListener('click', () => compModal.classList.add('open'));
  document.getElementById('acc-close-comp-modal').addEventListener('click', closeComp);
  document.getElementById('acc-cancel-comp-modal').addEventListener('click', closeComp);

  document.getElementById('acc-complaint-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await SmartBankAPI.request('/complaints', {
        method: 'POST',
        body: {
          subject: document.getElementById('acc-comp-subject').value.trim(),
          description: document.getElementById('acc-comp-desc').value.trim()
        }
      });
      SmartBankAPI.showToast('Support ticket submitted!', 'success');
      document.getElementById('acc-complaint-form').reset();
      closeComp();
      await loadComplaints();
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  await Promise.all([loadAccounts(), loadComplaints()]);
});
