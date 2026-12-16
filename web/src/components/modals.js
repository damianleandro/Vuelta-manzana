import {
  CATEGORIES,
  CITIES,
  CONTEXTUAL_FACTORS,
  REVIEW_QUICK_TAGS,
  TRUST_BADGES,
  VEHICLES,
  categoryLabel,
  getOpenStatus
} from '../data/models.js';
import { NEIGHBORHOODS } from '../data/datasets.js';
import {
  buildWhatsAppOrderMessage,
  buildWhatsAppUrl,
  calculateQuote,
  formatKm,
  formatPrice
} from '../data/pricing.js';
import {
  buildAppUrl,
  buildDirectContactQrUrl,
  buildMerchantRegisterUrl,
  buildShopDeepLink,
  downloadPosterPng,
  renderQrToCanvas
} from './qr.js';
import { escapeHtml } from './mapView.js';

export function openShopDetailDialog({ dialog, provider, reviews, originNeighborhood, onAction }) {
  const cat = CATEGORIES[provider.category] || CATEGORIES.ALMACEN;
  const openInfo = getOpenStatus(provider);
  const products = (provider.featuredProducts || []).map((item) =>
    typeof item === 'string' ? { title: item, photo: null } : item
  );

  dialog.innerHTML = `
    <div class="dialog-head">
      <div style="display:flex; gap:12px; align-items:center;">
        <div class="cat-avatar" style="background:${cat.color}22; color:${cat.color};">${cat.icon}</div>
        <div>
          <h1 id="shop-detail-title">${escapeHtml(provider.name)}</h1>
          <div class="shop-meta">${escapeHtml(categoryLabel(provider.category, provider.cityId))} · ${escapeHtml(provider.neighborhood)}</div>
        </div>
      </div>
      <form method="dialog">
        <button class="btn btn-ghost btn-icon" value="close" aria-label="Cerrar">✕</button>
      </form>
    </div>

    <div class="dialog-body">
      ${
        provider.storefrontPhoto
          ? `<img src="${provider.storefrontPhoto}" alt="Vidriera de ${escapeHtml(provider.name)}" class="storefront-preview" style="max-height:210px; margin-top:0;" />`
          : ''
      }

      <div class="shop-status-row">
        <span class="badge ${openInfo.isOpen ? 'badge-emerald' : 'badge-muted'}">
          ${openInfo.isOpen ? '●' : '○'} ${escapeHtml(openInfo.label)}
        </span>
        <span class="badge badge-muted">🕒 ${escapeHtml(openInfo.hoursLabel)}</span>
        <span class="badge badge-amber">★ ${provider.rating.toFixed(1)} (${provider.reviewCount} vecinos)</span>
      </div>

      ${
        provider.dailyOfferTitle
          ? `
        <div class="shop-offer-mini" style="padding:12px 14px;">
          <div style="font-size:0.72rem; text-transform:uppercase; letter-spacing:0.04em; opacity:0.85;">
            🔥 ${escapeHtml(provider.dailyOfferDiscount || 'OFERTA DE HOY EN LA MANZANA')}
          </div>
          <div style="font-size:0.95rem; margin-top:2px;">${escapeHtml(provider.dailyOfferTitle)}</div>
        </div>
      `
          : ''
      }

      ${
        provider.firstPurchaseCoupon
          ? `
        <div style="background:var(--primary-container); color:var(--on-primary-container); padding:10px 14px; border-radius:12px; display:flex; align-items:center; justify-content:space-between; gap:10px;">
          <div>
            <div style="font-size:0.72rem; opacity:0.85;">Cupón primera compra vecinal</div>
            <strong class="mono" style="font-size:0.9rem;">🎟️ ${escapeHtml(provider.firstPurchaseCoupon)}</strong>
          </div>
        </div>
      `
          : ''
      }

      <p style="margin:0; font-size:0.9rem; color:var(--text-muted);">${escapeHtml(provider.bio || provider.tradeHeadline)}</p>

      <div style="display:flex; flex-wrap:wrap; gap:6px;">
        ${(provider.badges || [])
          .map((b) => TRUST_BADGES[b])
          .filter(Boolean)
          .map((b) => `<span class="badge badge-muted">✓ ${escapeHtml(b.label)}</span>`)
          .join('')}
      </div>

      ${
        products.length > 0
          ? `
        <div>
          <h2 style="margin:0 0 8px; font-size:0.95rem;">Vidriera · Productos estrella (marcá los que quieras pedir por WhatsApp)</h2>
          <div class="product-list">
            ${products
              .map(
                (prod, i) => `
              <label class="product-item">
                <input type="checkbox" class="detail-prod-check" value="${escapeHtml(prod.title)}" ${i === 0 ? 'checked' : ''} />
                ${prod.photo ? `<img src="${prod.photo}" alt="" class="photo-thumb" />` : ''}
                <span style="font-size:0.88rem; font-weight:600;">${escapeHtml(prod.title)}</span>
              </label>
            `
              )
              .join('')}
          </div>
        </div>
      `
          : ''
      }

      <div>
        <div style="display:flex; align-items:center; justify-content:space-between; margin-bottom:8px;">
          <h2 style="margin:0; font-size:0.95rem;">Reseñas de vecinos (${reviews.length})</h2>
          <button type="button" class="btn btn-secondary btn-sm" id="detail-review-btn">★ Recomendar</button>
        </div>
        ${
          reviews.length > 0
            ? `<div style="display:flex; flex-direction:column; gap:8px;">
                ${reviews
                  .slice(0, 4)
                  .map(
                    (r) => `
                  <div class="review-card">
                    <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
                      <strong style="font-size:0.86rem;">${escapeHtml(r.authorName)} ${
                        r.verifiedPurchase ? '<span class="badge badge-emerald">Compra verificada</span>' : ''
                      }</strong>
                      <span class="mono" style="font-size:0.8rem; color:#d97706;">${'★'.repeat(r.rating)}</span>
                    </div>
                    ${
                      r.tags?.length
                        ? `<div style="display:flex; flex-wrap:wrap; gap:4px;">${r.tags
                            .map((t) => `<span class="badge badge-muted">${escapeHtml(t)}</span>`)
                            .join('')}</div>`
                        : ''
                    }
                    ${r.comment ? `<p style="margin:0; font-size:0.84rem; color:var(--text-muted);">${escapeHtml(r.comment)}</p>` : ''}
                  </div>
                `
                  )
                  .join('')}
              </div>`
            : `<div class="empty-state" style="padding:18px;">Sé el primer vecino en recomendar este comercio.</div>`
        }
      </div>
      <div style="display:flex; align-items:center; gap:14px; padding:12px 14px; border-radius:14px; border:1px solid var(--border); background:var(--surface-low);">
        <div class="qr-frame" style="padding:6px; flex-shrink:0;">
          <canvas id="detail-inline-wa-qr" style="width:76px !important; height:76px !important;" aria-label="QR para contactar por WhatsApp a ${escapeHtml(provider.name)}"></canvas>
        </div>
        <div style="flex:1; min-width:0;">
          <strong style="font-size:0.88rem; display:block;">📲 QR de contacto directo (100% gratis)</strong>
          <span style="font-size:0.78rem; color:var(--text-muted); display:block; margin-top:2px;">
            Escaneá con tu celular para abrir WhatsApp directo con ${escapeHtml(provider.name)}, sin comisiones ni intermediarios.
          </span>
        </div>
      </div>
    </div>

    <div class="dialog-foot" style="justify-content:space-between;">
      <div style="display:flex; gap:6px; flex-wrap:wrap;">
        <button type="button" class="btn btn-secondary btn-sm" id="detail-qr-btn">🖨️ Cartel QR</button>
        ${
          provider.openDataListing
            ? `<button type="button" class="btn btn-secondary btn-sm" id="detail-claim-btn">Reclamar ficha</button>`
            : ''
        }
      </div>
      <div style="display:flex; gap:8px; flex-wrap:wrap;">
        <button type="button" class="btn btn-secondary" id="detail-quote-btn">Cotizar / Reservar</button>
        <button type="button" class="btn btn-whatsapp" id="detail-wa-btn" autofocus>💬 Pedir por WhatsApp</button>
      </div>
    </div>
  `;

  renderQrToCanvas(
    dialog.querySelector('#detail-inline-wa-qr'),
    buildDirectContactQrUrl(provider),
    76
  );

  dialog.querySelector('#detail-wa-btn')?.addEventListener('click', () => {
    const selectedProducts = [...dialog.querySelectorAll('.detail-prod-check:checked')].map(
      (el) => el.value
    );
    const msg = buildWhatsAppOrderMessage({
      provider,
      selectedProducts,
      originNeighborhood
    });
    window.open(buildWhatsAppUrl(provider.whatsappHandle, msg), '_blank', 'noopener,noreferrer');
  });

  dialog.querySelector('#detail-quote-btn')?.addEventListener('click', () => {
    dialog.close();
    onAction('open-quote', provider);
  });

  dialog.querySelector('#detail-review-btn')?.addEventListener('click', () => {
    dialog.close();
    onAction('open-review', provider);
  });

  dialog.querySelector('#detail-qr-btn')?.addEventListener('click', () => {
    dialog.close();
    onAction('open-qr-poster', provider);
  });

  dialog.querySelector('#detail-claim-btn')?.addEventListener('click', () => {
    dialog.close();
    onAction('claim-listing', provider);
  });

  dialog.showModal();
}

