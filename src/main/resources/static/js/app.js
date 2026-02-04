// Compute API base dynamically so the frontend calls the same origin & port the page was served from.
// Falls back to '/api/v1' for file:// or unknown protocols.
const API = (window.location && window.location.protocol && window.location.protocol.startsWith('http'))
  ? window.location.origin + '/api/v1'
  : '/api/v1';
const STORAGE_KEY = 'portfolio_user_id';
let currentUserId = parseInt(sessionStorage.getItem(STORAGE_KEY), 10) || null;
let allocationChart, growthChart, performanceChart, holdingsAllocationChart, holdingsPnLChart;

const landingEl = document.getElementById('landing');
const appEl = document.getElementById('app');

function showLanding() {
  currentUserId = null;
  sessionStorage.removeItem(STORAGE_KEY);
  if (landingEl) landingEl.classList.remove('hidden');
  if (appEl) appEl.classList.add('hidden');
}

function showApp() {
  if (!currentUserId) return;
  sessionStorage.setItem(STORAGE_KEY, String(currentUserId));
  if (landingEl) landingEl.classList.add('hidden');
  if (appEl) appEl.classList.remove('hidden');
  loadDashboard();
  loadHoldings();
  loadPerformance();
  loadSettings();
  updateUserInfo();
}

function setUserId(id) {
  currentUserId = id;
  showApp();
}

// Landing tabs
document.querySelectorAll('.landing-tabs .tab').forEach(btn => {
  btn.addEventListener('click', () => {
    const tab = btn.dataset.tab;
    document.querySelectorAll('.landing-tabs .tab').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('.landing-panel').forEach(p => p.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById(tab + 'Panel').classList.add('active');
    document.getElementById('loginMessage').textContent = '';
    document.getElementById('registerMessage').textContent = '';
  });
});

// Login (email + password)
document.getElementById('loginForm').addEventListener('submit', async e => {
  e.preventDefault();
  const msgEl = document.getElementById('loginMessage');
  msgEl.textContent = '';
  msgEl.style.color = '';
  const email = document.getElementById('loginEmail').value.trim();
  const password = document.getElementById('loginPassword').value;
  try {
    console.debug('Login attempt', { email, api: API + '/users/login' });
    const apiDebugEl = document.getElementById('apiDebug');
    if (apiDebugEl) apiDebugEl.textContent = `Calling ${API}/users/login`;
    const r = await fetch(API + '/users/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password })
    });
    const data = await r.json();
    if (r.ok && data.id) {
      setUserId(data.id);
      document.getElementById('loginEmail').value = '';
      document.getElementById('loginPassword').value = '';
    } else {
      if (apiDebugEl) apiDebugEl.textContent = `Login failed: status=${r.status} message=${data && (data.message||data.error) ? (data.message||data.error) : ''}`;
      msgEl.textContent = data.message || data.error || ('Invalid email or password — status: ' + r.status);
      msgEl.style.color = 'var(--red)';
    }
  } catch (err) {
    console.debug('Login error', err);
    if (apiDebugEl) apiDebugEl.textContent = `Network error when calling ${API}/users/login: ${err && err.message ? err.message : err}`;
    msgEl.textContent = (err && err.message) ? ('Network error: ' + err.message) : 'Login failed';
    msgEl.style.color = 'var(--red)';
  }
});

