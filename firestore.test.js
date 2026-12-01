const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_abogada_py";
const BOB_UID = "bob_estudiante_py";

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

test("Usuario no autenticado no puede leer ni escribir datos de usuarios", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      titulo: "Acceso no autorizado",
      categoria: "TAREA",
      fuero: "CIVIL",
      dueEpochMillis: Date.now(),
      completedFlag: false,
      voiceCreatedFlag: true,
      calendarSyncedFlag: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Propietaria puede crear y actualizar perfil, expediente, tarea, hilo de chat y cita", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Dra. Alicia Benítez",
      email: "alicia@lexiapy.com",
      role: "ABOGADO",
      matriculaCsj: "CSJ-45120",
      biometricLockEnabled: true,
      themeMode: "DARK",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_01").set({
      userId: ALICE_UID,
      expedienteNumero: "2026-0412/CIV",
      caratula: "Pérez c/ Constructora del Este S.A. s/ Cumplimiento de Contrato",
      fuero: "CIVIL",
      juzgado: "Juzgado de 1ra Instancia en lo Civil y Comercial 4to Turno",
      circunscripcion: "Capital (Asunción)",
      estado: "EN_TRAMITE",
      encryptedNotes: "v1:gcm:base64ciphertext==",
      e2eProtected: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_01").set({
      userId: ALICE_UID,
      titulo: "Contestar traslado de excepción",
      detalle: "Plazo perentorio de 6 días hábiles Art. 224 CPC",
      categoria: "PLAZO",
      fuero: "CIVIL",
      dueEpochMillis: Date.now() + 86400000,
      completedFlag: false,
      voiceCreatedFlag: true,
      calendarSyncedFlag: true,
      caseId: "case_01",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_01").update({
      completedFlag: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_threads").doc("thread_01").set({
      userId: ALICE_UID,
      titulo: "Consulta prescripción laboral",
      legalScope: "Código del Trabajo (Ley 213/93)",
      contextSummary: "Análisis de Art. 399 CT sobre prescripción anual.",
      messageCount: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users").doc(ALICE_UID)
      .collection("chat_threads").doc("thread_01")
      .collection("messages").doc("msg_01")
      .set({
        userId: ALICE_UID,
        sender: "MODEL",
        text: "Conforme al Art. 399 del Código del Trabajo...",
        modelUsed: "gemini-4-hydrogen",
        citations: ["Art. 399 Ley 213/93 - BACN"],
        verifiedFlag: true,
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_citations").doc("cit_01").set({
      userId: ALICE_UID,
      leyNumero: "Ley N° 1183/85",
      articulo: "Art. 715",
      fuero: "CIVIL",
      resumen: "Fuerza obligatoria de los contratos entre las partes.",
      sourceUrl: "https://www.bacn.gov.py/leyes-paraguayas",
      createdAt: now,
    })
  );

  // List queries matching Kotlin repositories
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cases").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chat_threads").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_citations").get());
});

test("Aislamiento entre usuarios y rechazo de campos fantasma / timestamps manipulados", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_priv").set({
      userId: ALICE_UID,
      expedienteNumero: "99/2026",
      caratula: "Causa Reservada",
      fuero: "PENAL",
      juzgado: "Juzgado Penal de Garantías N° 2",
      circunscripcion: "Central",
      estado: "ACTIVO",
      e2eProtected: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob no puede leer ni modificar datos de Alicia
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_priv").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cases").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_priv").update({
    caratula: "Secuestrado",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Rechazar campo fantasma `id` (Shadow Update / @DocumentId conflict)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("bad_task").set({
      id: "bad_task",
      userId: ALICE_UID,
      titulo: "Campo id prohibido",
      categoria: "TAREA",
      fuero: "GENERAL",
      dueEpochMillis: Date.now(),
      completedFlag: false,
      voiceCreatedFlag: false,
      calendarSyncedFlag: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Rechazar timestamp futuro manipulado
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("future_task").set({
      userId: ALICE_UID,
      titulo: "Timestamp futuro",
      categoria: "TAREA",
      fuero: "GENERAL",
      dueEpochMillis: Date.now(),
      completedFlag: false,
      voiceCreatedFlag: false,
      calendarSyncedFlag: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
