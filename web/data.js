(function (global) {
  'use strict';

  const SUPPORT_PHONE_DISPLAY = '+91 63666 75503';
  const SUPPORT_WA = '916366675503';
  const SUPPORT_EMAIL = 'shivarajbiradar656@gmail.com';
  const DAY_MS = 24 * 60 * 60 * 1000;

  const ACCENTS = [
    { name: 'Neon Green', hex: '#8CFF1A', pressed: '#6ED40B' },
    { name: 'Orange', hex: '#E86F3A', pressed: '#D45C28' },
    { name: 'Mint', hex: '#42F5B3', pressed: '#2CD998' },
    { name: 'Sky', hex: '#5CC4FF', pressed: '#3CAEEB' },
    { name: 'Amber', hex: '#FFCA42', pressed: '#E8B229' }
  ];

  const FOOD_LIST = [
    { name: 'Boiled Eggs (2)', cat: 'Protein', cal: 155, protein: '13g' },
    { name: 'Paneer (100g)', cat: 'Protein', cal: 265, protein: '18g' },
    { name: 'Chicken Breast (100g)', cat: 'Protein', cal: 165, protein: '31g' },
    { name: 'Soya Chunks (50g dry)', cat: 'Protein', cal: 170, protein: '26g' },
    { name: 'Whey Protein (1 scoop)', cat: 'Protein', cal: 120, protein: '24g' },
    { name: 'Moong Dal Cooked (1 cup)', cat: 'Protein', cal: 210, protein: '14g' },
    { name: 'Roasted Chana (50g)', cat: 'Snack', cal: 185, protein: '10g' },
    { name: 'Oats (50g dry)', cat: 'Carbs', cal: 190, protein: '6g' },
    { name: 'Brown Rice Cooked (1 cup)', cat: 'Carbs', cal: 215, protein: '5g' },
    { name: 'Banana (1 medium)', cat: 'Carbs', cal: 105, protein: '1g' },
    { name: 'Almonds (10 pcs)', cat: 'Healthy Fat', cal: 70, protein: '2.5g' },
    { name: 'Curd / Dahi (1 bowl)', cat: 'Protein', cal: 98, protein: '6g' }
  ];

  const EXERCISE_LIBRARY = [
    { name: 'Barbell Bench Press', muscle: 'Chest', sets: '4 x 8-10' },
    { name: 'Incline Dumbbell Press', muscle: 'Chest', sets: '3 x 10-12' },
    { name: 'Push-Ups', muscle: 'Chest', sets: '3 x 15' },
    { name: 'Deadlift', muscle: 'Back', sets: '4 x 6' },
    { name: 'Lat Pulldown', muscle: 'Back', sets: '3 x 12' },
    { name: 'Seated Cable Row', muscle: 'Back', sets: '3 x 12' },
    { name: 'Barbell Squat', muscle: 'Legs', sets: '4 x 8' },
    { name: 'Romanian Deadlift', muscle: 'Legs', sets: '3 x 10' },
    { name: 'Leg Press', muscle: 'Legs', sets: '3 x 12' },
    { name: 'Overhead Press', muscle: 'Shoulders', sets: '4 x 8-10' },
    { name: 'Lateral Raises', muscle: 'Shoulders', sets: '3 x 15' },
    { name: 'Bicep Dumbbell Curl', muscle: 'Arms', sets: '3 x 12' },
    { name: 'Tricep Rope Pushdown', muscle: 'Arms', sets: '3 x 12' },
    { name: 'Plank', muscle: 'Core', sets: '3 x 45 sec' },
    { name: 'Hanging Leg Raises', muscle: 'Core', sets: '3 x 15' }
  ];

  const HELP_GUIDE_LANGS = {
    English: [
      ['Add Member', 'Tap "+ Add member", pick a plan & batch, enter fee paid. Member ID and expiry date are auto-created.'],
      ['Auto WhatsApp Reminders', 'Go to More -> Send reminders. Use the Queue to send pre-filled reminders one-by-one in 1 tap (free on iPhone & Android), or add your Meta WhatsApp Business Cloud API credentials for direct automatic sending.'],
      ['Install on iPhone', 'Open this website in Safari -> Share icon -> Add to Home Screen. It opens full-screen offline like an app.'],
      ['Backup & PIN Lock', 'Export JSON backup from More -> Backup & restore, and set a 4-digit Owner PIN to lock financials.']
    ],
    Hindi: [
      ['Member Add Karein', '"+ Add member" dabao, plan aur batch chuno, paid fee daalo. Member ID aur expiry date apne aap ban jayegi.'],
      ['Auto WhatsApp Reminders', 'More -> Send reminders kholo. Free Queue se 1-tap karke sabko message bhejo (iPhone + Android dono par chalta hai), ya apna Meta WhatsApp Business Cloud API token daal kar seedha auto send karo.'],
      ['iPhone Par Install', 'Safari mein link kholo -> Share button -> "Add to Home Screen" dabao. App jaisa full-screen chalega!'],
      ['Backup & PIN Lock', 'More -> Backup & restore se JSON file save rakho, aur 4-digit Owner PIN lock lagao.']
    ],
    Kannada: [
      ['Member Serisi', '"+ Add member" otti, plan mattu batch aayke maadi. Member ID mattu expiry date taane srushtiyaaguttade.'],
      ['WhatsApp Reminders', 'More -> Send reminders open maadi. 1-tap Queue inda ellarigu message kalisi athava Meta Cloud API token use maadi.'],
      ['iPhone Install', 'Safari nalli link open maadi -> Share -> Add to Home Screen otti.'],
      ['Backup & PIN', 'Backup & restore inda JSON file ulisi mattu 4-digit PIN lock set maadi.']
    ],
    Malayalam: [
      ['Member Cherkkaan', '"+ Add member" tap cheyyuka, plan & batch thiranjedukkuka. Expiry date auto aayi varum.'],
      ['WhatsApp Reminders', 'More -> Send reminders thurakkuka. 1-tap Queue vazhi message ayakkuka allenkil Meta Cloud API upayogikkuka.'],
      ['iPhone Install', 'Safari-yil link thurannu Share -> Add to Home Screen kodukkuka.'],
      ['Backup & PIN', 'JSON backup edukkukayum 4-digit PIN lock set cheyyukayum cheyyam.']
    ]
  };

  function defaultState() {
    return {
      profile: {
        gymName: 'Sindagi Gym',
        ownerName: 'Shivaraj Biradar',
        phone: '6366675503',
        upiId: '',
        qrDataUrl: '',
        monthlyGoal: 60000,
        receiptPrefix: 'GC',
        gstPercent: 0,
        signatureName: 'Shivaraj Biradar',
        theme: 'dark',
        accent: '#8CFF1A',
        hideAmounts: false,
        ownerPin: '',
        ownerPinSalt: '',
        ownerPinHash: '',
        staffPinSalt: '',
        staffPinHash: '',
        autoQueueDays: 7,
        waSentLog: {},
        waCloud: {
          enabled: false,
          serverProxyUrl: '',
          phoneNumberId: '',
          accessToken: '',
          templateName: ''
        }
      },
      plans: [
        { id: 'p1', name: 'Monthly', durationDays: 30, price: 1000 },
        { id: 'p2', name: 'Quarterly', durationDays: 90, price: 2700 },
        { id: 'p3', name: 'Half Yearly', durationDays: 180, price: 5000 },
        { id: 'p4', name: 'Yearly', durationDays: 365, price: 9000 }
      ],
      groups: [
        { id: 'g1', name: 'Morning Batch', desc: '5:30 AM - 9:30 AM' },
        { id: 'g2', name: 'Evening Batch', desc: '5:00 PM - 9:30 PM' }
      ],
      templates: [
        {
          id: 't1',
          title: 'Expiry reminder',
          body: 'Hi {name}, your {plan} membership at {gym} expires on {expiry}. Renew soon to continue your workouts without break!'
        },
        {
          id: 't2',
          title: 'Payment due reminder',
          body: 'Hi {name}, a balance of {due} is pending for your {gym} membership. Please pay at the desk or via UPI.'
        },
        {
          id: 't3',
          title: 'Welcome message',
          body: "Welcome to {gym}, {name}! Your {plan} plan is active till {expiry}. Let's achieve your fitness goals together!"
        },
        {
          id: 't4',
          title: "Today's workout",
          body: "Good morning from {gym}! Don't skip today's session. Warm up well, hydrate, and crush your workout!"
        }
      ],
      workouts: [
        {
          id: 'w1',
          name: 'Beginner Full Body',
          level: 'Beginner',
          details: 'Mon: Squats 3x12, Push-ups 3x10, Lat Pulldown 3x12, Plank 3x30s | Wed: Goblet Squat, DB Press, Seated Row | Fri: Lunges, Shoulder Press, Curls'
        },
        {
          id: 'w2',
          name: 'Push Pull Legs',
          level: 'Intermediate',
          details: 'Mon/Thu: Chest, Shoulders & Triceps | Tue/Fri: Back & Biceps | Wed/Sat: Legs & Core | Sun: Rest'
        }
      ],
      diets: [
        {
          id: 'd1',
          name: 'Fat Loss Veg',
          goal: 'Fat loss · 1750 kcal',
          details: 'Breakfast: Oats + chia + banana | Lunch: 2 rotis, dal, 100g paneer, salad | Snack: Roasted chana + green tea | Dinner: 2 moong dal chilla + veggies'
        },
        {
          id: 'd2',
          name: 'Lean Muscle High Protein',
          goal: 'Muscle gain · 2600 kcal',
          details: 'Breakfast: 4 eggs / paneer toast + shake | Lunch: Rice, chicken/soya, dal, curd | Snack: Whey + almonds | Dinner: 3 rotis, curry & veggies'
        }
      ],
      enquiries: [],
      products: [
        { id: 'pr1', name: 'Whey Protein (1kg)', price: 2200, stock: 8 },
        { id: 'pr2', name: 'Creatine Monohydrate', price: 799, stock: 12 },
        { id: 'pr3', name: 'Pre-Workout (30 serv)', price: 1199, stock: 6 }
      ],
      doorLogs: [],
      members: [],
      payments: [],
      expenses: []
    };
  }

  const waLimiter = global.GC_PERF ? new global.GC_PERF.RateLimiter(12, 60000) : null;
  const waBreaker = global.GC_PERF ? new global.GC_PERF.CircuitBreaker(3, 60000) : null;

  /**
   * Sends a real WhatsApp Business message via either:
   * 1. Your own backend server proxy (recommended — keeps API keys strictly on server!), OR
   * 2. Direct Meta WhatsApp Business Cloud API with rate limiter + circuit breaker.
   * Never simulates or fakes success.
   */
  async function sendViaWhatsAppCloudApi(waCloud, rawPhone, textBody) {
    if (waLimiter) {
      const rl = waLimiter.allow();
      if (!rl.ok) return { ok: false, error: `Rate limit active — wait ${rl.waitSec}s` };
    }
    if (waBreaker) {
      const cb = waBreaker.canRequest();
      if (!cb.ok) return { ok: false, error: `Circuit breaker OPEN — retry in ${cb.retrySec}s` };
    }

    const digits = String(rawPhone || '').replace(/\D/g, '');
    if (!digits) return { ok: false, error: 'Invalid phone number.' };
    const to = digits.length === 10 ? `91${digits}` : digits;

    // Preferred: server proxy URL (keeps Meta API token strictly on the server!)
    const proxyUrl = String(waCloud?.serverProxyUrl || '').trim();
    if (proxyUrl) {
      const ctrl = new AbortController();
      const timer = setTimeout(() => ctrl.abort(), 35000);
      try {
        const res = await fetch(`${proxyUrl.replace(/\/$/, '')}/api/whatsapp/send`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          signal: ctrl.signal,
          body: JSON.stringify({ to, message: textBody, templateName: waCloud?.templateName || '' })
        });
        clearTimeout(timer);
        const json = await res.json().catch(() => ({}));
        if (!res.ok) {
          if (waBreaker) waBreaker.recordFailure();
          return { ok: false, error: json?.error || `Server error (HTTP ${res.status})` };
        }
        if (waBreaker) waBreaker.recordSuccess();
        return { ok: true, id: json?.id || 'proxy' };
      } catch (_) {
        clearTimeout(timer);
        if (waBreaker) waBreaker.recordFailure();
        return { ok: false, error: 'Server reach nahi hua (sleep mein ya CORS issue). Pehle "Check Server" dabao ya 30 sec baad retry karo.' };
      }
    }

    const phoneId = String(waCloud?.phoneNumberId || '').trim();
    const token = String(waCloud?.accessToken || '').trim();
    if (!phoneId || !token) {
      return { ok: false, error: 'Server Link ya Meta Phone ID & Token daalo.' };
    }
    const tplName = String(waCloud?.templateName || '').trim();

    const payload = tplName
      ? {
          messaging_product: 'whatsapp',
          to,
          type: 'template',
          template: {
            name: tplName,
            language: { code: 'en' }
          }
        }
      : {
          messaging_product: 'whatsapp',
          to,
          type: 'text',
          text: { body: textBody }
        };

    try {
      const res = await fetch(`https://graph.facebook.com/v21.0/${encodeURIComponent(phoneId)}/messages`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(payload)
      });
      const json = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (waBreaker) waBreaker.recordFailure();
        return { ok: false, error: json?.error?.message || `HTTP ${res.status}` };
      }
      if (waBreaker) waBreaker.recordSuccess();
      return { ok: true, id: json?.messages?.[0]?.id || '' };
    } catch (err) {
      if (waBreaker) waBreaker.recordFailure();
      return { ok: false, error: err?.message || 'Network / CORS error reaching Meta API' };
    }
  }

  function getWaCircuitStatus() {
    return waBreaker ? waBreaker.status() : 'CLOSED';
  }

  global.GC_DATA = {
    SUPPORT_PHONE_DISPLAY,
    SUPPORT_WA,
    SUPPORT_EMAIL,
    DAY_MS,
    ACCENTS,
    FOOD_LIST,
    EXERCISE_LIBRARY,
    HELP_GUIDE_LANGS,
    defaultState,
    sendViaWhatsAppCloudApi,
    getWaCircuitStatus
  };
})(window);