// Sign Up
document.getElementById('registerForm').addEventListener('submit', async e => {
  e.preventDefault();
  const msgEl = document.getElementById('registerMessage');
  msgEl.textContent = '';
  msgEl.style.color = '';
  try {
    const payload = {
      firstName: document.getElementById('regFirstName').value.trim(),
      lastName: document.getElementById('regLastName').value.trim(),
      email: document.getElementById('regEmail').value.trim(),
      password: document.getElementById('regPassword').value
    };
    console.debug('Register attempt', { payload, api: API + '/users/register' });
    const apiDebugEl = document.getElementById('apiDebug');
    if (apiDebugEl) apiDebugEl.textContent = `Calling ${API}/users/register`;
    const r = await fetch(API + '/users/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    const data = await r.json();
    if (r.ok && data.id) {
      if (apiDebugEl) apiDebugEl.textContent = `Registration success: id=${data.id}`;
      msgEl.textContent = 'Account created! Logging you in...';
      msgEl.style.color = 'var(--green)';
      document.getElementById('regFirstName').value = '';
      document.getElementById('regLastName').value = '';
      document.getElementById('regEmail').value = '';
      document.getElementById('regPassword').value = '';
      setUserId(data.id);
    } else {
      if (apiDebugEl) apiDebugEl.textContent = `Registration failed: status=${r.status} message=${data && (data.message||data.error) ? (data.message||data.error) : ''}`;
      msgEl.textContent = data.message || data.error || ('Registration failed — status: ' + r.status);
      msgEl.style.color = 'var(--red)';
    }
  } catch (err) {
    console.debug('Registration error', err);
    const apiDebugEl = document.getElementById('apiDebug');
    if (apiDebugEl) apiDebugEl.textContent = `Network error when calling ${API}/users/register: ${err && err.message ? err.message : err}`;
    msgEl.textContent = (err && err.message) ? ('Network error: ' + err.message) : 'Registration failed';
    msgEl.style.color = 'var(--red)';
  }
});

// Logout
document.getElementById('logoutBtn').addEventListener('click', () => {
  showLanding();
});

async function fetchJson(path) {
  const r = await fetch(API + path);
  if (!r.ok) {
    const errorText = await r.text();
    let errorMsg = r.statusText;
    try {
      const errorJson = JSON.parse(errorText);
      errorMsg = errorJson.message || errorJson.error || r.statusText;
    } catch (e) {}
    throw new Error(errorMsg);
  }
  return r.json();
}

function formatMoney(n) {
  if (n == null || n === '' || Number.isNaN(Number(n))) return '—';
  const num = Number(n);
  return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(num);
}

function formatPercent(n) {
  if (n == null || n === '' || Number.isNaN(Number(n))) return '—';
  const num = Number(n);
  const s = num.toFixed(2) + '%';
  return num >= 0 ? '+' + s : s;
}

function pnlClass(n) {
  if (n == null || n === '' || Number.isNaN(Number(n))) return '';
  return Number(n) >= 0 ? 'positive' : 'negative';
}

/** Safe number for calculations - use API value only, default 0 */
function safeNum(val) {
  if (val == null || val === '' || Number.isNaN(Number(val))) return 0;
  return Number(val);
}

document.querySelectorAll('.nav-link').forEach(link => {
  link.addEventListener('click', e => {
    e.preventDefault();
    const hash = link.getAttribute('href').slice(1);
    document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
    document.querySelectorAll('.nav-link').forEach(l => l.classList.remove('active'));
    document.getElementById(hash).classList.add('active');
    link.classList.add('active');
    if (hash === 'dashboard') loadDashboard();
    if (hash === 'holdings') loadHoldings();
    if (hash === 'performance') loadPerformance();
    if (hash === 'settings') loadSettings();
  });
});

async function loadDashboard() {
  if (!currentUserId) return;
  try {
    const analytics = await fetchJson('/portfolios/user/' + currentUserId + '/analytics');
    document.getElementById('totalAssets').textContent = formatMoney(analytics.totalAssets);
    document.getElementById('stocksValue').textContent = formatMoney(analytics.totalPortfolioValue);
    document.getElementById('cashBalance').textContent = formatMoney(analytics.cashBalance);
    const pnlEl = document.getElementById('unrealizedPnL');
    pnlEl.textContent = formatMoney(analytics.unrealizedPnL);
    pnlEl.className = 'value pnl ' + pnlClass(analytics.unrealizedPnL);

    const alloc = analytics.allocation || {};
    const stocksVal = Math.max(Number(alloc.stocksValue || 0), 0);
    const cashVal = Math.max(Number(alloc.cashValue || 0), 0);
    const totalAlloc = stocksVal + cashVal || 1;
    const allocLabels = stocksVal === 0 && cashVal === 0 ? ['No assets'] : (stocksVal && !cashVal ? ['Stocks'] : !stocksVal && cashVal ? ['Cash'] : ['Stocks', 'Cash']);
    const allocData = stocksVal === 0 && cashVal === 0 ? [1] : (stocksVal && !cashVal ? [stocksVal] : !stocksVal && cashVal ? [cashVal] : [stocksVal, cashVal]);
    const allocColors = allocData.length === 1 && stocksVal === 0 && cashVal === 0 ? ['#6b7280'] : (allocData.length === 1 ? ['#6366f1'] : ['#6366f1', '#10b981']);
    if (allocationChart) allocationChart.destroy();
    allocationChart = new Chart(document.getElementById('allocationChart'), {
      type: 'doughnut',
      data: {
        labels: allocLabels,
        datasets: [{ data: allocData, backgroundColor: allocColors, borderWidth: 0, hoverOffset: 12 }]
      },
      options: {
        ...chartDefaults,
        cutout: '58%',
        plugins: {
          ...chartDefaults.plugins,
          legend: { ...chartDefaults.plugins.legend, position: 'bottom' },
          tooltip: { callbacks: { label: (ctx) => { const t = ctx.dataset.data.reduce((a,b)=>a+b,0); return `${ctx.label}: ${formatMoney(ctx.raw)} (${t > 0 ? ((ctx.raw / t) * 100).toFixed(1) : 0}%)`; } } }
        }
      }
    });

    const costB = Number(analytics.totalCostBasis || 0);
    const portVal = Number(analytics.totalPortfolioValue ?? analytics.totalCostBasis ?? 0);
    const growthData = [costB, costB + (portVal - costB) * 0.33, portVal];
    if (growthChart) growthChart.destroy();
    growthChart = new Chart(document.getElementById('growthChart'), {
      type: 'line',
      data: {
        labels: ['Cost basis', 'Mid', 'Current'],
        datasets: [{ label: 'Portfolio value', data: growthData, borderColor: '#6366f1', backgroundColor: 'rgba(99, 102, 241, 0.2)', fill: true, tension: 0.4, borderWidth: 2.5, pointRadius: 5, pointHoverRadius: 7 }]
      },
      options: { ...chartDefaults }
    });

    const trending = await fetchJson('/stocks/trending');
    const listEl = document.getElementById('trendingList');
    listEl.innerHTML = (trending.slice(0, 10) || []).map(s => {
      const changeClass = s.changePercent != null && Number(s.changePercent) >= 0 ? 'positive' : 'negative';
      return `<div class="trending-item"><span class="symbol">${s.symbol || '—'}</span><span class="price">${formatMoney(s.price)}</span><span class="change ${changeClass}">${formatPercent(s.changePercent)}</span></div>`;
    }).join('');

    loadStockNews();
  } catch (e) {
    console.error(e);
    document.getElementById('totalAssets').textContent = 'Error';
  }
}

const chartDefaults = {
  responsive: true,
  maintainAspectRatio: true,
  plugins: {
    legend: { labels: { color: '#9ca3af', font: { family: 'Outfit', size: 12 } } }
  },
  scales: {
    x: { grid: { color: 'rgba(255,255,255,0.06)' }, ticks: { color: '#9ca3af', font: { size: 11 } } },
    y: { grid: { color: 'rgba(255,255,255,0.06)' }, ticks: { color: '#9ca3af', font: { size: 11 } }, beginAtZero: true }
  }
};

async function loadStockNews() {
  const listEl = document.getElementById('stockNewsList');
  const msgEl = document.getElementById('stockNewsMessage');
  if (!listEl) return;
  listEl.innerHTML = '';
  if (msgEl) msgEl.textContent = '';
  try {
    const news = await fetchJson('/stocks/news?limit=8');
    if (!Array.isArray(news) || news.length === 0) {
      listEl.innerHTML = '<p class="stock-news-empty">No recent news available.</p>';
      return;
    }
    listEl.innerHTML = news.map(n => {
      const title = (n.title || '').trim() || 'No title';
      const summary = (n.summary || '').trim().slice(0, 160) + ((n.summary || '').length > 160 ? '…' : '');
      const url = (n.url || '').trim() || '#';
      const source = (n.source || '').trim() || 'Source';
      return `<article class="stock-news-item">
        <h4 class="stock-news-title"><a href="${escapeHtml(url)}" target="_blank" rel="noopener">${escapeHtml(title)}</a></h4>
        ${summary ? `<p class="stock-news-summary">${escapeHtml(summary)}</p>` : ''}
        <span class="stock-news-meta">${escapeHtml(source)}</span>
      </article>`;
    }).join('');
  } catch (e) {
    if (msgEl) msgEl.textContent = 'News could not be loaded.';
    listEl.innerHTML = '<p class="stock-news-empty">Unable to load news.</p>';
  }
}

function escapeHtml(s) {
  const div = document.createElement('div');
  div.textContent = s;
  return div.innerHTML;
}

async function loadHoldings() {
  if (!currentUserId) return;
  try {
    const analytics = await fetchJson('/portfolios/user/' + currentUserId + '/analytics');
    const invs = Array.isArray(analytics.investments) ? analytics.investments : [];

    // Summary: use API values only for correct debit/credit display
    const totalCost = safeNum(analytics.totalCostBasis);
    const currentValue = safeNum(analytics.totalPortfolioValue);
    const netPnL = safeNum(analytics.unrealizedPnL);
    const netPnLPercent = analytics.unrealizedPnLPercent != null && !Number.isNaN(Number(analytics.unrealizedPnLPercent)) ? Number(analytics.unrealizedPnLPercent) : null;

    document.getElementById('holdingsTotalCost').textContent = formatMoney(totalCost);
    document.getElementById('holdingsCurrentValue').textContent = formatMoney(currentValue);
    const netPnLEl = document.getElementById('holdingsNetPnL');
    netPnLEl.textContent = formatMoney(netPnL);
    netPnLEl.className = 'value pnl ' + pnlClass(netPnL);
    const netPctEl = document.getElementById('holdingsNetPnLPercent');
    netPctEl.textContent = formatPercent(netPnLPercent);
    netPctEl.className = 'value pnl ' + pnlClass(netPnLPercent);

    // Charts
    if (holdingsAllocationChart) holdingsAllocationChart.destroy();
    if (holdingsPnLChart) holdingsPnLChart.destroy();

    if (invs.length > 0) {
      const labels = invs.map(i => i.stockSymbol || '?');
      const marketValues = invs.map(i => {
        const mv = i.marketValue != null ? Number(i.marketValue) : 0;
        const cost = (Number(i.buyPrice) || 0) * (Number(i.quantity) || 0);
        return mv > 0 ? mv : (cost > 0 ? cost : 1);
      });
      const pnlValues = invs.map(i => (i.unrealizedPnL != null ? Number(i.unrealizedPnL) : 0));
      const pnlMax = Math.max(...pnlValues.map(Math.abs), 1);
      const colors = ['#6366f1', '#10b981', '#f59e0b', '#8b5cf6', '#06b6d4', '#ec4899', '#f97316', '#14b8a6', '#a855f7', '#22c55e'];

      holdingsAllocationChart = new Chart(document.getElementById('holdingsAllocationChart'), {
        type: 'doughnut',
        data: {
          labels,
          datasets: [{ data: marketValues, backgroundColor: colors.slice(0, labels.length), borderWidth: 0, hoverOffset: 8 }]
        },
        options: {
          ...chartDefaults,
          cutout: '58%',
          plugins: {
            ...chartDefaults.plugins,
            legend: { ...chartDefaults.plugins.legend, position: 'bottom' },
            tooltip: { callbacks: { label: (ctx) => `${ctx.label}: ${formatMoney(ctx.raw)} (${((ctx.raw / ctx.dataset.data.reduce((a,b)=>a+b,0)) * 100).toFixed(1)}%)` } }
          }
        });

      holdingsPnLChart = new Chart(document.getElementById('holdingsPnLChart'), {
        type: 'bar',
        data: {
          labels,
          datasets: [{
            label: 'P/L ($)',
            data: pnlValues,
            backgroundColor: pnlValues.map(v => v >= 0 ? 'rgba(16, 185, 129, 0.9)' : 'rgba(244, 63, 94, 0.9)'),
            borderRadius: 8,
            borderSkipped: false
          }]
        },
        options: {
          ...chartDefaults,
          indexAxis: 'y',
          scales: {
            ...chartDefaults.scales,
            x: { ...chartDefaults.scales.x, suggestedMin: -pnlMax - 50, suggestedMax: pnlMax + 50 },
            y: { ...chartDefaults.scales.y, grid: { display: false } }
          },
          plugins: { legend: { display: false } }
        }
      });
    }

    // Table
    const tbody = document.getElementById('holdingsBody');
    if (!tbody) return;
    tbody.innerHTML = invs.map(i => {
      const pctClass = pnlClass(i.unrealizedPnLPercent);
      const pnlClassStr = pnlClass(i.unrealizedPnL);
      const dayChgClass = i.dayChangePercent != null && Number(i.dayChangePercent) >= 0 ? 'positive' : 'negative';
      const qty = Number(i.quantity);
      const sym = (i.stockSymbol || '').replace(/"/g, '&quot;');
      const priceStale = i.priceFromApi === false || i.priceFromApi == null ? true : false;
      const staleBadge = priceStale ? '<span class="price-stale" title="Live price unavailable">⚠</span>' : '';
      // include a compact News button alongside Sell
      return `<tr>
        <td>${i.stockSymbol || '—'}</td>
        <td>${i.companyName || '—'}</td>
        <td>${qty}</td>
        <td>${formatMoney(i.buyPrice)}</td>
        <td>${formatMoney(i.currentPrice)} ${staleBadge}</td>
        <td>${formatMoney(i.marketValue)}</td>
        <td class="${pnlClassStr}">${formatMoney(i.unrealizedPnL)}</td>
        <td class="${pctClass}">${formatPercent(i.unrealizedPnLPercent)}</td>
        <td class="${dayChgClass}">${formatPercent(i.dayChangePercent)}</td>
        <td>
          <button type="button" class="btn-news-row" data-symbol="${sym}" title="View news">News</button>
          <button type="button" class="btn-refresh-row" data-symbol="${sym}" title="Refresh price">⟳</button>
          <button type="button" class="btn-sell-row btn-primary" data-symbol="${sym}" data-quantity="${qty}" title="Pre-fill sell form">Sell</button>
        </td>
      </tr>`;
    }).join('') || '<tr><td colspan="10">No holdings. Add holding above.</td></tr>';
  } catch (e) {
    console.error(e);
    const tbody = document.getElementById('holdingsBody');
    if (tbody) tbody.innerHTML = '<tr><td colspan="10">Error loading holdings</td></tr>';
    document.getElementById('holdingsTotalCost').textContent = '—';
    document.getElementById('holdingsCurrentValue').textContent = '—';
    document.getElementById('holdingsNetPnL').textContent = '—';
    document.getElementById('holdingsNetPnLPercent').textContent = '—';
  }
}

// Add money (Holdings page)
document.getElementById('addMoneyFormHoldings').addEventListener('submit', async e => {
  e.preventDefault();
  const amount = parseFloat(document.getElementById('addMoneyAmountHoldings').value);
  const msgEl = document.getElementById('addMoneyMessageHoldings');
  if (!amount || amount < 0.01) {
    msgEl.textContent = 'Enter a valid amount (min $0.01)';
    msgEl.className = 'form-message error';
    return;
  }
  msgEl.textContent = '';
  msgEl.className = 'form-message';
  try {
    const r = await fetch(API + '/bank-accounts/user/' + currentUserId + '/add-money', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ amount })
    });
    const data = await r.json();
    // Improve add/sell UI messages: use newBalance and marketValue when provided
    if (r.ok && (data.balance != null || data.balance === 0)) {
      msgEl.textContent = 'Credit: +' + formatMoney(amount) + ' → New balance: ' + formatMoney(data.balance);
      msgEl.className = 'form-message success';
      document.getElementById('addMoneyAmountHoldings').value = '';
      loadDashboard();
      loadHoldings();
    } else {
      msgEl.textContent = data.message || data.error || 'Failed to add money';
      msgEl.className = 'form-message error';
    }
  } catch (err) {
    msgEl.textContent = err.message || 'Failed to add money';
    msgEl.className = 'form-message error';
  }
});

