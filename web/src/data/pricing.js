import { CITIES, CATEGORIES, CONTEXTUAL_FACTORS, VEHICLES, categoryLabel } from './models.js';
import { NEIGHBORHOODS, findNeighborhood } from './datasets.js';

const EARTH_RADIUS_KM = 6371.0;
const URBAN_ROAD_TORTUOSITY = 1.28;

export function haversineKm(lat1, lng1, lat2, lng2) {
  const toRad = (deg) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  const c = 2 * Math.asin(Math.sqrt(Math.min(1, Math.max(0, a))));
  return EARTH_RADIUS_KM * c;
}

export function roadDistanceKm(lat1, lng1, lat2, lng2) {
  const raw = haversineKm(lat1, lng1, lat2, lng2);
  if (raw < 0.05) return 0.6;
  return Math.round(raw * URBAN_ROAD_TORTUOSITY * 10) / 10;
}

export function estimateTravelMinutes(distanceKm, cityId, activeFactors, loadingOverhead = 0) {
  const baseSpeedKmh = cityId === 'BUENOS_AIRES' ? 21.0 : 24.5;
  const factorSpeed = [...activeFactors].reduce(
    (acc, id) => acc * (CONTEXTUAL_FACTORS[id]?.trafficSpeedFactor ?? 1),
    1
  );
  const effectiveSpeed = Math.max(9, baseSpeedKmh * factorSpeed);
  const driveMinutes = Math.max(8, Math.round((distanceKm / effectiveSpeed) * 60));
  return driveMinutes + loadingOverhead;
}

export function roundCurrency(rawAmount, cityId) {
  if (rawAmount <= 0) return 0;
  if (cityId === 'BUENOS_AIRES') {
    return Math.max(500, Math.round(rawAmount / 500) * 500);
  }
  return Math.max(1, Math.round(rawAmount));
}

export function formatPrice(amount, cityId) {
  const isBa = cityId === 'BUENOS_AIRES' || cityId === 'ARS';
  const locale = isBa ? 'es-AR' : 'es-ES';
  const formatted = new Intl.NumberFormat(locale, { maximumFractionDigits: 0 }).format(
    Math.round(amount || 0)
  );
  return isBa ? `$ ${formatted}` : `${formatted} €`;
}

export function formatKm(km) {
  return `${Number(km || 0).toFixed(1)} km`;
}

