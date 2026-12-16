import { BASE_PROVIDERS, INITIAL_REVIEWS, NEIGHBORHOODS, findNeighborhood } from './datasets.js';
import { computeTrustScore, getOpenStatus } from './models.js';

const STORAGE_KEYS = {
  SHOPS: 'vm_community_shops_v1',
  REVIEWS: 'vm_community_reviews_v1',
  BOOKINGS: 'vm_user_bookings_v1',
  USER: 'vm_local_user_v1',
  SAVED_AGENDA: 'vm_saved_agenda_v1'
};

function loadJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

function saveJson(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch (err) {
    console.warn('localStorage quota or blocked:', err);
  }
}

function ensureLocalUser() {
  const existing = loadJson(STORAGE_KEYS.USER, null);
  if (existing && existing.uid) return existing;
  const created = {
    uid: `vecino_${Math.random().toString(36).slice(2, 10)}`,
    displayName: 'Vecino Tester'
  };
  saveJson(STORAGE_KEYS.USER, created);
  return created;
}

export function createStore() {
  const localUser = ensureLocalUser();
  const listeners = new Set();

  const state = {
    user: localUser,
    cityId: 'BUENOS_AIRES',
    activeTab: 'explore', // explore | map | bookings | merchant
    activeFactors: [],
    filters: {
      category: null,
      onlyOpenNow: false,
      onlyOffersToday: false,
      onlyOpenData: false,
      onlySavedAgenda: false,
      searchQuery: '',
      originNeighborhood: 'Palermo',
      destinationNeighborhood: 'Caballito'
    },
    aiBanner: null,
    selectedMapShopId: null,
    isQuickRegisterMode: false,
    savedShopIds: loadJson(STORAGE_KEYS.SAVED_AGENDA, ['ba_panaderia_1', 'ba_ferreteria_1']),
    communityShops: loadJson(STORAGE_KEYS.SHOPS, []),
    reviews: loadJson(STORAGE_KEYS.REVIEWS, INITIAL_REVIEWS),
    bookings: loadJson(STORAGE_KEYS.BOOKINGS, [])
  };

  // Parse initial deep-link URL params (?shop=, ?tab=, ?offers=1, ?city=, ?register=1)
  const params = new URLSearchParams(window.location.search);
  if (params.get('city') === 'MADRID' || params.get('city') === 'BUENOS_AIRES') {
    state.cityId = params.get('city');
    const hoods = NEIGHBORHOODS[state.cityId];
    state.filters.originNeighborhood = hoods[0]?.name || '';
    state.filters.destinationNeighborhood = hoods[1]?.name || '';
  }
  if (['explore', 'map', 'bookings', 'merchant'].includes(params.get('tab'))) {
    state.activeTab = params.get('tab');
  }
  if (params.get('register') === '1') {
    state.activeTab = 'merchant';
    state.isQuickRegisterMode = true;
  }
  if (params.get('offers') === '1') {
    state.filters.onlyOffersToday = true;
  }
  const initialDeepLinkShopId = params.get('shop') || null;

  function notify() {
    listeners.forEach((fn) => fn(state));
  }

  function subscribe(fn) {
    listeners.add(fn);
    return () => listeners.delete(fn);
  }

  function applyLiveReviews(provider) {
    const extra = state.reviews.filter((r) => r.shopId === provider.id);
    if (extra.length === 0) return provider;
    const baseCount = Number(provider.reviewCount || 0);
    const baseRating = Number(provider.rating || 5);
    const totalCount = baseCount + extra.length;
    const weightedSum =
      baseRating * baseCount + extra.reduce((sum, r) => sum + Number(r.rating || 5), 0);
    const newRating = Math.round((weightedSum / totalCount) * 10) / 10;
    const badges = [...(provider.badges || [])];
    if (newRating >= 4.7 && !badges.includes('NEIGHBOR_FAVORITE')) {
      badges.push('NEIGHBOR_FAVORITE');
    }
    return {
      ...provider,
      rating: newRating,
      reviewCount: totalCount,
      badges
    };
  }

  /**
   * Merges curated + open-data listings with the shared community /shops directory
   * and sorts by real neighborhood trust score.
   */
  function getCityProviders() {
    const city = state.cityId;
    const communityInCity = state.communityShops.filter(
      (s) => s.cityId === city && s.published !== false
    );
    const claimedMap = new Map();
    communityInCity.forEach((s) => {
      if (s.claimedFromListingId) claimedMap.set(s.claimedFromListingId, s);
    });

    const baseList = BASE_PROVIDERS.filter((p) => p.cityId === city).map((base) => {
      const claimed = claimedMap.get(base.id);
      const merged = claimed
        ? {
            ...base,
            name: claimed.name,
            tradeHeadline: claimed.tradeHeadline,
            basePrice: claimed.basePrice,
            perKmRate: claimed.perKmRate,
            availableNow: claimed.availableNow,
            claimedByUser: claimed.ownerId === state.user.uid,
            openDataListing: false,
            customProviderDocId: claimed.id,
            ownerUid: claimed.ownerId,
            whatsappHandle: claimed.whatsappHandle || base.whatsappHandle,
            bio: claimed.bio || base.bio,
            openHour: claimed.openHour,
            closeHour: claimed.closeHour,
            dailyOfferTitle: claimed.dailyOfferTitle || base.dailyOfferTitle,
            dailyOfferDiscount: claimed.dailyOfferDiscount || base.dailyOfferDiscount,
            featuredProducts:
              claimed.featuredProducts?.length > 0 ? claimed.featuredProducts : base.featuredProducts,
            firstPurchaseCoupon: claimed.firstPurchaseCoupon || base.firstPurchaseCoupon,
            storefrontPhoto: claimed.storefrontPhoto || base.storefrontPhoto,
            badges: [...new Set([...base.badges.filter((b) => b !== 'OPEN_DATA_LISTING'), 'VERIFIED_ID'])]
          }
        : base;
      return applyLiveReviews(merged);
    });

    const newCommunityShops = communityInCity
      .filter((s) => !s.claimedFromListingId)
      .map((rec) =>
        applyLiveReviews({
          id: rec.id,
          cityId: rec.cityId,
          name: rec.name,
          tradeHeadline: rec.tradeHeadline,
          category: rec.category,
          modality: rec.modality || 'ON_SITE',
          neighborhood: rec.neighborhood,
          lat: rec.latitude,
          lng: rec.longitude,
          rating: 5.0,
          reviewCount: 1,
          completedJobs: 1,
          responseMinutes: 8,
          basePrice: Number(rec.basePrice || 0),
          perKmRate: Number(rec.perKmRate || 0),
          vehicleType: rec.vehicleType || null,
          availableNow: rec.availableNow !== false,
          badges: ['VERIFIED_ID', 'NEIGHBOR_FAVORITE'],
          openDataListing: false,
          claimedByUser: rec.ownerId === state.user.uid,
          customProviderDocId: rec.id,
          ownerUid: rec.ownerId,
          whatsappHandle: rec.whatsappHandle || '',
          bio: rec.bio || '',
          openHour: Number(rec.openHour ?? 9),
          closeHour: Number(rec.closeHour ?? 20),
          dailyOfferTitle: rec.dailyOfferTitle || null,
          dailyOfferDiscount: rec.dailyOfferDiscount || null,
          featuredProducts: rec.featuredProducts || [],
          firstPurchaseCoupon: rec.firstPurchaseCoupon || null,
          storefrontPhoto: rec.storefrontPhoto || null,
          isCommunityCreated: true
        })
      );

    const now = new Date();
    const all = [...newCommunityShops, ...baseList].map((p) => ({
      ...p,
      trustScore: computeTrustScore(p, now)
    }));

    // Real neighborhood trust sorting!
    return all.sort((a, b) => b.trustScore - a.trustScore);
  }

  function getFilteredProviders() {
    const providers = getCityProviders();
    const f = state.filters;
    const now = new Date();
    const q = f.searchQuery.trim().toLowerCase();

    return providers.filter((p) => {
      if (f.category && p.category !== f.category) return false;
      if (f.onlyOpenNow && !getOpenStatus(p, now).isOpen) return false;
      if (f.onlyOffersToday && !p.dailyOfferTitle) return false;
      if (f.onlyOpenData && !p.openDataListing) return false;
      if (f.onlySavedAgenda && !state.savedShopIds.includes(p.id)) return false;
      if (q) {
        const hay = `${p.name} ${p.tradeHeadline} ${p.neighborhood} ${p.dailyOfferTitle || ''} ${(p.featuredProducts || []).map((x) => x.title || x).join(' ')}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }

  function isSavedInAgenda(shopId) {
    return state.savedShopIds.includes(shopId);
  }

  function toggleSavedShop(shopId) {
    if (state.savedShopIds.includes(shopId)) {
      state.savedShopIds = state.savedShopIds.filter((id) => id !== shopId);
    } else {
      state.savedShopIds = [shopId, ...state.savedShopIds];
    }
    saveJson(STORAGE_KEYS.SAVED_AGENDA, state.savedShopIds);
    notify();
    return state.savedShopIds.includes(shopId);
  }

  function getDailyOffers() {
    return getCityProviders().filter((p) => Boolean(p.dailyOfferTitle));
  }

  function getMyShops() {
    return state.communityShops.filter((s) => s.ownerId === state.user.uid);
  }

  function getReviewsForShop(shopId) {
    return state.reviews
      .filter((r) => r.shopId === shopId)
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  }

  function hasCompletedBookingFor(shopId) {
    return state.bookings.some(
      (b) => b.providerId === shopId && (b.status === 'CONFIRMED' || b.status === 'COMPLETED')
    );
  }

  function setCity(cityId) {
    if (state.cityId === cityId) return;
    state.cityId = cityId;
    const hoods = NEIGHBORHOODS[cityId] || [];
    state.filters = {
      category: null,
      onlyOpenNow: false,
      onlyOffersToday: false,
      onlyOpenData: false,
      onlySavedAgenda: false,
      searchQuery: '',
      originNeighborhood: hoods[0]?.name || '',
      destinationNeighborhood: hoods[1]?.name || ''
    };
    state.selectedMapShopId = null;
    state.aiBanner = null;
    notify();
  }

  function setTab(tab) {
    state.activeTab = tab;
    notify();
  }

  function updateFilters(patch) {
    state.filters = { ...state.filters, ...patch };
    notify();
  }

  function clearFilters() {
    const hoods = NEIGHBORHOODS[state.cityId] || [];
    state.filters = {
      category: null,
      onlyOpenNow: false,
      onlyOffersToday: false,
      onlyOpenData: false,
      onlySavedAgenda: false,
      searchQuery: '',
      originNeighborhood: hoods[0]?.name || '',
      destinationNeighborhood: hoods[1]?.name || ''
    };
    state.aiBanner = null;
    notify();
  }

  function toggleFactor(factorId) {
    if (state.activeFactors.includes(factorId)) {
      state.activeFactors = state.activeFactors.filter((id) => id !== factorId);
    } else {
      state.activeFactors = [...state.activeFactors, factorId];
    }
    notify();
  }

  function setAiBanner(banner) {
    state.aiBanner = banner;
    notify();
  }

  function setSelectedMapShop(shopId) {
    state.selectedMapShopId = shopId;
    notify();
  }

  function saveCommunityShop(shopInput) {
    const hood =
      findNeighborhood(shopInput.cityId || state.cityId, shopInput.neighborhood) ||
      NEIGHBORHOODS[shopInput.cityId || state.cityId][0];
    const jitter = () => (Math.random() - 0.5) * 0.004;

    if (shopInput.id) {
      // Edit existing shop (owner check!)
      state.communityShops = state.communityShops.map((s) =>
        s.id === shopInput.id && s.ownerId === state.user.uid
          ? { ...s, ...shopInput, updatedAt: Date.now() }
          : s
      );
      saveJson(STORAGE_KEYS.SHOPS, state.communityShops);
      notify();
      return shopInput.id;
    }

    const newShop = {
      id: `shop_${Date.now().toString(36)}`,
      ownerId: state.user.uid,
      cityId: shopInput.cityId || state.cityId,
      name: shopInput.name.trim(),
      tradeHeadline: shopInput.tradeHeadline.trim(),
      category: shopInput.category,
      modality: shopInput.modality || 'ON_SITE',
      neighborhood: hood.name,
      latitude: shopInput.latitude ?? hood.lat + jitter(),
      longitude: shopInput.longitude ?? hood.lng + jitter(),
      basePrice: Number(shopInput.basePrice || 5000),
      perKmRate: Number(shopInput.perKmRate || 0),
      vehicleType: shopInput.vehicleType || null,
      availableNow: true,
      published: true,
      openHour: Number(shopInput.openHour ?? 9),
      closeHour: Number(shopInput.closeHour ?? 20),
      dailyOfferTitle: shopInput.dailyOfferTitle?.trim() || null,
      dailyOfferDiscount: shopInput.dailyOfferDiscount?.trim() || null,
      featuredProducts: (shopInput.featuredProducts || []).slice(0, 5),
      firstPurchaseCoupon: shopInput.firstPurchaseCoupon?.trim() || null,
      claimedFromListingId: shopInput.claimedFromListingId || null,
      whatsappHandle: shopInput.whatsappHandle?.trim() || '',
      bio: shopInput.bio?.trim() || '',
      storefrontPhoto: shopInput.storefrontPhoto || null,
      createdAt: Date.now(),
      updatedAt: Date.now()
    };

    state.communityShops = [newShop, ...state.communityShops];
    saveJson(STORAGE_KEYS.SHOPS, state.communityShops);
    notify();
    return newShop.id;
  }

  function toggleShopAvailability(shopId) {
    state.communityShops = state.communityShops.map((s) =>
      s.id === shopId && s.ownerId === state.user.uid
        ? { ...s, availableNow: !s.availableNow, updatedAt: Date.now() }
        : s
    );
    saveJson(STORAGE_KEYS.SHOPS, state.communityShops);
    notify();
  }

  function deleteShop(shopId) {
    state.communityShops = state.communityShops.filter(
      (s) => !(s.id === shopId && s.ownerId === state.user.uid)
    );
    saveJson(STORAGE_KEYS.SHOPS, state.communityShops);
    notify();
  }

  function addBooking(bookingInput) {
    const record = {
      id: `bk_${Date.now().toString(36)}`,
      userId: state.user.uid,
      status: 'CONFIRMED',
      createdAt: Date.now(),
      ...bookingInput
    };
    state.bookings = [record, ...state.bookings];
    saveJson(STORAGE_KEYS.BOOKINGS, state.bookings);
    notify();
    return record;
  }

  function updateBookingStatus(bookingId, status) {
    state.bookings = state.bookings.map((b) =>
      b.id === bookingId ? { ...b, status, updatedAt: Date.now() } : b
    );
    saveJson(STORAGE_KEYS.BOOKINGS, state.bookings);
    notify();
  }

  function addReview({ shopId, shopName, cityId, rating, tags, comment }) {
    const verifiedPurchase = hasCompletedBookingFor(shopId);
    const review = {
      id: `rev_${Date.now().toString(36)}`,
      shopId,
      shopName,
      cityId,
      authorId: state.user.uid,
      authorName: state.user.displayName,
      rating: Number(rating),
      tags: tags.slice(0, 4),
      comment: comment.trim(),
      verifiedPurchase,
      published: true,
      createdAt: Date.now()
    };
    state.reviews = [review, ...state.reviews];
    saveJson(STORAGE_KEYS.REVIEWS, state.reviews);
    notify();
    return review;
  }

  function updateUserName(name) {
    const clean = name.trim().slice(0, 40) || 'Vecino Tester';
    state.user = { ...state.user, displayName: clean };
    saveJson(STORAGE_KEYS.USER, state.user);
    notify();
  }

  return {
    state,
    initialDeepLinkShopId,
    subscribe,
    getCityProviders,
    getFilteredProviders,
    getDailyOffers,
    getMyShops,
    getReviewsForShop,
    hasCompletedBookingFor,
    isSavedInAgenda,
    toggleSavedShop,
    setCity,
    setTab,
    updateFilters,
    clearFilters,
    toggleFactor,
    setAiBanner,
    setSelectedMapShop,
    saveCommunityShop,
    toggleShopAvailability,
    deleteShop,
    addBooking,
    updateBookingStatus,
    addReview,
    updateUserName
  };
}
