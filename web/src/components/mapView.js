import { CITIES, CATEGORIES, categoryLabel, getOpenStatus } from '../data/models.js';
import { NEIGHBORHOODS } from '../data/datasets.js';
import { formatPrice } from '../data/pricing.js';

export function escapeHtml(str = '') {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

export function renderMapTab({ cityId, providers, selectedShopId, zoom = 1 }) {
  const city = CITIES[cityId];
  const hoods = NEIGHBORHOODS[cityId] || [];
  const halfLat = (city.spanLat / 2) / zoom;
  const halfLng = (city.spanLng / 2) / zoom;

  const project = (lat, lng) => {
    const xPct = ((lng - (city.centerLng - halfLng)) / (halfLng * 2)) * 100;
    const yPct = (1 - (lat - (city.centerLat - halfLat)) / (halfLat * 2)) * 100;
    return {
      x: Math.max(6, Math.min(94, xPct)),
      y: Math.max(10, Math.min(90, yPct))
    };
  };

  const selected = providers.find((p) => p.id === selectedShopId) || providers[0] || null;

  const hoodLabelsSvg = hoods
    .map((h) => {
      const pos = project(h.lat, h.lng);
      return `
        <g transform="translate(${pos.x * 10}, ${pos.y * 4.6})">
          <circle r="3.5" fill="rgba(31,58,82,0.35)"></circle>
          <text y="-8" text-anchor="middle" font-size="13" font-weight="700" fill="rgba(92,80,71,0.75)" font-family="Plus Jakarta Sans, sans-serif">${escapeHtml(h.name)}</text>
        </g>
      `;
    })
    .join('');

  const placed = [];
  const pinsHtml = providers
    .map((p, idx) => {
      const pos = project(p.lat, p.lng);
      for (const prev of placed) {
        if (Math.hypot(pos.x - prev.x, pos.y - prev.y) < 5.2) {
          pos.x = Math.min(93, pos.x + 3.4);
          pos.y = Math.max(12, pos.y - 2.6);
        }
      }
      placed.push({ x: pos.x, y: pos.y });
      const cat = CATEGORIES[p.category] || CATEGORIES.ALMACEN;
      const isSelected = selected && selected.id === p.id;
      const isTopTrust = idx < 3 && (p.badges || []).includes('NEIGHBOR_FAVORITE');
      return `
        <button
          type="button"
          class="map-pin ${isSelected ? 'is-selected' : ''} ${isTopTrust ? 'is-top-trust' : ''}"
          style="left:${pos.x}%; top:${pos.y}%; background:${cat.color};"
          data-action="select-map-pin"
          data-id="${escapeHtml(p.id)}"
          aria-label="${escapeHtml(p.name)} (${escapeHtml(p.neighborhood)})"
        >
          <span>${cat.icon}</span>
          <span>${p.rating.toFixed(1)}</span>
        </button>
      `;
    })
    .join('');

  const rankingHtml = providers
    .map((p, idx) => {
      const cat = CATEGORIES[p.category] || CATEGORIES.ALMACEN;
      const openInfo = getOpenStatus(p);
      const isSelected = selected && selected.id === p.id;
      return `
        <div
          class="map-rank-item ${isSelected ? 'is-selected' : ''}"
          data-action="select-map-pin"
          data-id="${escapeHtml(p.id)}"
        >
          <div class="rank-num ${idx < 3 ? 'is-top' : ''}">#${idx + 1}</div>
          <div style="flex:1; min-width:0;">
            <div style="font-weight:700; font-size:0.9rem; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">
              ${cat.icon} ${escapeHtml(p.name)}
            </div>
            <div style="font-size:0.78rem; color:var(--text-muted);">
              ${escapeHtml(p.neighborhood)} · ★ ${p.rating.toFixed(1)} (${p.reviewCount}) · ${openInfo.isOpen ? '🟢 Abierto' : '⚪ Cerrado'}
            </div>
          </div>
          <button
            type="button"
            class="btn btn-secondary btn-sm"
            data-action="open-shop"
            data-id="${escapeHtml(p.id)}"
          >
            Ver
          </button>
        </div>
      `;
    })
    .join('');

  return `
    <section class="section-block">
      <div class="section-header">
        <div>
          <h2 class="section-title">Mapa barrial de ${escapeHtml(city.displayName)}</h2>
          <span class="section-caption">Ordenado por confianza real del barrio (calificación vecinal, reseñas y apertura en vivo)</span>
        </div>
      </div>

      <div class="map-layout">
        <div class="map-canvas-wrap">
          <svg class="map-svg" viewBox="0 0 1000 460" preserveAspectRatio="none" aria-hidden="true">
            <defs>
              <pattern id="cityBlocks" width="60" height="46" patternUnits="userSpaceOnUse">
                <rect width="54" height="40" x="3" y="3" rx="6" fill="rgba(217,78,40,0.05)" stroke="rgba(134,118,108,0.16)" stroke-width="1" />
              </pattern>
            </defs>
            <rect width="1000" height="460" fill="url(#cityBlocks)" />
            <path d="M 0 180 Q 320 150 640 220 T 1000 190" fill="none" stroke="rgba(31,58,82,0.18)" stroke-width="6" />
            <path d="M 280 0 Q 340 230 290 460" fill="none" stroke="rgba(31,58,82,0.14)" stroke-width="5" />
            <path d="M 680 0 Q 640 220 710 460" fill="none" stroke="rgba(31,58,82,0.14)" stroke-width="5" />
            ${hoodLabelsSvg}
          </svg>

          ${pinsHtml}

          <div class="map-controls">
            <button type="button" class="btn btn-secondary btn-icon" data-action="map-zoom-in" aria-label="Acercar mapa">+</button>
            <button type="button" class="btn btn-secondary btn-icon" data-action="map-zoom-out" aria-label="Alejar mapa">−</button>
          </div>

          <div class="map-legend">
            ★ Pines destacados = <strong>Recomendado en la cuadra</strong> · ${providers.length} locales visibles
          </div>
        </div>

        <div style="display:flex; flex-direction:column; gap:12px;">
          ${
            selected
              ? `
            <div class="panel" style="padding:16px;">
              <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:8px;">
                <div>
                  <span class="badge badge-primary">${escapeHtml(categoryLabel(selected.category, cityId))}</span>
                  <h3 style="margin:6px 0 2px; font-size:1.05rem;">${escapeHtml(selected.name)}</h3>
                  <div style="font-size:0.8rem; color:var(--text-muted);">${escapeHtml(selected.neighborhood)} · ${escapeHtml(getOpenStatus(selected).label)}</div>
                </div>
                <span class="rating-pill">★ ${selected.rating.toFixed(1)}</span>
              </div>
              <p style="margin:8px 0 12px; font-size:0.84rem; color:var(--text-muted);">${escapeHtml(selected.tradeHeadline)}</p>
              <div style="display:flex; gap:8px; flex-wrap:wrap;">
                <button type="button" class="btn btn-primary btn-sm" data-action="open-shop" data-id="${escapeHtml(selected.id)}">Abrir vidriera</button>
                <button type="button" class="btn btn-whatsapp btn-sm" data-action="quick-whatsapp" data-id="${escapeHtml(selected.id)}">WhatsApp directo</button>
                <span class="mono" style="margin-left:auto; align-self:center; font-weight:700; font-size:0.88rem;">${formatPrice(selected.basePrice, cityId)}</span>
              </div>
            </div>
          `
              : ''
          }
          <div class="map-side-list">
            ${rankingHtml || '<div class="empty-state">No hay locales con los filtros activos.</div>'}
          </div>
        </div>
      </div>
    </section>
  `;
}
