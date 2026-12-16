import { CATEGORIES, CITIES, categoryLabel, getOpenStatus } from './data/models.js';
import { NEIGHBORHOODS } from './data/datasets.js';
import {
  buildWhatsAppOrderMessage,
  buildWhatsAppUrl,
  formatPrice,
  parseNaturalQuery
} from './data/pricing.js';
import { createStore } from './data/store.js';
import { escapeHtml, renderMapTab } from './components/mapView.js';
import { renderMerchantTab } from './components/merchantView.js';
import {
  openMobileQrDialog,
  openQrPosterDialog,
  openQuoteDialog,
  openReviewDialog,
  openShopDetailDialog
} from './components/modals.js';
import {
  buildMerchantRegisterUrl,
  compressImageFile,
  renderQrToCanvas
} from './components/qr.js';

const store = createStore();
const appEl = document.getElementById('app');
const toastRegion = document.getElementById('toast-region');

const dialogs = {
  detail: document.getElementById('shop-detail-dialog'),
  quote: document.getElementById('quote-dialog'),
  review: document.getElementById('review-dialog'),
  poster: document.getElementById('qr-poster-dialog'),
  mobileQr: document.getElementById('mobile-qr-dialog')
};

let mapZoom = 1;
let deferredInstallPrompt = null;

function createEmptyMerchantDraft(cityId) {
  const firstHood = NEIGHBORHOODS[cityId]?.[0]?.name || 'Palermo';
  return {
    id: null,
    claimedFromListingId: null,
    name: '',
    tradeHeadline: '',
    category: 'ALMACEN',
    neighborhood: firstHood,
    whatsappHandle: '',
    basePrice: cityId === 'BUENOS_AIRES' ? '6500' : '14',
    openHour: 9,
    closeHour: 20,
    dailyOfferTitle: '',
    dailyOfferDiscount: '20% OFF',
    firstPurchaseCoupon: 'VECINO10 · 10% OFF',
    storefrontPhoto: null,
    featuredProducts: [{ title: '', photo: null }],
    bio: ''
  };
}

let merchantDraft = createEmptyMerchantDraft(store.state.cityId);

function showToast(message) {
  const el = document.createElement('div');
  el.className = 'toast';
  el.textContent = message;
  toastRegion.appendChild(el);
  setTimeout(() => el.remove(), 3400);
}

// Modern Web Guidance: Safari fallback for <dialog closedby="any">
if (!('closedBy' in HTMLDialogElement.prototype)) {
  const isOutside = (e, dialog) => {
    const r = dialog.getBoundingClientRect();
    return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
  };
  Object.values(dialogs).forEach((dialog) => {
    let pressedOutside = false;
    dialog.addEventListener('pointerdown', (e) => {
      pressedOutside = isOutside(e, dialog);
    });
    dialog.addEventListener('pointerup', (e) => {
      if (pressedOutside && isOutside(e, dialog)) dialog.close();
    });
  });
}

// Modern Web Guidance: two-state color scheme toggle respecting system default
function toggleColorScheme() {
  const meta = document.querySelector('meta[name="color-scheme"]');
  const stored = localStorage.getItem('vm_color_scheme');
  const systemDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
  const currentRendered = stored || (systemDark ? 'dark' : 'light');
  const target = currentRendered === 'dark' ? 'light' : 'dark';
  const systemScheme = systemDark ? 'dark' : 'light';

  if (target === systemScheme) {
    localStorage.removeItem('vm_color_scheme');
    meta.content = 'light dark';
  } else {
    localStorage.setItem('vm_color_scheme', target);
    meta.content = target;
  }
}

// PWA install capture
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  deferredInstallPrompt = e;
  render();
});

async function triggerPwaInstall() {
  if (!deferredInstallPrompt) {
    openMobileQrDialog({
      dialog: dialogs.mobileQr,
      deferredInstallPrompt,
      onInstallPwa: triggerPwaInstall,
      onToast: showToast
    });
    return;
  }
  deferredInstallPrompt.prompt();
  await deferredInstallPrompt.userChoice;
  deferredInstallPrompt = null;
  render();
}

// Register Service Worker for offline PWA + Android TWA readiness
if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  });
}

function findProviderById(id) {
  return (
    store.getCityProviders().find((p) => p.id === id) ||
    store.state.communityShops.find((s) => s.id === id) ||
    null
  );
}

