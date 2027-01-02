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
      const savedProfile = p.profile || {};
      const applyNeonUpgrade = !savedProfile.neonV1Applied && savedProfile.accent === '#E86F3A';
      return {
        ...base,
        ...p,
        profile: {
          ...base.profile,
          ...savedProfile,
          accent: applyNeonUpgrade ? '#8CFF1A' : (savedProfile.accent || base.profile.accent),
          neonV1Applied: true,
          waCloud: { ...base.profile.waCloud, ...(savedProfile.waCloud || {}) },
          waSentLog: savedProfile.waSentLog || {}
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
    if (meta) meta.setAttribute('content', theme === 'light' ? '#EEF2EB' : '#040604');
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
      edit: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>',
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
      const membersThisMonth = state.members.filter((m) => m.startDate && isThisMonth(m.startDate)).length;

      // Build live Recent Activity feed from real Payments, Upcoming Expiries & New Members
      const activities = [];
      state.payments.slice(0, 3).forEach((p) => {
        activities.push({
          kind: 'payment',
          ts: Number(p.date) || Date.now(),
          title: 'Payment Received',
          sub: `${p.memberName || 'Member'} · ${fmtMoney(p.amount)}`
        });
      });
      expiringMembers.slice(0, 2).forEach((em) => {
        activities.push({
          kind: 'expiry',
          ts: (Number(em.expiryDate) || Date.now()) - 1000,
          title: 'Membership Expiry',
          sub: `${em.fullName} · ${fmtDate(em.expiryDate)}`
        });
      });
      state.members.slice(0, 2).forEach((nm) => {
        activities.push({
          kind: 'member',
          ts: Number(nm.startDate) || Date.now(),
          title: 'New Member Added',
          sub: nm.fullName
        });
      });
      activities.sort((a, b) => b.ts - a.ts);

      return {
        totalCollected, monthRev, monthExp, goal, pct, activeCount, activePct,
        expiringMembers, duesMembers, duesTotal, ptCount, hasSample,
        waQueueCount: waQueueSet.size, winDays, lastPayment, monthlySeries, trendPct, prevRev,
        topContributor, membersThisMonth, recentActivities: activities.slice(0, 3)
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

  function fmtActivityTime(ts) {
    if (!ts) return '';
    const d = new Date(ts);
    const now = new Date();
    const sameDay = d.toDateString() === now.toDateString();
    const yest = new Date(now.getTime() - DAY_MS).toDateString() === d.toDateString();
    const timeStr = d.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true });
    if (sameDay) return `Today, ${timeStr}`;
    if (yest) return `Yesterday, ${timeStr}`;
    return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short' });
  }

  function renderTopbar() {
    const titleEl = document.getElementById('topbarTitle');
    const subEl = document.getElementById('topbarSub');
    const actEl = document.getElementById('topbarActions');

    const crownSvg = '<svg width="14" height="12" viewBox="0 0 24 20" fill="currentColor" aria-hidden="true"><path d="M2 16L1 5l6 4 5-7 5 7 6-4-1 11H2zm1 2h18v2H3v-2z"/></svg>';
    const userSvg = '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><circle cx="12" cy="8.5" r="4"/><path d="M4.5 20c.9-4 3.8-6 7.5-6s6.6 2 7.5 6H4.5z"/></svg>';
    const ownerBadge = `<button class="owner-pill ${isOwner() ? '' : 'staff'}" id="topRoleBtn" type="button" aria-label="Role and security">${crownSvg}<span>${isOwner() ? 'OWNER ONLY' : 'STAFF MODE'}</span></button>`;
    const avatarBtn = `<button class="avatar-circle-btn" id="topProfileBtn" type="button" aria-label="Gym profile">${userSvg}</button>`;

    if (activeTab === 'home') {
      titleEl.textContent = 'Dashboard';
      subEl.textContent = isOwner() ? 'Welcome back, Owner!' : 'Welcome back, Staff!';
    } else if (activeTab === 'members') {
      titleEl.textContent = 'Members';
      subEl.textContent = `${state.members.length} total members`;
    } else if (activeTab === 'money') {
      titleEl.textContent = 'Money';
      subEl.textContent = isOwner() ? 'Payments, dues & expenses' : 'Staff view · Record payments';
    } else {
      titleEl.textContent = 'Settings';
      subEl.textContent = `${state.profile.gymName || 'GymChief'} · WhatsApp API & Backup`;
    }
    actEl.innerHTML = `${ownerBadge}${avatarBtn}`;
    document.getElementById('topRoleBtn').onclick = () => {
      if (hasOwnerPin() || hasStaffPin()) showLockScreen();
      else if (isOwner()) openPinModal();
      else showToast('PIN not set yet');
    };
    document.getElementById('topProfileBtn').onclick = () => {
      if (isOwner()) openProfileModal();
      else showToast('Owner role required to edit gym profile');
    };
  }

  function renderHome() {
    const {
      totalCollected, monthRev, expiringMembers, duesMembers, duesTotal,
      winDays, trendPct, prevRev, membersThisMonth, recentActivities
    } = getHomeMetrics();

    const waEnabled = !!state.profile.waCloud?.enabled;
    const cloudConfigured = !!(state.profile.waCloud?.serverProxyUrl || (state.profile.waCloud?.phoneNumberId && state.profile.waCloud?.accessToken));
    const waActiveBanner = waEnabled && cloudConfigured;

    const checkSvg = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>';
    const calSmallSvg = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="16" rx="3"/><path d="M16 3v4M8 3v4M3 10h18"/></svg>';
    const waSolidSvg = '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12.04 2C6.58 2 2.13 6.45 2.13 11.91c0 1.75.46 3.45 1.32 4.95L2 22l5.25-1.38a9.86 9.86 0 0 0 4.79 1.22h.01c5.46 0 9.91-4.45 9.91-9.91S17.5 2 12.04 2zm5.79 14.13c-.24.67-1.42 1.28-1.95 1.36-.5.08-1.13.11-1.82-.11-.42-.13-.96-.31-1.65-.61-2.9-1.25-4.79-4.17-4.94-4.37-.14-.19-1.18-1.57-1.18-3 0-1.42.75-2.12 1.01-2.41.27-.29.58-.36.77-.36.19 0 .39 0 .56.01.18.01.42-.07.66.5.24.58.82 2 .89 2.15.07.14.12.31.02.5-.1.19-.14.31-.29.48-.14.17-.3.38-.43.51-.14.14-.29.3-.12.59.17.29.75 1.24 1.61 2 1.11.99 2.04 1.29 2.33 1.44.29.14.46.12.63-.07.17-.19.72-.84.91-1.13.19-.29.39-.24.65-.14.27.1 1.69.8 1.98.94.29.14.48.22.55.34.07.12.07.7-.17 1.37z"/></svg>';

    const html = `
      <!-- Row 1: 2 Large Primary KPI Cards (Total Members & Total Collection) -->
      <section class="kpi-row-2 fade-in-up">
        <button class="gc-glass kpi-big-card green" data-jump="all" type="button">
          <div class="kpi-ring green">
            <svg width="34" height="34" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <circle cx="12" cy="7.5" r="3.2"/>
              <path d="M6.8 18.8c.5-3 2.5-4.6 5.2-4.6s4.7 1.6 5.2 4.6H6.8z"/>
              <circle cx="5.2" cy="9.5" r="2.2"/>
              <path d="M1.8 18.2c.3-2 1.5-3.2 3.3-3.4-.5.9-.8 2-.9 3.4H1.8z"/>
              <circle cx="18.8" cy="9.5" r="2.2"/>
              <path d="M19.8 18.2c-.1-1.4-.4-2.5-.9-3.4 1.8.2 3 1.4 3.3 3.4h-2.4z"/>
            </svg>
          </div>
          <div style="min-width:0">
            <div class="kpi-big-label">Total Members</div>
            <div class="kpi-big-val">${state.members.length}</div>
            <div class="kpi-big-sub">&uarr; +${membersThisMonth} this month</div>
          </div>
        </button>

        <button class="gc-glass kpi-big-card orange" id="kpiCollCard" type="button">
          <div class="kpi-ring orange">
            <svg width="34" height="34" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <ellipse cx="12" cy="6.5" rx="7.5" ry="3"/>
              <path d="M4.5 9.2v3c0 1.66 3.36 3 7.5 3s7.5-1.34 7.5-3v-3c-1.5 1.3-4.3 2.1-7.5 2.1s-6-.8-7.5-2.1z"/>
              <path d="M4.5 14.2v3c0 1.66 3.36 3 7.5 3s7.5-1.34 7.5-3v-3c-1.5 1.3-4.3 2.1-7.5 2.1s-6-.8-7.5-2.1z"/>
            </svg>
          </div>
          <div style="min-width:0">
            <div class="kpi-big-label">Total Collection</div>
            <div class="kpi-big-val">${esc(fmtMoney(totalCollected))}</div>
            <div class="kpi-big-sub">${prevRev > 0 ? `${trendPct >= 0 ? '&uarr;' : '&darr;'} ${trendPct >= 0 ? '+' : ''}${trendPct}% this month` : `&uarr; ${esc(fmtMoney(monthRev))} this month`}</div>
          </div>
        </button>
      </section>

      <!-- Row 2: 2 Alert Cards (Pending Fees & Upcoming Expiry) -->
      <section class="alert-row-2 fade-in-up" style="animation-delay:0.04s">
        <div class="gc-glass alert-card red">
          <div class="alert-ico-circle red">
            <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 6.5v6l4 2.5"/></svg>
          </div>
          <div style="min-width:0">
            <div class="alert-title">Pending Fees</div>
            <div class="alert-val red">${esc(fmtMoney(duesTotal))}</div>
          </div>
          <button class="pill-action red" data-jump="dues" type="button">View Details &rarr;</button>
        </div>

        <div class="gc-glass alert-card purple">
          <div class="alert-ico-circle purple">
            <svg width="26" height="26" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M7 2a1 1 0 0 1 1 1v1h8V3a1 1 0 1 1 2 0v1h1.5A2.5 2.5 0 0 1 22 6.5v13A2.5 2.5 0 0 1 19.5 22h-15A2.5 2.5 0 0 1 2 19.5v-13A2.5 2.5 0 0 1 4.5 4H6V3a1 1 0 0 1 1-1zm12.5 7h-15v10.5c0 .28.22.5.5.5h14a.5.5 0 0 0 .5-.5V9zM7 11.5h2.5V14H7v-2.5zm4 0h2.5V14H11v-2.5zm4 0h2.5V14H15v-2.5zm-8 4h2.5V18H7v-2.5zm4 0h2.5V18H11v-2.5z"/></svg>
          </div>
          <div style="min-width:0">
            <div class="alert-title">Upcoming Expiry</div>
            <div class="alert-val white">${expiringMembers.length} ${expiringMembers.length === 1 ? 'Member' : 'Members'}</div>
          </div>
          <button class="pill-action purple" data-jump="expiring" type="button">View List &rarr;</button>
        </div>
      </section>

      <!-- Row 3: 4 Vibrant Gradient Shortcut Cards -->
      <section class="shortcut-grid-4 fade-in-up" style="animation-delay:0.08s">
        <button class="gc-glass shortcut-card sc-green" id="scAddMember" type="button">
          <svg width="38" height="38" viewBox="0 0 24 24" fill="#9CFF28" aria-hidden="true"><circle cx="9.5" cy="7.5" r="3.8"/><path d="M2.5 19.5c.6-3.7 3.2-5.7 7-5.7s6.4 2 7 5.7H2.5z"/><path d="M19 8v6M16 11h6" stroke="#9CFF28" stroke-width="2.7" stroke-linecap="round"/></svg>
          <span>Add<br/>Member</span>
          <span class="sc-arrow">&rarr;</span>
        </button>

        <button class="gc-glass shortcut-card sc-orange" id="scAddFees" type="button">
          <svg width="38" height="38" viewBox="0 0 24 24" fill="#FFA22B" aria-hidden="true"><path d="M4 6a2.5 2.5 0 0 1 2.5-2.5h11a1.5 1.5 0 0 1 0 3H6.5a.8.8 0 0 0 0 1.6h13A2.5 2.5 0 0 1 22 10.6v7.9a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 4 18.5V6zm13.2 7a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z"/></svg>
          <span>Add<br/>Fees</span>
          <span class="sc-arrow">&rarr;</span>
        </button>

        <button class="gc-glass shortcut-card sc-olive" id="scMembers" type="button">
          <svg width="40" height="38" viewBox="0 0 24 24" fill="#9CFF28" aria-hidden="true">
            <circle cx="12" cy="7.5" r="3.2"/>
            <path d="M6.8 18.8c.5-3 2.5-4.6 5.2-4.6s4.7 1.6 5.2 4.6H6.8z"/>
            <circle cx="5.2" cy="9.5" r="2.2"/>
            <path d="M1.8 18.2c.3-2 1.5-3.2 3.3-3.4-.5.9-.8 2-.9 3.4H1.8z"/>
            <circle cx="18.8" cy="9.5" r="2.2"/>
            <path d="M19.8 18.2c-.1-1.4-.4-2.5-.9-3.4 1.8.2 3 1.4 3.3 3.4h-2.4z"/>
          </svg>
          <span>Members</span>
          <span class="sc-arrow">&rarr;</span>
        </button>

        <button class="gc-glass shortcut-card sc-purple" id="scWaRem" type="button">
          <span style="width:44px;height:44px;border-radius:50%;background:#25D366;color:#FFF;display:inline-flex;align-items:center;justify-content:center;box-shadow:0 4px 16px rgba(37,211,102,0.46)">${waSolidSvg}</span>
          <span>WhatsApp<br/>Reminders</span>
          <span class="sc-arrow">&rarr;</span>
        </button>
      </section>

      <!-- Row 4: Recent Activity & WhatsApp Automation Split Panels -->
      <section class="bottom-split fade-in-up" style="animation-delay:0.12s">
        <!-- Left: Recent Activity (100% live from real records) -->
        <div class="gc-glass panel-box">
          <div class="panel-head">
            <div class="panel-title">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="var(--accent)" aria-hidden="true"><rect x="3" y="12" width="4.5" height="9" rx="1.5"/><rect x="9.75" y="7" width="4.5" height="14" rx="1.5"/><rect x="16.5" y="3" width="4.5" height="18" rx="1.5"/></svg>
              <span>Recent Activity</span>
            </div>
            <button class="link-btn" id="viewAllActBtn" type="button" style="padding:4px 0">View All &rarr;</button>
          </div>
          ${recentActivities.length === 0 ? `
            <div style="text-align:center;padding:18px 8px">
              <div class="c-muted" style="font-size:13px;margin-bottom:10px">No activity yet. Add your first member or payment to see live activity here.</div>
              <button class="btn-secondary" id="actAddBtn" type="button">+ Add Member</button>
            </div>
          ` : recentActivities.map((a) => `
            <div class="act-row">
              <div class="act-ico ${a.kind === 'expiry' ? 'teal' : 'green'}">${a.kind === 'expiry' ? calSmallSvg : checkSvg}</div>
              <div class="act-info">
                <div class="act-name">${esc(a.title)}</div>
                <div class="act-sub">${esc(a.sub)}</div>
              </div>
              <span class="act-time">${esc(fmtActivityTime(a.ts))}</span>
            </div>
          `).join('')}
        </div>

        <!-- Right: WhatsApp Automation Status Panel with working toggle & full API setup -->
        <div class="gc-glass panel-box">
          <div class="panel-head">
            <div class="panel-title">
              <span class="wa-ico-badge">${waSolidSvg}</span>
              <span>WhatsApp Automation</span>
            </div>
            <button class="ios-toggle ${waEnabled ? 'on' : ''}" id="waAutoToggle" type="button" role="switch" aria-checked="${waEnabled ? 'true' : 'false'}" aria-label="Toggle WhatsApp Automation"></button>
          </div>

          <div class="wa-check-list">
            <div class="wa-check-row">
              <span class="wa-check-dot">${checkSvg}</span>
              <span>Fees Due Reminder${duesMembers.length ? ` (${duesMembers.length})` : ''}</span>
            </div>
            <div class="wa-check-row">
              <span class="wa-check-dot">${checkSvg}</span>
              <span>Membership Expiry Reminder (${winDays}d)</span>
            </div>
          </div>

          <button class="wa-status-box ${waActiveBanner ? '' : 'paused'}" id="waStatusSetupBtn" type="button">
            <svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" style="flex-shrink:0" aria-hidden="true"><path d="M13 2L4 14h6l-1 8 9-12h-6l1-8z"/></svg>
            <span>${waActiveBanner
              ? 'Automatic WhatsApp<br/>reminders are active!'
              : waEnabled
                ? 'Tap to paste Meta API /<br/>Server URL &amp; test'
                : 'Automation paused —<br/>tap to enable API setup'}</span>
          </button>
        </div>
      </section>
    `;

    const main = document.getElementById('mainContent');
    main.innerHTML = html;

    // Wire Dashboard cards & buttons
    document.getElementById('kpiCollCard').onclick = () => switchTab('money');
    document.getElementById('scAddMember').onclick = openAddMemberModal;
    document.getElementById('scAddFees').onclick = () => openPaymentModal();
    document.getElementById('scMembers').onclick = () => { memberFilter = 'all'; switchTab('members'); };
    document.getElementById('scWaRem').onclick = moreModals.openRemindersModal;
    document.getElementById('viewAllActBtn').onclick = () => switchTab('money');
    const aab = document.getElementById('actAddBtn');
    if (aab) aab.onclick = openAddMemberModal;

    document.getElementById('waStatusSetupBtn').onclick = () => moreModals.openAutoWaSettingsModal('Hinglish');
    document.getElementById('waAutoToggle').onclick = () => {
      if (!state.profile.waCloud) state.profile.waCloud = { enabled: false, serverProxyUrl: '', phoneNumberId: '', accessToken: '', templateName: '' };
      state.profile.waCloud.enabled = !state.profile.waCloud.enabled;
      saveState('wa_toggle');
      renderHome();
      if (state.profile.waCloud.enabled && !cloudConfigured) {
        showToast('Paste your API / Server URL to finish setup');
        moreModals.openAutoWaSettingsModal('Hinglish');
      } else {
        showToast(state.profile.waCloud.enabled ? 'WhatsApp Automation ON' : 'WhatsApp Automation paused');
      }
    };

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
      <div class="btn-row mt-8">
        <button class="btn-secondary" style="flex:1;display:inline-flex;align-items:center;justify-content:center;gap:6px;border-color:rgba(140,255,26,0.38)" id="mdEditBtn" type="button">${svgIcon('edit')}<span>Edit member</span></button>
        ${isOwner() ? `<button class="btn-danger" style="flex:1" id="mdDelBtn" type="button">Delete member</button>` : ''}
      </div>
    `);
    document.getElementById('mdWaBtn').onclick = () => {
      const tpl = due > 0 ? state.templates[1] : state.templates[0];
      openWhatsApp(m.phone, fillTemplate(tpl.body, m));
    };
    document.getElementById('mdPayBtn').onclick = () => openPaymentModal(m.id);
    document.getElementById('mdEditBtn').onclick = () => openEditMemberModal(m.id);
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

  function toDateInputVal(ts) {
    const d = ts ? new Date(ts) : new Date();
    if (Number.isNaN(d.getTime())) return '';
    const y = d.getFullYear();
    const mo = String(d.getMonth() + 1).padStart(2, '0');
    const da = String(d.getDate()).padStart(2, '0');
    return `${y}-${mo}-${da}`;
  }

  function parseDateInputVal(str, fallbackTs) {
    const parts = String(str || '').split('-').map(Number);
    if (parts.length !== 3 || parts.some((n) => !Number.isFinite(n))) return fallbackTs;
    const d = new Date(parts[0], parts[1] - 1, parts[2], 12, 0, 0, 0);
    return Number.isNaN(d.getTime()) ? fallbackTs : d.getTime();
  }

  function openEditMemberModal(memberId) {
    const m = state.members.find((x) => x.id === memberId);
    if (!m) return;
    const hasCurrentPlan = state.plans.some((p) => p.name === m.planName);
    const planOptions = [
      ...(!hasCurrentPlan && m.planName ? `<option value="${esc(m.planName)}" selected>${esc(m.planName)}</option>` : []),
      ...state.plans.map((p) => `<option value="${esc(p.name)}" ${p.name === m.planName ? 'selected' : ''}>${esc(p.name)} (${p.durationDays}d · ₹${p.price})</option>`)
    ].join('');
    const slots = ['Morning', 'Afternoon', 'Evening', 'Night'];
    const slotOptions = [
      ...(!slots.includes(m.slot) && m.slot ? `<option value="${esc(m.slot)}" selected>${esc(m.slot)}</option>` : []),
      ...slots.map((sl) => `<option value="${sl}" ${sl === m.slot ? 'selected' : ''}>${sl}</option>`)
    ].join('');
    openModal(`
      <div class="flex-between" style="margin-bottom:10px">
        <h3 class="sheet-title" style="margin:0">Edit member</h3>
        <span class="c-muted" style="font-size:12px">ID #${esc(m.code)}</span>
      </div>
      <form id="editMemberForm">
        <div class="field"><label>Full name *</label><input class="input" name="name" required value="${esc(m.fullName)}" placeholder="e.g. Rahul Sharma" /></div>
        <div class="field"><label>Phone number *</label><input class="input" name="phone" type="tel" required value="${esc(m.phone)}" placeholder="10-digit WhatsApp number" /></div>
        <div class="row-2">
          <div class="field"><label>Plan</label><select class="select" name="planName">${planOptions}</select></div>
          <div class="field"><label>Batch</label><select class="select" name="slot">${slotOptions}</select></div>
        </div>
        <div class="row-2">
          <div class="field"><label>Join date</label><input class="input" name="startDate" type="date" value="${esc(toDateInputVal(m.startDate))}" /></div>
          <div class="field"><label>Expiry date</label><input class="input" name="expiryDate" type="date" value="${esc(toDateInputVal(m.expiryDate))}" /></div>
        </div>
        <div class="row-2">
          <div class="field"><label>Total fee (₹)</label><input class="input" name="totalFee" type="number" min="0" value="${Number(m.totalFee) || 0}" /></div>
          <div class="field"><label>Paid so far (₹)</label><input class="input" name="amountPaid" type="number" min="0" value="${Number(m.amountPaid) || 0}" /></div>
        </div>
        <div class="field"><label>Personal training?</label><select class="select" name="pt"><option value="0" ${!m.pt ? 'selected' : ''}>No</option><option value="1" ${m.pt ? 'selected' : ''}>Yes</option></select></div>
        <div class="btn-row mt-12">
          <button class="btn-secondary" style="flex:1" type="button" id="cancelEditMember">Cancel</button>
          <button class="btn-primary" style="flex:2" type="submit">Save changes</button>
        </div>
      </form>
    `);
    document.getElementById('cancelEditMember').onclick = () => openMemberDetail(m.id);
    document.getElementById('editMemberForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const name = String(fd.get('name') || '').trim();
      const phone = String(fd.get('phone') || '').trim();
      if (!name || !phone) return;
      const oldName = m.fullName;
      const total = Math.max(0, Number(fd.get('totalFee')) || 0);
      const paid = Math.min(total, Math.max(0, Number(fd.get('amountPaid')) || 0));
      m.fullName = name;
      m.phone = phone;
      m.planName = String(fd.get('planName') || m.planName);
      m.slot = String(fd.get('slot') || m.slot);
      m.startDate = parseDateInputVal(fd.get('startDate'), m.startDate);
      m.expiryDate = parseDateInputVal(fd.get('expiryDate'), m.expiryDate);
      m.totalFee = total;
      m.amountPaid = paid;
      m.pt = fd.get('pt') === '1';
      if (oldName !== name) {
        state.payments.forEach((p) => {
          if (p.memberId === m.id) p.memberName = name;
        });
      }
      saveState('edit_member');
      render();
      openMemberDetail(m.id);
      showToast(`${name} updated!`);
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

  function closeDrawer() {
    const sb = document.getElementById('sidebar');
    const bd = document.getElementById('drawerBackdrop');
    if (sb) sb.classList.remove('open');
    if (bd) bd.classList.add('hidden');
  }

  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll('.nav-item, .sb-item[data-tab]').forEach((n) => n.classList.toggle('active', n.getAttribute('data-tab') === tab));
    closeDrawer();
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

  document.querySelectorAll('.nav-item, .sb-item[data-tab]').forEach((n) => { n.onclick = () => switchTab(n.getAttribute('data-tab')); });
  const menuBtn = document.getElementById('menuToggleBtn');
  if (menuBtn) {
    menuBtn.onclick = () => {
      const sb = document.getElementById('sidebar');
      const bd = document.getElementById('drawerBackdrop');
      if (window.innerWidth >= 960) {
        if (sb) sb.classList.toggle('collapsed');
      } else {
        if (sb) sb.classList.toggle('open');
        if (bd) bd.classList.toggle('hidden', !sb?.classList.contains('open'));
      }
    };
  }
  const drawerBd = document.getElementById('drawerBackdrop');
  if (drawerBd) drawerBd.onclick = closeDrawer;
  const drawerClose = document.getElementById('drawerCloseBtn');
  if (drawerClose) drawerClose.onclick = closeDrawer;
  window.addEventListener('keydown', (e) => { if (e.key === 'Escape') { closeDrawer(); closeModal(); } });
  window.addEventListener('resize', () => { if (window.innerWidth >= 960) closeDrawer(); });
  const secBk = document.getElementById('secBackupBtn');
  if (secBk) secBk.onclick = () => { if (requireOwner('backups & rollback')) openBackupModal(); };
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
    navigator.serviceWorker.register('./sw.js', { updateViaCache: 'none' }).then((reg) => reg.update()).catch(() => {});
  }

  closeDrawer();
  applyTheme();
  // Instant skeleton frame before hydrating content (zero blank flash)
  document.getElementById('mainContent').innerHTML = P.skeletonCards(4);
  requestAnimationFrame(() => {
    render();
    if (hasOwnerPin()) showLockScreen();
  });
})();
