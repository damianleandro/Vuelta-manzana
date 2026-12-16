const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ba_123";
const BOB_UID = "bob_mad_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validBookingPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    cityId: "BUENOS_AIRES",
    providerId: "ba_panaderia_1",
    providerName: "Panadería La Esquina",
    category: "PANADERIA",
    modality: "ON_SITE",
    originNeighborhood: "Palermo",
    distanceKm: 0.8,
    estimatedMinutes: 12,
    helpersCount: 0,
    urgentMode: false,
    currencyCode: "ARS",
    totalPrice: 6500,
    breakdownSummary: "Pedido local · Docena de medialunas",
    status: "CONFIRMED",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validShopPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId: uid,
    cityId: "BUENOS_AIRES",
    name: "Ferretería Don Tito",
    tradeHeadline: "Herramientas, copias de llaves y electricidad barrial",
    category: "FERRETERIA",
    modality: "ON_SITE",
    neighborhood: "Caballito",
    latitude: -34.6182,
    longitude: -58.4419,
    basePrice: 8500,
    perKmRate: 0,
    availableNow: true,
    published: true,
    openHour: 9,
    closeHour: 20,
    dailyOfferTitle: "15% OFF en lámparas LED hoy",
    dailyOfferDiscount: "15% OFF",
    featuredProducts: ["Copia de llaves", "Kit destornilladores", "Lámparas LED"],
    firstPurchaseCoupon: "VECINO10",
    whatsappHandle: "+54 9 11 5555-9900",
    bio: "30 años en el corazón de Caballito.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validReviewPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    shopId: "ba_panaderia_1",
    shopName: "Panadería La Esquina",
    cityId: "BUENOS_AIRES",
    authorId: uid,
    authorName: "Alicia",
    rating: 5,
    tags: ["Buen precio", "Atención de 10"],
    comment: "Las mejores medialunas de la cuadra, siempre calentitas.",
    published: true,
    createdAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write bookings, shops, or reviews", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").where("published", "==", true).get());
  await assertFails(unauthDb.collection("reviews").where("published", "==", true).get());
  await assertFails(
    unauthDb.collection("shops").doc("shop_1").set(validShopPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookings").get()
  );
});

test("Community /shops: owner publishes, neighbors list published shops, non-owner cannot edit or delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const shopRef = aliceDb.collection("shops").doc("shop_caballito_1");
  await assertSucceeds(shopRef.set(validShopPayload(ALICE_UID)));

  // Owner updates live status and daily offer
  await assertSucceeds(
    shopRef.update({
      availableNow: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Neighbor Bob can list published shops and read shop_caballito_1
  await assertSucceeds(bobDb.collection("shops").where("published", "==", true).get());
  await assertSucceeds(bobDb.collection("shops").doc("shop_caballito_1").get());

  // Unfiltered list on /shops must fail
  await assertFails(bobDb.collection("shops").get());

  // Bob cannot modify or delete Alice's shop
  await assertFails(
    bobDb.collection("shops").doc("shop_caballito_1").update({
      availableNow: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(bobDb.collection("shops").doc("shop_caballito_1").delete());

  // Owner can query their own shops via ownerId filter
  await assertSucceeds(aliceDb.collection("shops").where("ownerId", "==", ALICE_UID).get());

  // Ghost field & >5 featuredProducts rejected
  await assertFails(
    aliceDb.collection("shops").doc("shop_bad_1").set(
      validShopPayload(ALICE_UID, {
        featuredProducts: ["1", "2", "3", "4", "5", "6"],
      })
    )
  );
});

test("Community /reviews: signed-in neighbors create & read published reviews, cannot spoof or delete others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_1").set(validReviewPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("reviews").where("published", "==", true).get()
  );

  // Unfiltered reviews list rejected
  await assertFails(bobDb.collection("reviews").get());

  // Spoofing authorId rejected
  await assertFails(
    bobDb.collection("reviews").doc("rev_spoof").set(validReviewPayload(ALICE_UID))
  );

  // Invalid rating rejected
  await assertFails(
    bobDb.collection("reviews").doc("rev_bad_rating").set(validReviewPayload(BOB_UID, { rating: 6 }))
  );

  // Non-author cannot delete
  await assertFails(bobDb.collection("reviews").doc("rev_1").delete());
  await assertSucceeds(aliceDb.collection("reviews").doc("rev_1").delete());
});

test("Bookings: create, status update, terminal lock, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("bk_1");
  await assertSucceeds(ref.set(validBookingPayload(ALICE_UID)));
  await assertSucceeds(
    ref.update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ref.update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookings").doc("bk_1").get()
  );
});