export function openQuoteDialog({ dialog, provider, filters, activeFactors, onConfirm }) {
  const isFlete = provider.category === 'FLETE' || provider.modality === 'POINT_TO_POINT';
  const hoods = NEIGHBORHOODS[provider.cityId] || [];

  const draft = {
    originNeighborhood: filters.originNeighborhood || provider.neighborhood,
    destinationNeighborhood:
      filters.destinationNeighborhood ||
      hoods.find((h) => h.name !== (filters.originNeighborhood || provider.neighborhood))?.name ||
      provider.neighborhood,
    vehicleType: provider.vehicleType || 'UTILITARIO',
    helpersCount: isFlete ? 1 : 0,
    urgentMode: provider.modality === 'EMERGENCY_24H',
    factors: [...activeFactors],
    notes: ''
  };

  function render() {
    const quote = calculateQuote({
      provider,
      originNeighborhood: draft.originNeighborhood,
      destinationNeighborhood: draft.destinationNeighborhood,
      vehicleType: draft.vehicleType,
      helpersCount: draft.helpersCount,
      urgentMode: draft.urgentMode,
      activeFactors: draft.factors
    });

    dialog.innerHTML = `
      <div class="dialog-head">
        <div>
          <h1 id="quote-dialog-title">Cotizar con ${escapeHtml(provider.name)}</h1>
          <div class="shop-meta">${escapeHtml(provider.neighborhood)} · ETA aprox. ${quote.estimatedMinutes} min · ${formatKm(quote.distanceKm)}</div>
        </div>
        <form method="dialog">
          <button class="btn btn-ghost btn-icon" value="close" aria-label="Cerrar">✕</button>
        </form>
      </div>

      <div class="dialog-body">
        <div class="form-grid form-grid-2">
          <div class="field">
            <label for="q-origin">Barrio ${isFlete ? 'de origen' : 'del pedido'}</label>
            <select id="q-origin">
              ${hoods
                .map(
                  (h) =>
                    `<option value="${escapeHtml(h.name)}" ${h.name === draft.originNeighborhood ? 'selected' : ''}>${escapeHtml(h.name)}</option>`
                )
                .join('')}
            </select>
          </div>
          ${
            isFlete
              ? `
            <div class="field">
              <label for="q-dest">Barrio de destino</label>
              <select id="q-dest">
                ${hoods
                  .map(
                    (h) =>
                      `<option value="${escapeHtml(h.name)}" ${h.name === draft.destinationNeighborhood ? 'selected' : ''}>${escapeHtml(h.name)}</option>`
                  )
                  .join('')}
              </select>
            </div>
          `
              : ''
          }
        </div>

        ${
          isFlete
            ? `
          <div class="form-grid form-grid-2">
            <div class="field">
              <label for="q-vehicle">Vehículo</label>
              <select id="q-vehicle">
                ${Object.values(VEHICLES)
                  .map(
                    (v) =>
                      `<option value="${v.id}" ${v.id === draft.vehicleType ? 'selected' : ''}>${escapeHtml(v.label)}</option>`
                  )
                  .join('')}
              </select>
            </div>
            <div class="field">
              <label for="q-helpers">Ayudantes de carga (${draft.helpersCount})</label>
              <input id="q-helpers" type="range" min="0" max="4" value="${draft.helpersCount}" />
            </div>
          </div>
        `
            : ''
        }

        <div style="display:flex; flex-wrap:wrap; gap:8px;">
          <button type="button" class="chip ${draft.urgentMode ? 'is-active' : ''}" id="q-urgent">⚡ Urgencia hoy (+22%)</button>
          ${Object.values(CONTEXTUAL_FACTORS)
            .map(
              (f) => `
            <button type="button" class="chip ${draft.factors.includes(f.id) ? 'is-amber is-active' : ''}" data-q-factor="${f.id}">
              ${escapeHtml(f.shortBadge)}
            </button>
          `
            )
            .join('')}
        </div>

        <div class="field">
          <label for="q-notes">Notas para el comercio / flete (opcional)</label>
          <textarea id="q-notes" rows="2" placeholder="Ej: 2do piso por escalera, o prefiero retirar a las 18 hs">${escapeHtml(draft.notes)}</textarea>
        </div>

        <div class="quote-lines">
          ${quote.lines
            .map(
              (l) => `
            <div class="quote-line">
              <span>${escapeHtml(l.label)}</span>
              <strong class="mono">${formatPrice(l.amount, provider.cityId)}</strong>
            </div>
          `
            )
            .join('')}
          <div class="quote-line quote-total">
            <span>Total estimado</span>
            <span class="mono">${formatPrice(quote.totalPrice, provider.cityId)}</span>
          </div>
        </div>
      </div>

      <div class="dialog-foot">
        <button type="button" class="btn btn-whatsapp" id="q-wa-btn">💬 Enviar por WhatsApp</button>
        <button type="button" class="btn btn-primary" id="q-confirm-btn" autofocus>Confirmar pedido</button>
      </div>
    `;

    dialog.querySelector('#q-origin')?.addEventListener('change', (e) => {
      draft.originNeighborhood = e.target.value;
      render();
    });
    dialog.querySelector('#q-dest')?.addEventListener('change', (e) => {
      draft.destinationNeighborhood = e.target.value;
      render();
    });
    dialog.querySelector('#q-vehicle')?.addEventListener('change', (e) => {
      draft.vehicleType = e.target.value;
      render();
    });
    dialog.querySelector('#q-helpers')?.addEventListener('input', (e) => {
      draft.helpersCount = Number(e.target.value);
      render();
    });
    dialog.querySelector('#q-notes')?.addEventListener('input', (e) => {
      draft.notes = e.target.value;
    });
    dialog.querySelector('#q-urgent')?.addEventListener('click', () => {
      draft.urgentMode = !draft.urgentMode;
      render();
    });
    dialog.querySelectorAll('[data-q-factor]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const fid = btn.dataset.qFactor;
        draft.factors = draft.factors.includes(fid)
          ? draft.factors.filter((x) => x !== fid)
          : [...draft.factors, fid];
        render();
      });
    });

    dialog.querySelector('#q-wa-btn')?.addEventListener('click', () => {
      const msg = buildWhatsAppOrderMessage({
        provider,
        originNeighborhood: draft.originNeighborhood,
        destinationNeighborhood: isFlete ? draft.destinationNeighborhood : null,
        quote,
        notes: draft.notes
      });
      window.open(buildWhatsAppUrl(provider.whatsappHandle, msg), '_blank', 'noopener,noreferrer');
    });

    dialog.querySelector('#q-confirm-btn')?.addEventListener('click', () => {
      onConfirm({
        cityId: provider.cityId,
        providerId: provider.id,
        providerName: provider.name,
        category: provider.category,
        modality: draft.urgentMode ? 'EMERGENCY_24H' : provider.modality,
        originNeighborhood: draft.originNeighborhood,
        destinationNeighborhood: isFlete ? draft.destinationNeighborhood : null,
        distanceKm: quote.distanceKm,
        estimatedMinutes: quote.estimatedMinutes,
        totalPrice: quote.totalPrice,
        breakdownSummary: quote.summaryOneLine,
        whatsappHandle: provider.whatsappHandle,
        notes: draft.notes
      });
      dialog.close();
    });
  }

  render();
  dialog.showModal();
}

