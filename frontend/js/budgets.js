document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('budgets', 'Budget Management', 'Set monthly category spending limits and receive threshold alerts');
  if (!user) return;

  const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  const now = new Date();

  const populateMonths = (sel, selected) => {
    sel.innerHTML = MONTHS.map((m, idx) => `<option value="${idx + 1}" ${idx + 1 === selected ? 'selected' : ''}>${m}</option>`).join('');
  };

  populateMonths(document.getElementById('budget-month'), now.getMonth() + 1);
  populateMonths(document.getElementById('filter-budget-month'), now.getMonth() + 1);
  document.getElementById('budget-year').value = now.getFullYear();
  document.getElementById('filter-budget-year').value = now.getFullYear();

  let currentBudgets = [];

  const resetForm = () => {
    document.getElementById('budget-edit-id').value = '';
    document.getElementById('budget-form-title').textContent = 'Set Category Budget';
    document.getElementById('budget-cancel-edit').style.display = 'none';
    document.getElementById('budget-amount').value = '';
  };
  document.getElementById('budget-cancel-edit').addEventListener('click', resetForm);

  const loadBudgets = async () => {
    const month = Number(document.getElementById('filter-budget-month').value);
    const year = Number(document.getElementById('filter-budget-year').value);
    const grid = document.getElementById('budgets-cards-grid');
    const alertsWrap = document.getElementById('budget-alerts-container');

    try {
      await SmartBankAPI.fetchFast(`/budgets?month=${month}&year=${year}`, (data) => {
        currentBudgets = data || [];

      let totalBudget = 0;
      let totalSpent = 0;
      const alerts = [];

      currentBudgets.forEach(b => {
        totalBudget += Number(b.budgetAmount || 0);
        totalSpent += Number(b.spentAmount || 0);
        if (b.alertStatus === 'EXCEEDED') {
          alerts.push(`<div class="alert-banner danger"><i class="bi bi-exclamation-octagon-fill"></i><span><strong>Budget Exceeded:</strong> You have spent ${SmartBankAPI.formatCurrency(b.spentAmount)} against your ${SmartBankAPI.formatCurrency(b.budgetAmount)} limit for <strong>${SmartBankAPI.escapeHtml(b.category)}</strong> (${b.utilizationPercent}%).</span></div>`);
        } else if (b.alertStatus === 'WARNING') {
          alerts.push(`<div class="alert-banner warning"><i class="bi bi-exclamation-triangle-fill"></i><span><strong>Approaching Limit:</strong> You have used ${b.utilizationPercent}% of your <strong>${SmartBankAPI.escapeHtml(b.category)}</strong> budget.</span></div>`);
        }
      });

      alertsWrap.innerHTML = alerts.join('');
      document.getElementById('b-total-budget').textContent = SmartBankAPI.formatCurrency(totalBudget);
      document.getElementById('b-total-spent').textContent = SmartBankAPI.formatCurrency(totalSpent);
      document.getElementById('b-total-remaining').textContent = SmartBankAPI.formatCurrency(totalBudget - totalSpent);

      if (!currentBudgets.length) {
        grid.innerHTML = `<div class="empty-state"><i class="bi bi-pie-chart" style="font-size:2rem;"></i><p>No budgets configured for ${MONTHS[month - 1]} ${year}.</p></div>`;
        return;
      }

      grid.innerHTML = currentBudgets.map(b => {
        const badgeCls = b.alertStatus === 'EXCEEDED' ? 'badge-danger' : b.alertStatus === 'WARNING' ? 'badge-warning' : 'badge-success';
        const fillCls = b.alertStatus === 'EXCEEDED' ? 'danger' : b.alertStatus === 'WARNING' ? 'warning' : '';
        const remColor = Number(b.remainingAmount) < 0 ? 'var(--danger)' : '#059669';

        return `
          <div class="kpi-card" style="margin-bottom:0;">
            <div class="kpi-top">
              <strong style="font-size:1.02rem;color:var(--navy-900);">${SmartBankAPI.escapeHtml(b.category)}</strong>
              <span class="badge ${badgeCls}">${SmartBankAPI.escapeHtml(b.alertStatus)}</span>
            </div>
            <div style="font-size:0.84rem;color:var(--slate-600);margin-bottom:4px;">
              Monthly Budget: <strong>${SmartBankAPI.formatCurrency(b.budgetAmount)}</strong>
            </div>
            <div style="font-size:0.84rem;color:var(--slate-600);margin-bottom:4px;">
              Amount Spent: <strong style="color:var(--danger);">${SmartBankAPI.formatCurrency(b.spentAmount)}</strong>
            </div>
            <div style="font-size:0.84rem;color:var(--slate-600);margin-bottom:8px;">
              Remaining: <strong style="color:${remColor};">${SmartBankAPI.formatCurrency(b.remainingAmount)}</strong>
            </div>
            <div class="progress-track">
              <div class="progress-fill ${fillCls}" style="width:${Math.min(b.utilizationPercent, 100)}%"></div>
            </div>
            <div style="display:flex;justify-content:space-between;align-items:center;margin-top:10px;">
              <span style="font-size:0.78rem;font-weight:700;color:var(--slate-600);">${b.utilizationPercent}% utilized</span>
              <div style="display:flex;gap:6px;">
                <button type="button" class="btn btn-sm btn-outline edit-budget-btn" data-id="${b.id}"><i class="bi bi-pencil"></i></button>
                <button type="button" class="btn btn-sm btn-danger del-budget-btn" data-id="${b.id}"><i class="bi bi-trash"></i></button>
              </div>
            </div>
          </div>`;
      }).join('');

      document.querySelectorAll('.edit-budget-btn').forEach(btn => {
        btn.addEventListener('click', () => {
          const item = currentBudgets.find(x => x.id === Number(btn.dataset.id));
          if (!item) return;
          document.getElementById('budget-edit-id').value = item.id;
          document.getElementById('budget-category').value = item.category;
          document.getElementById('budget-amount').value = item.budgetAmount;
          document.getElementById('budget-month').value = item.month;
          document.getElementById('budget-year').value = item.year;
          document.getElementById('budget-form-title').textContent = `Edit Budget (${item.category})`;
          document.getElementById('budget-cancel-edit').style.display = 'inline-flex';
          window.scrollTo({ top: 0, behavior: 'smooth' });
        });
      });

      document.querySelectorAll('.del-budget-btn').forEach(btn => {
        btn.addEventListener('click', async () => {
          const ok = await SmartBankAPI.confirmDialog({
            title: 'Delete Budget',
            message: 'Remove this category budget limit?',
            confirmText: 'Delete'
          });
          if (!ok) return;
          try {
            await SmartBankAPI.request(`/budgets/${btn.dataset.id}`, { method: 'DELETE' });
            SmartBankAPI.showToast('Budget deleted.', 'success');
            await loadBudgets();
          } catch (err) {
            SmartBankAPI.showToast(err.message, 'error');
          }
        });
      });
      });
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  };

  document.getElementById('filter-budget-btn').addEventListener('click', loadBudgets);

  document.getElementById('budget-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const editId = document.getElementById('budget-edit-id').value;
    const body = {
      category: document.getElementById('budget-category').value,
      budgetAmount: Number(document.getElementById('budget-amount').value),
      month: Number(document.getElementById('budget-month').value),
      year: Number(document.getElementById('budget-year').value)
    };
    try {
      if (editId) {
        await SmartBankAPI.request(`/budgets/${editId}`, { method: 'PUT', body });
        SmartBankAPI.showToast('Budget updated!', 'success');
      } else {
        await SmartBankAPI.request('/budgets', { method: 'POST', body });
        SmartBankAPI.showToast('Monthly budget created!', 'success');
      }
      document.getElementById('filter-budget-month').value = body.month;
      document.getElementById('filter-budget-year').value = body.year;
      resetForm();
      await loadBudgets();
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  await loadBudgets();
});
