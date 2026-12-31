(() => {
  'use strict';

  const D = window.GC_DATA;
  const P = window.GC_PERF;
  const STORAGE_KEY = 'gymchief_web_state_v1';
  const DAY_MS = D.DAY_MS;
  const PAGE_SIZE = 20;

  const cache = new P.FastCache();
  let state = loadState();
  let activeTab = 'home';
  let activeRole = 'owner'; // 'owner' | 'staff' (RBAC)
  let memberFilter = 'all';
  let memberSearch = '';
  let memberPageLimit = PAGE_SIZE;
  let moneyFilter = 'all';
  let moneyPageLimit = PAGE_SIZE;
  let toastTimer = null;
  let lastSnapshotAt = 0;
  let chartSelectedIdx = 5;
  let chartRange = '6m';

  function loadState() {
    try {
      const base = D.defaultState();
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return base;
      const p = JSON.parse(raw);
      return {
        ...base,
        ...p,
        profile: {
          ...base.profile,
          ...(p.profile || {}),
          waCloud: { ...base.profile.waCloud, ...(p.profile?.waCloud || {}) },
          waSentLog: p.profile?.waSentLog || {}
        },
        plans: Array.isArray(p.plans) && p.plans.length ? p.plans : base.plans,
        groups: Array.isArray(p.groups) && p.groups.length ? p.groups : base.groups,
        templates: Array.isArray(p.templates) && p.templates.length ? p.templates : base.templates,
        workouts: Array.isArray(p.workouts) && p.workouts.length ? p.workouts : base.workouts,
        diets: Array.isArray(p.diets) && p.diets.length ? p.diets : base.diets,
        products: Array.isArray(p.products) && p.products.length ? p.products : base.products,
        enquiries: Array.isArray(p.enquiries) ? p.enquiries : [],
        doorLogs: Array.isArray(p.doorLogs) ? p.doorLogs : [],
        members: Array.isArray(p.members) ? p.members : [],
        payments: Array.isArray(p.payments) ? p.payments : [],
        expenses: Array.isArray(p.expenses) ? p.expenses : []
      };
    } catch (_) {
      return D.defaultState();
    }
  }

  function hasOwnerPin() {
    return !!(state.profile.ownerPinHash && state.profile.ownerPinSalt) || !!state.profile.ownerPin;
  }

  function hasStaffPin() {
    return !!(state.profile.staffPinHash && state.profile.staffPinSalt);
  }

  function isOwner() {
    return activeRole === 'owner';
  }

  function saveState(reason = 'auto') {
    const prevRaw = (() => {
      try { return localStorage.getItem(STORAGE_KEY); } catch (_) { return null; }
    })();
    try {
      cache.invalidate();
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
      // Automatic rolling snapshot backup (throttled to max 1 per 15s unless explicit)
      const now = Date.now();
      if (reason !== 'silent' && now - lastSnapshotAt > 15000) {
        P.saveSnapshot(state, reason);
        lastSnapshotAt = now;
      }
      return true;
    } catch (_) {
      // Automatic rollback if storage write fails
      if (prevRaw) {
        try { state = JSON.parse(prevRaw); } catch (__) {}
      }
      cache.invalidate();
      showToast('Storage error — rolled back safely. Export JSON backup.');
      return false;
    }
  }

  function esc(v) {
    return String(v ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function uid(prefix = 'id') {
    return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
  }

  function fmtMoney(n, forceShow = false) {
    if ((state.profile.hideAmounts || !isOwner()) && !forceShow) return '₹••••';
    return '₹' + Math.round(Number(n) || 0).toLocaleString('en-IN');
  }

  function fmtDate(ts) {
    if (!ts) return '-';
    return new Date(ts).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  function daysLeft(expiryTs) {
    return Math.ceil((expiryTs - Date.now()) / DAY_MS);
  }

  function memberStatus(m) {
    const d = daysLeft(m.expiryDate);
    if (d < 0) return 'expired';
    if (d <= 7) return 'expiring';
    return 'active';
  }

  function memberDue(m) {
    return Math.max(0, (Number(m.totalFee) || 0) - (Number(m.amountPaid) || 0));
  }

  function isThisMonth(ts) {
    const d = new Date(ts);
    const now = new Date();
    return d.getMonth() === now.getMonth() && d.getFullYear() === now.getFullYear();
  }

  function nextMemberCode() {
    const nums = state.members.map((m) => parseInt(m.code, 10)).filter((n) => !isNaN(n));
    return String((nums.length ? Math.max(...nums) : 0) + 1);
  }

  function nextReceiptNo() {
    const yr = new Date().getFullYear();
    const prefix = (state.profile.receiptPrefix || 'GC').toUpperCase();
    return `${prefix}-${yr}-${String(state.payments.length + 1).padStart(3, '0')}`;
  }

  function fillTemplate(body, m) {
    return String(body)
      .replace(/\{name\}/g, m ? m.fullName : 'Member')
      .replace(/\{plan\}/g, m ? m.planName : 'Monthly')
      .replace(/\{expiry\}/g, m ? fmtDate(m.expiryDate) : fmtDate(Date.now()))
      .replace(/\{due\}/g, m ? fmtMoney(memberDue(m), true) : '₹0')
      .replace(/\{gym\}/g, state.profile.gymName || 'our gym');
  }

  function openWhatsApp(rawPhone, message) {
    const digits = String(rawPhone || '').replace(/\D/g, '');
    if (!digits) { showToast('Phone number not set'); return; }
    const full = digits.length === 10 ? `91${digits}` : digits;
    window.open(`https://wa.me/${full}?text=${encodeURIComponent(message)}`, '_blank', 'noopener');
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 2400);
  }

  function applyTheme() {
    const theme = state.profile.theme === 'light' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', theme);
    const accObj = D.ACCENTS.find((a) => a.hex.toLowerCase() === (state.profile.accent || '').toLowerCase()) || D.ACCENTS[0];
    document.documentElement.style.setProperty('--accent', accObj.hex);
    document.documentElement.style.setProperty('--accent-pressed', accObj.pressed);
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', theme === 'light' ? '#EAE7E1' : '#0D0C0B');
  }

  function openModal(html) {
    document.getElementById('modalBody').innerHTML = html;
    document.getElementById('modalBackdrop').classList.remove('hidden');
  }

  function closeModal() {
    document.getElementById('modalBackdrop').classList.add('hidden');
  }

  function svgIcon(name) {
    const map = {
      eye: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>',
      eyeOff: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 3l18 18"/><path d="M10.6 10.6a2 2 0 0 0 2.8 2.8"/><path d="M9.9 4.2A10 10 0 0 1 12 4c6.5 0 10 8 10 8a17 17 0 0 1-3.2 4.3"/><path d="M6.6 6.6C3.9 8.4 2 12 2 12s3.5 7 10 7c1.6 0 3-.3 4.3-.9"/></svg>',
      wa: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 11.5a8.4 8.4 0 0 1-12.5 7.3L3 20l1.3-5.2A8.5 8.5 0 1 1 21 11.5z"/></svg>',
      pdf: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M9 15h6M9 11h2"/></svg>',
      chevron: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 18l6-6-6-6"/></svg>'
    };
    return map[name] || '';
  }

  function requireOwner(actionLabel) {
    if (isOwner()) return true;
    showToast(`Owner PIN required for ${actionLabel}`);
    if (hasOwnerPin()) showLockScreen();
    return false;
  }

  const moreModals = window.createMoreModals({
    getState: () => state,
    saveState, esc, uid, fmtMoney, fmtDate, daysLeft, memberStatus, memberDue,
    isThisMonth, nextMemberCode, nextReceiptNo, fillTemplate, openWhatsApp,
    openModal, closeModal, render, showToast, svgIcon,
    openPaymentModal: (id) => openPaymentModal(id)
  });

  function getHomeMetrics() {
    return cache.remember('home_metrics', () => {
      const now = new Date();
      const totalCollected = state.payments.reduce((s, p) => s + (Number(p.amount) || 0), 0);
      const monthRev = state.payments.filter((p) => isThisMonth(p.date)).reduce((s, p) => s + (Number(p.amount) || 0), 0);
      const monthExp = state.expenses.filter((e) => isThisMonth(e.date)).reduce((s, e) => s + (Number(e.amount) || 0), 0);
      const goal = Math.max(1, Number(state.profile.monthlyGoal) || 60000);
      const pct = Math.min(100, Math.round((monthRev / goal) * 100));
      const activeCount = state.members.filter((m) => memberStatus(m) === 'active').length;
      const activePct = state.members.length ? Math.round((activeCount / state.members.length) * 100) : 0;
      const winDays = Number(state.profile.autoQueueDays) || 7;
      const expiringMembers = state.members.filter((m) => {
        const dl = daysLeft(m.expiryDate);
        return dl >= 0 && dl <= winDays;
      });
      const duesMembers = state.members.filter((m) => memberDue(m) > 0);
      const duesTotal = duesMembers.reduce((s, m) => s + memberDue(m), 0);
      const ptCount = state.members.filter((m) => m.pt).length;
      const hasSample = state.members.some((m) => m.isSample);
      const waQueueSet = new Set([...expiringMembers.map((m) => m.id), ...duesMembers.map((m) => m.id)]);
      const lastPayment = state.payments[0] || null;

      // Build last 6 months series from real payments & expenses
      const monthlySeries = [];
      for (let i = 5; i >= 0; i--) {
        const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
        const y = d.getFullYear();
        const mo = d.getMonth();
        const label = d.toLocaleDateString('en-IN', { month: 'short' });
        const rev = state.payments
          .filter((p) => { const pd = new Date(p.date); return pd.getFullYear() === y && pd.getMonth() === mo; })
          .reduce((s, p) => s + (Number(p.amount) || 0), 0);
        const exp = state.expenses
          .filter((e) => { const ed = new Date(e.date); return ed.getFullYear() === y && ed.getMonth() === mo; })
          .reduce((s, e) => s + (Number(e.amount) || 0), 0);
        monthlySeries.push({ label, rev, exp });
      }
      const prevRev = monthlySeries[4]?.rev || 0;
      const trendPct = prevRev > 0 ? Math.round(((monthRev - prevRev) / prevRev) * 100) : (monthRev > 0 ? 100 : 0);

      // Top contributing plan
      const planTotals = {};
      state.payments.forEach((p) => {
        const key = (p.notes || 'Memberships').replace(/\s*plan fee\s*/i, '').trim() || 'Memberships';
        planTotals[key] = (planTotals[key] || 0) + (Number(p.amount) || 0);
      });
      const topEntry = Object.entries(planTotals).sort((a, b) => b[1] - a[1])[0];
      const topContributor = topEntry ? topEntry[0] : 'Gym Revenue';

      return {
        totalCollected, monthRev, monthExp, goal, pct, activeCount, activePct,
        expiringMembers, duesMembers, duesTotal, ptCount, hasSample,
        waQueueCount: waQueueSet.size, winDays, lastPayment, monthlySeries, trendPct, topContributor
      };
    });
  }

  function getFilteredMembers() {
    const key = `members_${memberFilter}_${memberSearch.trim().toLowerCase()}`;
    return cache.remember(key, () => {
      const q = memberSearch.trim().toLowerCase();
      return state.members.filter((m) => {
        if (q && !`${m.fullName} ${m.phone} ${m.code} ${m.planName}`.toLowerCase().includes(q)) return false;
        const st = memberStatus(m);
        if (memberFilter === 'active') return st === 'active';
        if (memberFilter === 'expiring') return st === 'expiring';
        if (memberFilter === 'expired') return st === 'expired';
        if (memberFilter === 'dues') return memberDue(m) > 0;
        if (memberFilter === 'starred') return !!m.starred;
        return true;
      });
    });
  }

  function loadSampleMembers() {
    if (state.members.some((m) => m.isSample)) { showToast('Sample members already loaded'); return; }
    const now = Date.now();
    const samples = [
      { fullName: 'Arjun Kulkarni', phone: '9845011223', planName: 'Quarterly', startOff: -25, expOff: 65, totalFee: 2700, amountPaid: 2700, slot: 'Morning', pt: true, method: 'UPI', starred: true },
      { fullName: 'Sneha Patil', phone: '9901233445', planName: 'Monthly', startOff: -26, expOff: 4, totalFee: 1000, amountPaid: 1000, slot: 'Evening', pt: false, method: 'Cash', starred: false },
      { fullName: 'Rohit Deshmukh', phone: '9740055667', planName: 'Monthly', startOff: -35, expOff: -5, totalFee: 1000, amountPaid: 600, slot: 'Morning', pt: false, method: 'UPI', starred: false },
      { fullName: 'Kiran Gowda', phone: '9611223344', planName: 'Half Yearly', startOff: -10, expOff: 170, totalFee: 5000, amountPaid: 3500, slot: 'Night', pt: true, method: 'Cash', starred: true },
      { fullName: 'Priya Sharma', phone: '9880119988', planName: 'Monthly', startOff: -2, expOff: 28, totalFee: 1000, amountPaid: 1000, slot: 'Afternoon', pt: false, method: 'UPI', starred: false }
    ];
    let codeNum = parseInt(nextMemberCode(), 10) || 1;
    samples.forEach((s, idx) => {
      const mId = uid('m');
      state.members.push({
        id: mId, code: String(codeNum++), fullName: s.fullName, phone: s.phone,
        planName: s.planName, startDate: now + s.startOff * DAY_MS, expiryDate: now + s.expOff * DAY_MS,
        totalFee: s.totalFee, amountPaid: s.amountPaid, slot: s.slot, pt: s.pt, starred: s.starred, isSample: true
      });
      if (s.amountPaid > 0) {
        state.payments.unshift({
          id: uid('pay'), memberId: mId, memberName: s.fullName, amount: s.amountPaid,
          date: now - idx * DAY_MS, method: s.method, receipt: nextReceiptNo(), notes: `${s.planName} plan fee`, isSample: true
        });
      }
    });
    if (!state.expenses.some((e) => e.isSample)) {
      state.expenses.unshift({ id: uid('exp'), title: 'Electricity & Cleaning', category: 'Utilities', amount: 2200, date: now - 3 * DAY_MS, isSample: true });
    }
    saveState('sample_load');
    render();
    showToast('Loaded 5 sample members for demo');
  }

  function clearSampleMembers() {
    state.members = state.members.filter((m) => !m.isSample);
    state.payments = state.payments.filter((p) => !p.isSample);
    state.expenses = state.expenses.filter((e) => !e.isSample);
    saveState('sample_clear');
    render();
    showToast('Sample data cleared');
  }

  function buildSmoothPath(points) {
    if (!points.length) return '';
    if (points.length === 1) return `M ${points[0].x} ${points[0].y}`;
    let d = `M ${points[0].x.toFixed(1)} ${points[0].y.toFixed(1)}`;
    for (let i = 0; i < points.length - 1; i++) {
      const p0 = points[i];
      const p1 = points[i + 1];
      const cx = (p0.x + p1.x) / 2;
      d += ` C ${cx.toFixed(1)} ${p0.y.toFixed(1)}, ${cx.toFixed(1)} ${p1.y.toFixed(1)}, ${p1.x.toFixed(1)} ${p1.y.toFixed(1)}`;
    }
    return d;
  }

  function renderTopbar() {
    const titleEl = document.getElementById('topbarTitle');
    const subEl = document.getElementById('topbarSub');
    const actEl = document.getElementById('topbarActions');
    const rolePill = `<span class="role-badge ${isOwner() ? '' : 'staff'}">${isOwner() ? 'Owner' : 'Staff'}</span>`;

    if (activeTab === 'home') {
      titleEl.textContent = 'My Dashboard';
      subEl.textContent = `${state.profile.gymName || 'GymChief'} · Auto WA & Fast PWA`;
      actEl.innerHTML = `${rolePill}<button class="icon-btn" id="toggleHideBtn" type="button" aria-label="Toggle privacy">${state.profile.hideAmounts ? svgIcon('eyeOff') : svgIcon('eye')}</button>`;
      document.getElementById('toggleHideBtn').onclick = () => {
        if (!requireOwner('viewing amounts')) return;
        state.profile.hideAmounts = !state.profile.hideAmounts;
        saveState('silent');
        render();
      };
    } else if (activeTab === 'members') {
      titleEl.textContent = 'Members';
      subEl.textContent = `${state.members.length} total members`;
      actEl.innerHTML = rolePill;
    } else if (activeTab === 'money') {
      titleEl.textContent = 'Money';
      subEl.textContent = isOwner() ? 'Payments, dues & expenses' : 'Staff view · Record payments';
      actEl.innerHTML = isOwner() ? `<button class="link-btn" id="topReportsBtn" type="button">Reports</button>` : rolePill;
      const rb = document.getElementById('topReportsBtn');
      if (rb) rb.onclick = moreModals.openReportsModal;
    } else {
      titleEl.textContent = 'More';
      subEl.textContent = 'All features, WhatsApp API & RBAC';
      actEl.innerHTML = rolePill;
    }
  }

  function renderHome() {
    const m = getHomeMetrics();
    const {
      totalCollected, monthRev, monthExp, goal, pct, activeCount, activePct,
      expiringMembers, duesMembers, duesTotal, ptCount, hasSample,
      waQueueCount, winDays, lastPayment, monthlySeries, trendPct, topContributor
    } = m;

    const cloudOn = !!(state.profile.waCloud?.enabled && (state.profile.waCloud?.serverProxyUrl || (state.profile.waCloud?.phoneNumberId && state.profile.waCloud?.accessToken)));

    // Build pure-SVG dual-curve chart geometry (zero external libraries!)
    const W = 540, H = 164, padX = 28, padTop = 26, padBot = 30;
    const series = chartRange === '3m' ? monthlySeries.slice(-3) : monthlySeries;
    const maxVal = Math.max(1000, ...series.map((s) => Math.max(s.rev, s.exp)));
    const safeIdx = Math.min(series.length - 1, Math.max(0, chartSelectedIdx));
    const revPts = series.map((s, i) => ({
      x: padX + (series.length === 1 ? (W - padX * 2) / 2 : (i / (series.length - 1)) * (W - padX * 2)),
      y: padTop + (1 - (isOwner() ? s.rev / maxVal : 0.25)) * (H - padTop - padBot)
    }));
    const expPts = series.map((s, i) => ({
      x: revPts[i].x,
      y: padTop + (1 - (isOwner() ? s.exp / maxVal : 0.12)) * (H - padTop - padBot)
    }));
    const revPath = buildSmoothPath(revPts);
    const expPath = buildSmoothPath(expPts);
    const selPt = revPts[safeIdx] || revPts[revPts.length - 1];
    const selData = series[safeIdx] || series[series.length - 1];
    const tipLeftPct = selPt ? Math.min(86, Math.max(14, (selPt.x / W) * 100)) : 50;
    const tipTopPct = selPt ? Math.max(12, ((selPt.y - 6) / H) * 100) : 30;

    // Mini 3-bar chart for last 3 months
    const last3 = monthlySeries.slice(-3);
    const max3 = Math.max(1000, ...last3.map((x) => x.rev));

    const html = `
      <div class="dash-grid">
        <!-- LEFT ANALYTICS COLUMN -->
        <div class="dash-left-col">
          <!-- Top KPI Strip (1 wide frosted glass card with 3 circular icon badges) -->
          <section class="kpi-strip">
            <button class="kpi-item" data-jump="all" type="button">
              <div class="kpi-icon-circle"><span class="kpi-icon-inner">₹</span></div>
              <div style="min-width:0">
                <div class="kpi-label">Total Collected</div>
                <div class="kpi-value">${esc(fmtMoney(totalCollected))}</div>
              </div>
            </button>
            <button class="kpi-item" id="kpiMonthBtn" type="button">
              <div class="kpi-icon-circle">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9"><rect x="3" y="6" width="18" height="12" rx="2.5"/><path d="M16 12h2"/></svg>
              </div>
              <div style="min-width:0">
                <div class="kpi-label">This Month</div>
                <div class="kpi-value">${esc(fmtMoney(monthRev))}</div>
              </div>
            </button>
            <button class="kpi-item" id="kpiExpBtn" type="button">
              <div class="kpi-icon-circle">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><path d="M22 2L11 13"/><path d="M22 2l-7 20-4-9-9-4 20-7z"/></svg>
              </div>
              <div style="min-width:0">
                <div class="kpi-label">Expenses</div>
                <div class="kpi-value">${esc(fmtMoney(monthExp))}</div>
              </div>
            </button>
          </section>

          <!-- Statistic Section with Dual-Curve SVG Chart -->
          <section>
            <div class="dash-heading-row" style="margin-bottom:10px">
              <h2 class="dash-h2">Statistic</h2>
              <button class="pill-select" id="chartRangeBtn" type="button">
                <span>${chartRange === '6m' ? '6 Months' : '3 Months'}</span>
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
              </button>
            </div>
            <div class="stat-chart-card">
              <div class="stat-chart-head">
                <div style="min-width:0">
                  <div style="font-size:15px;font-weight:600">Top Contributor</div>
                  <div class="c-muted" style="font-size:12px;margin-top:3px">${esc(topContributor)} · Revenue &amp; Expenses</div>
                </div>
                <div class="chart-legend">
                  <div class="legend-row"><span>Revenue</span><span class="legend-dot" style="background:var(--accent)"></span></div>
                  <div class="legend-row"><span>Active (${activeCount})</span><span class="legend-dot" style="background:var(--lime)"></span></div>
                  <div class="legend-row"><span>Expenses</span><span class="legend-dot" style="background:#FFFFFF"></span></div>
                </div>
              </div>
              <div class="svg-chart-wrap">
                ${selPt && selData ? `
                  <div class="chart-tooltip" style="left:${tipLeftPct}%;top:${tipTopPct}%">
                    <span>${esc(selData.label)}</span>
                    <strong>${esc(fmtMoney(selData.rev))}</strong>
                  </div>
                ` : ''}
                <svg viewBox="0 0 ${W} ${H}" preserveAspectRatio="xMidYMid meet" role="img" aria-label="Revenue and expenses chart">
                  <defs>
                    <filter id="gcGlow" x="-20%" y="-20%" width="140%" height="140%">
                      <feDropShadow dx="0" dy="4" stdDeviation="4" flood-color="#E86F3A" flood-opacity="0.45"/>
                    </filter>
                  </defs>
                  <path d="${expPath}" fill="none" stroke="rgba(255,255,255,0.88)" stroke-width="2.2" stroke-linecap="round"/>
                  <path d="${revPath}" fill="none" stroke="var(--accent)" stroke-width="4.2" stroke-linecap="round" filter="url(#gcGlow)"/>
                  ${selPt ? `
                    <line x1="${selPt.x.toFixed(1)}" y1="${selPt.y.toFixed(1)}" x2="${selPt.x.toFixed(1)}" y2="${H - padBot}" stroke="rgba(255,255,255,0.28)" stroke-dasharray="3 4"/>
                    <circle cx="${selPt.x.toFixed(1)}" cy="${selPt.y.toFixed(1)}" r="6" fill="var(--accent)" stroke="#FFFFFF" stroke-width="2.5"/>
                  ` : ''}
                  ${series.map((s, i) => `
                    <text x="${revPts[i].x.toFixed(1)}" y="${H - 8}" text-anchor="middle" class="chart-month-btn ${i === safeIdx ? 'active' : ''}" data-chart-idx="${i}">${esc(s.label)}</text>
                  `).join('')}
                </svg>
              </div>
            </div>
          </section>

          <!-- Goals & Other Metrics Row -->
          <div class="dash-bottom-grid">
            <section>
              <div class="dash-heading-row" style="margin-bottom:10px">
                <h2 class="dash-h2">Goals</h2>
                ${isOwner() ? `<button class="link-btn" style="padding:4px 0;color:var(--muted)" id="editGoalBtn" type="button">Edit Goal +</button>` : ''}
              </div>
              <div class="goals-pair">
                <button class="goal-card" id="goalCardRev" type="button">
                  <div class="goal-pct">${isOwner() && !state.profile.hideAmounts ? `${pct}%` : '••%'}</div>
                  <div>
                    <div class="progress-track"><div class="progress-fill" style="width:${isOwner() ? pct : 0}%"></div></div>
                    <div class="goal-label">Monthly Goal</div>
                  </div>
                </button>
                <button class="goal-card" data-jump="active" type="button">
                  <div class="goal-pct">${activePct}%</div>
                  <div>
                    <div class="progress-track"><div class="progress-fill" style="width:${activePct}%"></div></div>
                    <div class="goal-label">Active Members</div>
                  </div>
                </button>
              </div>
            </section>

            <section>
              <div class="dash-heading-row" style="margin-bottom:10px">
                <h2 class="dash-h2">Other Stats</h2>
              </div>
              <div class="mini-bar-card">
                <div style="min-width:0">
                  <div class="c-muted" style="font-size:12px">Monthly Revenue</div>
                  <div style="font-size:21px;font-weight:700;margin-top:4px;letter-spacing:-0.02em">${esc(fmtMoney(monthRev))}</div>
                  <span class="trend-pill ${trendPct < 0 ? 'down' : ''}">${trendPct < 0 ? '↓' : '↑'} ${Math.abs(trendPct)}%</span>
                </div>
                <div class="mini-bars" aria-hidden="true">
                  ${last3.map((b) => {
                    const hPct = Math.max(12, Math.round((b.rev / max3) * 100));
                    return `<div class="mini-bar-col"><div class="mini-bar-fill" style="height:${isOwner() ? hPct : 30}%"></div><span class="mini-bar-lbl">${esc(b.label)}</span></div>`;
                  }).join('')}
                </div>
              </div>
            </section>
          </div>

          <!-- WhatsApp 7-Day Automation Banner or Empty Demo Prompt -->
          ${state.members.length === 0 ? `
            <section class="empty-state">
              <h3>Ready for a live demo?</h3>
              <p>Add your first gym member or load 5 sample members in 1 tap.</p>
              <div class="btn-row" style="justify-content:center">
                <button class="btn-primary" id="sampleBtn" type="button">Load sample members</button>
                <button class="btn-secondary" id="emptyAddBtn" type="button">+ Add member</button>
              </div>
            </section>
          ` : hasSample ? `
            <div class="sample-banner">
              <span>Viewing sample demo members</span>
              <button class="link-btn" id="clearSampleBtn" type="button" style="padding:4px 8px">Clear samples</button>
            </div>
          ` : ''}

          <section class="wa-auto-strip">
            <div style="min-width:0;flex:1">
              <div class="flex-center" style="font-weight:700;font-size:14px;gap:7px">${svgIcon('wa')}<span>WhatsApp Automation (${winDays}-Day Expiry)</span></div>
              <div class="c-muted" style="font-size:12px;margin-top:3px">
                ${cloudOn ? `Auto API active · ${expiringMembers.length} expiring soon` : `Paste Meta API / Server URL for auto reminders ${winDays}d before expiry`}
              </div>
            </div>
            <div class="btn-row">
              <button class="btn-wa" id="waSetupBtn" type="button">Setup API</button>
              <button class="btn-secondary" id="openQueueBtn" type="button" style="min-height:42px">Queue (${waQueueCount})</button>
            </div>
          </section>
        </div>

        <!-- RIGHT PROFILE, CARD & LAST TRANSACTION COLUMN -->
        <div class="dash-right-col">
          <section class="profile-glass-panel">
            <div class="profile-top-icons">
              <button class="icon-btn" id="bellQueueBtn" type="button" aria-label="Auto WhatsApp reminder queue" title="WhatsApp Reminders (${waQueueCount})">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>
                ${waQueueCount > 0 ? `<span class="notif-badge">${waQueueCount}</span>` : ''}
              </button>
              <button class="icon-btn" id="profileMoreWaBtn" type="button" aria-label="WhatsApp API settings" title="WhatsApp Automation Setup">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="5" r="1.7"/><circle cx="12" cy="12" r="1.7"/><circle cx="12" cy="19" r="1.7"/></svg>
              </button>
            </div>

            <div class="profile-center">
              <div class="profile-avatar-ring">
                <img src="./icon-192.png" alt="GymChief Owner" loading="lazy" decoding="async" />
              </div>
              <span class="pro-badge">${isOwner() ? 'GymChief Pro' : 'Staff Mode'}</span>
              <div class="profile-name">${esc(state.profile.ownerName || state.profile.gymName)}</div>
              <div class="profile-sub-meta">${esc(state.profile.gymName)} · ${activeCount} Active · ${ptCount} PT</div>
            </div>

            <div class="quick-actions-row">
              <button class="qa-btn" id="qaAddBtn" type="button">
                <span class="qa-circle"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M12 5v14M5 12h14"/></svg></span>
                <span>Add</span>
              </button>
              <button class="qa-btn" id="qaPayBtn" type="button">
                <span class="qa-circle"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 7L7 17"/><path d="M17 17H7V7"/></svg></span>
                <span>Pay</span>
              </button>
              <button class="qa-btn" id="qaWaBtn" type="button">
                <span class="qa-circle">${svgIcon('wa')}</span>
                <span>Auto WA</span>
              </button>
              <a class="qa-btn" href="./GymChief_Demo_Brochure.pdf" target="_blank" rel="noopener" style="text-decoration:none">
                <span class="qa-circle">${svgIcon('pdf')}</span>
                <span>PDF</span>
              </a>
            </div>

            <button class="gc-glass-card" id="gcSummaryCard" type="button">
              <div class="gc-card-top">
                <span class="gc-card-brand">GYMCHIEF</span>
                <span class="gc-card-chip" aria-hidden="true"></span>
              </div>
              <div class="gc-card-bottom">
                <div>
                  <div class="gc-card-label">Pending Dues (${duesMembers.length})</div>
                  <div class="gc-card-val">${esc(fmtMoney(duesTotal))}</div>
                </div>
                <div class="gc-card-exp">
                  <div class="gc-card-label">Expiring ${winDays}d</div>
                  <div>${expiringMembers.length} members</div>
                </div>
              </div>
            </button>
          </section>

          <section>
            <div class="dash-heading-row" style="margin-bottom:10px">
              <h3 class="dash-h3">Last Transaction</h3>
            </div>
            <div class="tx-card">
              ${lastPayment ? `
                <div class="flex-between">
                  <div class="flex-center" style="min-width:0">
                    <div class="avatar" style="width:38px;height:38px;font-size:14px">${esc((lastPayment.memberName || '?').charAt(0).toUpperCase())}</div>
                    <div style="min-width:0">
                      <div style="font-weight:600;font-size:14px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(lastPayment.memberName)}</div>
                    </div>
                  </div>
                  <span class="tx-pill-amt">+${esc(fmtMoney(lastPayment.amount))}</span>
                </div>
                <div class="tx-meta-row">
                  <span>${esc(fmtDate(lastPayment.date))}</span>
                  <span>${esc(lastPayment.method || 'UPI')} · ${esc(lastPayment.receipt || 'Fee')}</span>
                </div>
              ` : `
                <div class="c-muted" style="font-size:12.5px;text-align:center;padding:8px 0">No payments yet — tap <strong>Pay</strong> to record one!</div>
              `}
            </div>
            <button class="see-all-btn mt-12" id="seeAllTxBtn" type="button">
              <span>See all Transactions</span>
              <span>→</span>
            </button>
          </section>
        </div>
      </div>
    `;

    const main = document.getElementById('mainContent');
    main.innerHTML = html;

    // Bind interactive chart months & range toggle
    main.querySelectorAll('[data-chart-idx]').forEach((el) => {
      el.onclick = () => { chartSelectedIdx = Number(el.getAttribute('data-chart-idx')); renderHome(); };
    });
    document.getElementById('chartRangeBtn').onclick = () => {
      chartRange = chartRange === '6m' ? '3m' : '6m';
      chartSelectedIdx = chartRange === '6m' ? 5 : 2;
      renderHome();
    };

    const eg = document.getElementById('editGoalBtn');
    if (eg) eg.onclick = openGoalModal;
    document.getElementById('goalCardRev').onclick = () => { if (isOwner()) openGoalModal(); };
    document.getElementById('kpiMonthBtn').onclick = () => switchTab('money');
    document.getElementById('kpiExpBtn').onclick = openExpenseModal;
    document.getElementById('bellQueueBtn').onclick = moreModals.openRemindersModal;
    document.getElementById('profileMoreWaBtn').onclick = () => moreModals.openAutoWaSettingsModal('Hinglish');
    document.getElementById('waSetupBtn').onclick = () => moreModals.openAutoWaSettingsModal('Hinglish');
    document.getElementById('openQueueBtn').onclick = moreModals.openRemindersModal;
    document.getElementById('qaAddBtn').onclick = openAddMemberModal;
    document.getElementById('qaPayBtn').onclick = () => openPaymentModal();
    document.getElementById('qaWaBtn').onclick = () => moreModals.openAutoWaSettingsModal('Hinglish');
    document.getElementById('gcSummaryCard').onclick = moreModals.openPaymentQrModal;
    document.getElementById('seeAllTxBtn').onclick = () => switchTab('money');

    const sb = document.getElementById('sampleBtn');
    if (sb) sb.onclick = loadSampleMembers;
    const eb = document.getElementById('emptyAddBtn');
    if (eb) eb.onclick = openAddMemberModal;
    const cb = document.getElementById('clearSampleBtn');
    if (cb) cb.onclick = clearSampleMembers;

    main.querySelectorAll('[data-jump]').forEach((btn) => {
      btn.onclick = () => { memberFilter = btn.getAttribute('data-jump'); memberPageLimit = PAGE_SIZE; switchTab('members'); };
    });
  }

  function renderMembers() {
    const list = getFilteredMembers();
    const visible = list.slice(0, memberPageLimit);
    const remaining = Math.max(0, list.length - visible.length);
    const filters = [
      ['all', `All (${state.members.length})`],
      ['active', 'Active'],
      ['expiring', 'Expiring'],
      ['expired', 'Expired'],
      ['dues', 'Dues'],
      ['starred', '★ Starred']
    ];

    let html = `
      <input type="search" class="search-input" id="memberSearchInput" placeholder="Search name, phone or ID..." value="${esc(memberSearch)}" />
      <div class="chips">${filters.map(([k, lbl]) => `<button class="chip ${memberFilter === k ? 'active' : ''}" data-filter="${k}" type="button">${esc(lbl)}</button>`).join('')}</div>
    `;

    if (list.length === 0) {
      html += `<div class="empty-state"><h3>No members found</h3><p>${state.members.length === 0 ? 'Tap "+ Add member" or load sample members from Home.' : 'Try changing search or filter.'}</p></div>`;
    } else {
      html += `<div class="list-stack">`;
      visible.forEach((m) => {
        const st = memberStatus(m);
        const dl = daysLeft(m.expiryDate);
        const due = memberDue(m);
        const pillCls = st === 'active' ? 'pill-active' : st === 'expiring' ? 'pill-expiring' : 'pill-expired';
        const pillTxt = st === 'expired' ? `Expired ${Math.abs(dl)}d ago` : st === 'expiring' ? `${Math.max(0, dl)}d left` : 'Active';
        html += `
          <div class="member-row">
            <div class="avatar" style="cursor:pointer" data-open-member="${esc(m.id)}">${esc((m.fullName || '?').charAt(0).toUpperCase())}</div>
            <div class="member-info" style="cursor:pointer" data-open-member="${esc(m.id)}">
              <div class="member-name">#${esc(m.code)} · ${esc(m.fullName)}</div>
              <div class="member-meta">${esc(m.phone)} · ${esc(m.planName)} (${esc(m.slot || 'Any')})</div>
            </div>
            <div class="flex-center">
              <div class="member-right" style="cursor:pointer" data-open-member="${esc(m.id)}">
                <span class="pill ${pillCls}">${esc(pillTxt)}</span>
                ${due > 0 ? `<span class="c-expired" style="font-size:11.5px;font-weight:700">Due ${esc(fmtMoney(due, true))}</span>` : `<span class="c-muted" style="font-size:11px">Paid</span>`}
              </div>
              <button class="like-btn ${m.starred ? 'liked' : ''}" data-star-member="${esc(m.id)}" type="button" aria-label="Star member">${m.starred ? '★' : '☆'}</button>
            </div>
          </div>
        `;
      });
      if (remaining > 0) {
        html += `<button class="load-more-btn" id="loadMoreMembersBtn" type="button">Show more (${remaining} left)</button>`;
      }
      html += `</div>`;
    }

    const main = document.getElementById('mainContent');
    main.innerHTML = html;

    const searchEl = document.getElementById('memberSearchInput');
    const debouncedSearch = P.debounce((val) => {
      memberSearch = val;
      memberPageLimit = PAGE_SIZE;
      renderMembers();
      const nextEl = document.getElementById('memberSearchInput');
      if (nextEl) { nextEl.focus(); nextEl.setSelectionRange(val.length, val.length); }
    }, 150);
    searchEl.oninput = (e) => debouncedSearch(e.target.value);

    main.querySelectorAll('[data-filter]').forEach((chip) => {
      chip.onclick = () => { memberFilter = chip.getAttribute('data-filter'); memberPageLimit = PAGE_SIZE; renderMembers(); };
    });
    const lm = document.getElementById('loadMoreMembersBtn');
    if (lm) lm.onclick = () => { memberPageLimit += PAGE_SIZE; renderMembers(); };
    bindMemberActions(main);
  }

  function renderMoney() {
    const filteredPays = cache.remember(`pays_${moneyFilter}`, () => state.payments.filter((p) => {
      if (moneyFilter === 'month') return isThisMonth(p.date);
      if (moneyFilter === 'upi') return p.method === 'UPI';
      if (moneyFilter === 'cash') return p.method === 'Cash';
      return true;
    }));
    const visiblePays = filteredPays.slice(0, moneyPageLimit);
    const remainingPays = Math.max(0, filteredPays.length - visiblePays.length);
    const totalIn = filteredPays.reduce((s, p) => s + (Number(p.amount) || 0), 0);
    const totalRevMonth = state.payments.filter((p) => isThisMonth(p.date)).reduce((s, p) => s + (Number(p.amount) || 0), 0);
    const totalExpMonth = state.expenses.filter((e) => isThisMonth(e.date)).reduce((s, e) => s + (Number(e.amount) || 0), 0);
    const profit = totalRevMonth - totalExpMonth;

    let html = `
      <section class="hero-card">
        <div class="hero-label">Collected (${esc(moneyFilter === 'month' ? 'This month' : moneyFilter.toUpperCase())})</div>
        <div class="hero-amount">${esc(fmtMoney(totalIn))}</div>
        <div class="divider"></div>
        <div class="row-2" style="font-size:12.5px">
          <div><span class="c-muted">Expenses (month):</span><br/><strong class="c-expired">${esc(fmtMoney(totalExpMonth))}</strong></div>
          <div><span class="c-muted">Net profit (month):</span><br/><strong class="${profit >= 0 ? 'c-active' : 'c-expired'}">${esc(fmtMoney(profit))}</strong></div>
        </div>
        <div class="btn-row mt-12">
          <button class="btn-primary" style="flex:1" id="recordPayBtn" type="button">+ Record payment</button>
          <button class="btn-secondary" style="flex:1" id="addExpenseBtn" type="button">+ Add expense</button>
        </div>
      </section>
      <div class="chips">
        ${[['all', 'All'], ['month', 'This month'], ['upi', 'UPI'], ['cash', 'Cash']].map(([k, l]) =>
          `<button class="chip ${moneyFilter === k ? 'active' : ''}" data-mfilter="${k}" type="button">${esc(l)}</button>`).join('')}
      </div>
      <div class="card-title-sm">Payments (${filteredPays.length})</div>
    `;

    if (!filteredPays.length) {
      html += `<div class="empty-state"><h3>No payments yet</h3><p>Payments recorded appear here with receipt numbers.</p></div>`;
    } else {
      html += `<div class="list-stack">${visiblePays.map((p) => `
        <div class="card flex-between">
          <div><div style="font-weight:700;font-size:14.5px">${esc(p.memberName)}</div><div class="c-muted" style="font-size:12px">${esc(p.receipt || '')} · ${esc(p.method)} · ${esc(fmtDate(p.date))}</div></div>
          <div class="c-active" style="font-weight:800;font-size:15px">+${esc(fmtMoney(p.amount))}</div>
        </div>`).join('')}`;
      if (remainingPays > 0) {
        html += `<button class="load-more-btn" id="loadMorePaysBtn" type="button">Show more (${remainingPays} left)</button>`;
      }
      html += `</div>`;
    }

    if (isOwner() && state.expenses.length) {
      html += `<div class="card-title-sm mt-8">Expenses (${state.expenses.length})</div><div class="list-stack">${state.expenses.map((e) => `
        <div class="card flex-between">
          <div><div style="font-weight:700;font-size:14px">${esc(e.title)}</div><div class="c-muted" style="font-size:12px">${esc(e.category)} · ${esc(fmtDate(e.date))}</div></div>
          <div class="flex-center"><strong class="c-expired">-${esc(fmtMoney(e.amount))}</strong><button class="icon-btn" data-del-exp="${esc(e.id)}" type="button" style="color:var(--muted)">×</button></div>
        </div>`).join('')}</div>`;
    }

    const main = document.getElementById('mainContent');
    main.innerHTML = html;
    document.getElementById('recordPayBtn').onclick = () => openPaymentModal();
    document.getElementById('addExpenseBtn').onclick = openExpenseModal;
    main.querySelectorAll('[data-mfilter]').forEach((c) => { c.onclick = () => { moneyFilter = c.getAttribute('data-mfilter'); moneyPageLimit = PAGE_SIZE; renderMoney(); }; });
    const lmp = document.getElementById('loadMorePaysBtn');
    if (lmp) lmp.onclick = () => { moneyPageLimit += PAGE_SIZE; renderMoney(); };
    main.querySelectorAll('[data-del-exp]').forEach((b) => {
      b.onclick = () => {
        if (!requireOwner('deleting expenses')) return;
        state.expenses = state.expenses.filter((x) => x.id !== b.getAttribute('data-del-exp'));
        saveState('delete_expense');
        renderMoney();
        showToast('Expense removed');
      };
    });
  }

  function renderMore() {
    const cloudOn = state.profile.waCloud?.enabled && ((state.profile.waCloud?.serverProxyUrl) || (state.profile.waCloud?.phoneNumberId && state.profile.waCloud?.accessToken));
    const snapsCount = P.readSnapshots().length;
    const row = (id, badge, title, sub) => `
      <button class="menu-row" id="${id}" type="button">
        <div class="menu-icon">${badge}</div>
        <div class="menu-text"><div class="menu-title">${esc(title)}</div><div class="menu-sub">${esc(sub)}</div></div>
        ${svgIcon('chevron')}
      </button>`;

    document.getElementById('mainContent').innerHTML = `
      <div class="card flex-between">
        <div class="flex-center" style="min-width:0">
          <img src="./icon-192.png" alt="GymChief" loading="lazy" decoding="async" class="brand-logo" style="width:46px;height:46px;border-radius:14px" />
          <div style="min-width:0">
            <div style="font-size:16px;font-weight:800">${esc(state.profile.gymName)}</div>
            <div class="c-muted" style="font-size:12px">${esc(state.profile.upiId || 'Tap Edit to add gym phone & UPI ID')}</div>
          </div>
        </div>
        ${isOwner() ? `<button class="btn-secondary" id="editProfileBtn" type="button">Edit</button>` : `<button class="btn-secondary" id="switchOwnerBtn" type="button">Owner</button>`}
      </div>

      <div class="menu-grid-desktop">
        <div>
          <div class="card-title-sm" style="margin-bottom:6px">Fees and reminders</div>
          <div class="menu-group">
            ${row('mPlans', 'PL', 'Membership plans', `${state.plans.length} plans configured`)}
            ${row('mGroups', 'GR', 'Member groups', `${state.groups.length} batches`)}
            ${row('mDues', 'DU', 'Dues', `${state.members.filter((m) => memberDue(m) > 0).length} members pending`)}
            ${row('mReminders', svgIcon('wa'), 'Auto WhatsApp reminders', cloudOn ? 'Cloud / Server API ON · Queue' : '1-tap Queue + 7-day reminders')}
            ${row('mWaSetup', 'API', 'WhatsApp API Setup (7-Day Auto)', cloudOn ? 'Connected · Test & sync server' : 'Paste Meta API / Server URL + guide')}
            ${row('mTemplates', 'TP', 'Message templates', 'Expiry, due, welcome & workout')}
            ${row('mQr', 'QR', 'Payment QR code', state.profile.upiId || (state.profile.qrDataUrl ? 'QR photo saved' : 'Not added yet'))}
          </div>
        </div>

        <div>
          <div class="card-title-sm" style="margin-bottom:6px">Training and business</div>
          <div class="menu-group">
            ${row('mPt', 'PT', 'Personal training', `${state.members.filter((m) => m.pt).length} PT clients`)}
            ${row('mEnq', 'EQ', 'Enquiries', `${state.enquiries.length} walk-in leads`)}
            ${row('mExp', 'EX', 'Expenses', `${state.expenses.length} entries`)}
            ${row('mProd', 'PR', 'Products', 'Protein, supplements & sales')}
            ${row('mWork', 'WK', 'Workout plans', `${state.workouts.length} plans · WhatsApp`)}
            ${row('mDiet', 'DT', 'Diet plans', `${state.diets.length} diets · WhatsApp`)}
            ${row('mFood', 'FD', 'Food list', 'Indian calories & protein')}
            ${row('mExer', 'EL', 'Exercise library', 'Search by muscle group')}
            ${row('mRep', 'RP', 'Reports & profit', 'Revenue, dues & CSV export')}
          </div>
        </div>

        <div>
          <div class="card-title-sm" style="margin-bottom:6px">Data, Backup &amp; Security</div>
          <div class="menu-group">
            ${row('mBackup', 'BK', 'Auto Backup & Rollback', `${snapsCount} snapshots saved · JSON export`)}
            ${row('mCsv', 'CS', 'Import members (CSV)', 'Bulk import from Excel CSV')}
            ${row('mDoor', 'DR', 'Door machine', 'Check-in & attendance logs')}
            ${row('mRec', 'RC', 'Receipts & GST', `Prefix ${state.profile.receiptPrefix} · GST ${state.profile.gstPercent || 0}%`)}
            ${row('mApp', 'AP', 'Appearance & colour', `${state.profile.theme === 'light' ? 'Light' : 'Dark'} mode`)}
            ${row('mPin', 'LK', 'Roles & PIN Security (RBAC)', hasOwnerPin() ? 'Hashed PBKDF2 PINs active' : 'Set Owner / Staff PIN')}
          </div>
        </div>

        <div>
          <div class="card-title-sm" style="margin-bottom:6px">Help, Guide &amp; Support</div>
          <div class="menu-group">
            ${row('mGuide', 'UG', 'User guide (4 languages)', 'EN, Hindi, Kannada, Malayalam')}
            ${row('mAbout', 'IN', 'About & privacy', 'Developer & architecture note')}
            <a class="menu-row" href="./GymChief_Demo_Brochure.pdf" target="_blank" rel="noopener" style="text-decoration:none">
              <div class="menu-icon">${svgIcon('pdf')}</div>
              <div class="menu-text"><div class="menu-title">View demo PDF brochure</div><div class="menu-sub">4-page GymChief sales guide</div></div>
              ${svgIcon('chevron')}
            </a>
            ${row('mWaSup', svgIcon('wa'), 'Chat on WhatsApp', `${D.SUPPORT_PHONE_DISPLAY}`)}
            <a class="menu-row" href="mailto:${esc(D.SUPPORT_EMAIL)}?subject=GymChief%20Support" style="text-decoration:none">
              <div class="menu-icon">@</div>
              <div class="menu-text"><div class="menu-title">Contact us</div><div class="menu-sub">${esc(D.SUPPORT_EMAIL)}</div></div>
              ${svgIcon('chevron')}
            </a>
          </div>
        </div>
      </div>

      ${hasOwnerPin() || hasStaffPin() ? `<button class="btn-secondary w-full mt-8" id="lockNowBtn" type="button">Lock / switch role now</button>` : ''}
    `;

    const ep = document.getElementById('editProfileBtn');
    if (ep) ep.onclick = openProfileModal;
    const so = document.getElementById('switchOwnerBtn');
    if (so) so.onclick = () => showLockScreen();
    document.getElementById('mPlans').onclick = () => { if (requireOwner('editing plans')) openPlansModal(); };
    document.getElementById('mGroups').onclick = moreModals.openGroupsModal;
    document.getElementById('mDues').onclick = moreModals.openDuesModal;
    document.getElementById('mReminders').onclick = moreModals.openRemindersModal;
    document.getElementById('mWaSetup').onclick = () => moreModals.openAutoWaSettingsModal('Hinglish');
    document.getElementById('mTemplates').onclick = () => { if (requireOwner('editing templates')) openTemplatesModal(); };
    document.getElementById('mQr').onclick = moreModals.openPaymentQrModal;
    document.getElementById('mPt').onclick = moreModals.openPtModal;
    document.getElementById('mEnq').onclick = moreModals.openEnquiriesModal;
    document.getElementById('mExp').onclick = openExpenseModal;
    document.getElementById('mProd').onclick = moreModals.openProductsModal;
    document.getElementById('mWork').onclick = moreModals.openWorkoutsModal;
    document.getElementById('mDiet').onclick = moreModals.openDietsModal;
    document.getElementById('mFood').onclick = () => moreModals.openFoodListModal('');
    document.getElementById('mExer').onclick = () => moreModals.openExerciseModal('');
    document.getElementById('mRep').onclick = () => { if (requireOwner('viewing reports')) moreModals.openReportsModal(); };
    document.getElementById('mBackup').onclick = () => { if (requireOwner('backups & rollback')) openBackupModal(); };
    document.getElementById('mCsv').onclick = () => { if (requireOwner('importing CSV')) moreModals.openImportCsvModal(); };
    document.getElementById('mDoor').onclick = moreModals.openDoorMachineModal;
    document.getElementById('mRec').onclick = () => { if (requireOwner('receipt settings')) moreModals.openReceiptsModal(); };
    document.getElementById('mApp').onclick = openAppearanceModal;
    document.getElementById('mPin').onclick = () => { if (requireOwner('PIN & role security')) openPinModal(); };
    document.getElementById('mGuide').onclick = () => moreModals.openUserGuideModal('English');
    document.getElementById('mAbout').onclick = moreModals.openAboutModal;
    document.getElementById('mWaSup').onclick = () =>
      openWhatsApp(D.SUPPORT_WA, 'Hi GymChief team, I need help setting up my gym.');
    const ln = document.getElementById('lockNowBtn');
    if (ln) ln.onclick = showLockScreen;
  }

  function bindMemberActions(container) {
    container.querySelectorAll('[data-open-member]').forEach((el) => {
      el.onclick = () => openMemberDetail(el.getAttribute('data-open-member'));
    });
    // Optimistic UI star toggle with instant visual feedback
    container.querySelectorAll('[data-star-member]').forEach((btn) => {
      btn.onclick = (e) => {
        e.stopPropagation();
        const m = state.members.find((x) => x.id === btn.getAttribute('data-star-member'));
        if (!m) return;
        const prev = !!m.starred;
        m.starred = !prev;
        btn.textContent = m.starred ? '★' : '☆';
        btn.classList.toggle('liked', m.starred);
        if (!saveState('silent')) {
          m.starred = prev;
          btn.textContent = prev ? '★' : '☆';
          btn.classList.toggle('liked', prev);
        }
      };
    });
    container.querySelectorAll('[data-wa-member]').forEach((el) => {
      el.onclick = (e) => {
        e.stopPropagation();
        const m = state.members.find((x) => x.id === el.getAttribute('data-wa-member'));
        if (!m) return;
        const tpl = memberDue(m) > 0 ? state.templates[1] : state.templates[0];
        openWhatsApp(m.phone, fillTemplate(tpl.body, m));
      };
    });
  }

  function openAddMemberModal() {
    openModal(`
      <h3 class="sheet-title">Add new member</h3>
      <form id="addMemberForm">
        <div class="field"><label>Full name *</label><input class="input" name="name" required placeholder="e.g. Rahul Sharma" /></div>
        <div class="field"><label>Phone number *</label><input class="input" name="phone" type="tel" required placeholder="10-digit WhatsApp number" /></div>
        <div class="row-2">
          <div class="field"><label>Plan</label><select class="select" name="planId" id="addPlanSelect">${state.plans.map((p) => `<option value="${esc(p.id)}">${esc(p.name)} (${p.durationDays}d · ₹${p.price})</option>`).join('')}</select></div>
          <div class="field"><label>Batch</label><select class="select" name="slot"><option>Morning</option><option>Afternoon</option><option>Evening</option><option>Night</option></select></div>
        </div>
        <div class="row-2">
          <div class="field"><label>Total fee (₹)</label><input class="input" name="totalFee" id="addTotalFee" type="number" min="0" value="${state.plans[0]?.price || 1000}" /></div>
          <div class="field"><label>Paid now (₹)</label><input class="input" name="paidNow" id="addPaidNow" type="number" min="0" value="${state.plans[0]?.price || 1000}" /></div>
        </div>
        <div class="row-2">
          <div class="field"><label>Method</label><select class="select" name="method"><option>UPI</option><option>Cash</option></select></div>
          <div class="field"><label>Personal training?</label><select class="select" name="pt"><option value="0">No</option><option value="1">Yes</option></select></div>
        </div>
        <div class="btn-row mt-12">
          <button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button>
          <button class="btn-primary" style="flex:2" type="submit">Save member</button>
        </div>
      </form>
    `);
    document.getElementById('addPlanSelect').onchange = (e) => {
      const p = state.plans.find((x) => x.id === e.target.value);
      if (p) { document.getElementById('addTotalFee').value = p.price; document.getElementById('addPaidNow').value = p.price; }
    };
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('addMemberForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const name = String(fd.get('name') || '').trim();
      const phone = String(fd.get('phone') || '').trim();
      if (!name || !phone) return;
      const plan = state.plans.find((x) => x.id === fd.get('planId')) || state.plans[0];
      const total = Math.max(0, Number(fd.get('totalFee')) || 0);
      const paid = Math.min(total, Math.max(0, Number(fd.get('paidNow')) || 0));
      const now = Date.now();
      const mId = uid('m');
      state.members.unshift({
        id: mId, code: nextMemberCode(), fullName: name, phone, planName: plan.name,
        startDate: now, expiryDate: now + plan.durationDays * DAY_MS, totalFee: total, amountPaid: paid,
        slot: String(fd.get('slot') || 'Morning'), pt: fd.get('pt') === '1', starred: false, isSample: false
      });
      if (paid > 0) {
        state.payments.unshift({
          id: uid('pay'), memberId: mId, memberName: name, amount: paid, date: now,
          method: String(fd.get('method') || 'UPI'), receipt: nextReceiptNo(), notes: `${plan.name} plan fee`, isSample: false
        });
      }
      saveState('add_member');
      closeModal();
      render();
      showToast(`${name} added!`);
    };
  }

  function openMemberDetail(memberId) {
    const m = state.members.find((x) => x.id === memberId);
    if (!m) return;
    const due = memberDue(m);
    const dl = daysLeft(m.expiryDate);
    openModal(`
      <div class="flex-between">
        <div><h3 class="sheet-title" style="margin:0">${esc(m.fullName)}</h3><div class="c-muted" style="font-size:12.5px">ID #${esc(m.code)} · ${esc(m.phone)} · ${esc(m.slot)}</div></div>
        <span class="pill ${dl < 0 ? 'pill-expired' : dl <= 7 ? 'pill-expiring' : 'pill-active'}">${dl < 0 ? 'Expired' : `${dl}d left`}</span>
      </div>
      <div class="card mt-12">
        <div class="row-2" style="font-size:13px">
          <div><span class="c-muted">Plan:</span><br/><strong>${esc(m.planName)}</strong></div>
          <div><span class="c-muted">Expires:</span><br/><strong>${esc(fmtDate(m.expiryDate))}</strong></div>
          <div class="mt-8"><span class="c-muted">Total fee:</span><br/><strong>${esc(fmtMoney(m.totalFee, true))}</strong></div>
          <div class="mt-8"><span class="c-muted">Pending due:</span><br/><strong class="${due > 0 ? 'c-expired' : 'c-active'}">${esc(fmtMoney(due, true))}</strong></div>
        </div>
      </div>
      <div class="btn-row mt-12">
        <a class="btn-secondary" style="flex:1;text-decoration:none" href="tel:${esc(m.phone)}">Call</a>
        <button class="btn-wa" style="flex:1" id="mdWaBtn" type="button">${svgIcon('wa')}<span>WhatsApp</span></button>
      </div>
      <div class="btn-row mt-8">
        <button class="btn-primary" style="flex:1" id="mdPayBtn" type="button">Record payment</button>
        <button class="btn-secondary" style="flex:1" id="mdRenewBtn" type="button">Renew plan</button>
      </div>
      ${isOwner() ? `<button class="btn-danger w-full mt-8" id="mdDelBtn" type="button">Delete member</button>` : ''}
    `);
    document.getElementById('mdWaBtn').onclick = () => {
      const tpl = due > 0 ? state.templates[1] : state.templates[0];
      openWhatsApp(m.phone, fillTemplate(tpl.body, m));
    };
    document.getElementById('mdPayBtn').onclick = () => openPaymentModal(m.id);
    document.getElementById('mdRenewBtn').onclick = () => {
      const plan = state.plans.find((p) => p.name === m.planName) || state.plans[0];
      m.expiryDate = Math.max(Date.now(), m.expiryDate) + plan.durationDays * DAY_MS;
      m.totalFee = (Number(m.totalFee) || 0) + plan.price;
      saveState('renew_member');
      showToast(`Renewed till ${fmtDate(m.expiryDate)}`);
      openMemberDetail(m.id);
      render();
    };
    const db = document.getElementById('mdDelBtn');
    if (db) db.onclick = () => {
      if (!requireOwner('deleting members')) return;
      if (!confirm(`Delete ${m.fullName}?`)) return;
      state.members = state.members.filter((x) => x.id !== m.id);
      saveState('delete_member');
      closeModal();
      render();
      showToast('Member deleted (snapshot saved)');
    };
  }

  function openPaymentModal(preselectMemberId = '') {
    if (!state.members.length) { showToast('Add a member first'); return; }
    const first = state.members.find((x) => x.id === preselectMemberId) || state.members[0];
    openModal(`
      <h3 class="sheet-title">Record payment</h3>
      <form id="payForm">
        <div class="field"><label>Member</label><select class="select" name="memberId" id="payMemberSelect">${state.members.map((m) => `<option value="${esc(m.id)}" ${m.id === first.id ? 'selected' : ''}>${esc(m.fullName)} (Due ₹${memberDue(m)})</option>`).join('')}</select></div>
        <div class="row-2">
          <div class="field"><label>Amount (₹)</label><input class="input" name="amount" id="payAmountInput" type="number" min="1" required value="${memberDue(first) || 1000}" /></div>
          <div class="field"><label>Method</label><select class="select" name="method"><option>UPI</option><option>Cash</option></select></div>
        </div>
        <div class="field"><label>Notes</label><input class="input" name="notes" placeholder="e.g. Monthly fee" /></div>
        <div class="btn-row mt-12">
          <button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button>
          <button class="btn-primary" style="flex:2" type="submit">Save payment</button>
        </div>
      </form>
    `);
    document.getElementById('payMemberSelect').onchange = (e) => {
      const m = state.members.find((x) => x.id === e.target.value);
      if (m && memberDue(m) > 0) document.getElementById('payAmountInput').value = memberDue(m);
    };
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('payForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const m = state.members.find((x) => x.id === fd.get('memberId'));
      const amt = Math.max(0, Number(fd.get('amount')) || 0);
      if (!m || amt <= 0) return;
      m.amountPaid = (Number(m.amountPaid) || 0) + amt;
      state.payments.unshift({ id: uid('pay'), memberId: m.id, memberName: m.fullName, amount: amt, date: Date.now(), method: String(fd.get('method') || 'UPI'), receipt: nextReceiptNo(), notes: String(fd.get('notes') || ''), isSample: false });
      saveState('record_payment');
      closeModal();
      render();
      showToast(`Recorded ₹${amt} from ${m.fullName}`);
    };
  }

  function openExpenseModal() {
    openModal(`
      <h3 class="sheet-title">Add expense</h3>
      <form id="expForm">
        <div class="field"><label>Expense title *</label><input class="input" name="title" required placeholder="e.g. Rent, Electricity, Trainer salary" /></div>
        <div class="row-2">
          <div class="field"><label>Amount (₹)</label><input class="input" name="amount" type="number" min="1" required /></div>
          <div class="field"><label>Category</label><select class="select" name="category"><option>Rent</option><option>Utilities</option><option>Salary</option><option>Equipment</option><option>Other</option></select></div>
        </div>
        <div class="btn-row mt-12">
          <button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button>
          <button class="btn-primary" style="flex:2" type="submit">Save expense</button>
        </div>
      </form>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('expForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const amt = Math.max(0, Number(fd.get('amount')) || 0);
      const title = String(fd.get('title') || '').trim();
      if (!title || amt <= 0) return;
      state.expenses.unshift({ id: uid('exp'), title, category: String(fd.get('category') || 'Other'), amount: amt, date: Date.now(), isSample: false });
      saveState('add_expense');
      closeModal();
      render();
      showToast('Expense added');
    };
  }

  function openGoalModal() {
    openModal(`
      <h3 class="sheet-title">Monthly revenue goal</h3>
      <form id="goalForm">
        <div class="field"><label>Target amount (₹)</label><input class="input" name="goal" type="number" min="1000" value="${Number(state.profile.monthlyGoal) || 60000}" /></div>
        <div class="btn-row mt-12"><button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button><button class="btn-primary" style="flex:2" type="submit">Update goal</button></div>
      </form>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('goalForm').onsubmit = (e) => {
      e.preventDefault();
      state.profile.monthlyGoal = Math.max(1000, Number(new FormData(e.target).get('goal')) || 60000);
      saveState('goal');
      closeModal();
      render();
      showToast('Goal updated');
    };
  }

  function openProfileModal() {
    openModal(`
      <h3 class="sheet-title">Gym profile</h3>
      <form id="profForm">
        <div class="field"><label>Gym name</label><input class="input" name="gymName" value="${esc(state.profile.gymName)}" required /></div>
        <div class="field"><label>Owner name</label><input class="input" name="ownerName" value="${esc(state.profile.ownerName)}" /></div>
        <div class="field"><label>Gym phone</label><input class="input" name="phone" value="${esc(state.profile.phone)}" /></div>
        <div class="field"><label>UPI ID</label><input class="input" name="upiId" value="${esc(state.profile.upiId)}" placeholder="yourname@upi" /></div>
        <div class="btn-row mt-12"><button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button><button class="btn-primary" style="flex:2" type="submit">Save profile</button></div>
      </form>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('profForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      state.profile.gymName = String(fd.get('gymName') || 'GymChief').trim();
      state.profile.ownerName = String(fd.get('ownerName') || '').trim();
      state.profile.phone = String(fd.get('phone') || '').trim();
      state.profile.upiId = String(fd.get('upiId') || '').trim();
      saveState('profile');
      closeModal();
      render();
      showToast('Profile saved');
    };
  }

  function openPlansModal() {
    openModal(`
      <h3 class="sheet-title">Membership plans</h3>
      <div class="list-stack">${state.plans.map((p) => `<div class="card flex-between"><div><strong>${esc(p.name)}</strong><div class="c-muted" style="font-size:12px">${p.durationDays} days</div></div><div class="flex-center"><strong>₹${p.price}</strong><button class="icon-btn" data-del-plan="${esc(p.id)}" type="button" style="color:var(--muted)">×</button></div></div>`).join('')}</div>
      <form id="addPlanForm" class="mt-12">
        <div class="field"><label>New plan name</label><input class="input" name="name" placeholder="e.g. 2 Months" required /></div>
        <div class="row-2"><div class="field"><label>Days</label><input class="input" name="days" type="number" min="1" value="60" required /></div><div class="field"><label>Price (₹)</label><input class="input" name="price" type="number" min="0" value="1800" required /></div></div>
        <button class="btn-primary w-full" type="submit">+ Add plan</button>
      </form>
    `);
    document.querySelectorAll('[data-del-plan]').forEach((b) => {
      b.onclick = () => { if (state.plans.length <= 1) { showToast('Keep at least 1 plan'); return; } state.plans = state.plans.filter((x) => x.id !== b.getAttribute('data-del-plan')); saveState('plans'); openPlansModal(); };
    });
    document.getElementById('addPlanForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      state.plans.push({ id: uid('p'), name: String(fd.get('name')).trim(), durationDays: Math.max(1, Number(fd.get('days')) || 30), price: Math.max(0, Number(fd.get('price')) || 0) });
      saveState('plans');
      openPlansModal();
      showToast('Plan added');
    };
  }

  function openTemplatesModal() {
    openModal(`
      <h3 class="sheet-title">Message templates</h3>
      <p class="c-muted" style="font-size:12px;margin-top:-6px">Tags auto-fill: {name}, {plan}, {expiry}, {due}, {gym}</p>
      <form id="tplForm">${state.templates.map((t, i) => `<div class="field"><label>${esc(t.title)}</label><textarea class="textarea" name="t${i}">${esc(t.body)}</textarea></div>`).join('')}<button class="btn-primary w-full" type="submit">Save templates</button></form>
    `);
    document.getElementById('tplForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      state.templates.forEach((t, i) => { t.body = String(fd.get(`t${i}`) || t.body); });
      saveState('templates');
      closeModal();
      showToast('Templates saved');
    };
  }

  function openBackupModal() {
    const snaps = P.readSnapshots();
    openModal(`
      <h3 class="sheet-title">Auto Backup &amp; Rollback</h3>
      <p class="c-muted" style="font-size:12.5px">Automatic snapshots save locally whenever data changes. Export JSON anytime for cloud safekeeping.</p>
      <div class="btn-row mt-8">
        <button class="btn-primary w-full" id="exportJsonBtn" type="button">Download backup (.json)</button>
        <label class="btn-secondary w-full" style="cursor:pointer">Restore from JSON file<input type="file" accept="application/json,.json" id="importJsonInput" style="display:none" /></label>
      </div>
      ${snaps.length ? `
        <div class="card-title-sm mt-12">Auto Snapshots (1-Tap Rollback)</div>
        <div class="list-stack mt-8">
          ${snaps.map((sn) => `
            <div class="card flex-between">
              <div><strong>${esc(sn.reason)}</strong><div class="c-muted" style="font-size:11.5px">${esc(new Date(sn.ts).toLocaleString('en-IN'))} · ${sn.memberCount} members</div></div>
              <button class="btn-secondary" style="min-height:38px;padding:0 12px;font-size:12px" data-rollback="${esc(sn.id)}" type="button">Rollback</button>
            </div>
          `).join('')}
        </div>
      ` : ''}
      <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.querySelectorAll('[data-rollback]').forEach((b) => {
      b.onclick = () => {
        const sn = snaps.find((x) => x.id === b.getAttribute('data-rollback'));
        if (!sn) return;
        state = { ...D.defaultState(), ...sn.data };
        saveState('silent');
        applyTheme();
        closeModal();
        render();
        showToast('Rolled back to selected snapshot!');
      };
    });
    document.getElementById('exportJsonBtn').onclick = () => {
      const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `gymchief-backup-${new Date().toISOString().slice(0, 10)}.json`;
      a.click();
      URL.revokeObjectURL(url);
      showToast('Backup downloaded');
    };
    document.getElementById('importJsonInput').onchange = (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const r = new FileReader();
      r.onload = () => {
        try {
          const parsed = JSON.parse(String(r.result));
          if (!parsed || typeof parsed !== 'object') throw new Error('Invalid');
          P.saveSnapshot(state, 'before_import');
          state = { ...D.defaultState(), ...parsed };
          saveState('silent');
          applyTheme();
          closeModal();
          render();
          showToast('Backup restored!');
        } catch (_) {
          showToast('Invalid backup file');
        }
      };
      r.readAsText(file);
    };
  }

  function openAppearanceModal() {
    openModal(`
      <h3 class="sheet-title">Appearance &amp; colour</h3>
      <div class="field"><label>Theme mode</label><div class="btn-row"><button class="btn-secondary ${state.profile.theme === 'dark' ? 'btn-primary' : ''}" id="thDark" style="flex:1" type="button">Dark</button><button class="btn-secondary ${state.profile.theme === 'light' ? 'btn-primary' : ''}" id="thLight" style="flex:1" type="button">Light</button></div></div>
      <div class="field mt-12"><label>Accent colour</label><div class="swatch-row">${D.ACCENTS.map((a) => `<button class="swatch ${state.profile.accent.toLowerCase() === a.hex.toLowerCase() ? 'selected' : ''}" data-acc="${a.hex}" style="background:${a.hex}" aria-label="${a.name}" type="button"></button>`).join('')}</div></div>
      <button class="btn-primary w-full mt-12" type="button" id="cancelModal">Done</button>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('thDark').onclick = () => { state.profile.theme = 'dark'; saveState('silent'); applyTheme(); openAppearanceModal(); render(); };
    document.getElementById('thLight').onclick = () => { state.profile.theme = 'light'; saveState('silent'); applyTheme(); openAppearanceModal(); render(); };
    document.querySelectorAll('[data-acc]').forEach((b) => { b.onclick = () => { state.profile.accent = b.getAttribute('data-acc'); saveState('silent'); applyTheme(); openAppearanceModal(); render(); }; });
  }

  function openPinModal() {
    openModal(`
      <h3 class="sheet-title">Roles &amp; PIN Security (RBAC)</h3>
      <p class="c-muted" style="font-size:12px;margin-top:-6px">PINs are salted &amp; hashed with PBKDF2-SHA256 (100k iterations). <strong>Staff role</strong> hides revenue/profit, deletes, backups &amp; settings.</p>
      <form id="pinForm">
        <div class="field"><label>Owner 4-digit PIN (full access)</label><input class="input" name="ownerPin" type="password" inputmode="numeric" maxlength="4" placeholder="${hasOwnerPin() ? '•••• (leave blank to keep)' : 'Set 4-digit PIN'}" /></div>
        <div class="field"><label>Staff 4-digit PIN (limited access, optional)</label><input class="input" name="staffPin" type="password" inputmode="numeric" maxlength="4" placeholder="${hasStaffPin() ? '•••• (leave blank to keep)' : 'Optional staff PIN'}" /></div>
        <div class="btn-row mt-12">
          ${hasOwnerPin() ? `<button class="btn-danger" id="clearPinBtn" type="button">Disable PINs</button>` : ''}
          <button class="btn-primary" style="flex:1" type="submit">Save hashed PINs</button>
        </div>
      </form>
      <button class="btn-secondary w-full mt-8" id="enterStaffBtn" type="button">Switch to Staff mode now</button>
    `);
    document.getElementById('enterStaffBtn').onclick = () => {
      activeRole = 'staff';
      closeModal();
      render();
      showToast('Switched to Staff mode (restricted)');
    };
    const cp = document.getElementById('clearPinBtn');
    if (cp) cp.onclick = () => {
      state.profile.ownerPin = '';
      state.profile.ownerPinHash = '';
      state.profile.ownerPinSalt = '';
      state.profile.staffPinHash = '';
      state.profile.staffPinSalt = '';
      activeRole = 'owner';
      saveState('security');
      closeModal();
      render();
      showToast('PIN locks disabled');
    };
    document.getElementById('pinForm').onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const oPin = String(fd.get('ownerPin') || '').replace(/\D/g, '').slice(0, 4);
      const sPin = String(fd.get('staffPin') || '').replace(/\D/g, '').slice(0, 4);
      if (oPin && oPin.length !== 4) { showToast('Owner PIN must be 4 digits'); return; }
      if (sPin && sPin.length !== 4) { showToast('Staff PIN must be 4 digits'); return; }
      if (oPin) {
        const res = await P.hashSecret(oPin);
        state.profile.ownerPin = '';
        state.profile.ownerPinSalt = res.salt;
        state.profile.ownerPinHash = res.hash;
      }
      if (sPin) {
        const res = await P.hashSecret(sPin);
        state.profile.staffPinSalt = res.salt;
        state.profile.staffPinHash = res.hash;
      }
      saveState('security');
      closeModal();
      render();
      showToast('Hashed PINs saved securely');
    };
  }

  function showLockScreen() {
    if (!hasOwnerPin() && !hasStaffPin()) return;
    document.getElementById('pinUnlockInput').value = '';
    document.getElementById('pinError').textContent = '';
    document.getElementById('lockScreen').classList.remove('hidden');
  }

  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll('.nav-item, .rail-btn[data-tab]').forEach((n) => n.classList.toggle('active', n.getAttribute('data-tab') === tab));
    document.getElementById('fabBtn').style.display = (tab === 'home' || tab === 'members') ? 'inline-flex' : 'none';
    render();
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  function render() {
    renderTopbar();
    if (activeTab === 'home') renderHome();
    else if (activeTab === 'members') renderMembers();
    else if (activeTab === 'money') renderMoney();
    else renderMore();
  }

  document.querySelectorAll('.nav-item, .rail-btn[data-tab]').forEach((n) => { n.onclick = () => switchTab(n.getAttribute('data-tab')); });
  const rlb = document.getElementById('railLockBtn');
  if (rlb) rlb.onclick = () => {
    if (hasOwnerPin() || hasStaffPin()) showLockScreen();
    else if (isOwner()) openPinModal();
    else showToast('PIN not set yet');
  };
  document.getElementById('fabBtn').onclick = openAddMemberModal;
  document.getElementById('modalBackdrop').onclick = (e) => { if (e.target.id === 'modalBackdrop') closeModal(); };
  document.getElementById('pinUnlockBtn').onclick = async () => {
    const val = document.getElementById('pinUnlockInput').value.trim();
    if (state.profile.ownerPinHash && await P.verifySecret(val, state.profile.ownerPinSalt, state.profile.ownerPinHash)) {
      activeRole = 'owner';
      document.getElementById('lockScreen').classList.add('hidden');
      render();
    } else if (state.profile.ownerPin && val === state.profile.ownerPin) {
      // Auto-migrate legacy plaintext PIN to salted PBKDF2 hash
      const h = await P.hashSecret(val);
      state.profile.ownerPin = '';
      state.profile.ownerPinSalt = h.salt;
      state.profile.ownerPinHash = h.hash;
      saveState('silent');
      activeRole = 'owner';
      document.getElementById('lockScreen').classList.add('hidden');
      render();
    } else if (state.profile.staffPinHash && await P.verifySecret(val, state.profile.staffPinSalt, state.profile.staffPinHash)) {
      activeRole = 'staff';
      document.getElementById('lockScreen').classList.add('hidden');
      render();
      showToast('Unlocked in Staff mode');
    } else {
      document.getElementById('pinError').textContent = 'Incorrect PIN. Try again.';
    }
  };
  document.getElementById('pinUnlockInput').onkeydown = (e) => { if (e.key === 'Enter') document.getElementById('pinUnlockBtn').click(); };

  if ('serviceWorker' in navigator && location.protocol.startsWith('http')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }

  applyTheme();
  // Instant skeleton frame before hydrating content (zero blank flash)
  document.getElementById('mainContent').innerHTML = P.skeletonCards(4);
  requestAnimationFrame(() => {
    render();
    if (hasOwnerPin()) showLockScreen();
  });
})();
