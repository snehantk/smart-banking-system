document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('admin', 'Admin Control Center', 'Manage customers, bank accounts, transactions, complaints & system logs');
  if (!user) return;

  // Tabs
  const tabBtns = document.querySelectorAll('[data-adm-tab]');
  const panes = document.querySelectorAll('.adm-pane');
  tabBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.dataset.admTab;
      tabBtns.forEach(b => b.classList.toggle('active', b.dataset.admTab === target));
      panes.forEach(p => { p.style.display = p.id === `adm-pane-${target}` ? 'block' : 'none'; });
    });
  });

  // Modals
  const editUserModal = document.getElementById('adm-edit-user-modal');
  const closeEditUser = () => editUserModal.classList.remove('open');
  document.getElementById('close-adm-user-modal').addEventListener('click', closeEditUser);
  document.getElementById('cancel-adm-user-modal').addEventListener('click', closeEditUser);

  const userAccModal = document.getElementById('adm-user-accounts-modal');
  const closeUserAcc = () => userAccModal.classList.remove('open');
  document.getElementById('close-adm-acc-modal').addEventListener('click', closeUserAcc);
  document.getElementById('ok-adm-acc-modal').addEventListener('click', closeUserAcc);

  const loadStats = async () => {
    await SmartBankAPI.fetchFast('/admin/stats', (s) => {
      if (!s) return;
      document.getElementById('adm-customers').textContent = s.totalCustomers;
      document.getElementById('adm-accounts-sub').textContent = `${s.totalAccounts} total accounts`;
      document.getElementById('adm-liquidity').textContent = SmartBankAPI.formatCurrency(s.totalSystemLiquidity);
      document.getElementById('adm-active-acc').textContent = `${s.activeAccounts} active accounts`;
      document.getElementById('adm-tx-count').textContent = s.totalTransactions;
      document.getElementById('adm-tx-vol').textContent = `Transfers: ${SmartBankAPI.formatCurrency(s.totalTransferVolume)}`;
      document.getElementById('adm-complaints').textContent = s.openComplaints;

      SmartBankCharts.renderCategoryChart('adm-volume-chart', {
        Deposits: s.totalDepositVolume,
        Withdrawals: s.totalWithdrawalVolume,
        Transfers: s.totalTransferVolume
      }, 'pie');

      SmartBankCharts.renderCategoryChart('adm-count-chart', s.transactionCountsByType || {}, 'doughnut');
    });
  };

  let allCustomers = [];
  let allAccounts = [];

  const renderCustomers = () => {
    const q = (document.getElementById('adm-cust-search').value || '').trim().toLowerCase();
    const list = allCustomers.filter(c => !q
      || (c.fullName || '').toLowerCase().includes(q)
      || (c.email || '').toLowerCase().includes(q)
      || (c.phone || '').toLowerCase().includes(q));
    const wrap = document.getElementById('adm-customers-table');
    if (!list.length) {
      wrap.innerHTML = `<div class="empty-state"><p>No matching customers found.</p></div>`;
      return;
    }
    wrap.innerHTML = `
      <table class="data-table">
        <thead><tr><th>ID</th><th>Full Name</th><th>Email</th><th>Phone</th><th>Joined</th><th>Actions</th></tr></thead>
        <tbody>
          ${list.map(c => `
            <tr>
              <td class="mono">#${c.id}</td>
              <td style="font-weight:600;">${SmartBankAPI.escapeHtml(c.fullName)}</td>
              <td>${SmartBankAPI.escapeHtml(c.email)}</td>
              <td class="mono">${SmartBankAPI.escapeHtml(c.phone)}</td>
              <td>${SmartBankAPI.formatDate(c.createdAt)}</td>
              <td style="white-space:nowrap;">
                <button type="button" class="btn btn-sm btn-outline adm-view-acc-btn" data-id="${c.id}" data-name="${SmartBankAPI.escapeHtml(c.fullName)}">Accounts</button>
                <button type="button" class="btn btn-sm btn-navy adm-edit-cust-btn" data-id="${c.id}" data-name="${SmartBankAPI.escapeHtml(c.fullName)}" data-phone="${SmartBankAPI.escapeHtml(c.phone)}">Edit</button>
              </td>
            </tr>`).join('')}
        </tbody>
      </table>`;

    document.querySelectorAll('.adm-edit-cust-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        document.getElementById('adm-edit-user-id').value = btn.dataset.id;
        document.getElementById('adm-edit-fullname').value = btn.dataset.name;
        document.getElementById('adm-edit-phone').value = btn.dataset.phone;
        editUserModal.classList.add('open');
      });
    });

    document.querySelectorAll('.adm-view-acc-btn').forEach(btn => {
      btn.addEventListener('click', async () => {
        try {
          document.getElementById('adm-user-acc-title').textContent = `Accounts for ${btn.dataset.name}`;
          const accs = await SmartBankAPI.request(`/admin/accounts?userId=${btn.dataset.id}`);
          document.getElementById('adm-user-acc-body').innerHTML = accs.length
            ? `<table class="data-table"><thead><tr><th>Account</th><th>Type</th><th>Balance</th><th>Status</th></tr></thead><tbody>
                ${accs.map(a => `<tr><td class="mono">${SmartBankAPI.escapeHtml(a.accountNumber)}</td><td>${SmartBankAPI.escapeHtml(a.accountType)}</td><td class="mono">${SmartBankAPI.formatCurrency(a.balance)}</td><td><span class="badge badge-teal">${SmartBankAPI.escapeHtml(a.status)}</span></td></tr>`).join('')}
              </tbody></table>`
            : '<p>No accounts found for this customer.</p>';
          userAccModal.classList.add('open');
        } catch (err) {
          SmartBankAPI.showToast(err.message, 'error');
        }
      });
    });
  };

  const loadCustomers = async () => {
    await SmartBankAPI.fetchFast('/admin/customers', (data) => {
      allCustomers = data || [];
      renderCustomers();
    });
  };

  const renderAccounts = () => {
    const q = (document.getElementById('adm-acc-search').value || '').trim().toLowerCase();
    const list = allAccounts.filter(a => !q
      || (a.accountNumber || '').toLowerCase().includes(q)
      || (a.ownerName || '').toLowerCase().includes(q)
      || (a.ownerEmail || '').toLowerCase().includes(q)
      || (a.accountType || '').toLowerCase().includes(q));
    const wrap = document.getElementById('adm-accounts-table');
    if (!list.length) {
      wrap.innerHTML = `<div class="empty-state"><p>No matching accounts found.</p></div>`;
      return;
    }
    wrap.innerHTML = `
      <table class="data-table">
        <thead><tr><th>Account #</th><th>Owner</th><th>Type</th><th>Balance</th><th>Status</th><th>Manage Status</th></tr></thead>
        <tbody>
          ${list.map(a => {
            const cls = a.status === 'ACTIVE' ? 'badge-success' : a.status === 'FROZEN' ? 'badge-warning' : 'badge-danger';
            return `
              <tr>
                <td class="mono" style="font-weight:700;">${SmartBankAPI.escapeHtml(a.accountNumber)}</td>
                <td>${SmartBankAPI.escapeHtml(a.ownerName)}<br><small style="color:var(--slate-500);">${SmartBankAPI.escapeHtml(a.ownerEmail)}</small></td>
                <td>${SmartBankAPI.escapeHtml(a.accountType)}</td>
                <td class="mono" style="font-weight:700;">${SmartBankAPI.formatCurrency(a.balance)}</td>
                <td><span class="badge ${cls}">${SmartBankAPI.escapeHtml(a.status)}</span></td>
                <td>
                  <select class="form-control adm-acc-status-sel" data-id="${a.id}" style="padding:5px 8px;font-size:0.82rem;width:auto;">
                    <option value="ACTIVE" ${a.status === 'ACTIVE' ? 'selected' : ''}>ACTIVE</option>
                    <option value="FROZEN" ${a.status === 'FROZEN' ? 'selected' : ''}>FROZEN</option>
                    <option value="CLOSED" ${a.status === 'CLOSED' ? 'selected' : ''}>CLOSED</option>
                  </select>
                </td>
              </tr>`;
          }).join('')}
        </tbody>
      </table>`;

    document.querySelectorAll('.adm-acc-status-sel').forEach(sel => {
      sel.addEventListener('change', async () => {
        try {
          await SmartBankAPI.request(`/admin/accounts/${sel.dataset.id}/status`, {
            method: 'PATCH',
            body: { status: sel.value }
          });
          SmartBankAPI.showToast(`Account status updated to ${sel.value}`, 'success');
          await Promise.all([loadStats(), loadAccounts(), loadLogs()]);
        } catch (err) {
          SmartBankAPI.showToast(err.message, 'error');
        }
      });
    });
  };

  const loadAccounts = async () => {
    await SmartBankAPI.fetchFast('/admin/accounts', (data) => {
      allAccounts = data || [];
      renderAccounts();
    });
  };

  document.getElementById('adm-cust-search').addEventListener('input', renderCustomers);
  document.getElementById('adm-acc-search').addEventListener('input', renderAccounts);

  const loadTransactions = async () => {
    const search = document.getElementById('adm-tx-search').value.trim();
    const type = document.getElementById('adm-tx-type').value;
    const params = new URLSearchParams();
    if (search) params.set('search', search);
    if (type && type !== 'ALL') params.set('type', type);

    const wrap = document.getElementById('adm-transactions-table');
    await SmartBankAPI.fetchFast(`/admin/transactions?${params.toString()}`, (list) => {
      wrap.innerHTML = (list && list.length) ? `
        <table class="data-table">
          <thead><tr><th>Ref</th><th>Type</th><th>Sender</th><th>Receiver</th><th>Amount</th><th>Status</th><th>Date</th></tr></thead>
          <tbody>
            ${list.map(t => `
              <tr>
                <td class="mono">${SmartBankAPI.escapeHtml(t.transactionRef)}</td>
                <td><span class="badge badge-teal">${SmartBankAPI.escapeHtml(t.transactionType)}</span></td>
                <td class="mono">${t.senderAccountNumber || '—'}</td>
                <td class="mono">${t.receiverAccountNumber || '—'}</td>
                <td class="mono" style="font-weight:700;">${SmartBankAPI.formatCurrency(t.amount)}</td>
                <td>${SmartBankAPI.escapeHtml(t.status)}</td>
                <td>${SmartBankAPI.formatDateTime(t.transactionDate)}</td>
              </tr>`).join('')}
          </tbody>
        </table>` : `<div class="empty-state"><p>No matching transactions.</p></div>`;
    });
  };

  const loadComplaints = async () => {
    const wrap = document.getElementById('adm-complaints-table');
    await SmartBankAPI.fetchFast('/admin/complaints', (list) => {
      wrap.innerHTML = (list && list.length) ? `
        <table class="data-table">
          <thead><tr><th>ID</th><th>Customer</th><th>Subject &amp; Description</th><th>Status</th><th>Update</th></tr></thead>
          <tbody>
            ${list.map(c => {
              const cls = c.status === 'RESOLVED' || c.status === 'CLOSED' ? 'badge-success'
                : c.status === 'IN_PROGRESS' ? 'badge-info' : 'badge-warning';
              return `
                <tr>
                  <td class="mono">#${c.id}</td>
                  <td><strong>${SmartBankAPI.escapeHtml(c.userName)}</strong><br><small>${SmartBankAPI.escapeHtml(c.userEmail)}</small></td>
                  <td><strong>${SmartBankAPI.escapeHtml(c.subject)}</strong><br><small style="color:var(--slate-600);">${SmartBankAPI.escapeHtml(c.description)}</small></td>
                  <td><span class="badge ${cls}">${SmartBankAPI.escapeHtml(c.status)}</span></td>
                  <td>
                    <select class="form-control adm-comp-status-sel" data-id="${c.id}" style="padding:5px 8px;font-size:0.82rem;width:auto;">
                      <option value="OPEN" ${c.status === 'OPEN' ? 'selected' : ''}>OPEN</option>
                      <option value="IN_PROGRESS" ${c.status === 'IN_PROGRESS' ? 'selected' : ''}>IN_PROGRESS</option>
                      <option value="RESOLVED" ${c.status === 'RESOLVED' ? 'selected' : ''}>RESOLVED</option>
                      <option value="CLOSED" ${c.status === 'CLOSED' ? 'selected' : ''}>CLOSED</option>
                    </select>
                  </td>
                </tr>`;
            }).join('')}
          </tbody>
        </table>` : `<div class="empty-state"><p>No customer complaints logged.</p></div>`;

      document.querySelectorAll('.adm-comp-status-sel').forEach(sel => {
        sel.addEventListener('change', async () => {
          try {
            await SmartBankAPI.request(`/admin/complaints/${sel.dataset.id}/status`, {
              method: 'PATCH',
              body: { status: sel.value }
            });
            SmartBankAPI.showToast(`Complaint #${sel.dataset.id} marked ${sel.value}`, 'success');
            await Promise.all([loadStats(), loadComplaints(), loadLogs()]);
          } catch (err) {
            SmartBankAPI.showToast(err.message, 'error');
          }
        });
      });
    });
  };

  const loadLogs = async () => {
    const wrap = document.getElementById('adm-logs-table');
    await SmartBankAPI.fetchFast('/admin/logs', (list) => {
      wrap.innerHTML = `
        <table class="data-table">
          <thead><tr><th>ID</th><th>User</th><th>Activity</th><th>Timestamp</th></tr></thead>
          <tbody>
            ${(list || []).map(l => `
              <tr>
                <td class="mono">#${l.id}</td>
                <td>${l.userName ? `${SmartBankAPI.escapeHtml(l.userName)} (${SmartBankAPI.escapeHtml(l.userEmail)})` : 'System'}</td>
                <td>${SmartBankAPI.escapeHtml(l.activity)}</td>
                <td>${SmartBankAPI.formatDateTime(l.activityDate)}</td>
              </tr>`).join('')}
          </tbody>
        </table>`;
    });
  };

  document.getElementById('adm-edit-user-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('adm-edit-user-id').value;
    try {
      await SmartBankAPI.request(`/admin/customers/${id}`, {
        method: 'PUT',
        body: {
          fullName: document.getElementById('adm-edit-fullname').value.trim(),
          phone: document.getElementById('adm-edit-phone').value.trim()
        }
      });
      SmartBankAPI.showToast('Customer profile updated!', 'success');
      closeEditUser();
      await Promise.all([loadCustomers(), loadLogs()]);
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  document.getElementById('adm-tx-filter-btn').addEventListener('click', loadTransactions);
  document.getElementById('adm-tx-search').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      loadTransactions();
    }
  });

  document.getElementById('adm-export-csv-btn').addEventListener('click', async () => {
    try {
      await SmartBankAPI.downloadFile('/admin/reports/csv', 'smartbank-admin-system-report.csv');
      SmartBankAPI.showToast('Admin system CSV report downloaded!', 'success');
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  try {
    await Promise.all([loadStats(), loadCustomers(), loadAccounts(), loadTransactions(), loadComplaints(), loadLogs()]);
  } catch (err) {
    SmartBankAPI.showToast(err.message || 'Failed to load admin console.', 'error');
  }
});
