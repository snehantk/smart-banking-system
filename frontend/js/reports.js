document.addEventListener('DOMContentLoaded', async () => {
  const user = SmartBankAPI.initAppShell('reports', 'Financial Analysis & Reports', 'Interactive analytics, budget utilization, and PDF / CSV report exports');
  if (!user) return;

  const today = new Date();
  const monthStart = new Date(today.getFullYear(), today.getMonth(), 1);
  document.getElementById('rep-start').value = monthStart.toISOString().split('T')[0];
  document.getElementById('rep-end').value = today.toISOString().split('T')[0];

  let latestReport = null;

  const loadReport = async () => {
    const start = document.getElementById('rep-start').value;
    const end = document.getElementById('rep-end').value;

    try {
      await SmartBankAPI.fetchFast(`/reports?startDate=${start}&endDate=${end}`, (r) => {
        if (!r) return;
        latestReport = r;

        document.getElementById('rep-income').textContent = SmartBankAPI.formatCurrency(r.totalIncome);
        document.getElementById('rep-expense').textContent = SmartBankAPI.formatCurrency(r.totalExpense);
        document.getElementById('rep-savings').textContent = SmartBankAPI.formatCurrency(r.netSavings);
        document.getElementById('rep-savings-rate').textContent = `Savings rate: ${r.savingsRatePercent}%`;
        document.getElementById('rep-tx-count').textContent = r.transactionCount;
        document.getElementById('rep-tx-vol').textContent = `Deposits: ${SmartBankAPI.formatCurrency(r.totalDepositVolume)} | Transfers: ${SmartBankAPI.formatCurrency(r.totalTransferVolume)}`;

        SmartBankCharts.renderIncomeExpenseBar('rep-bar-chart', r.monthlyComparison || []);
        SmartBankCharts.renderCategoryChart('rep-expense-doughnut', r.expenseByCategory || {}, 'doughnut');
        SmartBankCharts.renderCategoryChart('rep-income-pie', r.incomeByCategory || {}, 'pie');
        SmartBankCharts.renderSavingsLineChart('rep-savings-line', r.monthlyComparison || []);

        const budWrap = document.getElementById('rep-budget-table');
        const budgets = r.budgetUtilization || [];
        budWrap.innerHTML = budgets.length ? `
          <table class="data-table">
            <thead><tr><th>Category</th><th>Limit</th><th>Spent</th><th>Remaining</th><th>Usage</th></tr></thead>
            <tbody>
              ${budgets.map(b => {
                const cls = b.alertStatus === 'EXCEEDED' ? 'badge-danger' : b.alertStatus === 'WARNING' ? 'badge-warning' : 'badge-success';
                return `
                  <tr>
                    <td style="font-weight:600;">${SmartBankAPI.escapeHtml(b.category)}</td>
                    <td class="mono">${SmartBankAPI.formatCurrency(b.budgetAmount)}</td>
                    <td class="mono">${SmartBankAPI.formatCurrency(b.spentAmount)}</td>
                    <td class="mono">${SmartBankAPI.formatCurrency(b.remainingAmount)}</td>
                    <td><span class="badge ${cls}">${b.utilizationPercent}%</span></td>
                  </tr>`;
              }).join('')}
            </tbody>
          </table>` : `<div class="empty-state"><p>No budgets set for this period's month.</p></div>`;

        const goalWrap = document.getElementById('rep-goals-table');
        const goals = r.savingsGoals || [];
        goalWrap.innerHTML = goals.length ? `
          <table class="data-table">
            <thead><tr><th>Goal</th><th>Saved</th><th>Target</th><th>Progress</th><th>Status</th></tr></thead>
            <tbody>
              ${goals.map(g => `
                <tr>
                  <td style="font-weight:600;">${SmartBankAPI.escapeHtml(g.goalName)}</td>
                  <td class="mono">${SmartBankAPI.formatCurrency(g.savedAmount)}</td>
                  <td class="mono">${SmartBankAPI.formatCurrency(g.targetAmount)}</td>
                  <td class="mono" style="font-weight:700;">${g.progressPercent}%</td>
                  <td><span class="badge ${g.status === 'COMPLETED' ? 'badge-success' : 'badge-teal'}">${SmartBankAPI.escapeHtml(g.status)}</span></td>
                </tr>`).join('')}
            </tbody>
          </table>` : `<div class="empty-state"><p>No savings goals created yet.</p></div>`;

        const txWrap = document.getElementById('rep-tx-table');
        const txs = r.transactions || [];
        if (!txs.length) {
          txWrap.innerHTML = `<div class="empty-state"><p>No bank transactions found in this date range.</p></div>`;
        } else {
          txWrap.innerHTML = `
            <table class="data-table">
              <thead>
                <tr><th>Ref</th><th>Type</th><th>Sender</th><th>Receiver</th><th>Amount</th><th>Status</th><th>Date</th></tr>
              </thead>
              <tbody>
                ${txs.map(t => `
                  <tr>
                    <td class="mono">${SmartBankAPI.escapeHtml(t.transactionRef)}</td>
                    <td><span class="badge badge-teal">${SmartBankAPI.escapeHtml(t.transactionType)}</span></td>
                    <td class="mono">${t.senderAccountNumber ? SmartBankAPI.escapeHtml(t.senderAccountNumber) : '—'}</td>
                    <td class="mono">${t.receiverAccountNumber ? SmartBankAPI.escapeHtml(t.receiverAccountNumber) : '—'}</td>
                    <td class="mono" style="font-weight:700;">${SmartBankAPI.formatCurrency(t.amount)}</td>
                    <td>${SmartBankAPI.escapeHtml(t.status)}</td>
                    <td>${SmartBankAPI.formatDateTime(t.transactionDate)}</td>
                  </tr>`).join('')}
              </tbody>
            </table>`;
        }
      });
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  };

  document.getElementById('rep-generate-btn').addEventListener('click', loadReport);

  document.getElementById('export-csv-btn').addEventListener('click', async () => {
    const start = document.getElementById('rep-start').value;
    const end = document.getElementById('rep-end').value;
    try {
      await SmartBankAPI.downloadFile(`/reports/export/csv?startDate=${start}&endDate=${end}`, `smartbank-report-${start}-to-${end}.csv`);
      SmartBankAPI.showToast('CSV report downloaded!', 'success');
    } catch (err) {
      SmartBankAPI.showToast(err.message, 'error');
    }
  });

  document.getElementById('export-pdf-btn').addEventListener('click', async () => {
    if (!latestReport) return;
    if (!window.jspdf || !window.jspdf.jsPDF) {
      try {
        await SmartBankAPI.loadScript('https://cdnjs.cloudflare.com/ajax/libs/jspdf/2.5.1/jspdf.umd.min.js');
      } catch {
        window.print();
        return;
      }
    }
    if (!window.jspdf || !window.jspdf.jsPDF) {
      window.print();
      return;
    }

    const { jsPDF } = window.jspdf;
    const doc = new jsPDF();
    let y = 18;

    doc.setFontSize(16);
    doc.setTextColor(15, 39, 68);
    doc.text('SmartBank - Financial Analysis Report', 14, y);
    y += 8;

    doc.setFontSize(10);
    doc.setTextColor(100, 116, 139);
    doc.text(`Customer: ${user.fullName} (${user.email})`, 14, y);
    y += 6;
    doc.text(`Period: ${latestReport.startDate} to ${latestReport.endDate}`, 14, y);
    y += 10;

    doc.setFontSize(11);
    doc.setTextColor(15, 23, 42);
    doc.text(`Total Income: INR ${Number(latestReport.totalIncome).toFixed(2)}`, 14, y); y += 7;
    doc.text(`Total Expenses: INR ${Number(latestReport.totalExpense).toFixed(2)}`, 14, y); y += 7;
    doc.text(`Net Savings: INR ${Number(latestReport.netSavings).toFixed(2)} (${latestReport.savingsRatePercent}%)`, 14, y); y += 7;
    doc.text(`Bank Transactions: ${latestReport.transactionCount}`, 14, y); y += 12;

    doc.setFontSize(12);
    doc.setTextColor(13, 148, 136);
    doc.text('Expense Breakdown by Category', 14, y); y += 7;
    doc.setFontSize(10);
    doc.setTextColor(30, 41, 59);
    const expEntries = Object.entries(latestReport.expenseByCategory || {});
    if (!expEntries.length) {
      doc.text('No expenses in selected range.', 14, y); y += 7;
    } else {
      expEntries.forEach(([cat, amt]) => {
        doc.text(`- ${cat}: INR ${Number(amt).toFixed(2)}`, 16, y);
        y += 6;
      });
    }

    y += 6;
    doc.setFontSize(12);
    doc.setTextColor(13, 148, 136);
    doc.text('Budget Utilization', 14, y); y += 7;
    doc.setFontSize(9);
    doc.setTextColor(30, 41, 59);
    const repBudgets = latestReport.budgetUtilization || [];
    if (!repBudgets.length) {
      doc.text('No budgets configured for this period.', 14, y); y += 6;
    } else {
      repBudgets.forEach(b => {
        if (y > 275) { doc.addPage(); y = 20; }
        doc.text(`- ${b.category}: Spent INR ${Number(b.spentAmount).toFixed(2)} / INR ${Number(b.budgetAmount).toFixed(2)} (${b.utilizationPercent}%)`, 16, y);
        y += 6;
      });
    }

    y += 6;
    doc.setFontSize(12);
    doc.setTextColor(13, 148, 136);
    doc.text('Recent Transactions (Up to 12)', 14, y); y += 7;
    doc.setFontSize(9);
    doc.setTextColor(30, 41, 59);
    (latestReport.transactions || []).slice(0, 12).forEach(t => {
      if (y > 275) { doc.addPage(); y = 20; }
      doc.text(`${t.transactionRef} | ${t.transactionType} | INR ${Number(t.amount).toFixed(2)} | ${t.status} | ${SmartBankAPI.formatDate(t.transactionDate)}`, 14, y);
      y += 6;
    });

    doc.save(`smartbank-report-${latestReport.startDate}-to-${latestReport.endDate}.pdf`);
    SmartBankAPI.showToast('PDF report generated and downloaded!', 'success');
  });

  await loadReport();
});
