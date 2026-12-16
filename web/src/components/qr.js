import QRCode from 'qrcode';
import { buildWhatsAppOrderMessage, buildWhatsAppUrl } from '../data/pricing.js';

export const PUBLIC_GITHUB_PAGES_URL = 'https://damianleandro.github.io/Vuelta-manzana/';

/**
 * Returns the live public URL (uses GitHub Pages URL when running on localhost
 * so QR codes scanned from a phone always open the public web app).
 */
export function getPublicBaseUrl() {
  const host = window.location.hostname;
  if (host === 'localhost' || host === '127.0.0.1' || host === '0.0.0.0') {
    return PUBLIC_GITHUB_PAGES_URL;
  }
  const url = new URL(window.location.href);
  url.search = '';
  url.hash = '';
  return url.toString();
}

export function buildAppUrl(params = {}) {
  const url = new URL(getPublicBaseUrl());
  Object.entries(params).forEach(([k, v]) => {
    if (v !== null && v !== undefined && v !== '') {
      url.searchParams.set(k, String(v));
    }
  });
  return url.toString();
}

/**
 * QR #1A: Direct WhatsApp contact QR for a published business.
 * Scanning opens WhatsApp directly with a pre-filled Vuelta Manzana message.
 */
export function buildDirectContactQrUrl(shop) {
  const msg = buildWhatsAppOrderMessage({
    provider: shop,
    originNeighborhood: shop.neighborhood
  });
  return buildWhatsAppUrl(shop.whatsappHandle, msg);
}

/**
 * QR #1B: Direct storefront deep link on Vuelta Manzana.
 */
export function buildShopDeepLink(shopId, cityId) {
  return buildAppUrl({ shop: shopId, city: cityId });
}

/**
 * QR #2: Fast free merchant registration QR.
 * Scanning opens Modo Comercio directly on the 1-minute free sign-up form.
 */
export function buildMerchantRegisterUrl(cityId) {
  return buildAppUrl({ tab: 'merchant', register: '1', city: cityId });
}

export async function renderQrToCanvas(canvas, text, size = 200) {
  if (!canvas) return;
  try {
    await QRCode.toCanvas(canvas, text, {
      width: size,
      margin: 1,
      errorCorrectionLevel: 'M',
      color: {
        dark: '#1E1A17',
        light: '#FFFFFF'
      }
    });
  } catch (err) {
    console.error('QR render error:', err);
  }
}

export async function downloadPosterPng(shop, hoursLabel, qrUrl, mode = 'whatsapp') {
  const width = 900;
  const height = 1220;
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');

  ctx.fillStyle = '#FFFBF7';
  ctx.fillRect(0, 0, width, height);

  ctx.strokeStyle = mode === 'whatsapp' ? '#1B8A5A' : '#D94E28';
  ctx.lineWidth = 14;
  ctx.strokeRect(28, 28, width - 56, height - 56);

  ctx.fillStyle = mode === 'whatsapp' ? '#1B8A5A' : '#D94E28';
  ctx.fillRect(150, 74, width - 300, 56);
  ctx.fillStyle = '#FFFFFF';
  ctx.font = 'bold 23px system-ui, sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText(
    mode === 'whatsapp'
      ? 'VUELTA MANZANA · CONTACTO DIRECTO WHATSAPP'
      : 'VUELTA MANZANA · AGENDA BARRIAL GRATUITA',
    width / 2,
    110
  );

  ctx.fillStyle = '#1E1A17';
  ctx.font = 'bold 46px system-ui, sans-serif';
  ctx.fillText(shop.name.slice(0, 34), width / 2, 200);

  ctx.fillStyle = '#5C5047';
  ctx.font = '600 28px system-ui, sans-serif';
  ctx.fillText(`${shop.neighborhood} · Horario: ${hoursLabel}`, width / 2, 248);

  const qrCanvas = document.createElement('canvas');
  await QRCode.toCanvas(qrCanvas, qrUrl, {
    width: 480,
    margin: 2,
    errorCorrectionLevel: 'M',
    color: { dark: '#1E1A17', light: '#FFFFFF' }
  });
  ctx.fillStyle = '#FFFFFF';
  ctx.fillRect((width - 520) / 2, 290, 520, 520);
  ctx.strokeStyle = '#E3D5C9';
  ctx.lineWidth = 4;
  ctx.strokeRect((width - 520) / 2, 290, 520, 520);
  ctx.drawImage(qrCanvas, (width - 480) / 2, 310, 480, 480);

  let y = 880;
  if (shop.dailyOfferTitle) {
    ctx.fillStyle = '#FEF3C7';
    ctx.fillRect(90, y - 36, width - 180, 78);
    ctx.fillStyle = '#78350F';
    ctx.font = 'bold 26px system-ui, sans-serif';
    ctx.fillText(`🔥 OFERTA: ${shop.dailyOfferTitle.slice(0, 44)}`, width / 2, y + 12);
    y += 100;
  }

  if (shop.firstPurchaseCoupon) {
    ctx.fillStyle = '#D94E28';
    ctx.font = 'bold 30px monospace';
    ctx.fillText(`🎟️ CUPÓN: ${shop.firstPurchaseCoupon}`, width / 2, y + 10);
    y += 66;
  }

  ctx.fillStyle = '#5C5047';
  ctx.font = '500 24px system-ui, sans-serif';
  ctx.fillText(
    mode === 'whatsapp'
      ? 'Escaneá el QR para escribirnos directo por WhatsApp'
      : 'Escaneá el QR para ver nuestra vidriera y ofertas hoy',
    width / 2,
    Math.min(y + 30, 1110)
  );
  ctx.fillText('100% gratis · Sin comisiones · Agenda local Vuelta Manzana', width / 2, Math.min(y + 66, 1146));

  const link = document.createElement('a');
  link.download = `qr-${mode}-${shop.name.toLowerCase().replace(/[^a-z0-9]+/g, '-')}.png`;
  link.href = canvas.toDataURL('image/png');
  link.click();
}

export function compressImageFile(file, maxDimension = 640, quality = 0.76) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('No pudimos leer la imagen.'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Formato de imagen no soportado.'));
      img.onload = () => {
        const scale = Math.min(1, maxDimension / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL('image/jpeg', quality));
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}