// Add money (Settings page)
document.getElementById('addMoneyFormSettings').addEventListener('submit', async e => {
  e.preventDefault();
  const amount = parseFloat(document.getElementById('addMoneyAmountSettings').value);
  const msgEl = document.getElementById('addMoneyMessageSettings');
  if (!amount || amount < 0.01) {
    msgEl.textContent = 'Enter a valid amount (min $0.01)';
    msgEl.className = 'form-message error';
    return;
  }
  msgEl.textContent = '';
  msgEl.className = 'form-message';
  try {
    const r = await fetch(API + '/bank-accounts/user/' + currentUserId + '/add-money', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ amount })
    });
    const data = await r.json();
    // Improve add/sell UI messages: use newBalance and marketValue when provided
    if (r.ok && (data.balance != null || data.balance === 0)) {
      msgEl.textContent = 'Credit: +' + formatMoney(amount) + ' → New balance: ' + formatMoney(data.balance);
      msgEl.className = 'form-message success';
      document.getElementById('addMoneyAmountSettings').value = '';
      loadSettings();
      loadDashboard();
    } else {
      msgEl.textContent = data.message || data.error || 'Failed to add money';
      msgEl.className = 'form-message error';
    }
  } catch (err) {
    msgEl.textContent = err.message || 'Failed to add money';
    msgEl.className = 'form-message error';
  }
});

