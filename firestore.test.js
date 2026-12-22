const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_123";
const MANAGER_UID = "manager_456";
const STRANGER_UID = "stranger_789";
const OWNER_EMAIL = "owner@pangadan.farm";
const MANAGER_EMAIL = "manager@pangadan.farm";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 2000);
}

async function seedFarmWithManager(farmId = "farm_1") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const t = nowPast();
    await ctx.firestore().collection("farms").doc(farmId).set({
      name: "Pangadan Farm",
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      ownerName: "Owner",
      managerEmails: [MANAGER_EMAIL],
      managerUids: [MANAGER_UID],
      memberUids: [OWNER_UID, MANAGER_UID],
      currency: "INR",
      defaultLanguage: "en",
      lowStockThreshold: 10,
      createdAt: t,
      updatedAt: t,
    });
  });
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write farms or subcollections", async () => {
  await seedFarmWithManager();
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("farms").doc("farm_1").get());
  await assertFails(db.collection("farms").get());
  await assertFails(db.collection("farms").doc("farm_1").collection("plots").get());
});

test("Owner can create farm workspace matching Kotlin payload; stranger cannot read", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const t = nowPast();
  await assertSucceeds(
    ownerDb.collection("farms").doc("farm_new").set({
      name: "Pangadan Farm",
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      ownerName: "Owner",
      managerEmails: [],
      managerUids: [],
      memberUids: [OWNER_UID],
      currency: "INR",
      defaultLanguage: "en",
      lowStockThreshold: 10,
      createdAt: t,
      updatedAt: t,
    })
  );

  const strangerDb = testEnv.authenticatedContext(STRANGER_UID, {
    email: "stranger@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(strangerDb.collection("farms").doc("farm_new").get());
  await assertFails(strangerDb.collection("farms").where("memberUids", "array-contains", OWNER_UID).get());
});

test("Invited manager with verified email can join; unverified email is rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const t = nowPast();
    await ctx.firestore().collection("farms").doc("farm_inv").set({
      name: "Pangadan Farm",
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      ownerName: "Owner",
      managerEmails: [MANAGER_EMAIL],
      managerUids: [],
      memberUids: [OWNER_UID],
      currency: "INR",
      defaultLanguage: "en",
      lowStockThreshold: 10,
      createdAt: t,
      updatedAt: t,
    });
  });

  const unverifiedDb = testEnv.authenticatedContext(MANAGER_UID, {
    email: MANAGER_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedDb.collection("farms").doc("farm_inv").update({
      managerUids: [MANAGER_UID],
      memberUids: [OWNER_UID, MANAGER_UID],
      updatedAt: nowPast(),
    })
  );

  const managerDb = testEnv.authenticatedContext(MANAGER_UID, {
    email: MANAGER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    managerDb.collection("farms").doc("farm_inv").update({
      managerUids: [MANAGER_UID],
      memberUids: [OWNER_UID, MANAGER_UID],
      updatedAt: nowPast(),
    })
  );
});

test("Ledger RBAC: Manager can create & edit, cannot delete; Owner can delete", async () => {
  await seedFarmWithManager();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const t = nowPast();

  const entryPayload = {
    ownerUid: OWNER_UID,
    memberUids: [OWNER_UID, MANAGER_UID],
    type: "SALE",
    category: "Banana Sales",
    partyName: "Local Market",
    date: "2026-12-21",
    subtotal: 12000,
    taxAmount: 0,
    totalAmount: 12000,
    paymentStatus: "PAID",
    linkedItemId: "",
    linkedItemName: "",
    quantity: 40,
    notes: "Nendran bunches",
    createdByUid: MANAGER_UID,
    createdAt: t,
    updatedAt: t,
  };

  await assertSucceeds(
    managerDb.collection("farms").doc("farm_1").collection("ledgerEntries").doc("e_1").set(entryPayload)
  );
  await assertSucceeds(
    managerDb.collection("farms").doc("farm_1").collection("ledgerEntries")
      .where("memberUids", "array-contains", MANAGER_UID).get()
  );
  await assertFails(
    managerDb.collection("farms").doc("farm_1").collection("ledgerEntries").doc("e_1").delete()
  );
  await assertSucceeds(
    ownerDb.collection("farms").doc("farm_1").collection("ledgerEntries").doc("e_1").delete()
  );
});