function handleModalAction(action, provider) {
  if (action === 'open-quote') {
    openQuoteDialog({
      dialog: dialogs.quote,
      provider,
      filters: store.state.filters,
      activeFactors: store.state.activeFactors,
      onConfirm: (booking) => {
        store.addBooking(booking);
        store.setTab('bookings');
        showToast(`¡Pedido confirmado con ${provider.name}!`);
      }
    });
  } else if (action === 'open-review') {
    openReviewDialog({
      dialog: dialogs.review,
      provider,
      verifiedPurchase: store.hasCompletedBookingFor(provider.id),
      onSubmit: (rev) => {
        store.addReview(rev);
        showToast('¡Gracias! Tu reseña ya suma a la confianza del barrio.');
      }
    });
  } else if (action === 'open-qr-poster') {
    openQrPosterDialog({ dialog: dialogs.poster, shop: provider, onToast: showToast });
  } else if (action === 'claim-listing') {
    merchantDraft = {
      id: null,
      claimedFromListingId: provider.id,
      name: provider.name.replace(/\s*\(.*?\)\s*/g, '').trim(),
      tradeHeadline: provider.tradeHeadline,
      category: provider.category,
      neighborhood: provider.neighborhood,
      whatsappHandle: provider.whatsappHandle || '',
      basePrice: String(provider.basePrice || 5000),
      openHour: provider.openHour ?? 9,
      closeHour: provider.closeHour ?? 20,
      dailyOfferTitle: provider.dailyOfferTitle || '',
      dailyOfferDiscount: provider.dailyOfferDiscount || '15% OFF',
      firstPurchaseCoupon: provider.firstPurchaseCoupon || 'VECINO10 · 10% OFF',
      storefrontPhoto: provider.storefrontPhoto || null,
      featuredProducts:
        provider.featuredProducts?.length > 0
          ? provider.featuredProducts.map((x) => (typeof x === 'string' ? { title: x, photo: null } : x))
          : [{ title: '', photo: null }],
      bio: provider.bio || ''
    };
    store.setTab('merchant');
    showToast(`Reclamando ficha de ${merchantDraft.name}. Completá tus datos y publicá.`);
  }
}

