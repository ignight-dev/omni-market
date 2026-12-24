# ❖ Omni Marketplace (Trading Post)

[![Minecraft NeoForge](https://img.shields.io/badge/Minecraft-NeoForge%201.21.1-orange.svg)](https://neoforged.net/)
[![Java](https://img.shields.io/badge/Java-21-blue.svg)](https://www.oracle.com/java/)
[![Engine](https://img.shields.io/badge/Database-SQLite%20WAL-success.svg)](https://www.sqlite.org/)
[![Tests](https://img.shields.io/badge/Tests-32%20Passing-brightgreen.svg)]()
[![License](https://img.shields.io/badge/License-MIT-lightgrey.svg)]()

> A **Guild Wars 2 inspired MMO Trading Post** built for **Minecraft NeoForge 1.21.1**. Features an asynchronous order-book matching engine, modular in-game Trading Post GUI with live depth and analytics, persistent offline Collection Vaults, consumable Imperial Merchant Licenses, expandable Personal Banker Vaults, a virtual Emerald Pouch HUD, and an atomic SQLite WAL backend.

---

## ✦ Table of Contents

- [Overview](#-overview)
- [Key Features](#-key-features)
  - [1. Order-Book Market Economy](#1-order-book-market-economy)
  - [2. Modular Trading Post Interface](#2-modular-trading-post-interface)
  - [3. Physical Merchant System & Proximity Security](#3-physical-merchant-system--proximity-security)
  - [4. Consumable Imperial Merchant License](#4-consumable-imperial-merchant-license)
  - [5. Imperial Banker & Personal Vault](#5-imperial-banker--personal-vault)
  - [6. Virtual Emerald Counter & HUD](#6-virtual-emerald-counter--hud)
  - [7. High-Performance SQLite Backend](#7-high-performance-sqlite-backend)
- [Commands Guide](#-commands-guide)
  - [Player Commands](#player-commands)
  - [Administrator Commands](#administrator-commands)
- [Configuration](#-configuration)
- [Architecture](#-architecture)
- [Roadmap](#-roadmap)
- [Installation & Building](#-installation--building)
- [License & Credits](#-license--credits)

---

## ❖ Overview

Standard Minecraft chest shops and auction houses suffer from chunk-loading limits, online-only trades, and cluttered menus. **Omni Marketplace** replaces them with an asynchronous **MMO-grade Order Book**:

- **Buyers** post Buy Orders (Bids) specifying the unit price they are willing to pay, or **Instant Buy** directly from the lowest existing Ask listings.
- **Sellers** post Sell Listings (Asks) or **Instant Sell** directly into the highest matching Buy Orders.
- **Price-Time Priority Matching**: When bids and asks cross, orders match automatically—even if traders are across dimensions or offline—and automatically refund buyer price improvements.
- **Currency & Fees**:
  - `100 Copper (c)` = `1 Silver (s)` | `100 Silver (s)` = `1 Gold (g)` (`10,000c`)
  - **5% Listing Fee** (non-refundable, minimum `1c`) when placing a sell listing
  - **10% Exchange Fee** deducted on completed sales
  - **0% Coin Exchange Fee** when minting or withdrawing Emeralds (`1 Emerald = 1s / 100c`, `1 Emerald Block = 9s / 900c`)

---

## ✦ Key Features

### 1. Order-Book Market Economy
- **Multi-Tier Instant Buy & Sell**: Fills across multiple price levels in the order book with exact live cost/net-payout previews before execution.
- **Full NBT & Component Preservation**: Enchantments, custom names, potion data, trims, and component metadata are serialized and preserved from listing to vault pickup.
- **Special & Restricted Item Rules**: Emeralds cannot be listed on the open market (handled by Coin Exchange); configured endgame/special items require player discovery before buy orders can be placed; damaged gear cannot be instant-sold into unverified buy orders.
- **Anti-Wash-Trade & Escrow Safety**: Self-matching is blocked, buy-order escrow is held securely until filled or cancelled (`100%` refund on cancel), and item IDs are validated server-side against target buy orders.

### 2. Modular Trading Post Interface
The Trading Post UI (`MarketplaceScreen`) features a framed medieval aesthetic across four dedicated tabs and an interactive Trade Modal:

- **⚔ Market Catalog (`BrowseTabView`)**:
  - Category & sub-category rail with persistent per-player **Watchlist (`★`)** filtering.
  - Debounced search bar with quick clear (`✕`) and keyboard `Enter` refresh.
  - **6 Sort Modes** (`Activity`, `Ask ↑`, `Ask ↓`, `Bid ↓`, `Supply`, `A–Z`), **Active Only** toggle, and server-accurate page counts.
- **✦ Merchant's Bag (`SellTabView`)**:
  - Interactive 36-slot inventory + hotbar view with a live **Bag Inspector** showing total matching component counts across stacks.
  - Visual frames and toast feedback for currency items and soulbound licenses.
- **❖ Guild Ledgers (`LedgersTabView`)**:
  - **Active Orders**: Track and cancel your open Sell Contracts and Buy Orders (with live escrow summary).
  - **Collection Vault**: View waiting delivered items (newest first) and pending coins with one-click **Take All** or single claim.
  - **Trade History**: Chronological execution log showing buys/sells, counterparty names, unit prices, quantities, and exchange fees.
- **⚖ Coin Exchange (`ExchangeTabView`)**:
  - Live strip displaying Purse coins, Pocket Emeralds (`0–999`), and Inventory Bag emeralds.
  - One-click **Deposit** (`1`, `1 Block`, `64`, `Deposit All Pocket + Bag`) and **Withdraw** (`1`, `1 Block`, `64`, `Fill Pocket to 999`).
- **Interactive Trade Modal (`TradeModal`)**:
  - Live **Order Book Depth** (top Asks & Bids with NBT hover tooltips) and **24h Market Analytics**.
  - Quick quantity presets (`1`, `16`, `64`, `Max`), suggested price presets, `-1s` / `-5c` / `+5c` / `+1s` controls with hold-to-repeat (`+50c/s` after 3s), `Tab` field navigation, `Up`/`Down` micro-adjustments, inline balance/inventory validation, and in-GUI toast notifications (`MarketFeedbackS2C`).

### 3. Physical Merchant System & Proximity Security
To preserve multiplayer immersion and prevent remote exploits, marketplace GUIs and commands require nearby NPC access (within `6.0`–`8.0` blocks) or Operator permissions (Level 2+):

- **Trading Post Merchant**: Opens the full Trading Post catalog, bag selling, ledgers, and coin exchange.
- **Grand Merchant Master** (`MerchantMasterScreen`):
  - Shows live spendable emeralds (Pocket + Bag) with a hover wealth breakdown (including Bank Vault Reserve).
  - **Imperial Merchant License** (`576 Emeralds` / 64 Blocks) — or **✦ Activate Deed** directly when holding an unconsumed deed.
  - **Trader's Dispatch Book** (`200 Emeralds` / 22 Blocks + 2) — summons a temporary Trading Post Merchant in the wild for 10 minutes.
  - **Imperial Vault Expansion** — expands Personal Bank Vault capacity up to 6 rows (`54` slots).
- **Imperial Banker**: Opens your expanded Personal Bank Vault alongside the Vault Services sidebar.

### 4. Consumable Imperial Merchant License
- **Deed Activation**: Purchased as a soulbound deed from the Grand Merchant Master (or granted by an admin) and consumed via right-click or the Master screen's **✦ Activate Deed** button (`is_licensed = 1`).
- **Zero Permanent Slot Cost**: Consuming the deed permanently unlocks selling privileges on your account without occupying inventory space.
- **Soulbound Protection**: Unconsumed deeds cannot be dropped, placed into external containers, or destroyed in the Bank Incinerator; client state stays synchronized via `SyncAccountS2C` / `OpenMarketplaceS2C`.

### 5. Imperial Banker & Personal Vault
- **Expandable Storage**: Starts at **2 rows (18 slots)** and upgrades permanently up to **6 rows (54 slots)**:
  - Row 3: `300 Emeralds` (33 Blocks + 3)
  - Row 4: `500 Emeralds` (55 Blocks + 5)
  - Row 5: `700 Emeralds` (77 Blocks + 7)
  - Row 6: `999 Emeralds` (111 Blocks)
- **Vault Services Sidebar (`BankVaultOverlay`)**:
  - **Imperial Emerald Reserve**: Stores up to **`9,999,999` Emeralds** safely outside your inventory with `+ Deposit All`, `-64`, and `Fill` actions.
  - **Two-Step Safe Incinerator**: Requires picking up an item, arming the incinerator (5-second window with item preview and **Cancel** button), and clicking again to confirm destruction. Refuses soulbound Imperial Merchant Licenses.
- **Session Enforcement**: `BankMenu.stillValid` validates banker proximity (`<= 8.0` blocks) or Operator permissions every tick the container is open.

### 6. Virtual Emerald Counter & HUD
- **Auto-Absorption & Overflow**: Physical emeralds picked up absorb into your virtual Pocket Pouch (up to **`999` Emeralds**); excess emeralds remain in your inventory cleanly.
- **Accurate HUD & Tooltip (`EmeraldPouchOverlay`)**: Displays your true `pocketEmeralds` count (`0–999`), adds a subtle cyan corner badge when inventory overflow emeralds are present, and shows a detailed Pocket + Inventory Overflow breakdown on hover inside container/chat screens.
- **Physical Withdrawal**:
  - Press <kbd>Z</kbd> (`Drop Pocket Emerald`) anytime, or click the HUD counter inside container/chat screens to drop `1` physical emerald.
  - <kbd>Shift</kbd> + Click the HUD counter to drop `64` physical emeralds.

### 7. High-Performance SQLite Backend
- **WAL Mode + Atomic Transactions**: Embedded SQLite database (`<world>/data/omni_marketplace.db`) running in Write-Ahead Logging mode with `ReentrantLock`-guarded nested transactions (`inTransaction(...)`) so coin debits, vault deliveries, and order fills never partially commit.
- **Read-Through Memory Caching**: Player license status, pocket emeralds, and vault emeralds are cached in concurrent maps with automatic write invalidation and logout cleanup, paired with fast in-memory inventory checks to eliminate idle per-tick SQLite overhead.

---

## ❖ Commands Guide

> Aliases: `/market`, `/marketplace`, `/tradingpost`, and `/omni market` all map to the same command tree.

### Player Commands

| Command | Aliases | Description |
| :--- | :--- | :--- |
| `/market` | `/market balance`, `/market check` | Displays your purse copper balance and Collection Vault item/coin totals. |
| `/market open` | — | Opens the Trading Post GUI (requires nearby merchant or OP permission Level 2+). |
| `/market vault` | `/market claim` | Claims waiting Collection Vault items and coins (requires nearby merchant or OP permission Level 2+). |

### Administrator Commands

Requires permission level `2+` (`/market admin ...`):

```bash
# NPC Spawning (also supports legacy spawn_merchant, spawn_master, spawn_banker)
/market admin spawn merchant                # Spawns a permanent Trading Post Merchant
/market admin spawn master                  # Spawns a permanent Grand Merchant Master
/market admin spawn banker                  # Spawns a permanent Imperial Banker

# Remote Access & Item Grants
/market admin open                          # Force-opens the Trading Post GUI remotely
/market admin give <player> [1-64]          # Grants Trader's Dispatch Books
/market admin give_license [players]        # Grants an Imperial Merchant License deed

# Merchant License Management
/market admin reset_license                 # Revokes & strips license for the executing admin
/market admin reset_license <targets>       # Revokes & strips license for target players (@a, @p, etc.)
/market admin reset_license name <name>     # Revokes license for an offline/named account
/market admin reset_license all             # Revokes licenses across ALL database accounts & online players
```

---

## ❖ Configuration

On startup, Omni Marketplace generates `config/omni_marketplace.json` inside the game directory:

```json
{
  "// Note": "Omni Marketplace Server & Market Intelligence Configuration",
  "webhookUrl": "",
  "enableDiscordWebhook": false,
  "enableInGameBroadcasts": true,
  "minBroadcastValueCopper": 10000,
  "serverName": "Imperial Realm"
}
```

- **`webhookUrl`**: Discord Webhook endpoint used for asynchronous trade notifications.
- **`enableDiscordWebhook`**: Toggles rich Discord embed broadcasts for qualifying trades.
- **`enableInGameBroadcasts`**: Toggles server-wide chat announcements for high-value trades.
- **`minBroadcastValueCopper`**: Minimum trade value in copper to trigger broadcasts (default `10000` = `1 Gold`).
- **`serverName`**: Realm display name included in Discord webhook embeds.

---

## ❖ Architecture

```text
src/main/java/com/omni/marketplace/
├── OmniMarketplace.java               # Mod bootstrap, lifecycle hooks, optimized emerald pickup tick
├── bank/BankMenu.java                 # Personal bank container menu with proximity validation
├── catalog/                           # Category hierarchy, item catalog search/sort, dynamic pricing engine
├── client/
│   ├── ClientModEvents.java           # Entity renderers & keybind registration (Z = Drop Emerald)
│   ├── gui/                           # MarketTheme, EmeraldPouchOverlay & BankVaultOverlay
│   ├── gui/view/                      # Modular Trading Post views (Browse, Sell, Ledgers, Exchange, TradeModal)
│   ├── gui/widget/                    # CustomButton, CustomTabButton & CategoryRail
│   └── screen/                        # MarketplaceScreen coordinator & MerchantMasterScreen
├── command/MarketplaceCommands.java   # Unified player & admin Brigadier command tree
├── config/MarketConfig.java           # JSON config persistence (Discord webhook & broadcast rules)
├── db/
│   ├── DatabaseManager.java           # Thread-safe SQLite WAL engine, atomic transactions, caches & analytics
│   └── model/MarketModels.java        # Listing, BuyOrder, VaultItem, AccountSummary & TradeHistory DTOs
├── entity/                            # TradingPostMerchant, MerchantMaster, and Banker NPCs
├── item/                              # Trader's Dispatch Book & soulbound Imperial Merchant License
├── network/                           # C2S/S2C NeoForge payloads, ClientPayloadHandler & ServerPayloadHandler
├── registry/ModRegistry.java          # Deferred registration of items, entities, menus & creative tabs
└── util/                              # CurrencyUtils, EmeraldHelper, LicenseHelper, ItemSerializer, DiscordWebhookHelper
```

---

## ❖ Roadmap

### Phase 1: Core Order-Book Foundation ✅
- [x] Guild Wars 2 style order-book matching engine (Bids, Asks, price-time priority, automatic refunds)
- [x] Collection Vault delivery system with full component/NBT preservation
- [x] Multi-tier currency (`Gold` / `Silver` / `Copper`) and SQLite WAL persistence
- [x] Trading Post Merchant NPC and temporary Trader's Dispatch Book

### Phase 2: Banking, Currency & License Progression ✅
- [x] Imperial Banker NPC with expandable 2-to-6-row Personal Bank Vault
- [x] Imperial Emerald Reserve (`9,999,999` cap) & virtual Pocket Emerald Counter (`999` cap)
- [x] Hotbar Emerald Pouch HUD + <kbd>Z</kbd> drop keybind & `Shift+Click` stack drop
- [x] Consumable soulbound Imperial Merchant License & full admin license management suite

### Phase 3: Market Intelligence, UX Overhaul & Hardening ✅
- [x] Watchlist / Favorites (`★`), 24h market analytics, and Discord webhook trade alerts
- [x] Modularized Trading Post views with search debounce, 6 sort modes, Active-Only filter, and pagination
- [x] Guild Ledgers UI with Active Orders, Collection Vault items, Trade History, and in-GUI toast feedback
- [x] Safe two-step incinerator confirmation, unified Trade Modal geometry, and direct Master Deed activation
- [x] Atomic SQLite transactions, read-through caching, server-side proximity/item-ID checks, and 32 unit tests
- [ ] Per-dimension or per-category configurable tax overrides

### Phase 4: Multi-Server Network Sync 📋 (Planned)
- [ ] Optional Redis / PostgreSQL / MySQL shared storage driver for proxy networks
- [ ] Cross-server order-book synchronization
- [ ] Read-only external web dashboard for live market depth

---

## ❖ Installation & Building

### Requirements
- **Minecraft**: `1.21.1`
- **NeoForge**: `21.1.117+`
- **Java**: `21+`

### Build & Run Tests From Source

```bash
git clone https://github.com/ignight-dev/omni-market.git
cd omni-market
./gradlew test build --no-daemon
```

- **Live Showcase & UI Preview**: [ignight-dev.github.io/omni-market](https://ignight-dev.github.io/omni-market/)
- **Prebuilt Beta Release (`v1.0.0-beta.1`)**: [`omni_marketplace-1.0.0-beta.1.jar`](https://github.com/ignight-dev/omni-market/releases/tag/v1.0.0-beta.1) (`14,396,296` bytes, bundles `sqlite-jdbc` via Jar-in-Jar)
- **SHA-256**: `ad656172cd05e70a857014b66a1e77c8b86e2a52e428be805adc51b1c0a61db4`
- **VirusTotal Security Analysis**: [View Public Scan Report](https://www.virustotal.com/gui/file/ad656172cd05e70a857014b66a1e77c8b86e2a52e428be805adc51b1c0a61db4?nocache=1)
- **Mod JAR output (source build)**: `build/libs/omni_marketplace-1.0.0-beta.1.jar`
- **Unit Test Suite**: `src/test/java/com/omni/marketplace/MarketplaceMechanicsTest.java` (32 JUnit 5 tests covering currency math, GW2 fees, order-book matching, copper conservation, anti-self-trade, emerald vault clamping/caching, trade history, bank row limits, and license resets)
- **Security Policy**: See [SECURITY.md](SECURITY.md) for the vulnerability disclosure policy and economy threat model.

---

## ❖ License & Credits

Developed for the Minecraft NeoForge community and inspired by the **Guild Wars 2 Trading Post** economy.  
Distributed under the **MIT License**.