export function calculateQuote({
  provider,
  originNeighborhood,
  destinationNeighborhood,
  vehicleType,
  helpersCount = 0,
  urgentMode = false,
  activeFactors = []
}) {
  const cityId = provider.cityId;
  const city = CITIES[cityId] || CITIES.BUENOS_AIRES;
  const hoods = NEIGHBORHOODS[cityId] || [];
  const originGeo = findNeighborhood(cityId, originNeighborhood) || hoods[0];
  const isFlete = provider.category === 'FLETE' || provider.modality === 'POINT_TO_POINT';
  const destGeo = isFlete
    ? findNeighborhood(cityId, destinationNeighborhood) ||
      hoods.find((h) => h.name !== originGeo.name) ||
      originGeo
    : null;

  const distanceKm =
    isFlete && destGeo
      ? roadDistanceKm(originGeo.lat, originGeo.lng, destGeo.lat, destGeo.lng)
      : roadDistanceKm(provider.lat, provider.lng, originGeo.lat, originGeo.lng);

  const effectiveVehicle =
    VEHICLES[vehicleType] || VEHICLES[provider.vehicleType] || VEHICLES.UTILITARIO;
  const loadingMinutes = isFlete ? 12 + helpersCount * 4 : provider.responseMinutes || 10;
  const estimatedMinutes = estimateTravelMinutes(distanceKm, cityId, activeFactors, loadingMinutes);

  const lines = [];
  const baseAmount = isFlete
    ? roundCurrency(provider.basePrice * effectiveVehicle.multiplier, cityId)
    : roundCurrency(provider.basePrice, cityId);

  const baseLabel = isFlete
    ? `Tarifa base · ${effectiveVehicle.label.split(' (')[0]}`
    : `Pedido / Visita · ${categoryLabel(provider.category, cityId)}`;
  lines.push({ label: baseLabel, amount: baseAmount });

  let distanceAmount = 0;
  if (isFlete) {
    const perKm = provider.perKmRate > 0 ? provider.perKmRate : cityId === 'BUENOS_AIRES' ? 1800 : 3;
    distanceAmount = roundCurrency(distanceKm * perKm * effectiveVehicle.multiplier, cityId);
  } else if (distanceKm > 3.5) {
    const extraKm = distanceKm - 3.5;
    const approachRate = cityId === 'BUENOS_AIRES' ? 950 : 1.8;
    distanceAmount = roundCurrency(extraKm * approachRate, cityId);
  }

  if (distanceAmount > 0) {
    lines.push({
      label: isFlete
        ? `Recorrido ${formatKm(distanceKm)} (${originGeo.name} → ${destGeo?.name || ''})`
        : `Acercamiento interbarrial (${formatKm(distanceKm)})`,
      amount: distanceAmount
    });
  }

  if (helpersCount > 0) {
    const unitHelper = cityId === 'BUENOS_AIRES' ? 9500 : 18;
    const helpersCost = roundCurrency(helpersCount * unitHelper, cityId);
    lines.push({
      label: `${helpersCount} ${helpersCount === 1 ? 'ayudante' : 'ayudantes'} de carga`,
      amount: helpersCost
    });
  }

  const subtotal = lines.reduce((sum, l) => sum + l.amount, 0);
  if (urgentMode) {
    const urgentExtra = roundCurrency(subtotal * 0.22, cityId);
    if (urgentExtra > 0) {
      lines.push({ label: 'Despacho prioritario inmediato (+22%)', amount: urgentExtra });
    }
  }

  const combinedFactorMultiplier = [...activeFactors].reduce(
    (acc, id) => acc * (CONTEXTUAL_FACTORS[id]?.priceMultiplier ?? 1),
    1
  );
  if (activeFactors.length > 0 && combinedFactorMultiplier > 1) {
    const runningTotal = lines.reduce((sum, l) => sum + l.amount, 0);
    const factorExtra = roundCurrency(runningTotal * (combinedFactorMultiplier - 1), cityId);
    if (factorExtra > 0) {
      const names = activeFactors.map((id) => CONTEXTUAL_FACTORS[id]?.label).filter(Boolean).join(' + ');
      const pct = Math.round((combinedFactorMultiplier - 1) * 100);
      lines.push({ label: `Ajuste contexto: ${names} (+${pct}%)`, amount: factorExtra });
    }
  }

  const totalPrice = Math.max(1, lines.reduce((sum, l) => sum + l.amount, 0));
  const summaryOneLine = [
    baseLabel,
    distanceAmount > 0 ? formatKm(distanceKm) : null,
    helpersCount > 0 ? `${helpersCount} ayud.` : null,
    urgentMode ? 'Urgencia' : null
  ]
    .filter(Boolean)
    .join(' + ');

  return {
    currencyCode: city.currencyCode,
    currencySymbol: city.currencySymbol,
    distanceKm,
    estimatedMinutes,
    lines,
    totalPrice,
    summaryOneLine
  };
}

export function buildWhatsAppUrl(phoneRaw = '', message = '') {
  const digits = String(phoneRaw).replace(/\D/g, '');
  const encoded = encodeURIComponent(message);
  return digits.length >= 8
    ? `https://wa.me/${digits}?text=${encoded}`
    : `https://wa.me/?text=${encoded}`;
}

export function buildWhatsAppOrderMessage({
  provider,
  selectedProducts = [],
  originNeighborhood,
  destinationNeighborhood,
  quote,
  notes = ''
}) {
  const lines = [`¡Hola ${provider.name}! Te escribo desde Vuelta Manzana.`];
  if (selectedProducts.length > 0) {
    lines.push(`🛍️ Me interesa pedir: ${selectedProducts.join(', ')}`);
  } else if (provider.dailyOfferTitle) {
    lines.push(`🔥 Consulta por la oferta de hoy: ${provider.dailyOfferTitle}`);
  } else {
    lines.push(`📌 Consulta por ${categoryLabel(provider.category, provider.cityId)}`);
  }

  if (originNeighborhood) {
    const isFlete = provider.category === 'FLETE' || provider.modality === 'POINT_TO_POINT';
    lines.push(
      isFlete && destinationNeighborhood
        ? `📍 Recorrido: ${originNeighborhood} → ${destinationNeighborhood}`
        : `📍 Barrio: ${originNeighborhood}`
    );
  }

  if (quote?.totalPrice) {
    lines.push(`💰 Presupuesto estimado: ${formatPrice(quote.totalPrice, provider.cityId)} (${quote.summaryOneLine})`);
  }
  if (provider.firstPurchaseCoupon) {
    lines.push(`🎟️ Cupón vecino: ${provider.firstPurchaseCoupon}`);
  }
  if (notes && notes.trim()) {
    lines.push(`📝 Notas: ${notes.trim()}`);
  }
  lines.push('¿Tenés disponibilidad hoy?');
  return lines.join('\n');
}