// Sell stock (credits proceeds to balance)
document.getElementById('sellStockForm').addEventListener('submit', async e => {
  e.preventDefault();
  const msgEl = document.getElementById('sellStockMessage');
  msgEl.textContent = '';
  msgEl.className = 'form-message';
  const symbol = document.getElementById('sellSymbol').value.trim().toUpperCase();
  const quantity = parseFloat(document.getElementById('sellQuantity').value);
  if (!symbol || !quantity || quantity <= 0) {
    msgEl.textContent = 'Enter symbol and quantity.';
    msgEl.className = 'form-message error';
    return;
  }
  try {
    const r = await fetch(API + '/investments/sell', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: currentUserId, symbol, quantity })
    });
    const data = await r.json();
    if (r.ok) {
      const proceeds = data.marketValue != null ? Number(data.marketValue) : 0;
      const newBal = data.newBalance != null ? formatMoney(data.newBalance) : '';
      msgEl.textContent = newBal
        ? `Sold. Proceeds credited: ${formatMoney(proceeds)}. New balance: ${newBal}`
        : `Sold. Proceeds credited: ${formatMoney(proceeds)}.`;
      msgEl.className = 'form-message success';
      document.getElementById('sellSymbol').value = '';
      document.getElementById('sellQuantity').value = '';
      loadDashboard();
      loadHoldings();
    } else {
      msgEl.textContent = data.message || data.error || 'Sell failed';
      msgEl.className = 'form-message error';
    }
  } catch (err) {
    msgEl.textContent = err.message || 'Sell failed';
    msgEl.className = 'form-message error';
  }
});

