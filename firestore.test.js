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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAuraPayload(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    ownerId,
    authorName: "Lucía",
    title: "Seda de Arena",
    description: "Onda ASMR espacial 8D para sentir en las palmas",
    palette: "SOLARIS",
    soundProfile: "SOLARIS",
    spatialMode: "PENDULUM",
    visibility: "PUBLIC",
    frequencyHz: 432,
    binauralOffsetHz: 5.5,
    orbitSpeed: 0.45,
    intensity: 0.85,
    ringCount: 6,
    azimuthDeg: 45.0,
    distanceMeters: 1.2,
    locationLabel: "Mirador del Parque",
    asmrTexture: "SAND_BRUSH",
    asmrLevel: 0.72,
    asmrCloseness: 0.88,
    bodyPosture: "RECLINING",
    bodyZone: "HANDS",
    hapticsEnabled: true,
    sceneId: "TOKYO_CROSSING",
    sceneLevel: 0.78,
    sceneOpenness: 0.42,
    sceneDensity: 0.86,
    sceneAzimuthDeg: 20.0,
    portalHint: "Mira hacia la avenida nocturna con auriculares.",
    portalCode: "OA-7K4M9X",
    resonanceCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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

test("Usuario no autenticado no puede leer ni escribir perfiles o auras", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("auras").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("auras").doc("aura_1").set(validAuraPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Propietario puede crear y actualizar perfil; otros no pueden acceder", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Lucía",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Creador puede publicar aura ASMR con postura, zona corporal y código QR", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("auras").doc("aura_1").set(validAuraPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("auras").doc("aura_1").update({
      asmrTexture: "QUARTZ_SPARKS",
      bodyZone: "CROWN",
      bodyPosture: "LYING_DOWN",
      sceneId: "TEOTIHUACAN",
      sceneOpenness: 0.96,
      sceneDensity: 0.28,
      sceneAzimuthDeg: 180.0,
      portalHint: "Ideal en espacio despejado mirando al frente.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rechazar textura ASMR inválida, escenario inválido, rangos inválidos y código QR inválido
  await assertFails(
    aliceDb.collection("auras").doc("aura_bad_asmr").set(
      validAuraPayload(ALICE_UID, { asmrTexture: "FAKE_SOUND" })
    )
  );
  await assertFails(
    aliceDb.collection("auras").doc("aura_bad_scene").set(
      validAuraPayload(ALICE_UID, { sceneId: "MARS" })
    )
  );
  await assertFails(
    aliceDb.collection("auras").doc("aura_bad_openness").set(
      validAuraPayload(ALICE_UID, { sceneOpenness: 1.5 })
    )
  );
  await assertFails(
    aliceDb.collection("auras").doc("aura_bad_density").set(
      validAuraPayload(ALICE_UID, { sceneDensity: -0.1 })
    )
  );
  await assertFails(
    aliceDb.collection("auras").doc("aura_bad_hint").set(
      validAuraPayload(ALICE_UID, { portalHint: "x".repeat(121) })
    )
  );
  await assertFails(
    aliceDb.collection("auras").doc("aura_bad_qr").set(
      validAuraPayload(ALICE_UID, { portalCode: "invalid lowercase!" })
    )
  );
});

test("Consulta de portal QR público está alineada con reglas", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("auras").doc("pub_qr").set(
      validAuraPayload(ALICE_UID, { visibility: "PUBLIC", portalCode: "OA-QRTEST" })
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("auras")
      .where("visibility", "==", "PUBLIC")
      .where("portalCode", "==", "OA-QRTEST")
      .get()
  );
  await assertFails(
    bobDb.collection("auras").where("portalCode", "==", "OA-QRTEST").get()
  );
});

test("Bandeja recibidas A->B (QR) está aislada por usuario", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("received_auras").doc("pub_qr").set({
      auraId: "pub_qr",
      portalCode: "OA-QRTEST",
      title: "Seda de Arena",
      authorName: "Lucía",
      palette: "SOLARIS",
      frequencyHz: 432,
      asmrTexture: "SAND_BRUSH",
      bodyPosture: "RECLINING",
      bodyZone: "HANDS",
      sceneId: "TOKYO_CROSSING",
      note: "Pruébala en el sillón",
      createdAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("received_auras").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("received_auras").get());
});

test("Comunidad puede resonar (+1/-1) en auras públicas pero no editar ni borrar", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("auras").doc("pub_1").set(validAuraPayload(ALICE_UID));
  });
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(
    bobDb.collection("auras").doc("pub_1").update({
      resonanceCount: 1,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("auras").doc("pub_1").update({
      title: "Hack",
      updatedAt: now,
    })
  );
});