export function openReviewDialog({ dialog, provider, verifiedPurchase, onSubmit }) {
  let rating = 5;
  let selectedTags = new Set(['Atención de 10']);

  function render() {
    dialog.innerHTML = `
      <div class="dialog-head">
        <div>
          <h1 id="review-dialog-title">Recomendar comercio</h1>
          <div class="shop-meta">${escapeHtml(provider.name)} · ${escapeHtml(provider.neighborhood)}</div>
        </div>
        <form method="dialog">
          <button class="btn btn-ghost btn-icon" value="close" aria-label="Cerrar">✕</button>
        </form>
      </div>

      <form id="review-form" class="dialog-body">
        ${
          verifiedPurchase
            ? `<div class="badge badge-emerald" style="align-self:flex-start;">✓ Tu reseña llevará insignia de Compra verificada</div>`
            : ''
        }

        <div class="star-picker" role="group" aria-label="Puntaje de 1 a 5 estrellas">
          ${[1, 2, 3, 4, 5]
            .map(
              (s) => `
            <button type="button" class="star-btn ${s <= rating ? 'is-lit' : ''}" data-star="${s}" aria-label="${s} estrellas">★</button>
          `
            )
            .join('')}
        </div>

        <div>
          <label style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:8px;">Etiquetas rápidas (hasta 4)</label>
          <div style="display:flex; flex-wrap:wrap; gap:6px;">
            ${REVIEW_QUICK_TAGS.map(
              (tag) => `
              <button type="button" class="chip ${selectedTags.has(tag) ? 'is-active' : ''}" data-tag="${escapeHtml(tag)}">
                ${escapeHtml(tag)}
              </button>
            `
            ).join('')}
          </div>
        </div>

        <div class="field">
          <label for="rev-comment">Contale a tus vecinos (opcional)</label>
          <textarea id="rev-comment" rows="3" maxlength="260" placeholder="Ej: Excelente atención, súper prolijo y buenos precios"></textarea>
        </div>
      </form>

      <div class="dialog-foot">
        <form method="dialog"><button class="btn btn-ghost" value="cancel">Cancelar</button></form>
        <button type="submit" form="review-form" class="btn btn-primary" autofocus>Publicar reseña</button>
      </div>
    `;

    dialog.querySelectorAll('[data-star]').forEach((btn) => {
      btn.addEventListener('click', () => {
        rating = Number(btn.dataset.star);
        render();
      });
    });

    dialog.querySelectorAll('[data-tag]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const tag = btn.dataset.tag;
        if (selectedTags.has(tag)) selectedTags.delete(tag);
        else if (selectedTags.size < 4) selectedTags.add(tag);
        render();
      });
    });

    dialog.querySelector('#review-form')?.addEventListener('submit', (e) => {
      e.preventDefault();
      const comment = dialog.querySelector('#rev-comment')?.value || '';
      onSubmit({
        shopId: provider.id,
        shopName: provider.name,
        cityId: provider.cityId,
        rating,
        tags: [...selectedTags],
        comment
      });
      dialog.close();
    });
  }

  render();
  dialog.showModal();
}