// Sell row button: pre-fill sell form
document.getElementById('holdingsBody').addEventListener('click', e => {
  const btn = e.target.closest('.btn-sell-row');
  if (!btn) return;
  const symbol = btn.dataset.symbol || '';
  const quantity = btn.dataset.quantity || '';
  document.getElementById('sellSymbol').value = symbol;
  document.getElementById('sellQuantity').value = quantity;
  document.getElementById('sellStockForm').scrollIntoView({ behavior: 'smooth', block: 'center' });
});

// Add Holding form
document.getElementById('addHoldingForm').addEventListener('submit', async e => {
  e.preventDefault();
  const msgEl = document.getElementById('addHoldingMessage');
  msgEl.textContent = '';
  msgEl.className = 'form-message';
  const symbol = document.getElementById('holdSymbol').value.trim().toUpperCase();
  const quantity = parseFloat(document.getElementById('holdQuantity').value);
  const buyPrice = parseFloat(document.getElementById('holdBuyPrice').value);
  try {
    const r = await fetch(API + '/investments/add', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        userId: currentUserId,
        symbol,
        quantity,
        buyPrice
      })
    });
    const data = await r.json();
    if (r.ok && data.id) {
      const newBal = data.newBalance != null ? formatMoney(data.newBalance) : '';
      // calculate cost for explicit message when not returned
      const cost = (quantity && buyPrice) ? (Number(quantity) * Number(buyPrice)) : null;
      msgEl.textContent = newBal
        ? `Holding added. Cost deducted: ${cost != null ? formatMoney(cost) : formatMoney(i.buyPrice)}. New balance: ${newBal}`
        : `Holding added. Cost deducted from account.`;
      msgEl.className = 'form-message success';
      document.getElementById('holdSymbol').value = '';
      document.getElementById('holdQuantity').value = '';
      document.getElementById('holdBuyPrice').value = '';
      loadHoldings();
      loadDashboard();
      loadSettings();
    } else {
      msgEl.textContent = data.message || data.error || 'Failed to add holding';
      msgEl.className = 'form-message error';
    }
  } catch (err) {
    msgEl.textContent = err.message || 'Failed to add holding';
    msgEl.className = 'form-message error';
  }
});

