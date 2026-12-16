export const CITIES = {
  BUENOS_AIRES: {
    id: 'BUENOS_AIRES',
    displayName: 'Buenos Aires',
    shortCode: 'CABA',
    countryLabel: 'Argentina',
    currencyCode: 'ARS',
    currencySymbol: '$',
    centerLat: -34.6005,
    centerLng: -58.421,
    spanLat: 0.088,
    spanLng: 0.098,
    openDataPortalName: 'BA Data · GCBA',
    greetingTagline: 'Comercios locales, ofertas del día y oficios en tu manzana',
    heroImage: './assets/hero-ba.jpg'
  },
  MADRID: {
    id: 'MADRID',
    displayName: 'Madrid',
    shortCode: 'MAD',
    countryLabel: 'España',
    currencyCode: 'EUR',
    currencySymbol: '€',
    centerLat: 40.4255,
    centerLng: -3.694,
    spanLat: 0.064,
    spanLng: 0.076,
    openDataPortalName: 'Datos Abiertos Madrid',
    greetingTagline: 'Comercios de barrio, ofertas hoy y profesionales cercanos',
    heroImage: './assets/hero-madrid.jpg'
  }
};

export const CATEGORIES = {
  ALMACEN: { id: 'ALMACEN', labelBa: 'Almacén y Dietética', labelMadrid: 'Ultramarinos', shortLabel: 'Almacén', icon: '🧺', color: '#0F766E', isLocalShop: true },
  PANADERIA: { id: 'PANADERIA', labelBa: 'Panadería y Café', labelMadrid: 'Panadería', shortLabel: 'Panadería', icon: '🥐', color: '#B45309', isLocalShop: true },
  VERDULERIA: { id: 'VERDULERIA', labelBa: 'Verdulería', labelMadrid: 'Frutería', shortLabel: 'Verdulería', icon: '🥬', color: '#15803D', isLocalShop: true },
  FERRETERIA: { id: 'FERRETERIA', labelBa: 'Ferretería', labelMadrid: 'Ferretería', shortLabel: 'Ferretería', icon: '🛠️', color: '#475569', isLocalShop: true },
  LIBRERIA: { id: 'LIBRERIA', labelBa: 'Librería y Papelería', labelMadrid: 'Librería', shortLabel: 'Librería', icon: '📚', color: '#9333EA', isLocalShop: true },
  FLETE: { id: 'FLETE', labelBa: 'Fletes y Mudanzas', labelMadrid: 'Portes y Mudanzas', shortLabel: 'Fletes', icon: '🚚', color: '#D94E28', isLocalShop: false },
  PLOMERIA: { id: 'PLOMERIA', labelBa: 'Plomería y Gas', labelMadrid: 'Fontanería', shortLabel: 'Plomería', icon: '🔧', color: '#0284C7', isLocalShop: false },
  ELECTRICIDAD: { id: 'ELECTRICIDAD', labelBa: 'Electricidad', labelMadrid: 'Electricista', shortLabel: 'Electricidad', icon: '⚡', color: '#D97706', isLocalShop: false },
  CERRAJERIA: { id: 'CERRAJERIA', labelBa: 'Cerrajería 24h', labelMadrid: 'Cerrajería 24h', shortLabel: 'Cerrajería', icon: '🔑', color: '#7C3AED', isLocalShop: false },
  LIMPIEZA: { id: 'LIMPIEZA', labelBa: 'Limpieza Hogar', labelMadrid: 'Limpieza Hogar', shortLabel: 'Limpieza', icon: '✨', color: '#0D9488', isLocalShop: false },
  PINTURA: { id: 'PINTURA', labelBa: 'Pintura y Durlock', labelMadrid: 'Pintura y Reformas', shortLabel: 'Pintura', icon: '🎨', color: '#DB2777', isLocalShop: false },
  AIRE_ACONDICIONADO: { id: 'AIRE_ACONDICIONADO', labelBa: 'Aire Acond.', labelMadrid: 'Climatización', shortLabel: 'Aire', icon: '❄️', color: '#2563EB', isLocalShop: false },
  JARDINERIA: { id: 'JARDINERIA', labelBa: 'Jardín y Balcón', labelMadrid: 'Jardinería', shortLabel: 'Jardín', icon: '🌿', color: '#16A34A', isLocalShop: false }
};

export const MODALITIES = {
  ON_SITE: { id: 'ON_SITE', label: 'Local / A domicilio', shortLabel: 'Local / Domicilio', multiplier: 1.0 },
  POINT_TO_POINT: { id: 'POINT_TO_POINT', label: 'Punto a punto (Flete)', shortLabel: 'Punto a punto', multiplier: 1.0 },
  EMERGENCY_24H: { id: 'EMERGENCY_24H', label: 'Urgencia hoy / 24h', shortLabel: 'Urgencia', multiplier: 1.25 },
  SCHEDULED: { id: 'SCHEDULED', label: 'Turno / Retiro programado', shortLabel: 'Programado', multiplier: 0.94 }
};

export const VEHICLES = {
  MOTO_CARGO: { id: 'MOTO_CARGO', label: 'Moto / Mini Cargo', capacityNote: 'Cajas chicas y trámites hasta 35 kg', multiplier: 0.72, helperRecommended: 0 },
  UTILITARIO: { id: 'UTILITARIO', label: 'Utilitario (Kangoo / Partner)', capacityNote: 'Electrodomésticos, 1 ambiente liviano', multiplier: 1.0, helperRecommended: 1 },
  FURGON: { id: 'FURGON', label: 'Furgón Mediano (Sprinter)', capacityNote: 'Mudanza 2 ambientes, sillones y heladera', multiplier: 1.38, helperRecommended: 2 },
  CAMION_CHICO: { id: 'CAMION_CHICO', label: 'Camión Chico con Rampa', capacityNote: 'Mudanza completa 3+ ambientes', multiplier: 1.78, helperRecommended: 2 }
};