function renderExploreTab(city, filteredProviders, dailyOffers) {
  const f = store.state.filters;

  const offersHtml =
    dailyOffers.length > 0
      ? `
      <section class="section-block">
        <div class="section-header">
          <div>
            <h2 class="section-title">🔥 Ofertas de hoy en la manzana</h2>
            <span class="section-caption">Promos relámpago publicadas por comercios vecinos</span>
          </div>
        </div>
        <div class="offers-strip">
          ${dailyOffers
            .map((p) => {
              const cat = CATEGORIES[p.category] || CATEGORIES.ALMACEN;
              return `
              <article class="offer-card" data-action="open-shop" data-id="${escapeHtml(p.id)}">
                <div class="offer-top">
                  <span class="badge badge-amber">${escapeHtml(p.dailyOfferDiscount || 'HOY')}</span>
                  <span class="rating-pill">★ ${p.rating.toFixed(1)}</span>
                </div>
                <h3 class="offer-title">${escapeHtml(p.dailyOfferTitle)}</h3>
                <div class="offer-shop">${cat.icon} ${escapeHtml(p.name)} · ${escapeHtml(p.neighborhood)}</div>
                <div style="display:flex; justify-content:space-between; align-items:center; margin-top:auto; padding-top:4px;">
                  <span class="mono" style="font-size:0.84rem; font-weight:700;">${formatPrice(p.basePrice, city.id)}</span>
                  <button type="button" class="btn btn-whatsapp btn-sm" data-action="quick-whatsapp" data-id="${escapeHtml(p.id)}">
                    💬 Pedir hoy
                  </button>
                </div>
              </article>
            `;
            })
            .join('')}
        </div>
      </section>
    `
      : '';

  const categoriesHtml = Object.values(CATEGORIES)
    .map(
      (c) => `
      <button
        type="button"
        class="chip ${f.category === c.id ? 'is-active' : ''}"
        data-action="filter-category"
        data-cat="${c.id}"
      >
        <span>${c.icon}</span>
        <span>${escapeHtml(categoryLabel(c.id, city.id))}</span>
      </button>
    `
    )
    .join('');

  const cardsHtml =
    filteredProviders.length === 0
      ? `
        <div class="empty-state" style="grid-column: 1 / -1;">
          <strong>No encontramos comercios con esos filtros</strong>
          <p style="margin:6px 0 12px;">Probá limpiar los filtros o publicá tu propio comercio en Modo Comercio.</p>
          <button type="button" class="btn btn-secondary btn-sm" data-action="clear-filters">Ver todos los comercios</button>
        </div>
      `
      : filteredProviders
          .map((p) => {
            const cat = CATEGORIES[p.category] || CATEGORIES.ALMACEN;
            const openInfo = getOpenStatus(p);
            const isRecommended = (p.badges || []).includes('NEIGHBOR_FAVORITE');
            const isSaved = store.isSavedInAgenda(p.id);
            return `
              <article class="shop-card">
                ${
                  p.storefrontPhoto
                    ? `<img src="${p.storefrontPhoto}" alt="Vidriera de ${escapeHtml(p.name)}" class="shop-card-photo" />`
                    : ''
                }
                <div class="shop-card-body">
                  <div class="shop-head">
                    <div class="cat-avatar" style="background:${cat.color}20; color:${cat.color};">${cat.icon}</div>
                    <div style="flex:1; min-width:0;">
                      <h3 class="shop-name">${escapeHtml(p.name)}</h3>
                      <div class="shop-meta">${escapeHtml(categoryLabel(p.category, city.id))} · ${escapeHtml(p.neighborhood)}</div>
                    </div>
                    <div style="display:flex; align-items:center; gap:4px;">
                      <span class="rating-pill">★ ${p.rating.toFixed(1)}</span>
                      <button
                        type="button"
                        class="btn btn-ghost btn-icon"
                        style="width:32px; height:32px; font-size:1rem;"
                        data-action="toggle-save-agenda"
                        data-id="${escapeHtml(p.id)}"
                        title="${isSaved ? 'Quitar de mi agenda barrial' : 'Guardar en mi agenda barrial'}"
                        aria-label="${isSaved ? 'Quitar de mi agenda barrial' : 'Guardar en mi agenda barrial'}"
                      >
                        ${isSaved ? '⭐' : '☆'}
                      </button>
                    </div>
                  </div>

                  <p class="shop-headline">${escapeHtml(p.tradeHeadline)}</p>

                  <div class="shop-status-row">
                    <span class="badge ${openInfo.isOpen ? 'badge-emerald' : 'badge-muted'}">
                      ${openInfo.isOpen ? '●' : '○'} ${escapeHtml(openInfo.label)}
                    </span>
                    ${
                      isRecommended
                        ? `<span class="badge badge-primary">★ Recomendado en la cuadra</span>`
                        : ''
                    }
                    ${
                      p.openDataListing
                        ? `<span class="badge badge-muted">Datos Abiertos</span>`
                        : ''
                    }
                  </div>

                  ${
                    p.dailyOfferTitle
                      ? `<div class="shop-offer-mini">🔥 ${escapeHtml(p.dailyOfferTitle)}</div>`
                      : ''
                  }

                  <div class="shop-footer">
                    <div class="price-tag">
                      ${formatPrice(p.basePrice, city.id)}
                      <span class="price-sub">${p.reviewCount} reseñas · resp. ${p.responseMinutes}m</span>
                    </div>
                    <div class="shop-actions">
                      <button type="button" class="btn btn-secondary btn-sm" data-action="open-qr-poster" data-id="${escapeHtml(p.id)}" title="QR contacto directo">
                        QR
                      </button>
                      <button type="button" class="btn btn-secondary btn-sm" data-action="open-shop" data-id="${escapeHtml(p.id)}">
                        Ver
                      </button>
                      <button type="button" class="btn btn-whatsapp btn-sm" data-action="quick-whatsapp" data-id="${escapeHtml(p.id)}">
                        💬 WhatsApp
                      </button>
                    </div>
                  </div>
                </div>
              </article>
            `;
          })
          .join('');

  const savedInCityCount = store
    .getCityProviders()
    .filter((p) => store.isSavedInAgenda(p.id)).length;

  return `
    ${offersHtml}

    <section class="section-block">
      <div class="chip-row" aria-label="Filtros rápidos">
        <button type="button" class="chip ${f.onlySavedAgenda ? 'is-active' : ''}" data-action="toggle-saved-agenda">
          ⭐ Mi agenda (${savedInCityCount})
        </button>
        <button type="button" class="chip is-emerald ${f.onlyOpenNow ? 'is-active' : ''}" data-action="toggle-open-now">
          🟢 Abiertos ahora
        </button>
        <button type="button" class="chip is-amber ${f.onlyOffersToday ? 'is-active' : ''}" data-action="toggle-offers-only">
          🔥 Ofertas de hoy
        </button>
        <button type="button" class="chip ${f.onlyOpenData ? 'is-active' : ''}" data-action="toggle-open-data">
          🏛️ ${escapeHtml(city.openDataPortalName)}
        </button>
        ${
          f.category || f.onlyOpenNow || f.onlyOffersToday || f.onlyOpenData || f.onlySavedAgenda || f.searchQuery
            ? `<button type="button" class="chip" data-action="clear-filters">✕ Limpiar</button>`
            : ''
        }
      </div>

      <div class="chip-row" style="margin-top:8px;" aria-label="Categorías de comercios y oficios">
        ${categoriesHtml}
      </div>
    </section>

    <section class="section-block">
      <div class="section-header">
        <div>
          <h2 class="section-title">${f.onlySavedAgenda ? '⭐ Mi agenda barrial' : 'Agenda del barrio'} (${filteredProviders.length})</h2>
          <span class="section-caption">100% gratis · Sin comisiones · Ordenado por confianza real en ${escapeHtml(city.displayName)}</span>
        </div>
      </div>
      <div class="shop-grid">
        ${cardsHtml}
      </div>
    </section>
  `;
}