async function loadPerformance() {
  if (!currentUserId) return;
  try {
    const analytics = await fetchJson('/portfolios/user/' + currentUserId + '/analytics');
    document.getElementById('costBasis').textContent = formatMoney(analytics.totalCostBasis);
    document.getElementById('currentValue').textContent = formatMoney(analytics.totalPortfolioValue);
    const pnlEl = document.getElementById('perfPnL');
    pnlEl.textContent = formatMoney(analytics.unrealizedPnL);
    pnlEl.className = 'value pnl ' + pnlClass(analytics.unrealizedPnL);
    const pctEl = document.getElementById('perfPnLPercent');
    pctEl.textContent = formatPercent(analytics.unrealizedPnLPercent);
    pctEl.className = 'value pnl ' + pnlClass(analytics.unrealizedPnLPercent);

    const mockData = [
      analytics.totalCostBasis || 0,
      (Number(analytics.totalCostBasis || 0) + Number(analytics.unrealizedPnL || 0)) * 0.97,
      analytics.totalPortfolioValue || analytics.totalCostBasis || 0
    ];
    if (performanceChart) performanceChart.destroy();
    performanceChart = new Chart(document.getElementById('performanceChart'), {
      type: 'line',
      data: {
        labels: ['30d ago', '15d ago', 'Today'],
        datasets: [{ label: 'Portfolio value', data: mockData, borderColor: '#6366f1', backgroundColor: 'rgba(99, 102, 241, 0.15)', fill: true, tension: 0.35, borderWidth: 2, pointRadius: 4 }]
      },
      options: { ...chartDefaults }
    });
  } catch (e) {
    console.error(e);
  }
}