test("Payroll RBAC: Manager cannot self-approve payroll; Owner can approve", async () => {
  await seedFarmWithManager();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const t = nowPast();

  const runPayload = {
    ownerUid: OWNER_UID,
    memberUids: [OWNER_UID, MANAGER_UID],
    periodLabel: "Week 1",
    startDate: "2026-12-15",
    endDate: "2026-12-21",
    totalGross: 7000,
    totalOvertime: 500,
    totalAdvances: 1000,
    totalNet: 6500,
    workerCount: 2,
    status: "DRAFT",
    breakdownLines: ["Worker A: 5d"],
    notes: "",
    createdAt: t,
    updatedAt: t,
  };

  await assertSucceeds(
    managerDb.collection("farms").doc("farm_1").collection("payrollRuns").doc("pr_1").set(runPayload)
  );
  await assertFails(
    managerDb.collection("farms").doc("farm_1").collection("payrollRuns").doc("pr_1").update({
      status: "APPROVED",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    ownerDb.collection("farms").doc("farm_1").collection("payrollRuns").doc("pr_1").update({
      status: "APPROVED",
      updatedAt: nowPast(),
    })
  );
});

test("Audit logs are strictly immutable and role-verified", async () => {
  await seedFarmWithManager();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const t = nowPast();

  // Manager cannot spoof OWNER role
  await assertFails(
    managerDb.collection("farms").doc("farm_1").collection("auditLogs").doc("a_spoof").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID, MANAGER_UID],
      actorUid: MANAGER_UID,
      actorName: "Mgr",
      actorEmail: MANAGER_EMAIL,
      actorRole: "OWNER",
      action: "CREATE",
      module: "LEDGER",
      targetId: "e_1",
      summary: "Spoofed",
      changes: "test",
      timestamp: t,
    })
  );

  // Valid Owner audit entry succeeds
  await assertSucceeds(
    ownerDb.collection("farms").doc("farm_1").collection("auditLogs").doc("a_1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID, MANAGER_UID],
      actorUid: OWNER_UID,
      actorName: "Owner",
      actorEmail: OWNER_EMAIL,
      actorRole: "OWNER",
      action: "CREATE",
      module: "PLOTS",
      targetId: "p_1",
      summary: "Created plot",
      changes: "Nendran",
      timestamp: t,
    })
  );

  // Neither update nor delete is allowed even for Owner
  await assertFails(
    ownerDb.collection("farms").doc("farm_1").collection("auditLogs").doc("a_1").update({
      summary: "Tampered",
    })
  );
  await assertFails(
    ownerDb.collection("farms").doc("farm_1").collection("auditLogs").doc("a_1").delete()
  );

  // Owner queries by ownerUid; Manager queries by actorUid
  await assertSucceeds(
    ownerDb.collection("farms").doc("farm_1").collection("auditLogs")
      .where("ownerUid", "==", OWNER_UID).get()
  );
  await assertSucceeds(
    managerDb.collection("farms").doc("farm_1").collection("auditLogs")
      .where("actorUid", "==", MANAGER_UID).get()
  );
});

test("Rejects unexpected ghost fields and future timestamps", async () => {
  await seedFarmWithManager();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertFails(
    ownerDb.collection("farms").doc("farm_1").collection("plots").doc("p_bad").set({
      id: "p_bad",
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID, MANAGER_UID],
      name: "Plot A",
      variety: "Nendran",
      areaAcres: 2,
      plantedDate: "2026-01-01",
      stage: "PLANTING",
      bunchCount: 100,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: nowPast(),
    })
  );
});