function renderBookingsTab() {
  const bookings = store.state.bookings;
  return `
    <section class="section-block">
      <div class="section-header">
        <div>
          <h2 class="section-title">Mis pedidos y reservas (${bookings.length})</h2>
          <span class="section-caption">Cuando concretás un pedido podés dejar una reseña con insignia de Compra verificada.</span>
        </div>
      </div>
      ${
        bookings.length === 0
          ? `
          <div class="empty-state">
            <div style="font-size:2rem; margin-bottom:8px;">🛍️</div>
            <strong>Aún no tenés pedidos registrados</strong>
            <p style="margin:6px 0 14px;">Cotizá un flete, oficio o compra de barrio y confirmalo para seguirlo acá.</p>
            <button type="button" class="btn btn-primary btn-sm" data-action="switch-tab" data-tab="explore">Explorar comercios</button>
          </div>
        `
          : `
          <div style="display:flex; flex-direction:column; gap:12px;">
            ${bookings
              .map(
                (b) => `
              <div class="panel" style="padding:16px; display:flex; flex-direction:column; gap:10px;">
                <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:10px;">
                  <div>
                    <strong style="font-size:1rem;">${escapeHtml(b.providerName)}</strong>
                    <div class="shop-meta">
                      ${escapeHtml(b.originNeighborhood)}${b.destinationNeighborhood ? ` → ${escapeHtml(b.destinationNeighborhood)}` : ''} · ${escapeHtml(b.breakdownSummary)}
                    </div>
                  </div>
                  <div style="text-align:right;">
                    <span class="badge ${b.status === 'COMPLETED' ? 'badge-emerald' : 'badge-primary'}">${escapeHtml(b.status)}</span>
                    <div class="mono" style="font-weight:700; margin-top:4px;">${formatPrice(b.totalPrice, b.cityId)}</div>
                  </div>
                </div>
                <div style="display:flex; flex-wrap:wrap; gap:8px;">
                  ${
                    b.status !== 'COMPLETED'
                      ? `<button type="button" class="btn btn-secondary btn-sm" data-action="complete-booking" data-id="${escapeHtml(b.id)}">✓ Marcar concretado</button>`
                      : ''
                  }
                  <button type="button" class="btn btn-primary btn-sm" data-action="review-from-booking" data-provider-id="${escapeHtml(b.providerId)}">
                    ★ Dejar reseña verificada
                  </button>
                  <button type="button" class="btn btn-whatsapp btn-sm" data-action="quick-whatsapp" data-id="${escapeHtml(b.providerId)}">
                    💬 Seguir por WhatsApp
                  </button>
                </div>
              </div>
            `
              )
              .join('')}
          </div>
        `
      }
    </section>
  `;
}