export async function openQrPosterDialog({ dialog, shop, onToast }) {
  const city = CITIES[shop.cityId] || CITIES.BUENOS_AIRES;
  const openInfo = getOpenStatus(shop);
  let mode = 'whatsapp'; // 'whatsapp' (direct business contact) | 'storefront' (shop profile)

  async function renderPoster() {
    const qrUrl =
      mode === 'whatsapp'
        ? buildDirectContactQrUrl(shop)
        : buildShopDeepLink(shop.id, shop.cityId);

    dialog.innerHTML = `
      <div class="dialog-head">
        <div>
          <h1 id="qr-poster-title">QR de contacto directo · ${escapeHtml(shop.name)}</h1>
          <div class="shop-meta">Escaneá con el celular para contactar directo a esta empresa sin intermediarios</div>
        </div>
        <form method="dialog">
          <button class="btn btn-ghost btn-icon" value="close" aria-label="Cerrar">✕</button>
        </form>
      </div>

      <div class="dialog-body">
        <div style="display:flex; gap:8px; justify-content:center; flex-wrap:wrap;">
          <button type="button" class="chip ${mode === 'whatsapp' ? 'is-emerald is-active' : ''}" id="qr-mode-wa">
            💬 QR Contacto Directo WhatsApp
          </button>
          <button type="button" class="chip ${mode === 'storefront' ? 'is-active' : ''}" id="qr-mode-shop">
            🏪 QR Ficha / Vidriera
          </button>
        </div>

        <div class="qr-poster-sheet" style="border-color:${mode === 'whatsapp' ? '#1B8A5A' : '#D94E28'};">
          <span class="badge" style="background:${mode === 'whatsapp' ? '#1B8A5A' : '#D94E28'}; color:#fff;">
            ${mode === 'whatsapp' ? '💬 CONTACTO DIRECTO · 100% GRATIS' : '🏘️ VUELTA MANZANA · AGENDA BARRIAL'}
          </span>
          <strong style="font-family:var(--font-display); font-size:1.35rem; line-height:1.15;">${escapeHtml(shop.name)}</strong>
          <span style="font-size:0.85rem; color:#5C5047;">${escapeHtml(shop.neighborhood)} · ${escapeHtml(city.displayName)}</span>

          <div class="qr-frame">
            <canvas id="poster-qr-canvas" aria-label="Código QR escaneable de ${escapeHtml(shop.name)}"></canvas>
          </div>

          <span class="badge" style="background:#D7F5E5; color:#065F46;">🕒 ${escapeHtml(openInfo.hoursLabel)}</span>

          ${
            shop.dailyOfferTitle
              ? `<div style="background:#FEF3C7; color:#78350F; padding:8px 12px; border-radius:10px; font-size:0.84rem; font-weight:700; width:100%;">🔥 ${escapeHtml(shop.dailyOfferTitle)}</div>`
              : ''
          }
          ${
            shop.firstPurchaseCoupon
              ? `<div class="mono" style="color:#D94E28; font-weight:700; font-size:0.86rem;">🎟️ ${escapeHtml(shop.firstPurchaseCoupon)}</div>`
              : ''
          }
          <p style="margin:0; font-size:0.78rem; color:#5C5047; max-width:340px;">
            ${
              mode === 'whatsapp'
                ? 'Escaneá este QR con la cámara de tu celular para abrir WhatsApp directo con este comercio.'
                : 'Escaneá este QR para abrir su vidriera en Vuelta Manzana, ver ofertas hoy y guardarlo en tu agenda barrial.'
            }
          </p>
        </div>
      </div>

      <div class="dialog-foot">
        <button type="button" class="btn btn-secondary btn-sm" id="poster-copy-btn">Copiar link</button>
        <button type="button" class="btn btn-secondary btn-sm" id="poster-png-btn">Descargar PNG</button>
        <button type="button" class="btn btn-primary btn-sm" id="poster-print-btn" autofocus>🖨️ Imprimir cartel</button>
      </div>
    `;

    await renderQrToCanvas(dialog.querySelector('#poster-qr-canvas'), qrUrl, 196);

    dialog.querySelector('#qr-mode-wa')?.addEventListener('click', () => {
      mode = 'whatsapp';
      renderPoster();
    });
    dialog.querySelector('#qr-mode-shop')?.addEventListener('click', () => {
      mode = 'storefront';
      renderPoster();
    });
    dialog.querySelector('#poster-print-btn')?.addEventListener('click', () => window.print());
    dialog.querySelector('#poster-png-btn')?.addEventListener('click', () => {
      downloadPosterPng(shop, openInfo.hoursLabel, qrUrl, mode);
      onToast('Cartel QR descargado en PNG listo para imprimir.');
    });
    dialog.querySelector('#poster-copy-btn')?.addEventListener('click', async () => {
      try {
        await navigator.clipboard.writeText(qrUrl);
        onToast('Enlace directo copiado.');
      } catch {
        onToast(qrUrl);
      }
    });
  }

  dialog.showModal();
  await renderPoster();
}