export const TRUST_BADGES = {
  VERIFIED_ID: { id: 'VERIFIED_ID', label: 'Comercio verificado', tone: 'blue' },
  NEIGHBOR_FAVORITE: { id: 'NEIGHBOR_FAVORITE', label: 'Recomendado en la cuadra', tone: 'gold' },
  OPEN_DATA_LISTING: { id: 'OPEN_DATA_LISTING', label: 'Registro Datos Abiertos', tone: 'slate' },
  INSURED_CARGO: { id: 'INSURED_CARGO', label: 'Seguro de carga', tone: 'emerald' },
  MATRICULADO: { id: 'MATRICULADO', label: 'Profesional matriculado', tone: 'blue' },
  RESPONSE_UNDER_15M: { id: 'RESPONSE_UNDER_15M', label: 'Responde < 15 min', tone: 'emerald' }
};

export const REVIEW_QUICK_TAGS = [
  'Buen precio',
  'Súper prolijo',
  'Atención de 10',
  'Súper puntual',
  'Calidad barrial',
  'Volvería a comprar'
];

export const CONTEXTUAL_FACTORS = {
  RAIN: { id: 'RAIN', label: 'Lluvia intensa', shortBadge: 'Lluvia +12%', priceMultiplier: 1.12, trafficSpeedFactor: 0.78 },
  PEAK_TRAFFIC: { id: 'PEAK_TRAFFIC', label: 'Hora pico', shortBadge: 'Hora pico +10%', priceMultiplier: 1.1, trafficSpeedFactor: 0.72 },
  NIGHT_SHIFT: { id: 'NIGHT_SHIFT', label: 'Tarifa nocturna', shortBadge: 'Nocturno +18%', priceMultiplier: 1.18, trafficSpeedFactor: 1.15 },
  WEEKEND: { id: 'WEEKEND', label: 'Finde / Feriado', shortBadge: 'Finde +8%', priceMultiplier: 1.08, trafficSpeedFactor: 1.05 }
};

export function categoryLabel(categoryId, cityId) {
  const cat = CATEGORIES[categoryId] || CATEGORIES.ALMACEN;
  return cityId === 'MADRID' ? cat.labelMadrid : cat.labelBa;
}

export function formatHours(openHour = 9, closeHour = 20) {
  if (openHour === 0 && closeHour >= 24) return 'Abierto 24 hs';
  const o = String(openHour).padStart(2, '0');
  const c = String(closeHour === 24 ? 0 : closeHour).padStart(2, '0');
  return `${o}:00 a ${c}:00`;
}

/**
 * Automatic schedule evaluation respecting 24h, daytime, and overnight schedules,
 * combined with the merchant's manual live availability switch.
 */
export function getOpenStatus(provider, now = new Date()) {
  const openHour = Number(provider.openHour ?? 9);
  const closeHour = Number(provider.closeHour ?? 20);
  const hoursLabel = formatHours(openHour, closeHour);

  if (provider.availableNow === false) {
    return {
      isOpen: false,
      label: 'Pausado hoy',
      detail: `Horario habitual ${hoursLabel}`,
      hoursLabel
    };
  }

  if (openHour === 0 && closeHour >= 24) {
    return {
      isOpen: true,
      label: 'Abierto ahora · 24 hs',
      detail: 'Guardia activa todo el día',
      hoursLabel
    };
  }

  const currentHour = now.getHours();
  const isWithinSchedule = closeHour > openHour
    ? currentHour >= openHour && currentHour < closeHour
    : currentHour >= openHour || currentHour < closeHour;

  if (isWithinSchedule) {
    const closeStr = `${String(closeHour === 24 ? 0 : closeHour).padStart(2, '0')}:00`;
    return {
      isOpen: true,
      label: `Abierto ahora · hasta ${closeStr}`,
      detail: hoursLabel,
      hoursLabel
    };
  }

  const openStr = `${String(openHour).padStart(2, '0')}:00`;
  return {
    isOpen: false,
    label: `Cerrado · abre ${openStr}`,
    detail: hoursLabel,
    hoursLabel
  };
}

/**
 * Neighborhood trust ranking score:
 * Combines Bayesian-weighted rating, neighbor endorsement badge, live open status, and active offers.
 */
export function computeTrustScore(provider, now = new Date()) {
  const priorMean = 4.4;
  const priorWeight = 10;
  const count = Math.max(0, Number(provider.reviewCount || 0));
  const rating = Number(provider.rating || 4.5);
  const bayesianRating = ((rating * count) + (priorMean * priorWeight)) / (count + priorWeight);

  const isRecommended = (provider.badges || []).includes('NEIGHBOR_FAVORITE');
  const openInfo = getOpenStatus(provider, now);
  const hasOffer = Boolean(provider.dailyOfferTitle && provider.dailyOfferTitle.trim());
  const isVerified = (provider.badges || []).includes('VERIFIED_ID');

  return (
    bayesianRating * 20 +
    (isRecommended ? 6 : 0) +
    (openInfo.isOpen ? 4 : 0) +
    (hasOffer ? 2 : 0) +
    (isVerified ? 1.5 : 0) +
    Math.min(count, 200) * 0.015
  );
}
