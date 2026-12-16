import { CATEGORIES, CITIES, categoryLabel, getOpenStatus } from '../data/models.js';
import { NEIGHBORHOODS } from '../data/datasets.js';
import { formatPrice } from '../data/pricing.js';
import { escapeHtml } from './mapView.js';

export function renderMerchantTab({ cityId, myShops, openDataListings, draft }) {
  const city = CITIES[cityId];
  const hoods = NEIGHBORHOODS[cityId] || [];
  const isEditing = Boolean(draft.id);

  const myShopsHtml =
    myShops.length === 0
      ? `
        <div class="empty-state">
          <div style="font-size:1.8rem; margin-bottom:6px;">🏪</div>
          <strong>Todavía no publicaste un comercio</strong>
          <p style="margin:6px 0 0; font-size:0.84rem;">
            Completá el formulario y en segundos tu local aparece en el directorio compartido de ${escapeHtml(city.displayName)} con su Kit QR listo para imprimir.
          </p>
        </div>
      `
      : myShops
          .map((shop) => {
            const openInfo = getOpenStatus(shop);
            const shopCity = CITIES[shop.cityId] || city;
            return `
              <div class="panel" style="padding:16px; display:flex; flex-direction:column; gap:10px;">
                <div style="display:flex; justify-content:space-between; gap:10px; align-items:flex-start;">
                  <div>
                    <div style="display:flex; gap:6px; align-items:center; flex-wrap:wrap;">
                      <strong style="font-size:1rem;">${escapeHtml(shop.name)}</strong>
                      <span class="badge ${openInfo.isOpen ? 'badge-emerald' : 'badge-muted'}">
                        ${openInfo.isOpen ? '● Abierto' : '○ Cerrado / Pausado'}
                      </span>
                    </div>
                    <div class="shop-meta">
                      ${escapeHtml(shop.neighborhood)} · ${escapeHtml(shopCity.displayName)} · ${formatPrice(shop.basePrice, shop.cityId)} · 🕒 ${escapeHtml(openInfo.hoursLabel)}
                    </div>
                  </div>
                  <button
                    type="button"
                    class="btn btn-ghost btn-sm"
                    data-action="delete-shop"
                    data-id="${escapeHtml(shop.id)}"
                    aria-label="Dar de baja ${escapeHtml(shop.name)}"
                  >
                    🗑️
                  </button>
                </div>

                ${
                  shop.dailyOfferTitle
                    ? `<div class="shop-offer-mini">🔥 Hoy: ${escapeHtml(shop.dailyOfferTitle)}</div>`
                    : ''
                }

                <div style="display:flex; flex-wrap:wrap; gap:8px; padding-top:4px;">
                  <button type="button" class="btn btn-secondary btn-sm" data-action="toggle-shop-open" data-id="${escapeHtml(shop.id)}">
                    ${shop.availableNow !== false ? '⏸️ Pausar local' : '▶️ Marcar disponible'}
                  </button>
                  <button type="button" class="btn btn-secondary btn-sm" data-action="edit-shop" data-id="${escapeHtml(shop.id)}">
                    ✏️ Editar ficha
                  </button>
                  <button type="button" class="btn btn-primary btn-sm" data-action="open-qr-poster" data-id="${escapeHtml(shop.id)}">
                    📱 Kit QR de mostrador
                  </button>
                </div>
              </div>
            `;
          })
          .join('');

  const productRowsHtml = draft.featuredProducts
    .map(
      (prod, idx) => `
      <div class="product-editor-row">
        <input
          type="text"
          class="merchant-prod-title"
          data-idx="${idx}"
          value="${escapeHtml(prod.title || '')}"
          maxlength="80"
          placeholder="Ej: Docena de medialunas · $7.500"
        />
        <label class="btn btn-secondary btn-sm" style="margin:0;" title="Foto del producto">
          📷
          <input type="file" accept="image/*" capture="environment" class="merchant-prod-photo" data-idx="${idx}" hidden />
        </label>
        ${
          prod.photo
            ? `<img src="${prod.photo}" alt="" class="photo-thumb" />`
            : `<button type="button" class="btn btn-ghost btn-sm" data-action="remove-draft-product" data-idx="${idx}" aria-label="Quitar producto">✕</button>`
        }
      </div>
    `
    )
    .join('');

  const openDataHtml =
    openDataListings.length > 0
      ? `
        <div class="panel" style="margin-top:16px;">
          <h3 style="margin:0 0 6px; font-size:1rem;">🏛️ Fichas de ${escapeHtml(city.openDataPortalName)} para reclamar</h3>
          <p style="margin:0 0 12px; font-size:0.82rem; color:var(--text-muted);">
            Si sos titular de alguno de estos comercios del padrón abierto, reclamalo gratis para sumar ofertas y QR.
          </p>
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${openDataListings
              .map(
                (item) => `
              <div style="display:flex; justify-content:space-between; align-items:center; gap:10px; padding:10px 12px; border:1px solid var(--border); border-radius:12px; background:var(--surface-low);">
                <div>
                  <strong style="font-size:0.88rem;">${escapeHtml(item.name)}</strong>
                  <div class="shop-meta">${escapeHtml(item.neighborhood)} · ${escapeHtml(categoryLabel(item.category, cityId))}</div>
                </div>
                <button type="button" class="btn btn-secondary btn-sm" data-action="claim-listing" data-id="${escapeHtml(item.id)}">
                  Reclamar
                </button>
              </div>
            `
              )
              .join('')}
          </div>
        </div>
      `
      : '';

  return `
    <section class="section-block">
      <div class="panel" style="margin-bottom:18px; background:var(--primary-container); color:var(--on-primary-container); border-color:var(--primary); display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:12px; padding:16px 18px;">
        <div>
          <strong style="font-family:var(--font-display); font-size:1.12rem; display:block;">
            🎉 Publicá tu comercio 100% GRATIS · Cero comisiones, cero intermediarios
          </strong>
          <span style="font-size:0.84rem; opacity:0.9;">
            Sumate en 1 minuto a la agenda barrial de ${escapeHtml(city.displayName)}: tus vecinos te contactan directo por WhatsApp y recibís tu cartel QR listo para imprimir.
          </span>
        </div>
        <button type="button" class="btn btn-primary btn-sm" data-action="open-mobile-qr">
          📲 Ver QR de registro rápido
        </button>
      </div>

      <div class="section-header">
        <div>
          <h2 class="section-title">Modo Comercio · Directorio Comunitario</h2>
          <span class="section-caption">Apenas publicás tu local, ya aparece para todos los vecinos y solo vos podés editar tu ficha.</span>
        </div>
      </div>

      <div class="merchant-grid">
        <form id="merchant-form" class="panel" novalidate>
          <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:14px;">
            <h3 style="margin:0; font-size:1.08rem;">
              ${isEditing ? `✏️ Editando: ${escapeHtml(draft.name)}` : '🚀 Publicar mi comercio o servicio'}
            </h3>
            ${
              isEditing
                ? `<button type="button" class="btn btn-ghost btn-sm" data-action="reset-merchant-form">Cancelar edición</button>`
                : ''
            }
          </div>

          <div class="form-grid">
            <div class="form-grid form-grid-2">
              <div class="field">
                <label for="m-name">Nombre del local *</label>
                <input id="m-name" required minlength="2" maxlength="100" value="${escapeHtml(draft.name)}" placeholder="Ej: Panadería La Esquina" />
              </div>
              <div class="field">
                <label for="m-cat">Rubro *</label>
                <select id="m-cat">
                  ${Object.values(CATEGORIES)
                    .map(
                      (c) =>
                        `<option value="${c.id}" ${c.id === draft.category ? 'selected' : ''}>${c.icon} ${escapeHtml(categoryLabel(c.id, cityId))}</option>`
                    )
                    .join('')}
                </select>
              </div>
            </div>

            <div class="field">
              <label for="m-headline">Descripción breve de vidriera *</label>
              <input id="m-headline" required minlength="2" maxlength="140" value="${escapeHtml(draft.tradeHeadline)}" placeholder="Ej: Pan de masa madre, medialunas y café al paso" />
            </div>

            <div class="form-grid form-grid-2">
              <div class="field">
                <label for="m-hood">Barrio *</label>
                <select id="m-hood">
                  ${hoods
                    .map(
                      (h) =>
                        `<option value="${escapeHtml(h.name)}" ${h.name === draft.neighborhood ? 'selected' : ''}>${escapeHtml(h.name)}</option>`
                    )
                    .join('')}
                </select>
              </div>
              <div class="field">
                <label for="m-wa">WhatsApp del comercio</label>
                <input id="m-wa" type="tel" value="${escapeHtml(draft.whatsappHandle)}" placeholder="${cityId === 'BUENOS_AIRES' ? '+54 9 11 5555-1234' : '+34 600 123 456'}" />
              </div>
            </div>

            <div class="form-grid form-grid-2">
              <div class="field">
                <label for="m-price">Precio referencia (${city.currencyCode}) *</label>
                <input id="m-price" type="number" min="1" required value="${escapeHtml(draft.basePrice)}" />
              </div>
              <div class="field">
                <label>Horarios automáticos ("Abierto ahora")</label>
                <div style="display:flex; gap:8px; align-items:center;">
                  <input id="m-open" type="number" min="0" max="23" value="${draft.openHour}" aria-label="Hora apertura" style="width:72px;" />
                  <span>a</span>
                  <input id="m-close" type="number" min="0" max="24" value="${draft.closeHour}" aria-label="Hora cierre" style="width:72px;" />
                  <button type="button" class="btn btn-secondary btn-sm" id="m-24h-btn">24 hs</button>
                </div>
              </div>
            </div>

            <div class="field">
              <label for="m-photo">Foto de vidriera o mostrador (selector nativo / cámara)</label>
              <input id="m-photo" type="file" accept="image/*" capture="environment" />
              ${
                draft.storefrontPhoto
                  ? `<img src="${draft.storefrontPhoto}" alt="Vista previa vidriera" class="storefront-preview" />`
                  : ''
              }
            </div>

            <div class="form-grid form-grid-2">
              <div class="field">
                <label for="m-offer">Oferta relámpago de hoy</label>
                <input id="m-offer" maxlength="120" value="${escapeHtml(draft.dailyOfferTitle)}" placeholder="Ej: 2x1 en medialunas de 16 a 19 hs" />
              </div>
              <div class="field">
                <label for="m-badge">Etiqueta promo / Cupón 1ra compra</label>
                <div style="display:flex; gap:6px;">
                  <input id="m-badge" maxlength="20" value="${escapeHtml(draft.dailyOfferDiscount)}" placeholder="20% OFF" style="width:42%;" />
                  <input id="m-coupon" maxlength="60" value="${escapeHtml(draft.firstPurchaseCoupon)}" placeholder="VECINO10" style="width:58%;" />
                </div>
              </div>
            </div>

            <div class="field">
              <div style="display:flex; justify-content:space-between; align-items:center;">
                <label>Tus 5 productos estrella (con foto opcional)</label>
                ${
                  draft.featuredProducts.length < 5
                    ? `<button type="button" class="btn btn-secondary btn-sm" data-action="add-draft-product">+ Agregar producto</button>`
                    : ''
                }
              </div>
              <div style="display:flex; flex-direction:column; gap:8px; margin-top:4px;">
                ${productRowsHtml}
              </div>
            </div>

            <div class="field">
              <label for="m-bio">Historia o nota para vecinos</label>
              <textarea id="m-bio" rows="2" maxlength="300" placeholder="Ej: Atendido por sus dueños, enviamos en bici en la manzana.">${escapeHtml(draft.bio)}</textarea>
            </div>

            <button type="submit" class="btn btn-primary" style="width:100%; padding:12px;">
              ${isEditing ? '💾 Guardar cambios de mi comercio' : '✨ Publicar en el directorio compartido'}
            </button>
          </div>
        </form>

        <div>
          <div style="display:flex; flex-direction:column; gap:12px;">
            <h3 style="margin:0; font-size:1.05rem;">Tus comercios publicados (${myShops.length})</h3>
            ${myShopsHtml}
          </div>
          ${openDataHtml}
        </div>
      </div>
    </section>
  `;
}