async function loadSettings() {
  if (!currentUserId) return;
  const emailField = document.getElementById('email');
  const firstNameField = document.getElementById('firstName');
  const lastNameField = document.getElementById('lastName');
  try {
    const user = await fetchJson('/users/' + currentUserId);
    firstNameField.value = user.firstName || '';
    lastNameField.value = user.lastName || '';
    emailField.value = user.email || '';
    emailField.style.borderColor = '';
    emailField.placeholder = '';
  } catch (e) {
    firstNameField.value = '';
    lastNameField.value = '';
    emailField.value = '';
    emailField.placeholder = 'Error loading user';
    emailField.style.borderColor = '#f85149';
  }
  try {
    const bank = await fetchJson('/bank-accounts/user/' + currentUserId);
    const balanceFormatted = formatMoney(bank.balance);
    document.getElementById('bankDetails').innerHTML = `
      <p><strong>Account:</strong> ${bank.accountNumber || '—'}</p>
      <p><strong>Bank:</strong> ${bank.bankName || '—'}</p>
      <p><strong>Available balance:</strong> <span class="bank-balance-value">${balanceFormatted}</span></p>
    `;
  } catch (e) {
    document.getElementById('bankDetails').innerHTML = '<p style="color: var(--red);">Error loading bank account.</p>';
  }
}

