const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Tanmay",
    email: "tanmay@example.com",
    subscriptionTier: "free",
    billingCycle: "monthly",
    designTheme: "premium_neon",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validVpnConfigPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    selectedServerId: "in-mum-01",
    protocol: "DNS_SHIELD",
    dnsResolver: "quad9",
    malwareShieldEnabled: true,
    adTrackerBlockerEnabled: true,
    phishingGuardEnabled: true,
    cryptoMinerGuardEnabled: true,
    socialTrackerBlockerEnabled: false,
    familySafeFilterEnabled: false,
    dohEncryptedDnsEnabled: true,
    killSwitchEnabled: false,
    dnsLeakProtectionEnabled: true,
    ipv6LeakGuardEnabled: true,
    autoConnectOnLaunch: false,
    mtuSize: 1400,
    favoriteServerIds: ["in-mum-01", "us-sjc-01"],
    bypassedPackages: ["com.example.bank"],
    customBlockedDomains: ["tracker.bad.example"],
    customAllowedDomains: ["trusted.example.com"],
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validSecurityAuditPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    transportLabel: "Wi-Fi",
    interfaceName: "wlan0",
    securityScore: 95,
    activeProtectionsCount: 8,
    totalProtectionsCount: 10,
    wifiConnected: true,
    vpnActive: true,
    internetValidated: true,
    captivePortal: false,
    underlyingDnsLabel: "9.9.9.9",
    statusMessage: "Encrypted tunnel & Quad9 DoH Shield active.",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validSpeedBenchmarkPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    downloadMbps: 148.6,
    latencyMs: 19,
    jitterMs: 3,
    serverLabel: "India • Mumbai",
    protocol: "DNS_SHIELD",
    endpointLabel: "Cloudflare Edge (443)",
    createdAt: timestamp,
    updatedAt: timestamp,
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("config").doc("vpn_settings").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("securityAudits").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("speedTests").get()
  );
});

test("User profile: owner create, partial update, optional email omission, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const noEmailProfile = validUserPayload(ALICE_UID, created);
  delete noEmailProfile.email;
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(noEmailProfile));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "ultra",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "pro",
      billingCycle: "annual",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      designTheme: "cyber_cobalt",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User profile: rejects shadow fields, immutable mutation, invalid enum, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, created))
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "enterprise_free",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      designTheme: "tactical_amber",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("VPN Config subcollection: owner CRUD, partial updates, bounds, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const configRef = aliceDb.collection("users").doc(ALICE_UID).collection("config").doc("vpn_settings");

  await assertSucceeds(configRef.set(validVpnConfigPayload(ALICE_UID)));
  await assertSucceeds(configRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("config").get());

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("config").doc("vpn_settings").get()
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("config").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("config").doc("vpn_settings").update({
      killSwitchEnabled: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    configRef.update({
      selectedServerId: "ch-zrh-01",
      dnsResolver: "cloudflare",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    configRef.update({
      protocol: "WIREGUARD",
      mtuSize: 1280,
      autoConnectOnLaunch: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    configRef.update({
      cryptoMinerGuardEnabled: false,
      socialTrackerBlockerEnabled: true,
      familySafeFilterEnabled: true,
      dohEncryptedDnsEnabled: true,
      updatedAt: new Date(Date.now() - 350),
    })
  );
  await assertSucceeds(
    configRef.update({
      favoriteServerIds: ["in-mum-01", "ch-zrh-01"],
      bypassedPackages: [],
      customBlockedDomains: ["ads.example.com"],
      customAllowedDomains: ["safe.example.com"],
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertFails(
    configRef.update({
      mtuSize: 9000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    configRef.update({
      protocol: "PPTP",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  const withId = validVpnConfigPayload(ALICE_UID);
  withId.id = "vpn_settings_2";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("config").doc("vpn_settings_2").set(withId)
  );
});

test("Security Audits subcollection: owner create/list/delete and empty list allowed without existing() error", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("securityAudits").get()
  );

  const auditRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("securityAudits")
    .doc("audit_001");
  await assertSucceeds(auditRef.set(validSecurityAuditPayload(ALICE_UID)));

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("securityAudits")
      .orderBy("createdAt", "desc")
      .limit(10)
      .get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("securityAudits").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("securityAudits").doc("audit_001").get()
  );

  const badScoreAudit = validSecurityAuditPayload(ALICE_UID);
  badScoreAudit.securityScore = 150;
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("securityAudits").doc("audit_bad").set(badScoreAudit)
  );

  await assertSucceeds(auditRef.delete());
});

test("Speed Tests subcollection: owner create/list/delete, immutability, bounds, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("speedTests").get()
  );

  const testRef = aliceDb.collection("users").doc(ALICE_UID).collection("speedTests").doc("speed_001");
  await assertSucceeds(testRef.set(validSpeedBenchmarkPayload(ALICE_UID)));

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("speedTests")
      .orderBy("createdAt", "desc")
      .limit(10)
      .get()
  );

  // Immutable update denied
  await assertFails(
    testRef.update({
      downloadMbps: 999.0,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("speedTests").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("speedTests").doc("speed_001").delete()
  );

  // Out-of-bounds latency rejected
  const badSpeed = validSpeedBenchmarkPayload(ALICE_UID);
  badSpeed.latencyMs = 0;
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("speedTests").doc("speed_bad").set(badSpeed)
  );

  await assertSucceeds(testRef.delete());
});
