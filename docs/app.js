(() => {
  'use strict';

  const SORT_MODES = [
    { id: 'activity', label: 'Activity' },
    { id: 'ask_asc', label: 'Ask ↑' },
    { id: 'ask_desc', label: 'Ask ↓' },
    { id: 'bid_desc', label: 'Bid ↓' },
    { id: 'supply_desc', label: 'Supply' },
    { id: 'name_asc', label: 'A-Z' }
  ];

  // Exact CategoryDef.getSubCategories mapping
  const SUB_CATEGORIES = {
    ALL: ['All'],
    FAVORITES: ['All'],
    WEAPONS_ARMOR: ['All', 'Weapons', 'Ranged', 'Helmets', 'Chestplates', 'Leggings', 'Boots', 'Shields'],
    TOOLS: ['All', 'Pickaxes', 'Shovels', 'Hoes', 'Fishing', 'Utility'],
    MATERIALS: ['All', 'Metals', 'Wood', 'Stone', 'Drops', 'Farming'],
    CONSUMABLES: ['All', 'Food', 'Crops', 'Potions', 'Special'],
    BLOCKS: ['All', 'Wood', 'Bricks', 'Clay', 'Light', 'Decor'],
    SPECIAL: ['All', 'Relics', 'Netherite', 'Discs', 'Enchanted', 'Modded']
  };

  const INITIAL_ITEMS = [
    {
      id: 'minecraft:diamond',
      name: 'Diamond',
      category: 'MATERIALS',
      sub: 'Stone',
      sprite: 'assets/mc/diamond.png',
      glint: false,
      fav: true,
      vol24h: 142,
      min24h: 440,
      max24h: 560,
      lastPrice: 500,
      asks: [
        { price: 500, qty: 18, owner: 'GuildLiquidity' },
        { price: 540, qty: 32, owner: 'KaelenForge' }
      ],
      bids: [
        { price: 450, qty: 12, owner: 'Ironwarden' },
        { price: 410, qty: 24, owner: 'LyraTrades' }
      ]
    },
    {
      id: 'minecraft:netherite_scrap',
      name: 'Netherite Scrap',
      category: 'SPECIAL',
      sub: 'Netherite',
      sprite: 'assets/mc/netherite_scrap.png',
      glint: false,
      fav: true,
      vol24h: 19,
      min24h: 2850,
      max24h: 3500,
      lastPrice: 3200,
      asks: [
        { price: 3200, qty: 6, owner: 'Ashborne' },
        { price: 3450, qty: 10, owner: 'BastionSmith' }
      ],
      bids: [
        { price: 2850, qty: 4, owner: 'KaelenForge' }
      ]
    },
    {
      id: 'minecraft:diamond_sword',
      name: 'Diamond Sword',
      category: 'WEAPONS_ARMOR',
      sub: 'Weapons',
      sprite: 'assets/mc/diamond_sword.png',
      glint: true,
      fav: false,
      vol24h: 8,
      min24h: 1100,
      max24h: 1350,
      lastPrice: 1200,
      asks: [
        { price: 1250, qty: 3, owner: 'VanguardArmory' }
      ],
      bids: [
        { price: 1020, qty: 2, owner: 'RecruitHale' }
      ]
    },
    {
      id: 'minecraft:iron_pickaxe',
      name: 'Iron Pickaxe',
      category: 'TOOLS',
      sub: 'Pickaxes',
      sprite: 'assets/mc/iron_pickaxe.png',
      glint: false,
      fav: false,
      vol24h: 31,
      min24h: 140,
      max24h: 200,
      lastPrice: 180,
      asks: [
        { price: 180, qty: 14, owner: 'GuildLiquidity' }
      ],
      bids: [
        { price: 135, qty: 5, owner: 'DelverMilo' }
      ]
    },
    {
      id: 'minecraft:golden_carrot',
      name: 'Golden Carrot',
      category: 'CONSUMABLES',
      sub: 'Crops',
      sprite: 'assets/mc/golden_carrot.png',
      glint: false,
      fav: false,
      vol24h: 320,
      min24h: 55,
      max24h: 90,
      lastPrice: 75,
      asks: [
        { price: 75, qty: 64, owner: 'HearthCook' },
        { price: 85, qty: 128, owner: 'OrchardGuild' }
      ],
      bids: [
        { price: 60, qty: 48, owner: 'DelverMilo' }
      ]
    },
    {
      id: 'minecraft:iron_ingot',
      name: 'Iron Ingot',
      category: 'MATERIALS',
      sub: 'Metals',
      sprite: 'assets/mc/iron_ingot.png',
      glint: false,
      fav: false,
      vol24h: 580,
      min24h: 40,
      max24h: 55,
      lastPrice: 50,
      asks: [
        { price: 50, qty: 128, owner: 'GuildLiquidity' }
      ],
      bids: [
        { price: 40, qty: 96, owner: 'BastionSmith' }
      ]
    },
    {
      id: 'minecraft:oak_log',
      name: 'Oak Log',
      category: 'MATERIALS',
      sub: 'Wood',
      sprite: 'assets/mc/oak_log.png',
      glint: false,
      fav: false,
      vol24h: 912,
      min24h: 3,
      max24h: 6,
      lastPrice: 5,
      asks: [
        { price: 5, qty: 256, owner: 'GuildLiquidity' }
      ],
      bids: [
        { price: 4, qty: 128, owner: 'TimberCo' }
      ]
    },
    {
      id: 'minecraft:bricks',
      name: 'Bricks',
      category: 'BLOCKS',
      sub: 'Bricks',
      sprite: 'assets/mc/bricks.png',
      glint: false,
      fav: false,
      vol24h: 192,
      min24h: 12,
      max24h: 20,
      lastPrice: 16,
      asks: [
        { price: 16, qty: 128, owner: 'MasonKael' }
      ],
      bids: [
        { price: 12, qty: 64, owner: 'TownBuilder' }
      ]
    },
    {
      id: 'minecraft:ender_pearl',
      name: 'Ender Pearl',
      category: 'MATERIALS',
      sub: 'Drops',
      sprite: 'assets/mc/ender_pearl.png',
      glint: false,
      fav: false,
      vol24h: 48,
      min24h: 190,
      max24h: 260,
      lastPrice: 240,
      asks: [
        { price: 240, qty: 16, owner: 'VoidRunner' }
      ],
      bids: [
        { price: 195, qty: 16, owner: 'LyraTrades' }
      ]
    },
    {
      id: 'minecraft:shield',
      name: 'Shield',
      category: 'WEAPONS_ARMOR',
      sub: 'Shields',
      sprite: 'assets/mc/shield.png',
      glint: false,
      fav: false,
      vol24h: 11,
      min24h: 70,
      max24h: 95,
      lastPrice: 80,
      asks: [
        { price: 80, qty: 12, owner: 'GuildLiquidity' }
      ],
      bids: []
    }
  ];

  function createInitialState() {
    return {
      purseCopper: 15450,
      pocketEmeralds: 180,
      bagEmeralds: 45,
      licensed: true,
      tab: 'browse',
      category: 'ALL',
      subCategory: 'All',
      search: '',
      activeOnly: false,
      sortIdx: 0,
      ledgerSubtab: 'orders',
      hoveredBagSlot: null,
      activeHotbarSlot: 0,
      items: INITIAL_ITEMS.map((item) => ({
        ...item,
        asks: item.asks.map((a) => ({ ...a })),
        bids: item.bids.map((b) => ({ ...b }))
      })),
      bagSlots: (() => {
        const slots = Array.from({ length: 36 }, () => null);
        // Hotbar 0..8
        slots[0] = { id: 'minecraft:diamond', name: 'Diamond', sprite: 'assets/mc/diamond.png', qty: 8, kind: 'normal', glint: false };
        slots[1] = { id: 'minecraft:iron_ingot', name: 'Iron Ingot', sprite: 'assets/mc/iron_ingot.png', qty: 42, kind: 'normal', glint: false };
        slots[2] = { id: 'minecraft:golden_carrot', name: 'Golden Carrot', sprite: 'assets/mc/golden_carrot.png', qty: 24, kind: 'normal', glint: false };
        slots[3] = { id: 'minecraft:oak_log', name: 'Oak Log', sprite: 'assets/mc/oak_log.png', qty: 64, kind: 'normal', glint: false };
        slots[6] = { id: 'omni_marketplace:marketplace_transceiver', name: "Trader's Dispatch Book", sprite: 'assets/mc/enchanted_book.png', qty: 1, kind: 'special', glint: true };
        slots[7] = { id: 'minecraft:emerald', name: 'Emerald', sprite: 'assets/mc/emerald.png', qty: 45, kind: 'currency', glint: false };
        slots[8] = { id: 'omni_marketplace:merchants_license', name: 'Imperial Merchant License', sprite: 'assets/mc/paper.png', qty: 1, kind: 'soulbound', glint: true };
        // Main Bag 9..35
        slots[10] = { id: 'minecraft:diamond_sword', name: 'Diamond Sword', sprite: 'assets/mc/diamond_sword.png', qty: 1, kind: 'normal', glint: true };
        slots[12] = { id: 'minecraft:netherite_scrap', name: 'Netherite Scrap', sprite: 'assets/mc/netherite_scrap.png', qty: 3, kind: 'normal', glint: false };
        slots[15] = { id: 'minecraft:ender_pearl', name: 'Ender Pearl', sprite: 'assets/mc/ender_pearl.png', qty: 16, kind: 'normal', glint: false };
        slots[20] = { id: 'minecraft:bricks', name: 'Bricks', sprite: 'assets/mc/bricks.png', qty: 64, kind: 'normal', glint: false };
        slots[24] = { id: 'minecraft:iron_pickaxe', name: 'Iron Pickaxe', sprite: 'assets/mc/iron_pickaxe.png', qty: 1, kind: 'normal', glint: false };
        return slots;
      })(),
      myAsks: [
        { orderId: 101, itemId: 'minecraft:iron_ingot', name: 'Iron Ingot', sprite: 'assets/mc/iron_ingot.png', qty: 32, price: 55 }
      ],
      myBids: [
        { orderId: 201, itemId: 'minecraft:diamond', name: 'Diamond', sprite: 'assets/mc/diamond.png', qty: 4, price: 460 }
      ],
      vaultItems: [
        { id: 1, name: 'Golden Carrot', sprite: 'assets/mc/golden_carrot.png', qty: 16, source: 'Buy Order Filled' }
      ],
      vaultCoins: 810,
      tradeHistory: [
        { id: 1, item: 'Diamond', sprite: 'assets/mc/diamond.png', isBuy: true, qty: 2, price: 500, fee: 100, counterparty: 'GuildLiquidity' },
        { id: 2, item: 'Oak Log', sprite: 'assets/mc/oak_log.png', isBuy: false, qty: 64, price: 5, fee: 32, counterparty: 'TimberCo' }
      ],
      modal: {
        open: false,
        itemId: null,
        isBuy: true,
        qty: 1,
        unitPrice: 100
      }
    };
  }

  let state = createInitialState();
  let toastTimer = null;

  function spriteHtml(src, alt, sizeClass = 'mc-sprite-sm', glint = false) {
    const img = `<img class="mc-sprite ${sizeClass}" src="${src}" alt="${alt || ''}">`;
    return glint ? `<span class="mc-glint-wrap">${img}</span>` : img;
  }

  function formatCurrencyHtml(totalCopper) {
    const c = Math.max(0, Math.floor(totalCopper));
    if (c === 0) return '<span class="c-error">0c</span>';
    const gold = Math.floor(c / 10000);
    const rem = c % 10000;
    const silver = Math.floor(rem / 100);
    const copper = rem % 100;
    const parts = [];
    if (gold > 0) parts.push(`<span class="c-gold">${gold}g</span>`);
    if (silver > 0) parts.push(`<span class="c-silver">${silver}s</span>`);
    if (copper > 0) parts.push(`<span class="c-copper">${copper}c</span>`);
    return parts.join(' ');
  }

  function breakdownCopper(totalCopper) {
    const c = Math.max(0, Math.floor(totalCopper));
    return {
      gold: Math.floor(c / 10000),
      silver: Math.floor((c % 10000) / 100),
      copper: c % 100
    };
  }

  function calcListingFee(unitPrice, qty) {
    if (unitPrice <= 0 || qty <= 0) return 0;
    return Math.max(1, Math.floor((unitPrice * qty * 5) / 100));
  }

  function calcExchangeFee(unitPrice, qty) {
    if (unitPrice <= 0 || qty <= 0) return 0;
    return Math.floor((unitPrice * qty * 10) / 100);
  }

  function getLowestAsk(item) {
    if (!item.asks.length) return 0;
    return Math.min(...item.asks.map((a) => a.price));
  }

  function getHighestBid(item) {
    if (!item.bids.length) return 0;
    return Math.max(...item.bids.map((b) => b.price));
  }

  function getTotalSupply(item) {
    return item.asks.reduce((acc, a) => acc + a.qty, 0);
  }

  function getTotalDemand(item) {
    return item.bids.reduce((acc, b) => acc + b.qty, 0);
  }

  function getBagCountForItem(itemId) {
    return state.bagSlots.reduce((acc, s) => (s && s.id === itemId ? acc + s.qty : acc), 0);
  }

  function getSuggestedPrice(item) {
    const ask = getLowestAsk(item);
    const bid = getHighestBid(item);
    if (ask > 0 && bid > 0) return Math.round((ask + bid) / 2);
    return ask || bid || item.lastPrice || 100;
  }

  function syncEmeraldBagSlot() {
    let idx = state.bagSlots.findIndex((s) => s && s.id === 'minecraft:emerald');
    if (state.bagEmeralds > 0) {
      if (idx >= 0) {
        state.bagSlots[idx].qty = state.bagEmeralds;
      } else {
        const emptyIdx = state.bagSlots.findIndex((s) => !s);
        if (emptyIdx >= 0) {
          state.bagSlots[emptyIdx] = {
            id: 'minecraft:emerald',
            name: 'Emerald',
            sprite: 'assets/mc/emerald.png',
            qty: state.bagEmeralds,
            kind: 'currency',
            glint: false
          };
        }
      }
    } else if (idx >= 0) {
      state.bagSlots[idx] = null;
    }
  }

  function showToast(ok, msg) {
    const el = document.getElementById('sim-toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.toggle('is-error', !ok);
    el.hidden = false;
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      el.hidden = true;
    }, 3800);
  }

  function renderHeaderAndHud() {
    document.getElementById('sim-purse-display').innerHTML = formatCurrencyHtml(state.purseCopper);
    const vaultUnits = state.vaultItems.reduce((sum, v) => sum + v.qty, 0);
    document.getElementById('sim-vault-summary').innerHTML =
      `<span class="c-gold">${vaultUnits} goods</span> | ${formatCurrencyHtml(state.vaultCoins)}`;

    const claimBtn = document.getElementById('sim-claim-all-btn');
    claimBtn.disabled = vaultUnits === 0 && state.vaultCoins <= 0;

    // EmeraldPouchOverlay HUD
    const pocketEl = document.getElementById('sim-pocket-hud');
    const pouchEl = document.getElementById('sim-emerald-pouch');
    const dotEl = document.getElementById('sim-pouch-overflow');
    pocketEl.textContent = String(state.pocketEmeralds);
    pouchEl.style.color = state.pocketEmeralds >= 999 ? '#ff5555' : (state.pocketEmeralds >= 800 ? '#ffaa00' : '#55ff55');
    pouchEl.style.borderColor = state.pocketEmeralds >= 999 ? '#ff3333' : (state.pocketEmeralds >= 800 ? '#ffaa00' : 'var(--border-gold)');
    dotEl.hidden = state.bagEmeralds <= 0;

    // Bottom 9-slot Minecraft Hotbar
    const hotbarEl = document.getElementById('mc-bottom-hotbar');
    if (hotbarEl) {
      hotbarEl.innerHTML = state.bagSlots.slice(0, 9).map((slot, i) => {
        const activeCls = state.activeHotbarSlot === i ? 'is-active' : '';
        return `
          <div class="mc-hotbar-slot ${activeCls}" data-hotbar-idx="${i}" title="${slot ? `${slot.name} ×${slot.qty}` : 'Empty hotbar slot'}">
            ${slot ? `${spriteHtml(slot.sprite, slot.name, 'mc-sprite-md', slot.glint)}${slot.qty > 1 ? `<span class="inv-qty">${slot.qty}</span>` : ''}` : ''}
          </div>
        `;
      }).join('');
    }
  }

  function switchTab(tab) {
    state.tab = tab;
    state.modal.open = false;
    document.querySelectorAll('.sim-tab').forEach((btn) => {
      const active = btn.dataset.tab === tab;
      btn.classList.toggle('is-active', active);
      btn.setAttribute('aria-selected', String(active));
    });
    ['browse', 'sell', 'ledgers', 'exchange'].forEach((id) => {
      const panel = document.getElementById(`panel-${id}`);
      if (panel) panel.hidden = id !== tab;
    });
    renderAll();
  }

  function renderSubPills() {
    const container = document.getElementById('sim-subpills');
    if (!container) return;
    const subs = SUB_CATEGORIES[state.category] || ['All'];
    container.innerHTML = subs.map((sub) => `
      <button class="ctrl-pill ${state.subCategory === sub ? 'is-active' : ''}" type="button" data-subcat="${sub}">${sub}</button>
    `).join('');
  }

  function renderCatalog() {
    renderSubPills();
    const tbody = document.getElementById('sim-catalog-tbody');
    if (!tbody) return;

    const q = state.search.trim().toLowerCase();
    let list = state.items.filter((item) => {
      if (state.category === 'FAVORITES' && !item.fav) return false;
      if (state.category !== 'ALL' && state.category !== 'FAVORITES' && item.category !== state.category) return false;
      if (state.subCategory !== 'All' && item.sub !== state.subCategory) return false;
      if (state.activeOnly && getTotalSupply(item) === 0 && getTotalDemand(item) === 0) return false;
      if (q && !item.name.toLowerCase().includes(q) && !item.id.toLowerCase().includes(q)) return false;
      return true;
    });

    const sortId = SORT_MODES[state.sortIdx].id;
    list = [...list].sort((a, b) => {
      if (sortId === 'ask_asc') {
        return (getLowestAsk(a) || Number.MAX_SAFE_INTEGER) - (getLowestAsk(b) || Number.MAX_SAFE_INTEGER);
      }
      if (sortId === 'ask_desc') return getLowestAsk(b) - getLowestAsk(a);
      if (sortId === 'bid_desc') return getHighestBid(b) - getHighestBid(a);
      if (sortId === 'supply_desc') return getTotalSupply(b) - getTotalSupply(a);
      if (sortId === 'name_asc') return a.name.localeCompare(b.name);
      return (getTotalSupply(b) + getTotalDemand(b)) - (getTotalSupply(a) + getTotalDemand(a));
    });

    document.getElementById('sim-page-label').innerHTML =
      `<span class="c-gold">Page 1 / 1</span> <span style="color: var(--text-secondary);">(${list.length} items)</span>`;

    if (!list.length) {
      tbody.innerHTML = `<tr><td colspan="5" style="text-align:center; padding: 26px; color: var(--text-secondary);">No matching goods found. Try clearing filters or toggling 'All Goods'.</td></tr>`;
      return;
    }

    tbody.innerHTML = list.map((item) => {
      const ask = getLowestAsk(item);
      const bid = getHighestBid(item);
      const sup = getTotalSupply(item);
      const dem = getTotalDemand(item);
      return `
        <tr class="catalog-row" data-item-id="${item.id}">
          <td>
            <div class="item-cell">
              <span class="mc-item-slot">${spriteHtml(item.sprite, item.name, 'mc-sprite-sm', item.glint)}</span>
              <button class="fav-btn ${item.fav ? 'is-fav' : ''}" type="button" data-fav-id="${item.id}" aria-label="Toggle Watchlist ${item.name}">${item.fav ? '★' : '☆'}</button>
              <span class="item-name">${item.name}</span>
            </div>
          </td>
          <td>${ask > 0 ? formatCurrencyHtml(ask) : '<span style="color:var(--text-muted)">--</span>'}</td>
          <td>${bid > 0 ? formatCurrencyHtml(bid) : '<span style="color:var(--text-muted)">--</span>'}</td>
          <td><span class="${sup > 0 ? 'c-emerald' : 'c-error'}">${sup}</span><span style="color:var(--text-muted)">/</span><span class="c-gold">${dem}</span></td>
          <td style="text-align: right;">
            <button class="mc-bevel-btn is-emerald" type="button" data-open-trade="${item.id}" style="padding: 2px 10px;">Trade</button>
          </td>
        </tr>
      `;
    }).join('');
  }

  function renderBag() {
    const mainEl = document.getElementById('sim-bag-main');
    const hotbarEl = document.getElementById('sim-bag-hotbar');
    const inspectorEl = document.getElementById('sim-bag-inspector');
    if (!mainEl || !hotbarEl || !inspectorEl) return;

    const renderSlot = (slot, idx) => {
      const cls = ['inv-slot'];
      if (slot?.kind === 'soulbound') cls.push('is-soulbound');
      if (slot?.kind === 'currency') cls.push('is-currency');
      if (state.hoveredBagSlot === idx) cls.push('is-selected');
      return `
        <button class="${cls.join(' ')}" type="button" data-bag-idx="${idx}" title="${slot ? `${slot.name} ×${slot.qty}` : 'Empty slot'}">
          ${slot ? `${spriteHtml(slot.sprite, slot.name, 'mc-sprite-md', slot.glint)}${slot.qty > 1 ? `<span class="inv-qty">${slot.qty}</span>` : ''}` : ''}
        </button>
      `;
    };

    mainEl.innerHTML = state.bagSlots.slice(9, 36).map((slot, i) => renderSlot(slot, i + 9)).join('');
    hotbarEl.innerHTML = state.bagSlots.slice(0, 9).map((slot, i) => renderSlot(slot, i)).join('');

    const insp = state.hoveredBagSlot !== null ? state.bagSlots[state.hoveredBagSlot] : null;
    if (!insp) {
      inspectorEl.innerHTML = `
        <div style="font-weight:700; color:var(--text-gold); margin-bottom:8px;">BAG INSPECTOR</div>
        <p style="margin:0 0 6px; color:var(--text-secondary);">Click or hover any item in your bag to preview stack count.</p>
        <div class="c-emerald" style="margin: 12px 0 8px;">✔ Merchant License Active</div>
        <div style="color:var(--text-muted); font-size:0.78rem;">• Red frame: Soulbound</div>
        <div style="color:var(--text-muted); font-size:0.78rem;">• Green frame: Currency</div>
      `;
    } else {
      const matching = getBagCountForItem(insp.id);
      const canSell = insp.kind !== 'soulbound' && insp.kind !== 'currency';
      inspectorEl.innerHTML = `
        <div style="display:flex; align-items:center; gap:10px; margin-bottom:10px;">
          <span class="mc-item-slot" style="width:36px; height:36px;">${spriteHtml(insp.sprite, insp.name, 'mc-sprite-lg', insp.glint)}</span>
          <div>
            <div class="c-gold" style="font-weight:700;">${insp.name}</div>
            <div style="font-size:0.76rem; color:var(--text-muted);">${insp.id}</div>
          </div>
        </div>
        <div style="margin-bottom:10px;">Matching in bag: <strong class="c-gold">${matching}</strong></div>
        ${canSell
          ? `<button id="inspector-sell-btn" class="mc-bevel-btn is-emerald" type="button" style="width:100%;">List / Sell in Modal</button>`
          : `<div class="${insp.kind === 'soulbound' ? 'c-error' : 'c-emerald'}">${insp.kind === 'soulbound' ? '✖ Soulbound (Protected)' : '❇ Exchange Currency'}</div>`}
      `;
      const btn = document.getElementById('inspector-sell-btn');
      if (btn) {
        btn.addEventListener('click', () => openTradeModal(insp.id, false));
      }
    }
  }

  function renderLedgers() {
    const host = document.getElementById('sim-ledgers-content');
    if (!host) return;
    document.getElementById('ledger-sub-orders').textContent = `Active Orders (${state.myAsks.length + state.myBids.length})`;
    const vaultUnits = state.vaultItems.reduce((s, x) => s + x.qty, 0);
    document.getElementById('ledger-sub-vault').textContent = `Collection Vault (${vaultUnits})`;
    document.getElementById('ledger-sub-history').textContent = `Trade History (${state.tradeHistory.length})`;

    document.querySelectorAll('[data-subtab]').forEach((b) => {
      b.classList.toggle('is-active', b.dataset.subtab === state.ledgerSubtab);
    });

    if (state.ledgerSubtab === 'orders') {
      const asksHtml = state.myAsks.length
        ? state.myAsks.map((o) => `
          <div class="order-row">
            <div style="display:flex; align-items:center; gap:8px;">
              <span class="mc-item-slot">${spriteHtml(o.sprite, o.name, 'mc-sprite-sm')}</span>
              <div>
                <div><strong>${o.name}</strong> <span style="color:var(--text-muted);">×${o.qty}</span></div>
                <div style="font-size:0.78rem;">Ask: ${formatCurrencyHtml(o.price)}</div>
              </div>
            </div>
            <button class="mc-bevel-btn is-crimson" type="button" data-cancel-ask="${o.orderId}">Cancel</button>
          </div>`).join('')
        : '<div style="color:var(--text-muted); padding:16px 0; text-align:center;">No active sell listings.</div>';

      const totalEscrow = state.myBids.reduce((s, o) => s + o.price * o.qty, 0);
      const bidsHtml = state.myBids.length
        ? state.myBids.map((o) => `
          <div class="order-row">
            <div style="display:flex; align-items:center; gap:8px;">
              <span class="mc-item-slot">${spriteHtml(o.sprite, o.name, 'mc-sprite-sm')}</span>
              <div>
                <div><strong>${o.name}</strong> <span style="color:var(--text-muted);">×${o.qty}</span></div>
                <div style="font-size:0.78rem;">Bid: ${formatCurrencyHtml(o.price)}</div>
              </div>
            </div>
            <button class="mc-bevel-btn is-crimson" type="button" data-cancel-bid="${o.orderId}">Cancel</button>
          </div>`).join('')
        : '<div style="color:var(--text-muted); padding:16px 0; text-align:center;">No active buy orders.</div>';

      host.innerHTML = `
        <div class="ledger-grid">
          <div class="ledger-box"><h4>❖ SELL CONTRACTS (${state.myAsks.length})</h4>${asksHtml}</div>
          <div class="ledger-box"><h4>❖ BUY ORDERS (${state.myBids.length}) <span style="color:var(--text-secondary); font-weight:400;">Escrow:</span> ${formatCurrencyHtml(totalEscrow)}</h4>${bidsHtml}</div>
        </div>`;
    } else if (state.ledgerSubtab === 'vault') {
      const itemsHtml = state.vaultItems.length
        ? state.vaultItems.map((v) => `
          <div class="order-row">
            <div style="display:flex; align-items:center; gap:8px;">
              <span class="mc-item-slot">${spriteHtml(v.sprite, v.name, 'mc-sprite-sm')}</span>
              <div>
                <div><strong>${v.name}</strong> <span class="c-gold">×${v.qty}</span></div>
                <div style="font-size:0.76rem; color:var(--text-muted);">${v.source}</div>
              </div>
            </div>
          </div>`).join('')
        : '<div style="color:var(--text-muted); padding:18px 0; text-align:center;">No items waiting in Collection Vault.</div>';

      host.innerHTML = `
        <div class="ledger-box">
          <div style="display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:10px; margin-bottom:10px;">
            <div>Pending Coins: ${formatCurrencyHtml(state.vaultCoins)}</div>
            <button id="vault-take-all-btn" class="mc-bevel-btn is-emerald" type="button" ${vaultUnits === 0 && state.vaultCoins <= 0 ? 'disabled' : ''}>Take All</button>
          </div>
          ${itemsHtml}
        </div>`;
      const takeBtn = document.getElementById('vault-take-all-btn');
      if (takeBtn) {
        takeBtn.addEventListener('click', claimAllVault);
      }
    } else {
      const rows = state.tradeHistory.map((h) => `
        <div class="order-row">
          <div style="display:flex; align-items:center; gap:8px;">
            <span class="mc-item-slot">${spriteHtml(h.sprite, h.item, 'mc-sprite-sm')}</span>
            <div>
              <div><span class="${h.isBuy ? 'c-emerald' : 'c-gold'}" style="font-weight:700;">${h.isBuy ? 'BOUGHT' : 'SOLD'}</span> <strong>${h.item}</strong> ×${h.qty}</div>
              <div style="font-size:0.76rem; color:var(--text-muted);">Counterparty: ${h.counterparty} · Fee: ${formatCurrencyHtml(h.fee)}</div>
            </div>
          </div>
          <div>${formatCurrencyHtml(h.price)} / ea</div>
        </div>`).join('');
      host.innerHTML = `<div class="ledger-box"><h4>❖ TRADE HISTORY (${state.tradeHistory.length})</h4>${rows}</div>`;
    }
  }

  function renderExchange() {
    const strip = document.getElementById('sim-exchange-strip');
    if (!strip) return;
    strip.innerHTML = `
      <span>Purse: ${formatCurrencyHtml(state.purseCopper)}</span>
      <span>Pocket: <strong class="c-emerald">${state.pocketEmeralds}</strong>/999</span>
      <span>Bag: <strong style="color:#55ffff;">${state.bagEmeralds}</strong></span>
      <span style="color:var(--text-muted);">1 Emerald = 1s · 0% Fee</span>
    `;
    const totalEmeralds = state.pocketEmeralds + state.bagEmeralds;
    const space = 999 - state.pocketEmeralds;
    const affordable = Math.min(space, Math.floor(state.purseCopper / 100));

    document.getElementById('ex-dep-1').disabled = totalEmeralds < 1;
    document.getElementById('ex-dep-9').disabled = totalEmeralds < 9;
    document.getElementById('ex-dep-64').disabled = totalEmeralds < 64;
    const depAllBtn = document.getElementById('ex-dep-all');
    depAllBtn.disabled = totalEmeralds <= 0;
    depAllBtn.textContent = totalEmeralds > 0 ? `Deposit All ${totalEmeralds} (+${totalEmeralds}s)` : 'Deposit All (None)';

    document.getElementById('ex-wd-1').disabled = space < 1 || state.purseCopper < 100;
    document.getElementById('ex-wd-9').disabled = space < 9 || state.purseCopper < 900;
    document.getElementById('ex-wd-64').disabled = space < 64 || state.purseCopper < 6400;
    const fillBtn = document.getElementById('ex-wd-fill');
    fillBtn.disabled = affordable <= 0;
    fillBtn.textContent = space <= 0 ? 'Pocket Full (999/999)' : (affordable > 0 ? `Fill Pocket (+${affordable})` : 'Fill Pocket (Need 1s+)');
  }

  function claimAllVault() {
    const itemCount = state.vaultItems.reduce((s, x) => s + x.qty, 0);
    if (itemCount === 0 && state.vaultCoins <= 0) {
      showToast(false, 'Your Collection Vault is empty.');
      return;
    }
    state.purseCopper += state.vaultCoins;
    state.vaultCoins = 0;
    state.vaultItems = [];
    showToast(true, `Collection Vault claimed! ${itemCount} item(s) and coins deposited.`);
    renderAll();
  }

  function openTradeModal(itemId, isBuy) {
    let item = state.items.find((x) => x.id === itemId);
    if (!item) {
      showToast(false, 'This item is not tracked in the catalog preview.');
      return;
    }
    const ask = getLowestAsk(item);
    const bid = getHighestBid(item);
    state.modal.open = true;
    state.modal.itemId = itemId;
    state.modal.isBuy = isBuy;
    state.modal.qty = isBuy ? 1 : Math.max(1, getBagCountForItem(itemId) || 1);
    state.modal.unitPrice = isBuy ? (ask || bid || item.lastPrice || 100) : (bid || ask || item.lastPrice || 100);
    renderModal();
  }

  function renderModal() {
    const backdrop = document.getElementById('sim-modal-backdrop');
    if (!backdrop) return;
    if (!state.modal.open) {
      backdrop.hidden = true;
      return;
    }
    const item = state.items.find((x) => x.id === state.modal.itemId);
    if (!item) {
      backdrop.hidden = true;
      return;
    }
    backdrop.hidden = false;

    const heading = document.getElementById('modal-title-heading');
    heading.innerHTML = state.modal.isBuy
      ? '❖ <span class="c-gold">PLACE BUY ORDER / BUY</span>'
      : '❖ <span class="c-gold">CREATE SELL LISTING / SELL</span>';

    document.getElementById('modal-item-icon').innerHTML = spriteHtml(item.sprite, item.name, 'mc-sprite-md', item.glint);
    document.getElementById('modal-item-title').textContent = item.name;

    const ask = getLowestAsk(item);
    const bid = getHighestBid(item);
    const sugg = getSuggestedPrice(item);
    document.getElementById('modal-item-sub').innerHTML =
      `<span style="color:var(--text-secondary);">Ask:</span> ${ask ? formatCurrencyHtml(ask) : 'None'}  |  ` +
      `<span style="color:var(--text-secondary);">Bid:</span> ${bid ? formatCurrencyHtml(bid) : 'None'}  |  ` +
      `<span style="color:var(--text-secondary);">Sugg:</span> ${formatCurrencyHtml(sugg)}`;

    document.getElementById('modal-analytics-bar').innerHTML =
      `<span style="color:var(--text-secondary);">24h Vol:</span> <span class="c-gold">${item.vol24h}</span>  |  ` +
      `<span style="color:var(--text-secondary);">Range:</span> ${formatCurrencyHtml(item.min24h)}-${formatCurrencyHtml(item.max24h)}  |  ` +
      `<span style="color:var(--text-secondary);">Last:</span> ${formatCurrencyHtml(item.lastPrice)}`;

    const starBtn = document.getElementById('modal-star-btn');
    starBtn.textContent = item.fav ? '★' : '☆';
    starBtn.style.color = item.fav ? 'var(--text-gold)' : 'var(--text-secondary)';

    const asksSorted = [...item.asks].sort((a, b) => a.price - b.price).slice(0, 3);
    const bidsSorted = [...item.bids].sort((a, b) => b.price - a.price).slice(0, 3);
    document.getElementById('modal-asks-list').innerHTML = asksSorted.length
      ? asksSorted.map((a) => `<div class="depth-row" data-pick-price="${a.price}"><span>${formatCurrencyHtml(a.price)}</span><span>×${a.qty}</span></div>`).join('')
      : '<div style="color:var(--text-muted);">No active sellers</div>';
    document.getElementById('modal-bids-list').innerHTML = bidsSorted.length
      ? bidsSorted.map((b) => `<div class="depth-row" data-pick-price="${b.price}"><span>${formatCurrencyHtml(b.price)}</span><span>×${b.qty}</span></div>`).join('')
      : '<div style="color:var(--text-muted);">No active buyers</div>';

    const bagCount = getBagCountForItem(item.id);
    const buyModeBtn = document.getElementById('modal-mode-buy');
    const sellModeBtn = document.getElementById('modal-mode-sell');
    buyModeBtn.className = `mc-bevel-btn ${state.modal.isBuy ? 'is-emerald' : ''}`;
    sellModeBtn.className = `mc-bevel-btn ${!state.modal.isBuy ? 'is-amber' : ''}`;
    sellModeBtn.textContent = `Sell (Ask) • Bag: ${bagCount}`;

    document.getElementById('modal-preset-match').textContent = state.modal.isBuy ? 'Match Bid' : 'Match Ask';
    document.getElementById('modal-preset-beat').textContent = state.modal.isBuy ? '+1c Over' : '-1c Under';
    document.getElementById('modal-preset-match').disabled = state.modal.isBuy ? bid <= 0 : ask <= 0;
    document.getElementById('modal-preset-beat').disabled = state.modal.isBuy ? bid <= 0 : ask <= 1;

    // 3-box Gold / Silver / Copper inputs
    document.getElementById('modal-qty-input').value = String(state.modal.qty);
    const b = breakdownCopper(state.modal.unitPrice);
    document.getElementById('modal-gold-input').value = String(b.gold);
    document.getElementById('modal-silver-input').value = String(b.silver);
    document.getElementById('modal-copper-input').value = String(b.copper);

    const qty = Math.max(1, state.modal.qty);
    const unit = Math.max(1, state.modal.unitPrice);
    const gross = unit * qty;
    const feeBox = document.getElementById('modal-fee-box');
    const instantBtn = document.getElementById('modal-instant-btn');
    const submitBtn = document.getElementById('modal-submit-btn');

    if (state.modal.isBuy) {
      const bestAsk = asksSorted[0];
      const canInstant = Boolean(bestAsk) && state.purseCopper >= bestAsk.price * Math.min(qty, bestAsk.qty);
      instantBtn.disabled = !canInstant;
      instantBtn.innerHTML = bestAsk
        ? `⚡ Instant Buy ${Math.min(qty, bestAsk.qty)} for ${formatCurrencyHtml(bestAsk.price * Math.min(qty, bestAsk.qty))}`
        : 'Instant Buy Unavailable (No Sellers)';

      const valid = state.purseCopper >= gross;
      feeBox.innerHTML = `
        <div class="fee-line"><span>Total Escrow Cost:</span><span>${formatCurrencyHtml(gross)}</span></div>
        <div class="fee-line"><span>Status:</span><span class="${valid ? 'c-emerald' : 'c-error'}">${valid ? '✔ Ready to Escrow' : '✖ Insufficient Purse'}</span></div>
      `;
      submitBtn.textContent = 'Place Buy Order';
      submitBtn.className = 'mc-bevel-btn is-emerald';
      submitBtn.disabled = !valid;
    } else {
      const bestBid = bidsSorted[0];
      const canInstant = Boolean(bestBid) && bagCount >= 1;
      instantBtn.disabled = !canInstant;
      if (!bagCount) {
        instantBtn.textContent = 'Instant Sell Unavailable (None in Bag)';
      } else if (!bestBid) {
        instantBtn.textContent = 'Instant Sell Unavailable (No Buyers)';
      } else {
        const fill = Math.min(qty, bagCount, bestBid.qty);
        const netInst = (bestBid.price * fill) - calcExchangeFee(bestBid.price, fill);
        instantBtn.innerHTML = `⚡ Instant Sell ${fill} for Net ${formatCurrencyHtml(netInst)}`;
      }

      const listingFee = calcListingFee(unit, qty);
      const exchangeFee = calcExchangeFee(unit, qty);
      const net = Math.max(0, gross - listingFee - exchangeFee);
      const valid = bagCount >= qty && state.purseCopper >= listingFee;
      const errText = bagCount < qty ? `✖ Need ${qty} in Bag (Have ${bagCount})` : (state.purseCopper < listingFee ? '✖ Insufficient Purse for 5% Fee' : '✔ Ready to List');
      feeBox.innerHTML = `
        <div class="fee-line"><span>Listing Fee (5% non-refundable):</span><span class="c-error">-${formatCurrencyHtml(listingFee)}</span></div>
        <div class="fee-line"><span>Exchange Fee (10% on sale):</span><span class="c-error">-${formatCurrencyHtml(exchangeFee)}</span></div>
        <div class="fee-line"><span>Projected Net Profit:</span><span class="c-emerald">${formatCurrencyHtml(net)}</span></div>
        <div class="fee-line"><span>Validation:</span><span class="${valid ? 'c-emerald' : 'c-error'}">${errText}</span></div>
      `;
      submitBtn.textContent = 'List on Market';
      submitBtn.className = 'mc-bevel-btn is-amber';
      submitBtn.disabled = !valid;
    }
  }

  function updatePriceFromModalBoxes() {
    const g = Math.max(0, Number(document.getElementById('modal-gold-input').value) || 0);
    const s = Math.max(0, Number(document.getElementById('modal-silver-input').value) || 0);
    const c = Math.max(0, Number(document.getElementById('modal-copper-input').value) || 0);
    state.modal.unitPrice = Math.max(1, (g * 10000) + (s * 100) + c);
    renderModal();
  }

  function consumeFromBag(itemId, count) {
    let rem = count;
    for (let i = 0; i < state.bagSlots.length && rem > 0; i++) {
      const slot = state.bagSlots[i];
      if (slot && slot.id === itemId) {
        const take = Math.min(rem, slot.qty);
        slot.qty -= take;
        rem -= take;
        if (slot.qty <= 0) state.bagSlots[i] = null;
      }
    }
  }

  function renderAll() {
    syncEmeraldBagSlot();
    renderHeaderAndHud();
    renderCatalog();
    renderBag();
    renderLedgers();
    renderExchange();
    renderModal();
  }

  document.addEventListener('DOMContentLoaded', () => {
    // Mobile nav toggle
    const menuBtn = document.getElementById('mobile-menu-btn');
    const navLinks = document.getElementById('primary-nav');
    if (menuBtn && navLinks) {
      menuBtn.addEventListener('click', () => {
        const open = navLinks.classList.toggle('is-open');
        menuBtn.setAttribute('aria-expanded', String(open));
      });
      navLinks.querySelectorAll('a').forEach((link) => {
        link.addEventListener('click', () => {
          navLinks.classList.remove('is-open');
          menuBtn.setAttribute('aria-expanded', 'false');
        });
      });
    }

    // Command switcher
    const cmdPlayerBtn = document.getElementById('cmd-tab-player');
    const cmdAdminBtn = document.getElementById('cmd-tab-admin');
    const cmdPlayerTbl = document.getElementById('cmd-table-player');
    const cmdAdminTbl = document.getElementById('cmd-table-admin');
    if (cmdPlayerBtn && cmdAdminBtn && cmdPlayerTbl && cmdAdminTbl) {
      cmdPlayerBtn.addEventListener('click', () => {
        cmdPlayerBtn.classList.add('is-active');
        cmdAdminBtn.classList.remove('is-active');
        cmdPlayerTbl.hidden = false;
        cmdAdminTbl.hidden = true;
      });
      cmdAdminBtn.addEventListener('click', () => {
        cmdAdminBtn.classList.add('is-active');
        cmdPlayerBtn.classList.remove('is-active');
        cmdAdminTbl.hidden = false;
        cmdPlayerTbl.hidden = true;
      });
    }

    // SHA-256 copy
    const copyShaBtn = document.getElementById('copy-sha-btn');
    const shaVal = document.getElementById('sha256-value');
    if (copyShaBtn && shaVal) {
      copyShaBtn.addEventListener('click', async () => {
        try {
          await navigator.clipboard.writeText(shaVal.textContent.trim());
          copyShaBtn.textContent = 'Copied!';
          setTimeout(() => { copyShaBtn.textContent = 'Copy'; }, 1600);
        } catch {
          copyShaBtn.textContent = 'Select & Copy';
        }
      });
    }

    // Top bar Claim All
    document.getElementById('sim-claim-all-btn').addEventListener('click', claimAllVault);

    // Main Tabs
    document.querySelectorAll('.sim-tab').forEach((btn) => {
      btn.addEventListener('click', () => switchTab(btn.dataset.tab));
    });

    // CategoryRail click
    document.querySelectorAll('.cat-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.category = btn.dataset.cat;
        state.subCategory = 'All';
        document.querySelectorAll('.cat-btn').forEach((b) => b.classList.toggle('is-active', b === btn));
        renderCatalog();
      });
    });

    // SubCategory pill click
    document.getElementById('sim-subpills').addEventListener('click', (e) => {
      const btn = e.target.closest('[data-subcat]');
      if (!btn) return;
      state.subCategory = btn.dataset.subcat;
      renderCatalog();
    });

    // Search & Filters
    const searchInput = document.getElementById('sim-search-input');
    const clearBtn = document.getElementById('sim-search-clear');
    const activeToggle = document.getElementById('sim-active-toggle');
    const sortBtn = document.getElementById('sim-sort-btn');

    searchInput.addEventListener('input', (e) => {
      state.search = e.target.value;
      renderCatalog();
    });

    clearBtn.addEventListener('click', () => {
      state.search = '';
      searchInput.value = '';
      renderCatalog();
    });

    activeToggle.addEventListener('click', () => {
      state.activeOnly = !state.activeOnly;
      activeToggle.classList.toggle('is-active', state.activeOnly);
      activeToggle.textContent = state.activeOnly ? '● Active' : '○ All Goods';
      renderCatalog();
    });

    sortBtn.addEventListener('click', () => {
      state.sortIdx = (state.sortIdx + 1) % SORT_MODES.length;
      sortBtn.textContent = `⇅ ${SORT_MODES[state.sortIdx].label}`;
      renderCatalog();
    });

    // Catalog table clicks
    document.getElementById('sim-catalog-tbody').addEventListener('click', (e) => {
      const favBtn = e.target.closest('[data-fav-id]');
      if (favBtn) {
        const item = state.items.find((x) => x.id === favBtn.dataset.favId);
        if (item) {
          item.fav = !item.fav;
          renderCatalog();
          showToast(true, `${item.name} ${item.fav ? 'added to' : 'removed from'} Watchlist.`);
        }
        return;
      }
      const row = e.target.closest('[data-item-id]');
      if (row) {
        openTradeModal(row.dataset.itemId, true);
      }
    });

    // Bag clicks + hover preview
    const panelSell = document.getElementById('panel-sell');
    panelSell.addEventListener('mouseover', (e) => {
      const slotBtn = e.target.closest('[data-bag-idx]');
      if (!slotBtn) return;
      const idx = Number(slotBtn.dataset.bagIdx);
      if (state.hoveredBagSlot !== idx) {
        state.hoveredBagSlot = idx;
        renderBag();
      }
    });

    panelSell.addEventListener('click', (e) => {
      const slotBtn = e.target.closest('[data-bag-idx]');
      if (!slotBtn) return;
      const idx = Number(slotBtn.dataset.bagIdx);
      const slot = state.bagSlots[idx];
      if (!slot) {
        state.hoveredBagSlot = null;
        renderBag();
        return;
      }
      state.hoveredBagSlot = idx;
      if (slot.kind === 'soulbound') {
        showToast(false, 'The Imperial Merchant License is soulbound and cannot be sold!');
        renderBag();
        return;
      }
      if (slot.kind === 'currency') {
        showToast(false, 'Emeralds are currency! Use the Coin Exchange tab instead.');
        renderBag();
        return;
      }
      openTradeModal(slot.id, false);
    });

    // Ledgers subtabs & actions
    document.querySelectorAll('[data-subtab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.ledgerSubtab = btn.dataset.subtab;
        renderLedgers();
      });
    });

    document.getElementById('ledger-refresh-btn').addEventListener('click', () => {
      renderLedgers();
      showToast(true, 'Guild Ledgers synced.');
    });

    document.getElementById('sim-ledgers-content').addEventListener('click', (e) => {
      const askCancel = e.target.closest('[data-cancel-ask]');
      if (askCancel) {
        const oid = Number(askCancel.dataset.cancelAsk);
        const idx = state.myAsks.findIndex((o) => o.orderId === oid);
        if (idx >= 0) {
          const [removed] = state.myAsks.splice(idx, 1);
          state.vaultItems.unshift({ id: Date.now(), name: removed.name, sprite: removed.sprite, qty: removed.qty, source: 'Listing Cancelled' });
          showToast(true, `Cancelled ${removed.name} ×${removed.qty}. Returned to Collection Vault.`);
          renderAll();
        }
        return;
      }
      const bidCancel = e.target.closest('[data-cancel-bid]');
      if (bidCancel) {
        const oid = Number(bidCancel.dataset.cancelBid);
        const idx = state.myBids.findIndex((o) => o.orderId === oid);
        if (idx >= 0) {
          const [removed] = state.myBids.splice(idx, 1);
          state.vaultCoins += removed.price * removed.qty;
          showToast(true, `Cancelled bid on ${removed.name}. Escrow refunded to Collection Vault.`);
          renderAll();
        }
      }
    });

    // Coin Exchange buttons
    const depositEmeralds = (amount) => {
      const total = state.pocketEmeralds + state.bagEmeralds;
      const take = Math.min(amount, total);
      if (take <= 0) {
        showToast(false, 'No emeralds available in Pocket or Bag.');
        return;
      }
      const fromPocket = Math.min(take, state.pocketEmeralds);
      state.pocketEmeralds -= fromPocket;
      state.bagEmeralds -= (take - fromPocket);
      state.purseCopper += take * 100;
      showToast(true, `Deposited ${take} Emerald(s) for +${take}s into Purse!`);
      renderAll();
    };

    const withdrawEmeralds = (amount) => {
      const space = 999 - state.pocketEmeralds;
      const affordable = Math.floor(state.purseCopper / 100);
      const give = Math.min(amount, space, affordable);
      if (give <= 0) {
        showToast(false, space <= 0 ? 'Pocket Pouch is full (999/999)!' : 'Insufficient Purse silver.');
        return;
      }
      state.purseCopper -= give * 100;
      state.pocketEmeralds += give;
      showToast(true, `Withdrew ${give} Emerald(s) into Pocket Pouch!`);
      renderAll();
    };

    document.getElementById('ex-dep-1').addEventListener('click', () => depositEmeralds(1));
    document.getElementById('ex-dep-9').addEventListener('click', () => depositEmeralds(9));
    document.getElementById('ex-dep-64').addEventListener('click', () => depositEmeralds(64));
    document.getElementById('ex-dep-all').addEventListener('click', () => depositEmeralds(state.pocketEmeralds + state.bagEmeralds));
    document.getElementById('ex-wd-1').addEventListener('click', () => withdrawEmeralds(1));
    document.getElementById('ex-wd-9').addEventListener('click', () => withdrawEmeralds(9));
    document.getElementById('ex-wd-64').addEventListener('click', () => withdrawEmeralds(64));
    document.getElementById('ex-wd-fill').addEventListener('click', () => withdrawEmeralds(999 - state.pocketEmeralds));

    // Bottom Hotbar + EmeraldPouchOverlay HUD click
    document.getElementById('mc-bottom-hotbar').addEventListener('click', (e) => {
      const slotEl = e.target.closest('[data-hotbar-idx]');
      if (!slotEl) return;
      state.activeHotbarSlot = Number(slotEl.dataset.hotbarIdx);
      renderHeaderAndHud();
    });

    document.getElementById('sim-emerald-pouch').addEventListener('click', (e) => {
      const want = e.shiftKey ? 64 : 1;
      const drop = Math.min(want, state.pocketEmeralds);
      if (drop <= 0) {
        showToast(false, 'Pocket Pouch is empty.');
        return;
      }
      state.pocketEmeralds -= drop;
      state.bagEmeralds += drop;
      showToast(true, `Withdrew ${drop} physical Emerald(s) from Pocket Pouch into Bag!`);
      renderAll();
    });

    // Trade Modal controls
    const closeModal = () => {
      state.modal.open = false;
      renderModal();
    };
    document.getElementById('modal-close-btn').addEventListener('click', closeModal);
    document.getElementById('modal-back-btn').addEventListener('click', closeModal);

    document.getElementById('modal-star-btn').addEventListener('click', () => {
      const item = state.items.find((x) => x.id === state.modal.itemId);
      if (item) {
        item.fav = !item.fav;
        renderModal();
        renderCatalog();
      }
    });

    document.getElementById('modal-mode-buy').addEventListener('click', () => {
      state.modal.isBuy = true;
      renderModal();
    });
    document.getElementById('modal-mode-sell').addEventListener('click', () => {
      state.modal.isBuy = false;
      renderModal();
    });

    document.getElementById('sim-modal-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'sim-modal-backdrop') {
        closeModal();
        return;
      }
      const pick = e.target.closest('[data-pick-price]');
      if (pick) {
        state.modal.unitPrice = Number(pick.dataset.pickPrice);
        renderModal();
        return;
      }
      const qtyPreset = e.target.closest('[data-qty]');
      if (qtyPreset) {
        state.modal.qty = Number(qtyPreset.dataset.qty);
        renderModal();
      }
    });

    document.getElementById('modal-qty-minus').addEventListener('click', () => {
      state.modal.qty = Math.max(1, state.modal.qty - 1);
      renderModal();
    });
    document.getElementById('modal-qty-plus').addEventListener('click', () => {
      state.modal.qty = Math.min(9999, state.modal.qty + 1);
      renderModal();
    });
    document.getElementById('modal-qty-max').addEventListener('click', () => {
      const item = state.items.find((x) => x.id === state.modal.itemId);
      if (!item) return;
      if (state.modal.isBuy) {
        state.modal.qty = Math.max(1, Math.min(9999, Math.floor(state.purseCopper / Math.max(1, state.modal.unitPrice))));
      } else {
        state.modal.qty = Math.max(1, getBagCountForItem(item.id));
      }
      renderModal();
    });

    document.getElementById('modal-qty-input').addEventListener('input', (e) => {
      state.modal.qty = Math.max(1, Number(e.target.value) || 1);
      renderModal();
    });

    ['modal-gold-input', 'modal-silver-input', 'modal-copper-input'].forEach((id) => {
      document.getElementById(id).addEventListener('input', updatePriceFromModalBoxes);
    });

    document.getElementById('modal-preset-sugg').addEventListener('click', () => {
      const item = state.items.find((x) => x.id === state.modal.itemId);
      if (item) {
        state.modal.unitPrice = getSuggestedPrice(item);
        renderModal();
      }
    });
    document.getElementById('modal-preset-match').addEventListener('click', () => {
      const item = state.items.find((x) => x.id === state.modal.itemId);
      if (!item) return;
      const p = state.modal.isBuy ? getHighestBid(item) : getLowestAsk(item);
      if (p > 0) {
        state.modal.unitPrice = p;
        renderModal();
      }
    });
    document.getElementById('modal-preset-beat').addEventListener('click', () => {
      const item = state.items.find((x) => x.id === state.modal.itemId);
      if (!item) return;
      const p = state.modal.isBuy ? getHighestBid(item) + 1 : Math.max(1, getLowestAsk(item) - 1);
      if (p > 0) {
        state.modal.unitPrice = p;
        renderModal();
      }
    });

    document.getElementById('modal-minus-1s').addEventListener('click', () => {
      state.modal.unitPrice = Math.max(1, state.modal.unitPrice - 100);
      renderModal();
    });
    document.getElementById('modal-minus-5c').addEventListener('click', () => {
      state.modal.unitPrice = Math.max(1, state.modal.unitPrice - 5);
      renderModal();
    });
    document.getElementById('modal-plus-5c').addEventListener('click', () => {
      state.modal.unitPrice += 5;
      renderModal();
    });
    document.getElementById('modal-plus-1s').addEventListener('click', () => {
      state.modal.unitPrice += 100;
      renderModal();
    });

    document.getElementById('modal-instant-btn').addEventListener('click', () => {
      const item = state.items.find((x) => x.id === state.modal.itemId);
      if (!item) return;
      const qty = Math.max(1, state.modal.qty);

      if (state.modal.isBuy) {
        const asksSorted = [...item.asks].sort((a, b) => a.price - b.price);
        if (!asksSorted.length) return;
        const best = asksSorted[0];
        const fill = Math.min(qty, best.qty);
        const cost = best.price * fill;
        if (state.purseCopper < cost) {
          showToast(false, 'Insufficient copper in Purse for Instant Buy.');
          return;
        }
        state.purseCopper -= cost;
        best.qty -= fill;
        if (best.qty <= 0) item.asks = item.asks.filter((a) => a !== best);
        state.vaultItems.unshift({ id: Date.now(), name: item.name, sprite: item.sprite, qty: fill, source: 'Instant Buy' });
        state.tradeHistory.unshift({ id: Date.now(), item: item.name, sprite: item.sprite, isBuy: true, qty: fill, price: best.price, fee: calcExchangeFee(best.price, fill), counterparty: best.owner });
        state.modal.open = false;
        showToast(true, `Instant bought ${item.name} ×${fill}! Pick up in Collection Vault.`);
        renderAll();
      } else {
        const bidsSorted = [...item.bids].sort((a, b) => b.price - a.price);
        const bagQty = getBagCountForItem(item.id);
        if (!bidsSorted.length || bagQty < 1) return;
        const best = bidsSorted[0];
        const fill = Math.min(qty, bagQty, best.qty);
        const net = (best.price * fill) - calcExchangeFee(best.price, fill);
        consumeFromBag(item.id, fill);
        best.qty -= fill;
        if (best.qty <= 0) item.bids = item.bids.filter((b) => b !== best);
        state.vaultCoins += net;
        state.tradeHistory.unshift({ id: Date.now(), item: item.name, sprite: item.sprite, isBuy: false, qty: fill, price: best.price, fee: calcExchangeFee(best.price, fill), counterparty: best.owner });
        state.modal.open = false;
        showToast(true, `Instant sold ${item.name} ×${fill}! Net profit added to Collection Vault.`);
        renderAll();
      }
    });

    document.getElementById('modal-submit-btn').addEventListener('click', () => {
      const item = state.items.find((x) => x.id === state.modal.itemId);
      if (!item) return;
      const qty = Math.max(1, state.modal.qty);
      const unit = Math.max(1, state.modal.unitPrice);

      if (state.modal.isBuy) {
        const escrow = unit * qty;
        if (state.purseCopper < escrow) {
          showToast(false, 'Insufficient copper in Purse for Buy Order escrow.');
          return;
        }
        state.purseCopper -= escrow;
        state.myBids.unshift({ orderId: Date.now(), itemId: item.id, name: item.name, sprite: item.sprite, qty, price: unit });
        item.bids.push({ price: unit, qty, owner: 'You' });
        state.modal.open = false;
        showToast(true, `Placed Buy Order: ${item.name} ×${qty}. View in Guild Ledgers.`);
        renderAll();
      } else {
        const fee = calcListingFee(unit, qty);
        if (getBagCountForItem(item.id) < qty || state.purseCopper < fee) {
          showToast(false, 'Missing inventory items or copper for 5% Listing Fee.');
          return;
        }
        consumeFromBag(item.id, qty);
        state.purseCopper -= fee;
        state.myAsks.unshift({ orderId: Date.now(), itemId: item.id, name: item.name, sprite: item.sprite, qty, price: unit });
        item.asks.push({ price: unit, qty, owner: 'You' });
        state.modal.open = false;
        showToast(true, `Listing placed for ${item.name} ×${qty}!`);
        renderAll();
      }
    });

    // Reset Demo
    document.getElementById('sim-reset-btn').addEventListener('click', () => {
      state = createInitialState();
      searchInput.value = '';
      activeToggle.classList.remove('is-active');
      activeToggle.textContent = '○ All Goods';
      sortBtn.textContent = '⇅ Activity';
      document.querySelectorAll('.cat-btn').forEach((b) => b.classList.toggle('is-active', b.dataset.cat === 'ALL'));
      switchTab('browse');
      showToast(true, 'Simulator restored to default realm snapshot.');
    });

    // Gallery category filters & click-to-zoom Lightbox
    const filterBtns = document.querySelectorAll('[data-gallery-filter]');
    const shotCards = document.querySelectorAll('#showcase-grid [data-gallery-cat]');
    filterBtns.forEach((btn) => {
      btn.addEventListener('click', () => {
        const target = btn.dataset.galleryFilter;
        filterBtns.forEach((b) => {
          const active = b === btn;
          b.classList.toggle('is-active', active);
          b.setAttribute('aria-selected', String(active));
        });
        shotCards.forEach((card) => {
          card.hidden = target !== 'all' && card.dataset.galleryCat !== target;
        });
      });
    });

    const lightboxBackdrop = document.getElementById('lightbox-backdrop');
    const lightboxImg = document.getElementById('lightbox-img');
    const lightboxTitle = document.getElementById('lightbox-title');
    const lightboxDesc = document.getElementById('lightbox-desc');
    const lightboxPrev = document.getElementById('lightbox-prev');
    const lightboxNext = document.getElementById('lightbox-next');
    const lightboxClose = document.getElementById('lightbox-close');
    const zoomTriggers = Array.from(document.querySelectorAll('[data-shot-src]'));
    let activeShotIndex = 0;

    function visibleZoomTriggers() {
      return zoomTriggers.filter((el) => {
        const card = el.closest('[data-gallery-cat]');
        return !card || !card.hidden;
      });
    }

    function openLightboxAt(index) {
      const list = visibleZoomTriggers();
      if (!list.length || !lightboxBackdrop) return;
      activeShotIndex = (index + list.length) % list.length;
      const trigger = list[activeShotIndex];
      lightboxImg.src = trigger.dataset.shotSrc;
      lightboxImg.alt = trigger.querySelector('img')?.alt || trigger.dataset.shotTitle || '';
      lightboxTitle.textContent = trigger.dataset.shotTitle || '';
      lightboxDesc.textContent = trigger.dataset.shotDesc || '';
      lightboxBackdrop.hidden = false;
    }

    function closeLightbox() {
      if (lightboxBackdrop) lightboxBackdrop.hidden = true;
    }

    zoomTriggers.forEach((trigger) => {
      trigger.addEventListener('click', () => {
        const list = visibleZoomTriggers();
        const idx = Math.max(0, list.indexOf(trigger));
        openLightboxAt(idx);
      });
    });

    if (lightboxPrev && lightboxNext && lightboxClose && lightboxBackdrop) {
      lightboxPrev.addEventListener('click', () => openLightboxAt(activeShotIndex - 1));
      lightboxNext.addEventListener('click', () => openLightboxAt(activeShotIndex + 1));
      lightboxClose.addEventListener('click', closeLightbox);
      lightboxBackdrop.addEventListener('click', (e) => {
        if (e.target === lightboxBackdrop) closeLightbox();
      });
      document.addEventListener('keydown', (e) => {
        if (lightboxBackdrop.hidden) return;
        if (e.key === 'Escape') closeLightbox();
        else if (e.key === 'ArrowLeft') openLightboxAt(activeShotIndex - 1);
        else if (e.key === 'ArrowRight') openLightboxAt(activeShotIndex + 1);
      });
    }

    renderAll();
  });
})();
