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

  const INITIAL_ITEMS = [
    {
      id: 'minecraft:diamond',
      name: 'Diamond',
      category: 'materials',
      icon: '💎',
      fav: true,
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
      category: 'materials',
      icon: '🜂',
      fav: true,
      asks: [
        { price: 3200, qty: 6, owner: 'Ashborne' },
        { price: 3450, qty: 10, owner: 'BastionSmith' }
      ],
      bids: [
        { price: 2850, qty: 4, owner: 'KaelenForge' }
      ]
    },
    {
      id: 'minecraft:iron_pickaxe',
      name: 'Iron Pickaxe',
      category: 'tools',
      icon: '⛏',
      fav: false,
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
      category: 'food',
      icon: '🥕',
      fav: false,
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
      category: 'materials',
      icon: '⛓',
      fav: false,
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
      category: 'blocks',
      icon: '🪵',
      fav: false,
      asks: [
        { price: 5, qty: 256, owner: 'GuildLiquidity' }
      ],
      bids: [
        { price: 4, qty: 128, owner: 'TimberCo' }
      ]
    },
    {
      id: 'minecraft:ender_pearl',
      name: 'Ender Pearl',
      category: 'materials',
      icon: '🟣',
      fav: false,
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
      category: 'tools',
      icon: '🛡',
      fav: false,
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
      category: 'all',
      search: '',
      activeOnly: false,
      sortIdx: 0,
      ledgerSubtab: 'orders',
      selectedBagSlot: null,
      items: INITIAL_ITEMS.map((item) => ({
        ...item,
        asks: item.asks.map((a) => ({ ...a })),
        bids: item.bids.map((b) => ({ ...b }))
      })),
      bagSlots: (() => {
        const slots = Array.from({ length: 36 }, () => null);
        slots[0] = { id: 'minecraft:diamond', name: 'Diamond', icon: '💎', qty: 8, kind: 'normal' };
        slots[1] = { id: 'minecraft:iron_ingot', name: 'Iron Ingot', icon: '⛓', qty: 42, kind: 'normal' };
        slots[2] = { id: 'minecraft:golden_carrot', name: 'Golden Carrot', icon: '🥕', qty: 24, kind: 'normal' };
        slots[3] = { id: 'minecraft:oak_log', name: 'Oak Log', icon: '🪵', qty: 64, kind: 'normal' };
        slots[7] = { id: 'minecraft:emerald', name: 'Emerald', icon: '❇', qty: 45, kind: 'currency' };
        slots[8] = { id: 'omni_marketplace:merchants_license', name: 'Imperial Merchant License', icon: '📜', qty: 1, kind: 'soulbound' };
        slots[12] = { id: 'minecraft:netherite_scrap', name: 'Netherite Scrap', icon: '🜂', qty: 3, kind: 'normal' };
        slots[15] = { id: 'minecraft:ender_pearl', name: 'Ender Pearl', icon: '🟣', qty: 16, kind: 'normal' };
        return slots;
      })(),
      myAsks: [
        { orderId: 101, itemId: 'minecraft:iron_ingot', name: 'Iron Ingot', qty: 32, price: 55 }
      ],
      myBids: [
        { orderId: 201, itemId: 'minecraft:diamond', name: 'Diamond', qty: 4, price: 460 }
      ],
      vaultItems: [
        { id: 1, name: 'Golden Carrot', qty: 16, source: 'Buy Order Filled' }
      ],
      vaultCoins: 810,
      tradeHistory: [
        { id: 1, item: 'Diamond', isBuy: true, qty: 2, price: 500, fee: 100, counterparty: 'GuildLiquidity' },
        { id: 2, item: 'Oak Log', isBuy: false, qty: 64, price: 5, fee: 32, counterparty: 'TimberCo' }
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

  // Currency formatting matching CurrencyUtils.java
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

  function showToast(ok, msg) {
    const el = document.getElementById('sim-toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.toggle('is-error', !ok);
    el.hidden = false;
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      el.hidden = true;
    }, 3600);
  }

  function renderHeader() {
    document.getElementById('sim-purse-display').innerHTML = formatCurrencyHtml(state.purseCopper);
    const vaultUnits = state.vaultItems.reduce((sum, v) => sum + v.qty, 0);
    document.getElementById('sim-vault-summary').innerHTML =
      `${vaultUnits} items · ${formatCurrencyHtml(state.vaultCoins)}`;
    document.getElementById('sim-pocket-hud').textContent = `${state.pocketEmeralds} / 999`;
    const bagHud = document.getElementById('sim-bag-hud');
    bagHud.textContent = state.bagEmeralds > 0 ? `+${state.bagEmeralds} in Bag` : '';
  }

  function switchTab(tab) {
    state.tab = tab;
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

  function renderCatalog() {
    const tbody = document.getElementById('sim-catalog-tbody');
    if (!tbody) return;

    const q = state.search.trim().toLowerCase();
    let list = state.items.filter((item) => {
      if (state.category === 'watchlist' && !item.fav) return false;
      if (state.category !== 'all' && state.category !== 'watchlist' && item.category !== state.category) return false;
      if (state.activeOnly && getTotalSupply(item) === 0 && item.bids.length === 0) return false;
      if (q && !item.name.toLowerCase().includes(q) && !item.id.toLowerCase().includes(q)) return false;
      return true;
    });

    const sortId = SORT_MODES[state.sortIdx].id;
    list = [...list].sort((a, b) => {
      if (sortId === 'ask_asc') {
        const pa = getLowestAsk(a) || Number.MAX_SAFE_INTEGER;
        const pb = getLowestAsk(b) || Number.MAX_SAFE_INTEGER;
        return pa - pb;
      }
      if (sortId === 'ask_desc') return getLowestAsk(b) - getLowestAsk(a);
      if (sortId === 'bid_desc') return getHighestBid(b) - getHighestBid(a);
      if (sortId === 'supply_desc') return getTotalSupply(b) - getTotalSupply(a);
      if (sortId === 'name_asc') return a.name.localeCompare(b.name);
      const actA = getTotalSupply(a) + a.bids.reduce((s, x) => s + x.qty, 0);
      const actB = getTotalSupply(b) + b.bids.reduce((s, x) => s + x.qty, 0);
      return actB - actA;
    });

    if (!list.length) {
      tbody.innerHTML = `<tr><td colspan="5" style="text-align:center; padding: 24px; color: var(--text-muted);">No matching catalog entries. Try clearing your filter.</td></tr>`;
      return;
    }

    tbody.innerHTML = list.map((item) => {
      const ask = getLowestAsk(item);
      const bid = getHighestBid(item);
      const supply = getTotalSupply(item);
      return `
        <tr class="catalog-row" data-item-id="${item.id}">
          <td>
            <div class="item-cell">
              <button class="fav-btn ${item.fav ? 'is-fav' : ''}" type="button" data-fav-id="${item.id}" aria-label="Toggle favorite ${item.name}">${item.fav ? '★' : '☆'}</button>
              <span class="item-icon" aria-hidden="true">${item.icon}</span>
              <div>
                <span class="item-name">${item.name}</span>
                <span class="item-mod">${item.id}</span>
              </div>
            </div>
          </td>
          <td class="mono">${ask > 0 ? formatCurrencyHtml(ask) : '<span style="color:var(--text-muted)">—</span>'}</td>
          <td class="mono">${bid > 0 ? formatCurrencyHtml(bid) : '<span style="color:var(--text-muted)">—</span>'}</td>
          <td class="mono">${supply}</td>
          <td style="text-align: right;">
            <button class="btn btn-amber btn-sm" type="button" data-open-trade="${item.id}">Trade</button>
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
      if (state.selectedBagSlot === idx) cls.push('is-selected');
      return `
        <button class="${cls.join(' ')}" type="button" data-bag-idx="${idx}" title="${slot ? `${slot.name} x${slot.qty}` : 'Empty slot'}">
          ${slot ? `<span>${slot.icon}</span><span class="inv-qty">${slot.qty > 1 ? slot.qty : ''}</span>` : ''}
        </button>
      `;
    };

    mainEl.innerHTML = state.bagSlots.slice(9, 36).map((slot, i) => renderSlot(slot, i + 9)).join('');
    hotbarEl.innerHTML = state.bagSlots.slice(0, 9).map((slot, i) => renderSlot(slot, i)).join('');

    const selected = state.selectedBagSlot !== null ? state.bagSlots[state.selectedBagSlot] : null;
    if (!selected) {
      inspectorEl.innerHTML = `
        <h4>BAG INSPECTOR</h4>
        <p style="font-size:0.84rem; color:var(--text-secondary); margin:0 0 12px;">
          Select any item in your inventory or hotbar to inspect matching component totals and open a sell order.
        </p>
        <div style="font-size:0.82rem; color:var(--text-success); margin-bottom:6px;">✔ Imperial Merchant License Active</div>
        <div style="font-size:0.78rem; color:var(--text-muted);">• Crimson Frame: Soulbound License</div>
        <div style="font-size:0.78rem; color:var(--text-muted);">• Emerald Frame: Exchange Currency</div>
      `;
    } else {
      const totalOwned = state.bagSlots
        .filter((s) => s && s.id === selected.id)
        .reduce((acc, s) => acc + s.qty, 0);
      inspectorEl.innerHTML = `
        <h4>${selected.icon} ${selected.name}</h4>
        <div style="font-size:0.8rem; color:var(--text-muted); margin-bottom:10px;" class="mono">${selected.id}</div>
        <div style="font-size:0.86rem; margin-bottom:12px;">Matching total in bag: <strong class="c-gold mono">${totalOwned}</strong></div>
        <button id="inspector-sell-btn" class="btn btn-emerald btn-sm" type="button">Open Sell Dialog</button>
      `;
      const btn = document.getElementById('inspector-sell-btn');
      if (btn) {
        btn.addEventListener('click', () => openTradeModal(selected.id, false));
      }
    }
  }

  function renderLedgers() {
    const host = document.getElementById('sim-ledgers-content');
    if (!host) return;
    document.querySelectorAll('[data-subtab]').forEach((b) => {
      b.classList.toggle('is-active', b.dataset.subtab === state.ledgerSubtab);
    });

    if (state.ledgerSubtab === 'orders') {
      const asksHtml = state.myAsks.length
        ? state.myAsks.map((o) => `
          <div class="order-row">
            <div>
              <strong>${o.name}</strong> <span class="mono" style="color:var(--text-muted);">×${o.qty}</span>
              <div class="mono" style="font-size:0.78rem;">Ask: ${formatCurrencyHtml(o.price)}</div>
            </div>
            <button class="btn btn-crimson btn-sm" type="button" data-cancel-ask="${o.orderId}">Cancel</button>
          </div>`).join('')
        : '<div style="color:var(--text-muted); font-size:0.84rem;">No active sell contracts.</div>';

      const bidsHtml = state.myBids.length
        ? state.myBids.map((o) => `
          <div class="order-row">
            <div>
              <strong>${o.name}</strong> <span class="mono" style="color:var(--text-muted);">×${o.qty}</span>
              <div class="mono" style="font-size:0.78rem;">Bid: ${formatCurrencyHtml(o.price)}</div>
            </div>
            <button class="btn btn-crimson btn-sm" type="button" data-cancel-bid="${o.orderId}">Cancel</button>
          </div>`).join('')
        : '<div style="color:var(--text-muted); font-size:0.84rem;">No active buy orders.</div>';

      host.innerHTML = `
        <div class="ledger-grid">
          <div class="ledger-box"><h4>❖ SELL CONTRACTS (${state.myAsks.length})</h4>${asksHtml}</div>
          <div class="ledger-box"><h4>❖ BUY ORDERS (${state.myBids.length})</h4>${bidsHtml}</div>
        </div>`;
    } else if (state.ledgerSubtab === 'vault') {
      const itemsHtml = state.vaultItems.length
        ? state.vaultItems.map((v) => `
          <div class="order-row">
            <div>
              <strong>${v.name}</strong> <span class="mono c-gold">×${v.qty}</span>
              <div style="font-size:0.76rem; color:var(--text-muted);">${v.source}</div>
            </div>
          </div>`).join('')
        : '<div style="color:var(--text-muted); font-size:0.84rem;">No items waiting in Collection Vault.</div>';

      host.innerHTML = `
        <div class="ledger-box">
          <div style="display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:10px; margin-bottom:12px;">
            <div class="mono">Pending Coins: ${formatCurrencyHtml(state.vaultCoins)}</div>
            <button id="vault-take-all-btn" class="btn btn-emerald btn-sm" type="button">Take All Vault Contents</button>
          </div>
          ${itemsHtml}
        </div>`;
      const takeBtn = document.getElementById('vault-take-all-btn');
      if (takeBtn) {
        takeBtn.addEventListener('click', () => {
          if (!state.vaultItems.length && state.vaultCoins <= 0) {
            showToast(false, 'Collection Vault is already empty.');
            return;
          }
          const gained = state.vaultCoins;
          const itemCount = state.vaultItems.reduce((s, x) => s + x.qty, 0);
          state.purseCopper += gained;
          state.vaultCoins = 0;
          state.vaultItems = [];
          showToast(true, `Claimed ${itemCount} item(s) and added coins to Purse!`);
          renderAll();
        });
      }
    } else {
      const rows = state.tradeHistory.map((h) => `
        <div class="order-row">
          <div>
            <span class="${h.isBuy ? 'c-emerald' : 'c-gold'} mono" style="font-weight:700;">${h.isBuy ? 'BOUGHT' : 'SOLD'}</span>
            <strong> ${h.item}</strong> <span class="mono">×${h.qty}</span>
            <div style="font-size:0.76rem; color:var(--text-muted);">Counterparty: ${h.counterparty} · Exchange Fee: ${formatCurrencyHtml(h.fee)}</div>
          </div>
          <div class="mono">${formatCurrencyHtml(h.price)} / ea</div>
        </div>`).join('');
      host.innerHTML = `<div class="ledger-box"><h4>❖ TRADE HISTORY (${state.tradeHistory.length})</h4>${rows}</div>`;
    }
  }

  function renderExchange() {
    const strip = document.getElementById('sim-exchange-strip');
    if (!strip) return;
    strip.innerHTML = `
      <span>Purse: ${formatCurrencyHtml(state.purseCopper)}</span>
      <span>Pocket: <strong class="c-emerald">${state.pocketEmeralds}/999</strong></span>
      <span>Bag: <strong style="color:#55ffff;">${state.bagEmeralds}</strong></span>
      <span style="color:var(--text-muted);">1 Emerald = 1s (100c) · 0% Fee</span>
    `;
  }

  function openTradeModal(itemId, isBuy) {
    const item = state.items.find((x) => x.id === itemId);
    if (!item) return;
    const ask = getLowestAsk(item);
    const bid = getHighestBid(item);
    state.modal.open = true;
    state.modal.itemId = itemId;
    state.modal.isBuy = isBuy;
    state.modal.qty = 1;
    state.modal.unitPrice = isBuy ? (ask || bid || 100) : (bid || ask || 100);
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

    document.getElementById('modal-item-title').textContent = `${item.icon} ${item.name}`;
    document.getElementById('modal-item-sub').textContent = item.id;
    const starBtn = document.getElementById('modal-star-btn');
    starBtn.textContent = item.fav ? '★' : '☆';
    starBtn.style.color = item.fav ? 'var(--text-gold)' : 'var(--text-muted)';

    document.getElementById('modal-mode-buy').classList.toggle('is-active', state.modal.isBuy);
    document.getElementById('modal-mode-sell').classList.toggle('is-active', !state.modal.isBuy);

    const asksSorted = [...item.asks].sort((a, b) => a.price - b.price).slice(0, 3);
    const bidsSorted = [...item.bids].sort((a, b) => b.price - a.price).slice(0, 3);

    document.getElementById('modal-asks-list').innerHTML = asksSorted.length
      ? asksSorted.map((a) => `<div class="depth-row" data-pick-price="${a.price}"><span>${formatCurrencyHtml(a.price)}</span><span>×${a.qty}</span></div>`).join('')
      : '<div style="color:var(--text-muted);">No asks available</div>';
    document.getElementById('modal-bids-list').innerHTML = bidsSorted.length
      ? bidsSorted.map((b) => `<div class="depth-row" data-pick-price="${b.price}"><span>${formatCurrencyHtml(b.price)}</span><span>×${b.qty}</span></div>`).join('')
      : '<div style="color:var(--text-muted);">No bids available</div>';

    document.getElementById('modal-qty-input').value = String(state.modal.qty);
    document.getElementById('modal-price-input').value = String(state.modal.unitPrice);

    const qty = Math.max(1, state.modal.qty);
    const unit = Math.max(1, state.modal.unitPrice);
    const gross = unit * qty;
    const feeBox = document.getElementById('modal-fee-box');
    const instantBtn = document.getElementById('modal-instant-btn');
    const submitBtn = document.getElementById('modal-submit-btn');

    if (state.modal.isBuy) {
      const lowest = getLowestAsk(item);
      feeBox.innerHTML = `
        <div class="fee-line"><span>Order Type:</span><span>Buy Order Escrow (0% buyer fee)</span></div>
        <div class="fee-line"><span>Unit Price × Quantity:</span><span class="mono">${formatCurrencyHtml(unit)} × ${qty}</span></div>
        <div class="fee-line"><span>Total Escrow Cost:</span><span class="mono">${formatCurrencyHtml(gross)}</span></div>
      `;
      instantBtn.textContent = lowest > 0 ? `Instant Buy @ ${Math.min(qty, asksSorted[0].qty)}×` : 'No Asks for Instant Buy';
      instantBtn.disabled = lowest <= 0;
      submitBtn.textContent = 'Place Buy Order';
    } else {
      const listingFee = calcListingFee(unit, qty);
      const exchangeFee = calcExchangeFee(unit, qty);
      const net = Math.max(0, gross - listingFee - exchangeFee);
      feeBox.innerHTML = `
        <div class="fee-line"><span>Listing Fee (5% non-refundable, min 1c):</span><span class="mono c-error">-${formatCurrencyHtml(listingFee)}</span></div>
        <div class="fee-line"><span>Exchange Fee (10% on sale):</span><span class="mono c-error">-${formatCurrencyHtml(exchangeFee)}</span></div>
        <div class="fee-line"><span>Projected Net Profit:</span><span class="mono c-emerald">${formatCurrencyHtml(net)}</span></div>
      `;
      const highest = getHighestBid(item);
      instantBtn.textContent = highest > 0 ? `Instant Sell to Top Bid` : 'No Bids for Instant Sell';
      instantBtn.disabled = highest <= 0;
      submitBtn.textContent = 'List on Market';
    }
  }

  function renderAll() {
    renderHeader();
    renderCatalog();
    renderBag();
    renderLedgers();
    renderExchange();
    renderModal();
  }

  // Event Wiring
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

    // Simulator main tabs
    document.querySelectorAll('.sim-tab').forEach((btn) => {
      btn.addEventListener('click', () => switchTab(btn.dataset.tab));
    });

    // Category rail
    document.querySelectorAll('.cat-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.category = btn.dataset.cat;
        document.querySelectorAll('.cat-btn').forEach((b) => b.classList.toggle('is-active', b === btn));
        renderCatalog();
      });
    });

    // Catalog search & toggles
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
      activeToggle.textContent = `Active Only: ${state.activeOnly ? 'ON' : 'OFF'}`;
      renderCatalog();
    });

    sortBtn.addEventListener('click', () => {
      state.sortIdx = (state.sortIdx + 1) % SORT_MODES.length;
      sortBtn.textContent = `Sort: ${SORT_MODES[state.sortIdx].label}`;
      renderCatalog();
    });

    // Catalog row & fav click delegation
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

    // Bag click delegation
    const bagContainer = document.getElementById('panel-sell');
    bagContainer.addEventListener('click', (e) => {
      const slotBtn = e.target.closest('[data-bag-idx]');
      if (!slotBtn) return;
      const idx = Number(slotBtn.dataset.bagIdx);
      const slot = state.bagSlots[idx];
      if (!slot) {
        state.selectedBagSlot = null;
        renderBag();
        return;
      }
      if (slot.kind === 'soulbound') {
        showToast(false, 'The Imperial Merchant License is soulbound and cannot be sold!');
        return;
      }
      if (slot.kind === 'currency') {
        showToast(false, 'Emeralds are currency! Use the Coin Exchange tab instead.');
        return;
      }
      state.selectedBagSlot = idx;
      renderBag();
    });

    // Ledger subtabs & cancel orders
    document.querySelectorAll('[data-subtab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.ledgerSubtab = btn.dataset.subtab;
        renderLedgers();
      });
    });

    document.getElementById('sim-ledgers-content').addEventListener('click', (e) => {
      const askCancel = e.target.closest('[data-cancel-ask]');
      if (askCancel) {
        const oid = Number(askCancel.dataset.cancelAsk);
        const idx = state.myAsks.findIndex((o) => o.orderId === oid);
        if (idx >= 0) {
          const [removed] = state.myAsks.splice(idx, 1);
          state.vaultItems.unshift({ id: Date.now(), name: removed.name, qty: removed.qty, source: 'Listing Cancelled' });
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
          const refund = removed.price * removed.qty;
          state.vaultCoins += refund;
          showToast(true, `Cancelled bid on ${removed.name}. Refunded escrow to Collection Vault!`);
          renderAll();
        }
      }
    });

    // Coin Exchange handlers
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

    // Trade Modal interactions
    document.getElementById('modal-close-btn').addEventListener('click', () => {
      state.modal.open = false;
      renderModal();
    });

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
        state.modal.open = false;
        renderModal();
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

    document.getElementById('modal-qty-input').addEventListener('input', (e) => {
      state.modal.qty = Math.max(1, Number(e.target.value) || 1);
      renderModal();
    });

    document.getElementById('modal-price-input').addEventListener('input', (e) => {
      state.modal.unitPrice = Math.max(1, Number(e.target.value) || 1);
      renderModal();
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
        if (best.qty <= 0) {
          item.asks = item.asks.filter((a) => a !== best);
        }
        state.vaultItems.unshift({ id: Date.now(), name: item.name, qty: fill, source: 'Instant Buy' });
        state.tradeHistory.unshift({ id: Date.now(), item: item.name, isBuy: true, qty: fill, price: best.price, fee: calcExchangeFee(best.price, fill), counterparty: best.owner });
        state.modal.open = false;
        showToast(true, `Instant bought ${item.name} ×${fill}! Pick up in Collection Vault.`);
        renderAll();
      } else {
        const bidsSorted = [...item.bids].sort((a, b) => b.price - a.price);
        if (!bidsSorted.length) return;
        const best = bidsSorted[0];
        const fill = Math.min(qty, best.qty);
        const net = (best.price * fill) - calcExchangeFee(best.price, fill);
        best.qty -= fill;
        if (best.qty <= 0) {
          item.bids = item.bids.filter((b) => b !== best);
        }
        state.vaultCoins += net;
        state.tradeHistory.unshift({ id: Date.now(), item: item.name, isBuy: false, qty: fill, price: best.price, fee: calcExchangeFee(best.price, fill), counterparty: best.owner });
        state.modal.open = false;
        showToast(true, `Instant sold ${item.name} ×${fill}! Net payout added to Collection Vault.`);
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
        state.myBids.unshift({ orderId: Date.now(), itemId: item.id, name: item.name, qty, price: unit });
        item.bids.push({ price: unit, qty, owner: 'You' });
        state.modal.open = false;
        showToast(true, `Placed Buy Order: ${item.name} ×${qty}. View in Guild Ledgers.`);
        renderAll();
      } else {
        const fee = calcListingFee(unit, qty);
        if (state.purseCopper < fee) {
          showToast(false, 'Insufficient copper for 5% non-refundable Listing Fee.');
          return;
        }
        state.purseCopper -= fee;
        state.myAsks.unshift({ orderId: Date.now(), itemId: item.id, name: item.name, qty, price: unit });
        item.asks.push({ price: unit, qty, owner: 'You' });
        state.modal.open = false;
        showToast(true, `Listed ${item.name} ×${qty} on the market (5% Listing Fee paid).`);
        renderAll();
      }
    });

    // Reset Demo
    document.getElementById('sim-reset-btn').addEventListener('click', () => {
      state = createInitialState();
      searchInput.value = '';
      activeToggle.classList.remove('is-active');
      activeToggle.textContent = 'Active Only: OFF';
      sortBtn.textContent = 'Sort: Activity';
      document.querySelectorAll('.cat-btn').forEach((b) => b.classList.toggle('is-active', b.dataset.cat === 'all'));
      switchTab('browse');
      showToast(true, 'Simulator restored to default realm snapshot.');
    });

    renderAll();
  });
})();