function render() {
  const s = store.state;
  const city = CITIES[s.cityId];
  const filteredProviders = store.getFilteredProviders();
  const dailyOffers = store.getDailyOffers();
  const myShops = store.getMyShops();
  const openDataListings = store.getCityProviders().filter((p) => p.openDataListing);

  let mainContent = '';
  if (s.activeTab === 'explore') {
    mainContent = renderExploreTab(city, filteredProviders, dailyOffers);
  } else if (s.activeTab === 'map') {
    mainContent = renderMapTab({
      cityId: s.cityId,
      providers: filteredProviders,
      selectedShopId: s.selectedMapShopId,
      zoom: mapZoom
    });
  } else if (s.activeTab === 'bookings') {
    mainContent = renderBookingsTab();
  } else if (s.activeTab === 'merchant') {
    mainContent = renderMerchantTab({
      cityId: s.cityId,
      myShops,
      openDataListings,
      draft: merchantDraft
    });
  }

  appEl.innerHTML = `
    <header class="topbar">
      <div class="container topbar-inner">
        <a href="./" class="brand" data-action="switch-tab" data-tab="explore">
          <img src="./icons/icon-192.png" alt="Vuelta Manzana" class="brand-logo" />
          <div class="brand-text">
            <span class="brand-name">Vuelta Manzana</span>
            <span class="brand-sub">Agenda barrial · 100% Gratis</span>
          </div>
        </a>

        <nav class="desktop-nav" aria-label="Navegación principal">
          <button type="button" class="nav-pill ${s.activeTab === 'explore' ? 'is-active' : ''}" data-action="switch-tab" data-tab="explore">🏘️ Agenda</button>
          <button type="button" class="nav-pill ${s.activeTab === 'map' ? 'is-active' : ''}" data-action="switch-tab" data-tab="map">🗺️ Mapa</button>
          <button type="button" class="nav-pill ${s.activeTab === 'bookings' ? 'is-active' : ''}" data-action="switch-tab" data-tab="bookings">🛍️ Pedidos (${s.bookings.length})</button>
          <button type="button" class="nav-pill ${s.activeTab === 'merchant' ? 'is-active' : ''}" data-action="switch-tab" data-tab="merchant">🏪 Sumá tu local</button>
        </nav>

        <div class="topbar-actions">
          <div class="city-switcher" role="group" aria-label="Ciudad">
            <button type="button" class="city-btn ${s.cityId === 'BUENOS_AIRES' ? 'is-active' : ''}" data-action="set-city" data-city="BUENOS_AIRES">CABA</button>
            <button type="button" class="city-btn ${s.cityId === 'MADRID' ? 'is-active' : ''}" data-action="set-city" data-city="MADRID">MAD</button>
          </div>
          <button type="button" class="btn btn-secondary btn-sm" data-action="open-mobile-qr" title="Códigos QR para registrar tu comercio gratis o abrir en el celular">
            📲 Códigos QR
          </button>
          ${
            deferredInstallPrompt
              ? `<button type="button" class="btn btn-primary btn-sm" data-action="install-pwa">📲 Instalar</button>`
              : ''
          }
          <button type="button" class="btn btn-ghost btn-icon" data-action="toggle-theme" aria-label="Cambiar tema claro/oscuro" title="Cambiar tema">
            ◐
          </button>
        </div>
      </div>
    </header>

    <main class="container">
      ${
        s.activeTab === 'explore'
          ? `
        <section class="hero" aria-label="Buscador barrial">
          <img src="${city.heroImage}" alt="${escapeHtml(city.displayName)}" class="hero-bg" />
          <div class="hero-scrim"></div>
          <div class="hero-content">
            <div class="hero-top-row">
              <div>
                <h1>Tu agenda local gratuita: comercios y oficios siempre cerca</h1>
                <p class="hero-subtitle">100% gratis para vecinos y comercios · Sin comisiones · Contacto directo por WhatsApp en ${escapeHtml(city.displayName)}.</p>
              </div>
              <button type="button" class="hero-qr-card" data-action="open-mobile-qr" aria-label="Escaneá este QR para registrar tu comercio gratis">
                <canvas id="hero-qr-canvas" width="68" height="68"></canvas>
                <div class="hero-qr-meta">
                  <strong>¿Tenés un comercio?</strong>
                  <span>Escaneá el QR y sumate GRATIS en 1 min sin comisiones</span>
                </div>
              </button>
            </div>

            <form id="smart-search-form" class="search-bar">
              <input
                id="smart-search-input"
                type="search"
                value="${escapeHtml(s.filters.searchQuery)}"
                placeholder="Ej: librería en Colegiales, panadería en Palermo, flete a Caballito, ofertas..."
                aria-label="Buscar comercios, ofertas o servicios en tu barrio"
              />
              <button type="submit" class="btn btn-primary btn-sm">Buscar</button>
            </form>
          </div>
        </section>
      `
          : ''
      }

      ${
        s.aiBanner
          ? `
        <div class="ai-banner">
          <span>✨ ${escapeHtml(s.aiBanner)}</span>
          <button type="button" class="btn btn-ghost btn-sm" data-action="dismiss-ai">Cerrar</button>
        </div>
      `
          : ''
      }

      ${mainContent}
    </main>

    <nav class="mobile-nav" aria-label="Navegación móvil">
      <button type="button" class="mobile-nav-btn ${s.activeTab === 'explore' ? 'is-active' : ''}" data-action="switch-tab" data-tab="explore">
        <span class="nav-ico">🏘️</span>
        <span>Agenda</span>
      </button>
      <button type="button" class="mobile-nav-btn ${s.activeTab === 'map' ? 'is-active' : ''}" data-action="switch-tab" data-tab="map">
        <span class="nav-ico">🗺️</span>
        <span>Mapa</span>
      </button>
      <button type="button" class="mobile-nav-btn ${s.activeTab === 'bookings' ? 'is-active' : ''}" data-action="switch-tab" data-tab="bookings">
        <span class="nav-ico">🛍️</span>
        <span>Pedidos</span>
      </button>
      <button type="button" class="mobile-nav-btn ${s.activeTab === 'merchant' ? 'is-active' : ''}" data-action="switch-tab" data-tab="merchant">
        <span class="nav-ico">🏪</span>
        <span>Sumar local</span>
      </button>
    </nav>
  `;

  // Render real scannable QR #2 (fast free merchant registration) in Hero on desktop
  const heroQr = document.getElementById('hero-qr-canvas');
  if (heroQr) {
    renderQrToCanvas(heroQr, buildMerchantRegisterUrl(s.cityId), 68);
  }

  bindDynamicListeners();
}