/**
 * Fast client-side natural-language neighborhood assistant (works offline without API keys).
 */
export function parseNaturalQuery(rawQuery, cityId) {
  const q = rawQuery.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
  const categoryKeywords = {
    PANADERIA: ['pan', 'medialuna', 'croissant', 'factura', 'panaderia', 'cafe', 'merienda', 'obrador'],
    VERDULERIA: ['verdura', 'fruta', 'bolson', 'verduleria', 'fruteria', 'organico', 'palta', 'tomate'],
    FERRETERIA: ['ferreteria', 'llave', 'lampara', 'led', 'herramienta', 'tornillo', 'bricolaje', 'canilla'],
    ALMACEN: ['almacen', 'dietetica', 'frutos secos', 'granola', 'queso', 'yerba', 'ultramarinos', 'tacc'],
    LIBRERIA: ['libreria', 'papeleria', 'impresion', 'fotocopia', 'cuaderno', 'libro', 'utiles', 'anillado'],
    FLETE: ['flete', 'mudanza', 'porte', 'kangoo', 'camion', 'heladera', 'sillon', 'traslado', 'ikea'],
    PLOMERIA: ['plomero', 'plomeria', 'fontanero', 'fontaneria', 'gas', 'perdida', 'fuga', 'destapacion', 'termotanque'],
    ELECTRICIDAD: ['electricista', 'electricidad', 'cortocircuito', 'disyuntor', 'tablero', 'luz'],
    CERRAJERIA: ['cerrajero', 'cerrajeria', 'cerradura', 'puerta', 'bombin'],
    LIMPIEZA: ['limpieza', 'limpiar'],
    PINTURA: ['pintor', 'pintura', 'durlock'],
    AIRE_ACONDICIONADO: ['aire', 'climatizacion', 'split'],
    JARDINERIA: ['jardin', 'poda', 'plantas', 'vivero']
  };

  let matchedCategory = null;
  for (const [catId, words] of Object.entries(categoryKeywords)) {
    if (words.some((w) => q.includes(w))) {
      matchedCategory = catId;
      break;
    }
  }

  const hoods = NEIGHBORHOODS[cityId] || [];
  const matchedHoods = hoods.filter((h) =>
    q.includes(h.name.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, ''))
  );

  const urgentMode = ['urgente', 'ya', 'ahora', '24h', 'hoy', 'rapido'].some((w) => q.includes(w));
  const wantsOffers = ['oferta', 'promo', 'descuento', '2x1', 'barato'].some((w) => q.includes(w));

  const parts = [];
  if (matchedCategory) parts.push(`rubro ${CATEGORIES[matchedCategory].shortLabel}`);
  if (matchedHoods.length >= 2) parts.push(`ruta ${matchedHoods[0].name} → ${matchedHoods[1].name}`);
  else if (matchedHoods.length === 1) parts.push(`barrio ${matchedHoods[0].name}`);
  if (wantsOffers) parts.push('ofertas de hoy');
  if (urgentMode) parts.push('disponibles ahora');

  return {
    category: matchedCategory,
    originNeighborhood: matchedHoods[0]?.name || null,
    destinationNeighborhood: matchedHoods[1]?.name || null,
    urgentMode,
    onlyOffersToday: wantsOffers,
    reply:
      parts.length > 0
        ? `Filtré el mapa por ${parts.join(' · ')}, ordenados por confianza real del barrio.`
        : `Busqué "${rawQuery.trim()}" en el directorio compartido de tu ciudad.`
  };
}
