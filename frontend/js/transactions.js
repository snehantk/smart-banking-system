document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('transactions', 'Simulated Banking Transactions', 'Execute atomic deposits, withdrawals, and transfers with full audit history');
  if (!user) return;

  // Tab Switching
  const tabBtns = document.querySelectorAll('[data-tx-tab]');
  const panes = {
    deposit: document.getElementById('form-deposit'),
    withdraw: document.getElementById('form-withdraw'),
    transfer: document.getElementById('form-transfer')
  };

  const activateTab = (tabName) => {
    tabBtns.forEach(b => b.classList.toggle('active', b.dataset.txTab === tabName));
    Object.keys(panes).forEach(k => {
      panes[k].style.display = k === tabName ? 'block' : 'none';
    });
  };

  tabBtns.forEach(btn => btn.addEventListener('click', () => activateTab(btn.dataset.txTab)));
  const urlTab = new URLSearchParams(window.location.search).get('tab');
  if (urlTab && panes[urlTab]) activateTab(urlTab);

  // Load Accounts for Dropdowns
  const loadAccountsDropdowns = async () => {
    await SmartBankAPI.fetchFast('/accounts', (accounts) => {
      const options = (accounts || []).map(a =>
        `<option value="${a.id}">${a.accountType} (${a.accountNumber}) — ${SmartBankAPI.formatCurrency(a.balance)} [${a.status}]</option>`
      ).join('');
      document.querySelectorAll('.account-dropdown').forEach(sel => {
        sel.innerHTML = options || '<option value="">No accounts available</option>';
      });
    });
  };

  // Load Transaction History
  const loadTransactions = async () => {
    const wrap = document.getElementById('tx-table-wrap');
    const params = new URLSearchParams();
    const search = document.getElementById('tx-search').value.trim();
    const type = document.getElementById('tx-type-filter').value;
    const startDate = document.getElementById('tx-start-date').value;
    const endDate = document.getElementById('tx-end-date').value;

    if (search) params.set('search', search);
    if (type && type !== 'ALL') params.set('type', type);
    if (startDate) params.set('startDate', startDate);
    if (endDate) params.set('endDate', endDate);

    const renderTxList = (list) => {
      if (!list || !list.length) {
        wrap.innerHTML = `<div class="empty-state"><i class="bi bi-inbox" style="font-size:2rem;"></i><p>No transactions match your filters.</p></div>`;
        return;
      }

      wrap.innerHTML = `
        <table class="data-table">
          <thead>
            <tr>
              <th>Transaction ID</th>
              <th>Type</th>
              <th>Sender</th>
              <th>Receiver</th>
              <th>Amount</th>
              <th>Status</th>
              <th>Date &amp; Time</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            ${list.map(t => {
              const badge = t.transactionType === 'DEPOSIT' ? 'badge-success'
                : t.transactionType === 'WITHDRAWAL' ? 'badge-danger' : 'badge-info';
              return `
                <tr>
                  <td class="mono" style="font-weight:700;">${SmartBankAPI.escapeHtml(t.transactionRef)}</td>
                  <td><span class="badge ${badge}">${SmartBankAPI.escapeHtml(t.transactionType)}</span></td>
                  <td class="mono">${t.senderAccountNumber ? SmartBankAPI.escapeHtml(t.senderAccountNumber) : '—'}</td>
                  <td class="mono">${t.receiverAccountNumber ? SmartBankAPI.escapeHtml(t.receiverAccountNumber) : '—'}</td>
                  <td class="mono" style="font-weight:700;">${SmartBankAPI.formatCurrency(t.amount)}</td>
                  <td><span class="badge badge-teal">${SmartBankAPI.escapeHtml(t.status)}</span></td>
                  <td>${SmartBankAPI.formatDateTime(t.transactionDate)}</td>
                  <td><button type="button" class="btn btn-sm btn-outline view-tx-btn" data-id="${t.id}">Receipt</button></td>
                </tr>`;
            }).join('')}
          </tbody>
        </table>`;

      document.querySelectorAll('.view-tx-btn').forEach(btn => {
        btn.addEventListener('click', () => openTxDetail(btn.dataset.id));
      });
    };

    try {
      await SmartBankAPI.fetchFast(`/transactions?${params.toString()}`, renderTxList);
    } catch (err) {
      wrap.innerHTML = `<div class="empty-state"><p>${SmartBankAPI.escapeHtml(err.message)}</p></div>`;
    }
  };

  // Transaction Detail Modal
  const modal = document.getElementById('tx-detail-modal');
  const closeModal = () => modal.classList.remove('open');
  document.getElementById('close-tx-modal').addEventListener('click', closeModal);
  document.getElementById('ok-tx-modal').addEventListener('click', closeModal);

  const openTxDetail = async (id) => {
    try {
      const t = await SmartBankAPI.request(`/transactions/${id}`);
      document.getElementById('tx-detail-body').innerHTML = `
        <div style="display:grid;gap:12px;font-size:0.92rem;">
          <div style="display:flex;justify-content:space-between;border-bottom:1px solid var(--slate-100);padding-bottom:8px;">
            <span style="color:var(--slate-500);">Transaction ID</span>
            <strong class="mono">${SmartBankAPI.escapeHtml(t.transactionRef)} (#${t.id})</strong>
          </div>
          <div style="display:flex;justify-content:space-between;border-bottom:1px solid var(--slate-100);padding-bottom:8px;">
            <span style="color:var(--slate-500);">Transaction Type</span>
            <strong>${SmartBankAPI.escapeHtml(t.transactionType)}</strong>
          </div>
          <div style="display:flex;justify-content:space-between;border-bottom:1px solid var(--slate-100);padding-bottom:8px;">
            <span style="color:var(--slate-500);">Sender Account</span>
            <span class="mono">${t.senderAccountNumber ? `${SmartBankAPI.escapeHtml(t.senderAccountNumber)} (${SmartBankAPI.escapeHtml(t.senderOwnerName || '')})` : 'External / Cash Deposit'}</span>
          </div>
          <div style="display:flex;justify-content:space-between;border-bottom:1px solid var(--slate-100);padding-bottom:8px;">
            <span style="color:var(--slate-500);">Receiver Account</span>
            <span class="mono">${t.receiverAccountNumber ? `${SmartBankAPI.escapeHtml(t.receiverAccountNumber)} (${SmartBankAPI.escapeHtml(t.receiverOwnerName || '')})` : 'External / ATM Withdrawal'}</span>
          </div>
          <div style="display:flex;justify-content:space-between;border-bottom:1px solid var(--slate-100);padding-bottom:8px;">
            <span style="color:var(--slate-500);">Amount</span>
            <strong class="mono" style="font-size:1.1rem;color:var(--teal-600);">${SmartBankAPI.formatCurrency(t.amount)}</strong>
          </div>
          <div style="display:flex;justify-content:space-between;border-bottom:1px solid var(--slate-100);padding-bottom:8px;">
            <span style="color:var(--slate-500);">Date &amp; Time</span>
            <span>${SmartBankAPI.formatDateTime(t.transactionDate)}</span>
          </div>
          <div style="display:flex;justify-content:space-between;border-bottom:1px solid var(--slate-100);padding-bottom:8px;">
            <span style="color:var(--slate-500);">Status</span>
            <span class="badge badge-success">${SmartBankAPI.escapeHtml(t.status)}</span>
          </div>
          <div>
            <span style="color:var(--slate-500);display:block;margin-bottom:4px;">Description</span>
            <div style="background:var(--slate-50);padding:10px;border-radius:8px;">${SmartBankAPI.escapeHtml(t.description || '—')}</div>
          </div>
        </div>`;
      modal.classList.add('open');
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  };

  const defaultRecipientHint = 'Demo recipient: <span class="mono" style="cursor:pointer;color:var(--teal-600);text-decoration:underline;" id="fill-demo-recipient">SB1000389120</span> (Priya Nair)';
  const bindFillDemoRecipient = () => {
    const el = document.getElementById('fill-demo-recipient');
    if (el) {
      el.addEventListener('click', () => {
        document.getElementById('tr-receiver').value = 'SB1000389120';
      });
    }
  };
  bindFillDemoRecipient();

  document.getElementById('verify-recipient-btn').addEventListener('click', async () => {
    const accNum = document.getElementById('tr-receiver').value.trim();
    const msgEl = document.getElementById('recipient-verify-msg');
    if (!accNum) return;
    try {
      const info = await SmartBankAPI.request(`/accounts/lookup?accountNumber=${encodeURIComponent(accNum)}`);
      msgEl.innerHTML = `<span style="color:var(--success);font-weight:600;"><i class="bi bi-check-circle-fill"></i> Verified: ${SmartBankAPI.escapeHtml(info.ownerName)} (${SmartBankAPI.escapeHtml(info.accountType)})</span>`;
    } catch (err) {
      msgEl.innerHTML = `<span style="color:var(--danger);font-weight:600;"><i class="bi bi-x-circle-fill"></i> ${SmartBankAPI.escapeHtml(err.message)}</span>`;
    }
  });

  // Deposit Submit
  panes.deposit.addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await SmartBankAPI.request('/transactions/deposit', {
        method: 'POST',
        body: {
          accountId: Number(document.getElementById('dep-account').value),
          amount: Number(document.getElementById('dep-amount').value),
          description: document.getElementById('dep-desc').value.trim()
        }
      });
      SmartBankAPI.showToast('Deposit completed successfully!', 'success');
      panes.deposit.reset();
      await Promise.all([loadAccountsDropdowns(), loadTransactions()]);
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  // Withdraw Submit
  panes.withdraw.addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await SmartBankAPI.request('/transactions/withdraw', {
        method: 'POST',
        body: {
          accountId: Number(document.getElementById('wd-account').value),
          amount: Number(document.getElementById('wd-amount').value),
          description: document.getElementById('wd-desc').value.trim()
        }
      });
      SmartBankAPI.showToast('Withdrawal completed successfully!', 'success');
      panes.withdraw.reset();
      await Promise.all([loadAccountsDropdowns(), loadTransactions()]);
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  // Transfer Submit
  panes.transfer.addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await SmartBankAPI.request('/transactions/transfer', {
        method: 'POST',
        body: {
          senderAccountId: Number(document.getElementById('tr-sender').value),
          receiverAccountNumber: document.getElementById('tr-receiver').value.trim(),
          amount: Number(document.getElementById('tr-amount').value),
          description: document.getElementById('tr-desc').value.trim()
        }
      });
      SmartBankAPI.showToast('Atomic fund transfer completed successfully!', 'success');
      panes.transfer.reset();
      document.getElementById('recipient-verify-msg').innerHTML = defaultRecipientHint;
      bindFillDemoRecipient();
      await Promise.all([loadAccountsDropdowns(), loadTransactions()]);
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  // Filter Buttons
  document.getElementById('tx-filter-btn').addEventListener('click', loadTransactions);
  document.getElementById('tx-search').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      loadTransactions();
    }
  });
  document.getElementById('tx-reset-btn').addEventListener('click', () => {
    document.getElementById('tx-search').value = '';
    document.getElementById('tx-type-filter').value = 'ALL';
    document.getElementById('tx-start-date').value = '';
    document.getElementById('tx-end-date').value = '';
    loadTransactions();
  });

  await Promise.all([loadAccountsDropdowns(), loadTransactions()]);
});