function bindDynamicListeners() {
  const searchForm = document.getElementById('smart-search-form');
  searchForm?.addEventListener('submit', (e) => {
    e.preventDefault();
    const raw = document.getElementById('smart-search-input')?.value || '';
    if (!raw.trim()) {
      store.clearFilters();
      return;
    }
    const intent = parseNaturalQuery(raw, store.state.cityId);
    store.updateFilters({
      searchQuery: intent.category || intent.onlyOffersToday ? '' : raw.trim(),
      category: intent.category || null,
      onlyOffersToday: intent.onlyOffersToday,
      onlyOpenNow: intent.urgentMode,
      originNeighborhood: intent.originNeighborhood || store.state.filters.originNeighborhood,
      destinationNeighborhood:
        intent.destinationNeighborhood || store.state.filters.destinationNeighborhood
    });
    store.setAiBanner(intent.reply);
  });

  // Merchant form interactions
  const mForm = document.getElementById('merchant-form');
  if (mForm) {
    const syncDraftFromDom = () => {
      merchantDraft.name = mForm.querySelector('#m-name')?.value || '';
      merchantDraft.category = mForm.querySelector('#m-cat')?.value || 'ALMACEN';
      merchantDraft.tradeHeadline = mForm.querySelector('#m-headline')?.value || '';
      merchantDraft.neighborhood = mForm.querySelector('#m-hood')?.value || merchantDraft.neighborhood;
      merchantDraft.whatsappHandle = mForm.querySelector('#m-wa')?.value || '';
      merchantDraft.basePrice = mForm.querySelector('#m-price')?.value || '5000';
      merchantDraft.openHour = Number(mForm.querySelector('#m-open')?.value ?? 9);
      merchantDraft.closeHour = Number(mForm.querySelector('#m-close')?.value ?? 20);
      merchantDraft.dailyOfferTitle = mForm.querySelector('#m-offer')?.value || '';
      merchantDraft.dailyOfferDiscount = mForm.querySelector('#m-badge')?.value || '';
      merchantDraft.firstPurchaseCoupon = mForm.querySelector('#m-coupon')?.value || '';
      merchantDraft.bio = mForm.querySelector('#m-bio')?.value || '';
      mForm.querySelectorAll('.merchant-prod-title').forEach((inp) => {
        const idx = Number(inp.dataset.idx);
        if (merchantDraft.featuredProducts[idx]) {
          merchantDraft.featuredProducts[idx].title = inp.value;
        }
      });
    };

    mForm.querySelector('#m-24h-btn')?.addEventListener('click', () => {
      syncDraftFromDom();
      merchantDraft.openHour = 0;
      merchantDraft.closeHour = 24;
      render();
    });

    mForm.querySelector('#m-photo')?.addEventListener('change', async (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      syncDraftFromDom();
      try {
        merchantDraft.storefrontPhoto = await compressImageFile(file, 720, 0.76);
        showToast('Foto de vidriera cargada y optimizada.');
        render();
      } catch (err) {
        showToast(err.message);
      }
    });

    mForm.querySelectorAll('.merchant-prod-photo').forEach((input) => {
      input.addEventListener('change', async (e) => {
        const file = e.target.files?.[0];
        const idx = Number(input.dataset.idx);
        if (!file || !merchantDraft.featuredProducts[idx]) return;
        syncDraftFromDom();
        try {
          merchantDraft.featuredProducts[idx].photo = await compressImageFile(file, 360, 0.74);
          showToast(`Foto del producto #${idx + 1} cargada.`);
          render();
        } catch (err) {
          showToast(err.message);
        }
      });
    });

    mForm.addEventListener('submit', (e) => {
      e.preventDefault();
      syncDraftFromDom();
      if (!mForm.checkValidity()) {
        mForm.reportValidity();
        return;
      }
      const cleanProducts = merchantDraft.featuredProducts
        .map((p) => ({ title: (p.title || '').trim(), photo: p.photo || null }))
        .filter((p) => p.title.length > 0)
        .slice(0, 5);

      const savedId = store.saveCommunityShop({
        ...merchantDraft,
        cityId: store.state.cityId,
        featuredProducts: cleanProducts
      });
      const wasEdit = Boolean(merchantDraft.id);
      merchantDraft = createEmptyMerchantDraft(store.state.cityId);
      showToast(
        wasEdit
          ? '¡Cambios guardados en tu ficha!'
          : '¡Comercio publicado! Ya está visible para todos los vecinos.'
      );

      // Immediately offer QR poster on new publish
      if (!wasEdit) {
        const created = findProviderById(savedId);
        if (created) {
          openQrPosterDialog({ dialog: dialogs.poster, shop: created, onToast: showToast });
        }
      }
    });
  }
}

