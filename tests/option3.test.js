// tests/option3.test.js
// Unit tests for Option 3: OpenDatasetAdapter, UserUploadAdapter, and FreshnessPolicy

const test = require('node:test');
const assert = require('node:assert');

const OpenDatasetAdapter = require('../src/adapters/open-dataset-adapter');
const UserUploadAdapter = require('../src/adapters/user-upload-adapter');
const { FreshnessPolicy } = require('../src/domain/freshness');
const { DatabaseManager } = require('../src/db/database');
const { runMigrations } = require('../src/db/migrate');
const { seedDataSources } = require('../src/db/seed');
const ParcelRepository = require('../src/services/parcel-repository');
const VersioningService = require('../src/services/versioning-service');

test('OpenDatasetAdapter loads GeoJSON + CSV and returns parcel feature without fake ownership', async () => {
  const adapter = new OpenDatasetAdapter();
  const res = await adapter.fetchParcel({ officialId: 'TN-PATTA-2026-KPM-215-2' });

  assert.strictEqual(res.sourceId, 'OPEN_GIS_DATASET');
  assert.strictEqual(res.geometry.type, 'Polygon');
  assert.strictEqual(res.data.state, 'TAMIL_NADU');
  assert.strictEqual(res.data.ownershipStatus, 'UNAVAILABLE_IN_OPEN_DATASET');
  assert.deepStrictEqual(res.data.owners, []);
  assert.strictEqual(res.data.openDatasetLayers.matchPrecision, 'PARCEL_FEATURE');
  assert.strictEqual(res.data.openDatasetLayers.lgdCodes.village, '629418');
  assert.strictEqual(res.data.openDatasetLayers.annualRainfallMm, 1150);
});

test('OpenDatasetAdapter falls back to VILLAGE_LAYER when survey number is unmapped', async () => {
  const adapter = new OpenDatasetAdapter();
  const res = await adapter.fetchParcel({
    state: 'Karnataka',
    district: 'Bangalore Rural',
    taluk: 'Nelamangala',
    village: 'Nidavanda',
    surveyNumber: '999'
  });

  assert.strictEqual(res.data.openDatasetLayers.matchPrecision, 'VILLAGE_LAYER');
  assert.strictEqual(res.geometry.type, 'Polygon');
  assert.strictEqual(res.data.openDatasetLayers.annualRainfallMm, 780);
  assert.strictEqual(res.data.openDatasetLayers.groundwaterStatus, 'Semi-Critical');
});

test('OpenDatasetAdapter supports runtime GeoJSON and CSV imports', async () => {
  const adapter = new OpenDatasetAdapter({ autoLoad: false });

  adapter.importGeoJson({
    type: 'FeatureCollection',
    features: [
      {
        type: 'Feature',
        properties: {
          officialId: 'TEST-GEO-1',
          state: 'Kerala',
          district: 'Ernakulam',
          taluk: 'Aluva',
          village: 'Chengamanad',
          surveyNumber: '12',
          hissa: '4',
          lulcClass: 'Plantation',
          soilType: 'Laterite'
        },
        geometry: {
          type: 'Polygon',
          coordinates: [[[76.35, 10.15], [76.36, 10.15], [76.36, 10.14], [76.35, 10.14], [76.35, 10.15]]]
        }
      }
    ]
  }, 'test.geojson');

  adapter.importCsv(
    'state,district,taluk,village,lgd_village_code,annual_rainfall_mm,groundwater_status\nKerala,Ernakulam,Aluva,Chengamanad,628100,2950,Safe\n',
    'test.csv'
  );

  const res = await adapter.fetchParcel({ officialId: 'TEST-GEO-1' });
  assert.strictEqual(res.data.landDetails.soilType, 'Laterite');
  assert.strictEqual(res.data.openDatasetLayers.annualRainfallMm, 2950);
  assert.strictEqual(res.data.openDatasetLayers.lgdCodes.village, '628100');
});

test('UserUploadAdapter enriches uploaded ownership record with open GIS layers and versions cleanly', async () => {
  const dbManager = new DatabaseManager({ path: ':memory:' });
  runMigrations(dbManager);
  seedDataSources(dbManager);

  const parcelRepo = new ParcelRepository(dbManager);
  const versioningService = new VersioningService({ parcelRepository: parcelRepo });
  const openAdapter = new OpenDatasetAdapter();
  const uploadAdapter = new UserUploadAdapter({
    openDatasetAdapter: openAdapter,
    persistToDisk: false
  });

  const reg1 = await uploadAdapter.registerUpload({
    officialId: 'TN-PATTA-2026-KPM-215-2',
    state: 'Tamil Nadu',
    district: 'Kancheepuram',
    taluk: 'Sriperumbudur',
    village: 'Oragadam',
    surveyNumber: '215',
    hissa: '2',
    owners: [{ name: 'Karthik Subramanian', khataNumber: 'PT-4409', sharePercentage: 100 }]
  });

  assert.strictEqual(reg1.fetchResult.rawMetadata.enrichedWithOpenDataset, true);
  assert.strictEqual(reg1.fetchResult.geometry.type, 'Polygon');
  assert.strictEqual(reg1.fetchResult.data.owners[0].name, 'Karthik Subramanian');

  const v1 = await versioningService.processFetchedData({
    parcelParams: reg1.parcelParams,
    fetchResult: reg1.fetchResult,
    actor: 'USER_UPLOAD'
  });
  assert.strictEqual(v1.outcome, 'INITIAL_VERSION_CREATED');
  assert.strictEqual(v1.sequenceNumber, 1);

  const reg2 = await uploadAdapter.registerUpload({
    officialId: 'TN-PATTA-2026-KPM-215-2',
    state: 'Tamil Nadu',
    district: 'Kancheepuram',
    taluk: 'Sriperumbudur',
    village: 'Oragadam',
    surveyNumber: '215',
    hissa: '2',
    owners: [
      { name: 'Karthik Subramanian', khataNumber: 'PT-4409', sharePercentage: 50 },
      { name: 'Priya Karthik', khataNumber: 'PT-4410', sharePercentage: 50 }
    ]
  });

  const v2 = await versioningService.processFetchedData({
    parcelParams: reg2.parcelParams,
    fetchResult: reg2.fetchResult,
    actor: 'USER_UPLOAD'
  });
  assert.strictEqual(v2.outcome, 'NEW_VERSION_CREATED');
  assert.strictEqual(v2.sequenceNumber, 2);
});

test('FreshnessPolicy attaches accurate disclaimers for OPEN_PUBLIC_DATASET and USER_UPLOADED', () => {
  const openEval = FreshnessPolicy.evaluate({
    lastVerifiedAt: new Date().toISOString(),
    sourceType: 'OPEN_PUBLIC_DATASET'
  });
  assert.ok(openEval.warnings.some(w => w.includes('does not include official legal ownership')));

  const uploadEval = FreshnessPolicy.evaluate({
    lastVerifiedAt: new Date().toISOString(),
    sourceType: 'USER_UPLOADED'
  });
  assert.ok(uploadEval.warnings.some(w => w.includes('unverified against official government cadastral authority')));
});
