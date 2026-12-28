document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('dashboard', 'Financial Overview', 'Live summary of your simulated accounts, spending, budgets & goals');
  if (!user) return;

  // Complaint Modal Handlers
  const compModal = document.getElementById('complaint-modal');
  const openCompBtn = document.getElementById('open-complaint-modal-btn');
  const closeComp = () => compModal.classList.remove('open');
  openCompBtn.addEventListener('click', () => compModal.classList.add('open'));
  document.getElementById('close-complaint-modal').addEventListener('click', closeComp);
  document.getElementById('cancel-complaint-modal').addEventListener('click', closeComp);

  document.getElementById('complaint-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await SmartBankAPI.request('/complaints', {
        method: 'POST',
        body: {
          subject: document.getElementById('comp-subject').value.trim(),
          description: document.getElementById('comp-desc').value.trim()
        }
      });
      SmartBankAPI.showToast('Support ticket submitted to Admin Console.', 'success');
      document.getElementById('complaint-form').reset();
      closeComp();
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  const renderDashboard = (data) => {
    if (!data) return;

    // KPIs
    document.getElementById('kpi-balance').textContent = SmartBankAPI.formatCurrency(data.totalBalance);
    document.getElementById('kpi-accounts-count').textContent = `${(data.accounts || []).length} active simulated account(s)`;
    document.getElementById('kpi-income').textContent = SmartBankAPI.formatCurrency(data.monthlyIncome);
    document.getElementById('kpi-expenses').textContent = SmartBankAPI.formatCurrency(data.monthlyExpenses);
    document.getElementById('kpi-savings').textContent = SmartBankAPI.formatCurrency(data.monthlySavings);
    document.getElementById('kpi-goals-total').textContent = `Goals saved: ${SmartBankAPI.formatCurrency(data.totalSavingsGoalSaved)}`;

    // 3D Card & Account Info
    const primaryAcc = (data.accounts || [])[0];
    if (primaryAcc) {
      SmartBank3D.initInteractiveCard3D('dash-card-3d', {
        accountType: primaryAcc.accountType,
        maskedNumber: primaryAcc.maskedAccountNumber,
        holderName: primaryAcc.ownerName,
        balanceText: SmartBankAPI.formatCurrency(primaryAcc.balance)
      });
      document.getElementById('dash-account-details').innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span><strong>${SmartBankAPI.escapeHtml(primaryAcc.accountType)}</strong> (${SmartBankAPI.escapeHtml(primaryAcc.maskedAccountNumber)})</span>
          <span class="badge badge-success">${SmartBankAPI.escapeHtml(primaryAcc.status)}</span>
        </div>`;
    } else {
      document.getElementById('dash-account-details').textContent = 'No accounts found.';
    }

    // Charts
    SmartBankCharts.renderIncomeExpenseBar('dash-income-expense-chart', data.monthlyTrend || []);
    SmartBankCharts.renderCategoryChart('dash-spending-chart', data.expenseByCategory || {}, 'doughnut');

    // Recent Transactions
    const txEl = document.getElementById('dash-recent-tx');
    const txs = data.recentTransactions || [];
    if (!txs.length) {
      txEl.innerHTML = `<div class="empty-state"><i class="bi bi-inbox" style="font-size:2rem;"></i><p>No transactions recorded yet.</p></div>`;
    } else {
      txEl.innerHTML = `
        <table class="data-table">
          <thead>
            <tr>
              <th>Ref</th>
              <th>Type</th>
              <th>Amount</th>
              <th>Date</th>
            </tr>
          </thead>
          <tbody>
            ${txs.map(t => {
              const badge = t.transactionType === 'DEPOSIT' ? 'badge-success'
                : t.transactionType === 'WITHDRAWAL' ? 'badge-danger' : 'badge-info';
              return `
                <tr>
                  <td class="mono" style="font-weight:600;">${SmartBankAPI.escapeHtml(t.transactionRef)}</td>
                  <td><span class="badge ${badge}">${SmartBankAPI.escapeHtml(t.transactionType)}</span></td>
                  <td class="mono" style="font-weight:700;">${SmartBankAPI.formatCurrency(t.amount)}</td>
                  <td>${SmartBankAPI.formatDate(t.transactionDate)}</td>
                </tr>`;
            }).join('')}
          </tbody>
        </table>`;
    }

    // Budgets
    const budgetsEl = document.getElementById('dash-budgets-list');
    const budgets = data.budgets || [];
    if (!budgets.length) {
      budgetsEl.innerHTML = `<div class="empty-state"><p>No monthly budgets set for this month.</p><a href="budgets.html" class="btn btn-sm btn-primary" style="margin-top:8px;">Create Budget</a></div>`;
    } else {
      budgetsEl.innerHTML = budgets.slice(0, 4).map(b => {
        const pct = Math.min(b.utilizationPercent, 100);
        const fillClass = b.alertStatus === 'EXCEEDED' ? 'danger' : b.alertStatus === 'WARNING' ? 'warning' : '';
        return `
          <div style="margin-bottom:14px;">
            <div style="display:flex;justify-content:space-between;font-size:0.86rem;font-weight:600;">
              <span>${SmartBankAPI.escapeHtml(b.category)}</span>
              <span>${SmartBankAPI.formatCurrency(b.spentAmount)} / ${SmartBankAPI.formatCurrency(b.budgetAmount)} (${b.utilizationPercent}%)</span>
            </div>
            <div class="progress-track">
              <div class="progress-fill ${fillClass}" style="width:${pct}%"></div>
            </div>
          </div>`;
      }).join('');
    }

    // Savings Goals
    const goalsEl = document.getElementById('dash-goals-list');
    const goals = data.savingsGoals || [];
    if (!goals.length) {
      goalsEl.innerHTML = `<div class="empty-state"><p>No savings goals created yet.</p><a href="savings.html" class="btn btn-sm btn-primary" style="margin-top:8px;">Add Goal</a></div>`;
    } else {
      goalsEl.innerHTML = goals.slice(0, 4).map(g => `
        <div style="margin-bottom:14px;">
          <div style="display:flex;justify-content:space-between;font-size:0.86rem;font-weight:600;">
            <span>${SmartBankAPI.escapeHtml(g.goalName)}</span>
            <span>${SmartBankAPI.formatCurrency(g.savedAmount)} / ${SmartBankAPI.formatCurrency(g.targetAmount)} (${g.progressPercent}%)</span>
          </div>
          <div class="progress-track">
            <div class="progress-fill" style="width:${Math.min(g.progressPercent, 100)}%"></div>
          </div>
        </div>`).join('');
    }
  };

  try {
    await SmartBankAPI.fetchFast('/dashboard', (data, fromCache) => {
      renderDashboard(data);
      if (!fromCache && data) {
        SmartBankAPI.seedFromDashboard(data);
        setTimeout(() => SmartBankAPI.warmUserPages(), 120);
      }
    });
  } catch (err) {
    SmartBankAPI.showToast(err.message || 'Failed to load dashboard data.', 'error');
  }
});
