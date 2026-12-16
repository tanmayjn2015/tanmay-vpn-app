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
    killSwitchEnabled: false,
    dnsLeakProtectionEnabled: true,
    ipv6LeakGuardEnabled: true,
    autoConnectOnLaunch: false,
    mtuSize: 1400,
    favoriteServerIds: ["in-mum-01", "us-sjc-01"],
    bypassedPackages: ["com.example.bank"],
    customBlockedDomains: ["tracker.bad.example"],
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
    activeProtectionsCount: 6,
    totalProtectionsCount: 6,
    wifiConnected: true,
    vpnActive: true,
    internetValidated: true,
    captivePortal: false,
    underlyingDnsLabel: "9.9.9.9",
    statusMessage: "Encrypted tunnel & Quad9 DNS Shield active.",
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
});

test("User profile: owner create, partial update, optional email omission, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create without optional email (filtered null) succeeds
  const noEmailProfile = validUserPayload(ALICE_UID, created);
  delete noEmailProfile.email;
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(noEmailProfile));

  // Owner get succeeds; listing /users is denied
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "ultra",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update on subscriptionTier & billingCycle succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "pro",
      billingCycle: "annual",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update on designTheme succeeds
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

  // Shadow/ghost field injection rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable userId mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid subscription tier rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "enterprise_free",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp rejected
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

  // Cross-user get/list/update denied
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

  // Valid partial updates matching repository methods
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
      favoriteServerIds: ["in-mum-01", "ch-zrh-01"],
      bypassedPackages: [],
      customBlockedDomains: ["ads.example.com"],
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Out-of-bounds MTU rejected
  await assertFails(
    configRef.update({
      mtuSize: 9000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Invalid protocol enum rejected
  await assertFails(
    configRef.update({
      protocol: "PPTP",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // @DocumentId `id` field must NOT be present on config document
  const withId = validVpnConfigPayload(ALICE_UID);
  withId.id = "vpn_settings_2";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("config").doc("vpn_settings_2").set(withId)
  );
});

test("Security Audits subcollection: owner create/list/delete and empty list allowed without existing() error", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty collection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("securityAudits").get()
  );

  // Create audit snapshot
  const auditRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("securityAudits")
    .doc("audit_001");
  await assertSucceeds(auditRef.set(validSecurityAuditPayload(ALICE_UID)));

  // List & orderBy query succeeds for owner
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("securityAudits")
      .orderBy("createdAt", "desc")
      .limit(10)
      .get()
  );

  // Cross-user list & get denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("securityAudits").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("securityAudits").doc("audit_001").get()
  );

  // Invalid score > 100 denied
  const badScoreAudit = validSecurityAuditPayload(ALICE_UID);
  badScoreAudit.securityScore = 150;
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("securityAudits").doc("audit_bad").set(badScoreAudit)
  );

  // Owner delete succeeds
  await assertSucceeds(auditRef.delete());
});
