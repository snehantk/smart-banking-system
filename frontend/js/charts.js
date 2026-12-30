/**
 * Smart Banking & Financial Management System - Chart.js Helpers
 */

const SmartBankCharts = (() => {
  const CHART_CDN = 'https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js';
  const registry = {};
  const pending = {};
  let chartLoadPromise = null;

  function ensureChartLib(canvasId, fn, args) {
    if (typeof Chart !== 'undefined') return true;
    pending[canvasId] = () => fn(...args);
    if (!chartLoadPromise) {
      const loader = (typeof SmartBankAPI !== 'undefined' && SmartBankAPI.loadScript)
        ? SmartBankAPI.loadScript(CHART_CDN)
        : new Promise((resolve, reject) => {
            const s = document.createElement('script');
            s.src = CHART_CDN;
            s.async = true;
            s.onload = () => resolve();
            s.onerror = reject;
            document.head.appendChild(s);
          });
      chartLoadPromise = loader.then(() => {
        if (typeof Chart === 'undefined') return;
        const queued = Object.keys(pending);
        queued.forEach((id) => {
          const run = pending[id];
          delete pending[id];
          if (run) run();
        });
      }).catch(() => {});
    }
    return false;
  }

  const PALETTE = [
    '#0d9488', '#2563eb', '#4f46e5', '#f59e0b',
    '#10b981', '#0ea5e9', '#ec4899', '#0f2744'
  ];

  function destroyChart(id) {
    if (registry[id]) {
      registry[id].destroy();
      delete registry[id];
    }
  }

  function renderIncomeExpenseBar(canvasId, trendData) {
    const el = document.getElementById(canvasId);
    if (!el) return;
    if (!ensureChartLib(canvasId, renderIncomeExpenseBar, [canvasId, trendData])) return;
    destroyChart(canvasId);

    const labels = (trendData || []).map(d => d.label);
    const incomes = (trendData || []).map(d => Number(d.income || 0));
    const expenses = (trendData || []).map(d => Number(d.expense || 0));

    registry[canvasId] = new Chart(el, {
      type: 'bar',
      data: {
        labels,
        datasets: [
          {
            label: 'Income',
            data: incomes,
            backgroundColor: '#0d9488',
            borderRadius: 6
          },
          {
            label: 'Expenses',
            data: expenses,
            backgroundColor: '#2563eb',
            borderRadius: 6
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { position: 'top' }
        },
        scales: {
          y: {
            beginAtZero: true,
            ticks: {
              callback: (v) => '₹' + Number(v).toLocaleString('en-IN')
            }
          }
        }
      }
    });
  }

  function renderCategoryChart(canvasId, categoryMap, type = 'doughnut') {
    const el = document.getElementById(canvasId);
    if (!el) return;
    if (!ensureChartLib(canvasId, renderCategoryChart, [canvasId, categoryMap, type])) return;
    destroyChart(canvasId);

    const entries = Object.entries(categoryMap || {});
    const labels = entries.length ? entries.map(e => e[0]) : ['No Data'];
    const values = entries.length ? entries.map(e => Number(e[1])) : [1];
    const colors = entries.length ? labels.map((_, idx) => PALETTE[idx % PALETTE.length]) : ['#e2e8f0'];

    registry[canvasId] = new Chart(el, {
      type,
      data: {
        labels,
        datasets: [{
          data: values,
          backgroundColor: colors,
          borderWidth: 2,
          borderColor: '#ffffff'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { position: 'bottom' }
        }
      }
    });
  }

  function renderSavingsLineChart(canvasId, trendData) {
    const el = document.getElementById(canvasId);
    if (!el) return;
    if (!ensureChartLib(canvasId, renderSavingsLineChart, [canvasId, trendData])) return;
    destroyChart(canvasId);

    const labels = (trendData || []).map(d => d.label);
    const savings = (trendData || []).map(d => Number(d.savings || 0));

    registry[canvasId] = new Chart(el, {
      type: 'line',
      data: {
        labels,
        datasets: [{
          label: 'Net Monthly Savings',
          data: savings,
          borderColor: '#0d9488',
          backgroundColor: 'rgba(13, 148, 136, 0.14)',
          fill: true,
          tension: 0.35,
          pointRadius: 4,
          pointBackgroundColor: '#0f2744'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          y: {
            ticks: {
              callback: (v) => '₹' + Number(v).toLocaleString('en-IN')
            }
          }
        }
      }
    });
  }

  return {
    destroyChart,
    renderIncomeExpenseBar,
    renderCategoryChart,
    renderSavingsLineChart
  };
})();