// Global delegated click handling
appEl.addEventListener('click', (e) => {
  const trigger = e.target.closest('[data-action]');
  if (!trigger) return;
  const action = trigger.dataset.action;

  if (action === 'switch-tab') {
    e.preventDefault();
    store.setTab(trigger.dataset.tab);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  } else if (action === 'set-city') {
    store.setCity(trigger.dataset.city);
    merchantDraft = createEmptyMerchantDraft(trigger.dataset.city);
  } else if (action === 'toggle-theme') {
    toggleColorScheme();
  } else if (action === 'install-pwa') {
    triggerPwaInstall();
  } else if (action === 'open-mobile-qr') {
    openMobileQrDialog({
      dialog: dialogs.mobileQr,
      cityId: store.state.cityId,
      deferredInstallPrompt,
      onInstallPwa: triggerPwaInstall,
      onOpenRegister: () => {
        store.setTab('merchant');
        window.scrollTo({ top: 0, behavior: 'smooth' });
      },
      onToast: showToast
    });
  } else if (action === 'filter-category') {
    const cat = trigger.dataset.cat;
    store.updateFilters({ category: store.state.filters.category === cat ? null : cat });
  } else if (action === 'toggle-saved-agenda') {
    store.updateFilters({ onlySavedAgenda: !store.state.filters.onlySavedAgenda });
  } else if (action === 'toggle-save-agenda') {
    e.stopPropagation();
    const saved = store.toggleSavedShop(trigger.dataset.id);
    showToast(saved ? '⭐ Guardado en tu agenda barrial.' : 'Quitado de tu agenda barrial.');
  } else if (action === 'toggle-open-now') {
    store.updateFilters({ onlyOpenNow: !store.state.filters.onlyOpenNow });
  } else if (action === 'toggle-offers-only') {
    store.updateFilters({ onlyOffersToday: !store.state.filters.onlyOffersToday });
  } else if (action === 'toggle-open-data') {
    store.updateFilters({ onlyOpenData: !store.state.filters.onlyOpenData });
  } else if (action === 'clear-filters') {
    store.clearFilters();
  } else if (action === 'dismiss-ai') {
    store.setAiBanner(null);
  } else if (action === 'open-shop') {
    e.stopPropagation();
    const provider = findProviderById(trigger.dataset.id);
    if (provider) {
      openShopDetailDialog({
        dialog: dialogs.detail,
        provider,
        reviews: store.getReviewsForShop(provider.id),
        originNeighborhood: store.state.filters.originNeighborhood,
        onAction: handleModalAction
      });
    }
  } else if (action === 'quick-whatsapp') {
    e.stopPropagation();
    const provider = findProviderById(trigger.dataset.id);
    if (provider) {
      const msg = buildWhatsAppOrderMessage({
        provider,
        originNeighborhood: store.state.filters.originNeighborhood
      });
      window.open(buildWhatsAppUrl(provider.whatsappHandle, msg), '_blank', 'noopener,noreferrer');
    }
  } else if (action === 'select-map-pin') {
    store.setSelectedMapShop(trigger.dataset.id);
  } else if (action === 'map-zoom-in') {
    mapZoom = Math.min(2.2, +(mapZoom + 0.3).toFixed(1));
    render();
  } else if (action === 'map-zoom-out') {
    mapZoom = Math.max(0.8, +(mapZoom - 0.3).toFixed(1));
    render();
  } else if (action === 'complete-booking') {
    store.updateBookingStatus(trigger.dataset.id, 'COMPLETED');
    showToast('Pedido marcado como concretado. ¡Ya podés dejar tu reseña verificada!');
  } else if (action === 'review-from-booking') {
    const provider = findProviderById(trigger.dataset.providerId);
    if (provider) handleModalAction('open-review', provider);
  } else if (action === 'open-qr-poster') {
    const shop = findProviderById(trigger.dataset.id);
    if (shop) openQrPosterDialog({ dialog: dialogs.poster, shop, onToast: showToast });
  } else if (action === 'toggle-shop-open') {
    store.toggleShopAvailability(trigger.dataset.id);
    showToast('Estado de disponibilidad actualizado en vivo.');
  } else if (action === 'delete-shop') {
    store.deleteShop(trigger.dataset.id);
    showToast('Comercio dado de baja del directorio.');
  } else if (action === 'edit-shop') {
    const shop = store.state.communityShops.find((x) => x.id === trigger.dataset.id);
    if (shop) {
      merchantDraft = {
        ...shop,
        basePrice: String(shop.basePrice || 5000),
        dailyOfferTitle: shop.dailyOfferTitle || '',
        dailyOfferDiscount: shop.dailyOfferDiscount || '',
        firstPurchaseCoupon: shop.firstPurchaseCoupon || '',
        featuredProducts:
          shop.featuredProducts?.length > 0
            ? shop.featuredProducts.map((p) => (typeof p === 'string' ? { title: p, photo: null } : { ...p }))
            : [{ title: '', photo: null }]
      };
      render();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  } else if (action === 'reset-merchant-form') {
    merchantDraft = createEmptyMerchantDraft(store.state.cityId);
    render();
  } else if (action === 'add-draft-product') {
    if (merchantDraft.featuredProducts.length < 5) {
      merchantDraft.featuredProducts.push({ title: '', photo: null });
      render();
    }
  } else if (action === 'remove-draft-product') {
    const idx = Number(trigger.dataset.idx);
    merchantDraft.featuredProducts.splice(idx, 1);
    if (merchantDraft.featuredProducts.length === 0) {
      merchantDraft.featuredProducts.push({ title: '', photo: null });
    }
    render();
  } else if (action === 'claim-listing') {
    const listing = findProviderById(trigger.dataset.id);
    if (listing) handleModalAction('claim-listing', listing);
  }
});

store.subscribe(render);
render();

// Handle deep-link ?shop=<id> (e.g., when scanning a merchant's counter QR!)
if (store.initialDeepLinkShopId) {
  const target = findProviderById(store.initialDeepLinkShopId);
  if (target) {
    openShopDetailDialog({
      dialog: dialogs.detail,
      provider: target,
      reviews: store.getReviewsForShop(target.id),
      originNeighborhood: store.state.filters.originNeighborhood,
      onAction: handleModalAction
    });
  }
}
