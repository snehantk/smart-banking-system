document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('expenses', 'Income & Expense Tracking', 'Categorize earnings and spending to uncover monthly patterns');
  if (!user) return;

  const INCOME_CATEGORIES = ['Salary', 'Business', 'Freelancing', 'Investments', 'Other income'];
  const EXPENSE_CATEGORIES = ['Food', 'Shopping', 'Education', 'Transportation', 'Bills', 'Healthcare', 'Entertainment', 'Other expenses'];

  let activeTab = 'expenses';
  let incomeList = [];
  let expenseList = [];

  const typeSelect = document.getElementById('fin-type');
  const catSelect = document.getElementById('fin-category');
  const dateInput = document.getElementById('fin-date');
  dateInput.value = new Date().toISOString().split('T')[0];

  const populateCategories = (recordType) => {
    const cats = recordType === 'INCOME' ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
    catSelect.innerHTML = cats.map(c => `<option value="${c}">${c}</option>`).join('');
  };
  populateCategories(typeSelect.value);
  typeSelect.addEventListener('change', () => populateCategories(typeSelect.value));

  const resetForm = () => {
    document.getElementById('fin-edit-id').value = '';
    document.getElementById('fin-form-title').textContent = 'Add Income / Expense Record';
    document.getElementById('fin-cancel-edit').style.display = 'none';
    typeSelect.disabled = false;
    document.getElementById('finance-form').reset();
    dateInput.value = new Date().toISOString().split('T')[0];
    populateCategories(typeSelect.value);
  };

  document.getElementById('fin-cancel-edit').addEventListener('click', resetForm);

  const renderTable = () => {
    const wrap = document.getElementById('fin-records-wrap');
    const sourceRows = activeTab === 'income' ? incomeList : expenseList;
    const searchQ = (document.getElementById('fin-search').value || '').trim().toLowerCase();
    const monthVal = document.getElementById('fin-month-filter').value || '';

    const rows = sourceRows.filter(r => {
      if (monthVal && (!r.recordDate || !r.recordDate.startsWith(monthVal))) return false;
      if (searchQ) {
        const cat = (r.category || '').toLowerCase();
        const desc = (r.description || '').toLowerCase();
        if (!cat.includes(searchQ) && !desc.includes(searchQ)) return false;
      }
      return true;
    });

    if (!rows.length) {
      wrap.innerHTML = `<div class="empty-state"><i class="bi bi-journal-x" style="font-size:2rem;"></i><p>No matching ${activeTab} records found.</p></div>`;
      return;
    }

    wrap.innerHTML = `
      <table class="data-table">
        <thead>
          <tr><th>Date</th><th>Category</th><th>Description</th><th>Amount</th><th>Actions</th></tr>
        </thead>
        <tbody>
          ${rows.map(r => `
            <tr>
              <td>${SmartBankAPI.formatDate(r.recordDate)}</td>
              <td><span class="badge ${r.type === 'INCOME' ? 'badge-success' : 'badge-teal'}">${SmartBankAPI.escapeHtml(r.category)}</span></td>
              <td>${SmartBankAPI.escapeHtml(r.description || '—')}</td>
              <td class="mono" style="font-weight:700;color:${r.type === 'INCOME' ? '#059669' : '#dc2626'};">
                ${r.type === 'INCOME' ? '+' : '-'}${SmartBankAPI.formatCurrency(r.amount)}
              </td>
              <td style="white-space:nowrap;">
                <button type="button" class="btn btn-sm btn-outline edit-fin-btn" data-id="${r.id}" data-type="${r.type}"><i class="bi bi-pencil"></i></button>
                <button type="button" class="btn btn-sm btn-danger del-fin-btn" data-id="${r.id}" data-type="${r.type}"><i class="bi bi-trash"></i></button>
              </td>
            </tr>`).join('')}
        </tbody>
      </table>`;

    document.querySelectorAll('.edit-fin-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.id);
        const type = btn.dataset.type;
        const item = (type === 'INCOME' ? incomeList : expenseList).find(x => x.id === id);
        if (!item) return;
        document.getElementById('fin-edit-id').value = item.id;
        typeSelect.value = item.type;
        typeSelect.disabled = true;
        populateCategories(item.type);
        catSelect.value = item.category;
        document.getElementById('fin-amount').value = item.amount;
        document.getElementById('fin-date').value = item.recordDate;
        document.getElementById('fin-desc').value = item.description || '';
        document.getElementById('fin-form-title').textContent = `Edit ${item.type === 'INCOME' ? 'Income' : 'Expense'} #${item.id}`;
        document.getElementById('fin-cancel-edit').style.display = 'inline-flex';
        window.scrollTo({ top: 0, behavior: 'smooth' });
      });
    });

    document.querySelectorAll('.del-fin-btn').forEach(btn => {
      btn.addEventListener('click', async () => {
        const confirmed = await SmartBankAPI.confirmDialog({
          title: 'Delete Financial Record',
          message: 'Are you sure you want to permanently delete this record?',
          confirmText: 'Delete'
        });
        if (!confirmed) return;
        const path = btn.dataset.type === 'INCOME' ? `/finance/income/${btn.dataset.id}` : `/finance/expenses/${btn.dataset.id}`;
        try {
          await SmartBankAPI.request(path, { method: 'DELETE' });
          SmartBankAPI.showToast('Record deleted.', 'success');
          document.getElementById('fin-search').addEventListener('input', renderTable);
  document.getElementById('fin-month-filter').addEventListener('change', renderTable);
  document.getElementById('fin-filter-reset').addEventListener('click', () => {
    document.getElementById('fin-search').value = '';
    document.getElementById('fin-month-filter').value = '';
    renderTable();
  });

  await loadAll();
        } catch (err) {
          SmartBankAPI.showToast(err.message, 'error');
        }
      });
    });
  };

  const loadAll = async () => {
    try {
      const [incomes, expenses, summary] = await Promise.all([
        SmartBankAPI.request('/finance/income'),
        SmartBankAPI.request('/finance/expenses'),
        SmartBankAPI.request('/finance/summary')
      ]);
      incomeList = incomes;
      expenseList = expenses;

      document.getElementById('fin-month-income').textContent = SmartBankAPI.formatCurrency(summary.totalIncome);
      document.getElementById('fin-month-expense').textContent = SmartBankAPI.formatCurrency(summary.totalExpense);
      document.getElementById('fin-month-net').textContent = SmartBankAPI.formatCurrency(summary.netSavings);

      SmartBankCharts.renderCategoryChart('fin-expense-pattern-chart', summary.expenseByCategory || {}, 'pie');
      renderTable();
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  };

  document.querySelectorAll('[data-fin-tab]').forEach(btn => {
    btn.addEventListener('click', () => {
      activeTab = btn.dataset.finTab;
      document.querySelectorAll('[data-fin-tab]').forEach(b => b.classList.toggle('active', b.dataset.finTab === activeTab));
      renderTable();
    });
  });

  document.getElementById('finance-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const editId = document.getElementById('fin-edit-id').value;
    const type = typeSelect.value;
    const base = type === 'INCOME' ? '/finance/income' : '/finance/expenses';
    const body = {
      category: catSelect.value,
      amount: Number(document.getElementById('fin-amount').value),
      recordDate: document.getElementById('fin-date').value,
      description: document.getElementById('fin-desc').value.trim()
    };

    try {
      if (editId) {
        await SmartBankAPI.request(`${base}/${editId}`, { method: 'PUT', body });
        SmartBankAPI.showToast('Record updated successfully!', 'success');
      } else {
        await SmartBankAPI.request(base, { method: 'POST', body });
        SmartBankAPI.showToast(`${type === 'INCOME' ? 'Income' : 'Expense'} added!`, 'success');
      }
      resetForm();
      activeTab = type === 'INCOME' ? 'income' : 'expenses';
      document.querySelectorAll('[data-fin-tab]').forEach(b => b.classList.toggle('active', b.dataset.finTab === activeTab));
      document.getElementById('fin-search').addEventListener('input', renderTable);
  document.getElementById('fin-month-filter').addEventListener('change', renderTable);
  document.getElementById('fin-filter-reset').addEventListener('click', () => {
    document.getElementById('fin-search').value = '';
    document.getElementById('fin-month-filter').value = '';
    renderTable();
  });

  await loadAll();
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  document.getElementById('fin-search').addEventListener('input', renderTable);
  document.getElementById('fin-month-filter').addEventListener('change', renderTable);
  document.getElementById('fin-filter-reset').addEventListener('click', () => {
    document.getElementById('fin-search').value = '';
    document.getElementById('fin-month-filter').value = '';
    renderTable();
  });

  await loadAll();
});
