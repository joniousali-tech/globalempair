const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_empire_001";
const BOB_UID = "bob_empire_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 1000);
}

function nowFuture() {
  return new Date(Date.now() + 120000);
}

function sampleProfile(uid, ts = nowPast()) {
  return {
    userId: uid,
    displayName: "Aurelius Vance",
    empireTitle: "Citizen",
    countryId: "usa",
    cityId: "New York",
    currencyCode: "USD",
    cashBalance: 10000.0,
    bankBalance: 5000.0,
    netWorth: 15000.0,
    monthlyIncome: 0.0,
    occupation: "Independent Analyst",
    employerId: "",
    employerName: "Self-Employed",
    salary: 0.0,
    educationLevel: "Bachelor",
    specialization: "Finance",
    skillFinance: 20,
    skillManagement: 15,
    skillTrade: 10,
    skillPolitics: 5,
    health: 95,
    energy: 90,
    hunger: 85,
    reputation: 100,
    creditScore: 700,
    politicalRole: "Citizen",
    governedCountryId: "",
    bankrupt: false,
    miningHashRate: 0,
    achievementsCount: 1,
    totalTicksSimulated: 0,
    lastSimulatedAt: ts,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any player or world collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("countries").get());
  await assertFails(unauthDb.collection("companies").get());
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID))
  );
});

test("Owner can create and update their profile; cross-user read/write & negative balance rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 12500.0,
      netWorth: 17500.0,
      updatedAt: nowPast(),
    })
  );

  // Negative cash exploit must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: -500.0,
      updatedAt: nowPast(),
    })
  );

  // Future timestamp manipulation must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: nowFuture(),
    })
  );

  // Bob cannot read or overwrite Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 9999999.0,
      updatedAt: nowPast(),
    })
  );
});

test("Immutable financial ledger allows create by owner and forbids update/delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();
  const ledgerRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("ledger")
    .doc("tx_001");

  await assertSucceeds(
    ledgerRef.set({
      userId: ALICE_UID,
      idempotencyKey: "idem_001",
      category: "STOCK_BUY",
      description: "Purchased 10 shares of APEX",
      amount: -1500.0,
      taxAmount: 15.0,
      balanceAfter: 8500.0,
      createdAt: ts,
    })
  );

  // Immutable: cannot tamper or delete
  await assertFails(ledgerRef.update({ amount: 50000.0 }));
  await assertFails(ledgerRef.delete());

  // Owner can list their own subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ledger").get()
  );
});

test("User-scoped subcollections (businesses, accounts, holdings, assets) enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("businesses")
      .doc("biz_1")
      .set({
        userId: ALICE_UID,
        publicCompanyId: "comp_1",
        name: "Vance Logistics",
        industry: "Logistics",
        countryId: "usa",
        cityId: "New York",
        cashReserve: 25000.0,
        revenuePerTick: 1200.0,
        expensesPerTick: 650.0,
        inventoryUnits: 120,
        warehouseCapacity: 500,
        branchesCount: 1,
        employeesCount: 8,
        avgSalary: 3200.0,
        debtAmount: 0.0,
        valuation: 60000.0,
        creditRating: "A",
        status: "ACTIVE",
        publiclyTraded: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("businesses").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("businesses")
      .doc("biz_1")
      .delete()
  );
});

test("Countries enforce economic guardrail bounds and governor permissions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("countries").doc("usa").set({
      name: "United States",
      code: "US",
      capital: "Washington, D.C.",
      currencyCode: "USD",
      fxToUsd: 1.0,
      populationMillions: 335.0,
      gdpBillions: 27360.0,
      inflationRate: 0.028,
      centralBankRate: 0.0475,
      incomeTaxRate: 0.22,
      corporateTaxRate: 0.21,
      salesTaxRate: 0.07,
      importTariffRate: 0.05,
      exportTariffRate: 0.02,
      publicDebtBillions: 33000.0,
      treasuryBalanceBillions: 4800.0,
      infrastructureScore: 88,
      portsCount: 42,
      airportsCount: 135,
      resources: ["Oil", "Gas", "Tech", "Agriculture"],
      industries: ["Technology", "Finance", "Energy", "Manufacturing"],
      cities: ["New York", "San Francisco", "Chicago", "Houston"],
      tradeAgreementWith: ["uk", "canada", "japan"],
      governorUserId: ALICE_UID,
      governorName: "Aurelius Vance",
      cabinetSummary: "Treasury: M. Chen | Trade: R. Hale",
      activeLaw: "Industrial Innovation Act",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Out-of-bounds destructive tax rate (95%) must be blocked
  await assertFails(
    aliceDb.collection("countries").doc("usa").update({
      corporateTaxRate: 0.95,
      updatedAt: nowPast(),
    })
  );

  // Non-governor cannot overwrite tax policy
  await assertFails(
    bobDb.collection("countries").doc("usa").update({
      corporateTaxRate: 0.05,
      updatedAt: nowPast(),
    })
  );

  // Leaderboard enforces self-only writes
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aurelius Vance",
      empireTitle: "Magnate",
      countryId: "usa",
      netWorth: 500000.0,
      monthlyIncome: 15000.0,
      companyValue: 250000.0,
      investmentReturnPct: 18.5,
      assetsValue: 120000.0,
      creditScore: 780,
      industrialOutput: 450,
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({ netWorth: 0.0 })
  );
});
