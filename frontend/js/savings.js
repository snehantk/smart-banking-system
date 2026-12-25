document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('savings', 'Savings Goals', 'Set financial targets, track animated completion, and contribute directly from accounts');
  if (!user) return;

  const futureDate = new Date();
  futureDate.setMonth(futureDate.getMonth() + 3);
  document.getElementById('goal-date').value = futureDate.toISOString().split('T')[0];

  let goals = [];

  const contribModal = document.getElementById('contrib-modal');
  const closeContrib = () => contribModal.classList.remove('open');
  document.getElementById('close-contrib-modal').addEventListener('click', closeContrib);
  document.getElementById('cancel-contrib-modal').addEventListener('click', closeContrib);

  const resetForm = () => {
    document.getElementById('goal-edit-id').value = '';
    document.getElementById('goal-form-title').textContent = 'Create Savings Goal';
    document.getElementById('goal-cancel-edit').style.display = 'none';
    document.getElementById('goal-form').reset();
    document.getElementById('goal-date').value = futureDate.toISOString().split('T')[0];
  };
  document.getElementById('goal-cancel-edit').addEventListener('click', resetForm);

  const loadAccountsIntoContrib = async () => {
    try {
      await SmartBankAPI.fetchFast('/accounts', (accounts) => {
        const sel = document.getElementById('contrib-source-acc');
        sel.innerHTML = `<option value="">Record contribution without debiting bank account</option>` +
          (accounts || []).filter(a => a.status === 'ACTIVE').map(a =>
            `<option value="${a.id}">Debit from ${a.accountType} (${a.accountNumber}) — ${SmartBankAPI.formatCurrency(a.balance)}</option>`
          ).join('');
      });
    } catch {
      // Ignore
    }
  };

  const loadGoals = async () => {
    const grid = document.getElementById('goals-grid');
    try {
      await SmartBankAPI.fetchFast('/savings', (data) => {
        goals = data || [];

      let totalSaved = 0;
      let totalTarget = 0;
      goals.forEach(g => {
        totalSaved += Number(g.savedAmount || 0);
        totalTarget += Number(g.targetAmount || 0);
      });
      const overallPct = totalTarget > 0 ? Math.min(100, ((totalSaved / totalTarget) * 100)).toFixed(2) : '0.00';

      document.getElementById('goals-total-saved').textContent = SmartBankAPI.formatCurrency(totalSaved);
      document.getElementById('goals-total-target').textContent = SmartBankAPI.formatCurrency(totalTarget);
      document.getElementById('goals-overall-bar').style.width = `${overallPct}%`;
      document.getElementById('goals-overall-pct').textContent = `${overallPct}% overall goal completion`;

      if (!goals.length) {
        grid.innerHTML = `<div class="empty-state"><i class="bi bi-piggy-bank" style="font-size:2rem;"></i><p>No savings goals yet. Create your first target above!</p></div>`;
        return;
      }

      grid.innerHTML = goals.map(g => {
        const badgeCls = g.status === 'COMPLETED' ? 'badge-success' : 'badge-teal';
        return `
          <div class="kpi-card" style="margin-bottom:0;">
            <div class="kpi-top">
              <strong style="font-size:1.05rem;color:var(--navy-900);">${SmartBankAPI.escapeHtml(g.goalName)}</strong>
              <span class="badge ${badgeCls}">${SmartBankAPI.escapeHtml(g.status)}</span>
            </div>
            <div style="font-size:0.84rem;color:var(--slate-600);margin-bottom:4px;">
              Target: <strong>${SmartBankAPI.formatCurrency(g.targetAmount)}</strong>
            </div>
            <div style="font-size:0.84rem;color:var(--slate-600);margin-bottom:4px;">
              Saved: <strong style="color:var(--teal-600);">${SmartBankAPI.formatCurrency(g.savedAmount)}</strong>
            </div>
            <div style="font-size:0.8rem;color:var(--slate-500);margin-bottom:8px;">
              Target Date: ${SmartBankAPI.formatDate(g.targetDate)}
            </div>
            <div class="progress-track">
              <div class="progress-fill" style="width:${Math.min(g.progressPercent, 100)}%"></div>
            </div>
            <div style="display:flex;justify-content:space-between;align-items:center;margin-top:10px;">
              <span style="font-size:0.82rem;font-weight:700;color:var(--navy-900);">${g.progressPercent}%</span>
              <div style="display:flex;gap:6px;">
                <button type="button" class="btn btn-sm btn-primary contrib-goal-btn" data-id="${g.id}" data-name="${SmartBankAPI.escapeHtml(g.goalName)}">+ Add</button>
                <button type="button" class="btn btn-sm btn-outline edit-goal-btn" data-id="${g.id}"><i class="bi bi-pencil"></i></button>
                <button type="button" class="btn btn-sm btn-danger del-goal-btn" data-id="${g.id}"><i class="bi bi-trash"></i></button>
              </div>
            </div>
          </div>`;
      }).join('');

      document.querySelectorAll('.contrib-goal-btn').forEach(btn => {
        btn.addEventListener('click', () => {
          document.getElementById('contrib-goal-id').value = btn.dataset.id;
          document.getElementById('contrib-goal-label').textContent = `Goal: ${btn.dataset.name}`;
          document.getElementById('contrib-amount').value = '';
          contribModal.classList.add('open');
        });
      });

      document.querySelectorAll('.edit-goal-btn').forEach(btn => {
        btn.addEventListener('click', () => {
          const item = goals.find(x => x.id === Number(btn.dataset.id));
          if (!item) return;
          document.getElementById('goal-edit-id').value = item.id;
          document.getElementById('goal-name').value = item.goalName;
          document.getElementById('goal-target').value = item.targetAmount;
          document.getElementById('goal-initial').value = item.savedAmount;
          document.getElementById('goal-date').value = item.targetDate;
          document.getElementById('goal-form-title').textContent = `Edit Goal: ${item.goalName}`;
          document.getElementById('goal-cancel-edit').style.display = 'inline-flex';
          window.scrollTo({ top: 0, behavior: 'smooth' });
        });
      });

      document.querySelectorAll('.del-goal-btn').forEach(btn => {
        btn.addEventListener('click', async () => {
          const ok = await SmartBankAPI.confirmDialog({
            title: 'Delete Savings Goal',
            message: 'Are you sure you want to delete this savings goal?',
            confirmText: 'Delete'
          });
          if (!ok) return;
          try {
            await SmartBankAPI.request(`/savings/${btn.dataset.id}`, { method: 'DELETE' });
            SmartBankAPI.showToast('Savings goal deleted.', 'success');
            await loadGoals();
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

  document.getElementById('goal-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const editId = document.getElementById('goal-edit-id').value;
    const body = {
      goalName: document.getElementById('goal-name').value.trim(),
      targetAmount: Number(document.getElementById('goal-target').value),
      savedAmount: Number(document.getElementById('goal-initial').value || 0),
      targetDate: document.getElementById('goal-date').value
    };
    try {
      if (editId) {
        await SmartBankAPI.request(`/savings/${editId}`, { method: 'PUT', body });
        SmartBankAPI.showToast('Savings goal updated!', 'success');
      } else {
        await SmartBankAPI.request('/savings', { method: 'POST', body });
        SmartBankAPI.showToast('Savings goal created!', 'success');
      }
      resetForm();
      await loadGoals();
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  document.getElementById('contrib-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const goalId = document.getElementById('contrib-goal-id').value;
    const sourceVal = document.getElementById('contrib-source-acc').value;
    const body = {
      amount: Number(document.getElementById('contrib-amount').value),
      sourceAccountId: sourceVal ? Number(sourceVal) : null
    };
    try {
      await SmartBankAPI.request(`/savings/${goalId}/contribute`, { method: 'POST', body });
      SmartBankAPI.showToast('Contribution added to savings goal!', 'success');
      closeContrib();
      await Promise.all([loadGoals(), loadAccountsIntoContrib()]);
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  await Promise.all([loadGoals(), loadAccountsIntoContrib()]);
});
