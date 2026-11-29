// tests/option3-api.test.js
// End-to-end HTTP API tests for Option 3 (datasets, GeoJSON import, user upload, AUTO_OPTION3 lookup)

const test = require('node:test');
const assert = require('node:assert');
const os = require('node:os');
const path = require('node:path');
const fs = require('node:fs');

const { createApp } = require('../src/api/server');
const { DatabaseManager } = require('../src/db/database');
const { runMigrations } = require('../src/db/migrate');
const { seedDataSources } = require('../src/db/seed');
const { SourceAdapterRegistry } = require('../src/adapters');
const OpenDatasetAdapter = require('../src/adapters/open-dataset-adapter');
const UserUploadAdapter = require('../src/adapters/user-upload-adapter');
const MockCadastralAdapter = require('../src/adapters/mock-cadastral-adapter');

async function setupOption3ApiServer() {
  const dbManager = new DatabaseManager({ path: ':memory:' });
  runMigrations(dbManager);
  seedDataSources(dbManager);

  const registry = new SourceAdapterRegistry();
  const openAdapter = new OpenDatasetAdapter();
  const tmpUploadFile = path.join(os.tmpdir(), `green-uploads-${Date.now()}-${Math.random()}.json`);
  const uploadAdapter = new UserUploadAdapter({
    openDatasetAdapter: openAdapter,
    storagePath: tmpUploadFile,
    persistToDisk: true
  });
  registry.register(openAdapter);
  registry.register(uploadAdapter);
  registry.register(new MockCadastralAdapter());

  const app = createApp({ dbManager, adapterRegistry: registry });
  app.syncWorker.start();

  await new Promise(resolve => {
    app.server.listen(0, '127.0.0.1', resolve);
  });

  const address = app.server.address();
  const baseUrl = `http://127.0.0.1:${address.port}`;

  return {
    app,
    baseUrl,
    close: async () => {
      app.syncWorker.stop();
      app.server.closeAllConnections?.();
      await new Promise(r => app.server.close(r));
      if (fs.existsSync(tmpUploadFile)) {
        fs.unlinkSync(tmpUploadFile);
      }
    }
  };
}

test('GET /api/v1/datasets and POST /api/v1/datasets/import expose and extend open GIS layers', async () => {
  const env = await setupOption3ApiServer();

  const res = await fetch(`${env.baseUrl}/api/v1/datasets`);
  assert.strictEqual(res.status, 200);
  const body = await res.json();
  assert.ok(body.openDataset.parcelFeatureCount >= 3);

  const importRes = await fetch(`${env.baseUrl}/api/v1/datasets/import`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      format: 'geojson',
      label: 'bhuvan-sample.geojson',
      data: {
        type: 'FeatureCollection',
        features: [
          {
            type: 'Feature',
            properties: {
              officialId: 'AP-ADANGAL-2026-GNT-10-1',
              state: 'Andhra Pradesh',
              district: 'Guntur',
              taluk: 'Mangalagiri',
              village: 'Navuluru',
              surveyNumber: '10',
              hissa: '1',
              lulcClass: 'Irrigated Cropland',
              soilType: 'Black Cotton Soil'
            },
            geometry: {
              type: 'Polygon',
              coordinates: [[[80.56, 16.43], [80.57, 16.43], [80.57, 16.42], [80.56, 16.42], [80.56, 16.43]]]
            }
          }
        ]
      }
    })
  });

  assert.strictEqual(importRes.status, 200);
  const imported = await importRes.json();
  assert.strictEqual(imported.status, 'DATASET_IMPORTED');
  assert.strictEqual(imported.importedFeatures, 1);

  // Lookup imported open-dataset parcel via AUTO_OPTION3
  const lookupRes = await fetch(`${env.baseUrl}/api/v1/parcels/lookup`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      officialId: 'AP-ADANGAL-2026-GNT-10-1',
      sourceId: 'AUTO_OPTION3'
    })
  });
  assert.strictEqual(lookupRes.status, 202);

  await new Promise(r => setTimeout(r, 150));

  const parcelRes = await fetch(`${env.baseUrl}/api/v1/parcels/${encodeURIComponent('OFFICIAL:AP-ADANGAL-2026-GNT-10-1')}`);
  assert.strictEqual(parcelRes.status, 200);
  const parcelData = await parcelRes.json();
  assert.strictEqual(parcelData.latestVersion.source.id, 'OPEN_GIS_DATASET');
  assert.strictEqual(parcelData.parcel.geometry.type, 'Polygon');

  await env.close();
});

test('POST /api/v1/records/upload stores user ownership record enriched with open dataset geometry', async () => {
  const env = await setupOption3ApiServer();

  const uploadRes = await fetch(`${env.baseUrl}/api/v1/records/upload`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      officialId: 'TN-PATTA-2026-KPM-215-2',
      state: 'Tamil Nadu',
      district: 'Kancheepuram',
      taluk: 'Sriperumbudur',
      village: 'Oragadam',
      surveyNumber: '215',
      hissa: '2',
      owners: [{ name: 'Meenakshi Sundaram', khataNumber: 'PT-101', sharePercentage: 100 }]
    })
  });

  assert.strictEqual(uploadRes.status, 201);
  const uploadData = await uploadRes.json();
  assert.strictEqual(uploadData.status, 'UPLOADED_AND_VERSIONED');
  assert.strictEqual(uploadData.enrichedWithOpenDataset, true);

  const getRes = await fetch(`${env.baseUrl}/api/v1/parcels/${encodeURIComponent(uploadData.parcelId)}`);
  assert.strictEqual(getRes.status, 200);
  const record = await getRes.json();
  assert.strictEqual(record.latestVersion.source.id, 'USER_UPLOADED_RECORD');
  assert.strictEqual(record.latestVersion.data.owners[0].name, 'Meenakshi Sundaram');
  assert.strictEqual(record.parcel.geometry.type, 'Polygon');

  await env.close();
});