function updateUserInfo() {
  if (!currentUserId) return;
  fetchJson('/users/' + currentUserId).then(u => {
    document.getElementById('userInfo').textContent = u.email ? `User: ${u.email}` : '';
  }).catch(() => {
    document.getElementById('userInfo').textContent = 'User: ' + currentUserId;
  });
}

document.getElementById('profileForm').addEventListener('submit', async e => {
  e.preventDefault();
  try {
    await fetch(API + '/users/' + currentUserId, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        firstName: document.getElementById('firstName').value,
        lastName: document.getElementById('lastName').value
      })
    });
    loadSettings();
    updateUserInfo();
  } catch (err) {
    console.error(err);
  }
});

// Gemini chatbot
(function initChatbot() {
  const panel = document.getElementById('chatbotPanel');
  const toggle = document.getElementById('chatbotToggle');
  const closeBtn = document.getElementById('chatbotClose');
  const messagesEl = document.getElementById('chatbotMessages');
  const inputEl = document.getElementById('chatbotInput');
  const sendBtn = document.getElementById('chatbotSend');
  if (!panel || !toggle || !messagesEl || !inputEl) return;

  function openChat() { panel.classList.remove('hidden'); inputEl.focus(); }
  function closeChat() { panel.classList.add('hidden'); }
  toggle.addEventListener('click', () => panel.classList.contains('hidden') ? openChat() : closeChat());
  closeBtn.addEventListener('click', closeChat);

  function appendMessage(role, text) {
    const div = document.createElement('div');
    div.className = 'chatbot-msg ' + (role === 'user' ? 'chatbot-msg-user' : 'chatbot-msg-bot');
    div.innerHTML = '<span class="chatbot-msg-label">' + (role === 'user' ? 'You' : 'Assistant') + '</span><p>' + escapeHtml(text) + '</p>';
    messagesEl.appendChild(div);
    messagesEl.scrollTop = messagesEl.scrollHeight;
  }

  async function sendMessage() {
    const text = (inputEl.value || '').trim();
    if (!text) return;
    inputEl.value = '';
    appendMessage('user', text);
    sendBtn.disabled = true;
    try {
      const r = await fetch(API + '/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ message: text })
      });
      const data = await r.json();
      appendMessage('assistant', (data.reply != null ? data.reply : 'No response.'));
    } catch (err) {
      appendMessage('assistant', 'Sorry, something went wrong. Please try again.');
    }
    sendBtn.disabled = false;
  }
  sendBtn.addEventListener('click', sendMessage);
  inputEl.addEventListener('keydown', e => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(); } });
})();

// Delegate per-row refresh button
const holdingsBodyEl = document.getElementById('holdingsBody');
if (holdingsBodyEl) {
  holdingsBodyEl.addEventListener('click', async e => {
    const refreshBtn = e.target.closest('.btn-refresh-row');
    if (refreshBtn) {
      const sym = (refreshBtn.dataset.symbol || '').trim();
      if (!sym) return;
      try {
        refreshBtn.disabled = true;
        await fetchJson('/stocks/price/' + encodeURIComponent(sym) + '/refresh');
        // small delay to allow backend cache update
        setTimeout(() => loadHoldings(), 250);
      } catch (err) {
        console.error('Refresh failed', err);
      }
      refreshBtn.disabled = false;
      return;
    }
    const newsBtn = e.target.closest('.btn-news-row');
    if (newsBtn) {
      const sym = newsBtn.dataset.symbol || '';
      openStockNewsModal(sym);
      return;
    }
  });
}

// Initial: show landing or app
if (currentUserId) {
  showApp();
} else {
  showLanding();
}