export async function openMobileQrDialog({ dialog, cityId = 'BUENOS_AIRES', deferredInstallPrompt, onInstallPwa, onOpenRegister, onToast }) {
  const registerUrl = buildMerchantRegisterUrl(cityId);
  const agendaUrl = buildAppUrl({ city: cityId });

  dialog.innerHTML = `
    <div class="dialog-head">
      <div>
        <h1 id="mobile-qr-title">Códigos QR · Sumá tu comercio o abrí la agenda</h1>
        <div class="shop-meta">100% gratis · Sin comisiones · Tu agenda barrial siempre cerca</div>
      </div>
      <form method="dialog">
        <button class="btn btn-ghost btn-icon" value="close" aria-label="Cerrar">✕</button>
      </form>
    </div>

    <div class="dialog-body">
      <div class="form-grid form-grid-2">
        <div class="panel" style="padding:14px; text-align:center; display:flex; flex-direction:column; align-items:center; gap:8px; border-color:var(--primary);">
          <span class="badge badge-primary">🏪 PARA COMERCIOS · GRATIS</span>
          <strong style="font-size:0.96rem;">Escaneá y registrá tu local en 1 min</strong>
          <div class="qr-frame" style="padding:8px;">
            <canvas id="register-qr-canvas" style="width:154px !important; height:154px !important;" aria-label="QR para registrar un comercio gratis en Vuelta Manzana"></canvas>
          </div>
          <p style="margin:0; font-size:0.76rem; color:var(--text-muted);">
            Publicá tus ofertas, productos y WhatsApp sin comisiones ni suscripciones.
          </p>
          <button type="button" class="btn btn-primary btn-sm" id="qr-go-register" style="width:100%;">Registrar ahora</button>
        </div>

        <div class="panel" style="padding:14px; text-align:center; display:flex; flex-direction:column; align-items:center; gap:8px;">
          <span class="badge badge-emerald">📱 PARA VECINOS · AGENDA</span>
          <strong style="font-size:0.96rem;">Llevá la agenda en tu celular</strong>
          <div class="qr-frame" style="padding:8px;">
            <canvas id="mobile-qr-canvas" style="width:154px !important; height:154px !important;" aria-label="QR para abrir la agenda barrial en el celular"></canvas>
          </div>
          <p style="margin:0; font-size:0.76rem; color:var(--text-muted);">
            Abrí en Chrome Android y tocá <em>"Instalar aplicación"</em> para usarla como App.
          </p>
          <button type="button" class="btn btn-secondary btn-sm" id="mobile-copy-url" style="width:100%;">Copiar link público</button>
        </div>
      </div>
    </div>

    <div class="dialog-foot">
      ${
        deferredInstallPrompt
          ? `<button type="button" class="btn btn-primary btn-sm" id="mobile-pwa-install">📲 Instalar App Android</button>`
          : ''
      }
      <button type="button" class="btn btn-secondary btn-sm" id="mobile-copy-reg">Copiar link registro gratis</button>
      <form method="dialog"><button class="btn btn-ghost btn-sm" value="close">Cerrar</button></form>
    </div>
  `;

  dialog.showModal();
  await Promise.all([
    renderQrToCanvas(dialog.querySelector('#register-qr-canvas'), registerUrl, 154),
    renderQrToCanvas(dialog.querySelector('#mobile-qr-canvas'), agendaUrl, 154)
  ]);

  dialog.querySelector('#qr-go-register')?.addEventListener('click', () => {
    dialog.close();
    if (onOpenRegister) onOpenRegister();
  });

  dialog.querySelector('#mobile-copy-url')?.addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(agendaUrl);
      onToast('Link público de la agenda copiado.');
    } catch {
      onToast(agendaUrl);
    }
  });

  dialog.querySelector('#mobile-copy-reg')?.addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(registerUrl);
      onToast('Link de registro rápido para comercios copiado.');
    } catch {
      onToast(registerUrl);
    }
  });

  dialog.querySelector('#mobile-pwa-install')?.addEventListener('click', () => {
    onInstallPwa();
    dialog.close();
  });
}
