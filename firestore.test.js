const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function buildMenuPayload(userId, now = new Date(Date.now() - 2000)) {
  return {
    userId,
    title: "Menu Kafe Pagi",
    description: "Menu kopi dan roti pilihan",
    accessLink: "https://menuku.id/kafe-pagi",
    themeTag: "WARM",
    createdAt: now,
    updatedAt: now,
  };
}

function buildItemPayload(userId, menuId, now = new Date(Date.now() - 2000)) {
  return {
    userId,
    menuId,
    name: "Kopi Susu Gula Aren",
    description: "Espresso double shot dengan gula aren organik",
    category: "Minuman",
    priceLabel: "Rp 24.000",
    accessLink: "https://menuku.id/order/kopi-susu",
    available: true,
    sortOrder: 1,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot list, read, or write menus or items", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("menus").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_1").set(buildMenuPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_1").collection("items").get()
  );
});

test("Owner can create, list, update, and delete menus with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const menuRef = aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_1");

  await assertSucceeds(menuRef.set(buildMenuPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("menus").get());

  // Partial update preserving userId & createdAt
  await assertSucceeds(
    menuRef.update({
      title: "Menu Kafe Sore",
      description: "Update sore hari",
      accessLink: "https://menuku.id/sore",
      themeTag: "FRESH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    menuRef.update({
      title: "Menu Hack",
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    menuRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid themeTag
  await assertFails(
    menuRef.update({
      themeTag: "INVALID_THEME",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_2").set({
      id: "menu_2",
      ...buildMenuPayload(ALICE_UID),
    })
  );

  await assertSucceeds(menuRef.delete());
});

test("Owner can create, list, update, toggle availability, and delete menu items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const menuRef = aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_1");
  await assertSucceeds(menuRef.set(buildMenuPayload(ALICE_UID)));

  const itemsCol = menuRef.collection("items");
  const itemRef = itemsCol.doc("item_1");

  await assertSucceeds(itemRef.set(buildItemPayload(ALICE_UID, "menu_1")));
  await assertSucceeds(itemsCol.get());

  // Action 1: Full editable fields update
  await assertSucceeds(
    itemRef.update({
      name: "Es Kopi Susu",
      description: "Dingin segar",
      category: "Minuman",
      priceLabel: "Rp 26.000",
      accessLink: "https://menuku.id/es-kopi",
      available: false,
      sortOrder: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Availability-only toggle
  await assertSucceeds(
    itemRef.update({
      available: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject orphaned item creation when parent menu does not exist
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("missing_menu")
      .collection("items").doc("orphan_1").set(buildItemPayload(ALICE_UID, "missing_menu"))
  );

  // Reject future timestamp (> request.time)
  await assertFails(
    itemsCol.doc("item_future").set(buildItemPayload(ALICE_UID, "menu_1", new Date(Date.now() + 60000)))
  );

  // Reject oversized title (> 100 chars)
  await assertFails(
    itemRef.update({
      name: "A".repeat(101),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(itemRef.delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's menus or items", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_1").set(buildMenuPayload(ALICE_UID));
    await adminDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_1")
      .collection("items").doc("item_1").set(buildItemPayload(ALICE_UID, "menu_1"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceMenus = bobDb.collection("users").doc(ALICE_UID).collection("menus");
  const aliceItem = aliceMenus.doc("menu_1").collection("items").doc("item_1");

  await assertFails(aliceMenus.get());
  await assertFails(aliceMenus.doc("menu_1").get());
  await assertFails(aliceMenus.doc("menu_1").update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceMenus.doc("menu_1").delete());
  await assertFails(aliceMenus.doc("menu_1").collection("items").get());
  await assertFails(aliceItem.get());
  await assertFails(aliceItem.update({ available: false, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceItem.delete());
});
