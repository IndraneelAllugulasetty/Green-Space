// src/adapters/open-dataset-adapter.js
// Open Public Dataset Adapter for GeoJSON & CSV layers (Bhuvan LULC, data.gov.in LGD/Soil, OSM boundaries)
// NOTE: Public datasets supply spatial, soil, administrative, and land-use layers only (never legal ownership).

const fs = require('node:fs');
const path = require('node:path');
const { DataSourceAdapter, SourceError } = require('./source-adapter');
const ParcelIdentity = require('../domain/parcel-identity');

function parseCsvLine(line) {
  const result = [];
  let current = '';
  let inQuotes = false;

  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (ch === '"') {
      if (inQuotes && line[i + 1] === '"') {
        current += '"';
        i++;
      } else {
        inQuotes = !inQuotes;
      }
    } else if (ch === ',' && !inQuotes) {
      result.push(current.trim());
      current = '';
    } else {
      current += ch;
    }
  }
  result.push(current.trim());
  return result;
}

function parseCsvText(csvText) {
  const lines = String(csvText || '')
    .split(/\r?\n/)
    .map(l => l.trim())
    .filter(Boolean);

  if (lines.length < 2) return [];
  const headers = parseCsvLine(lines[0]);
  const rows = [];

  for (let i = 1; i < lines.length; i++) {
    const values = parseCsvLine(lines[i]);
    const row = {};
    headers.forEach((h, idx) => {
      row[h] = values[idx] ?? '';
    });
    rows.push(row);
  }
  return rows;
}

class OpenDatasetAdapter extends DataSourceAdapter {
  constructor(config = {}) {
    super({
      id: config.id || 'OPEN_GIS_DATASET',
      name: config.name || 'Open Public GIS & Land-Use Datasets (OSM / data.gov.in / Bhuvan Schema)',
      sourceType: 'OPEN_PUBLIC_DATASET',
      isEnabled: config.isEnabled ?? true
    });

    this.datasetsDir = config.datasetsDir || path.resolve(__dirname, '../../data/datasets');
    this.parcelFeatures = new Map();
    this.officialIndex = new Map();
    this.villageLayers = new Map();
    this.villageCsvLayers = new Map();
    this.loadedFiles = [];

    if (config.autoLoad !== false) {
      this.loadFromDirectory(this.datasetsDir);
    }
  }

  static buildHierarchyKey(params) {
    const state = ParcelIdentity.cleanToken(params.state);
    const district = ParcelIdentity.cleanToken(params.district);
    const taluk = ParcelIdentity.cleanToken(params.taluk);
    const village = ParcelIdentity.cleanToken(params.village);
    const survey = ParcelIdentity.cleanSurveyNumber(params.surveyNumber || '');
    const hissa = ParcelIdentity.cleanSurveyNumber(params.hissa || 'MAIN');
    return `${state}:${district}:${taluk}:${village}:${survey}:${hissa}`;
  }

  static buildVillageKey(params) {
    const state = ParcelIdentity.cleanToken(params.state);
    const district = ParcelIdentity.cleanToken(params.district);
    const taluk = ParcelIdentity.cleanToken(params.taluk);
    const village = ParcelIdentity.cleanToken(params.village);
    return `${state}:${district}:${taluk}:${village}`;
  }

  loadFromDirectory(dirPath) {
    if (!dirPath || !fs.existsSync(dirPath)) {
      return { loaded: 0 };
    }

    const entries = fs.readdirSync(dirPath).sort();
    let count = 0;

    for (const file of entries) {
      const fullPath = path.join(dirPath, file);
      if (!fs.statSync(fullPath).isFile()) continue;

      const ext = path.extname(file).toLowerCase();
      if (ext === '.geojson' || ext === '.json') {
        const raw = fs.readFileSync(fullPath, 'utf8');
        const parsed = JSON.parse(raw);
        if (parsed && parsed.type === 'FeatureCollection' && Array.isArray(parsed.features)) {
          this.importGeoJson(parsed, file);
          count++;
        }
      } else if (ext === '.csv') {
        const raw = fs.readFileSync(fullPath, 'utf8');
        this.importCsv(raw, file);
        count++;
      }
    }

    return { loaded: count };
  }

  importGeoJson(featureCollection, sourceLabel = 'imported.geojson') {
    if (!featureCollection || featureCollection.type !== 'FeatureCollection' || !Array.isArray(featureCollection.features)) {
      throw new SourceError('Invalid GeoJSON: expected FeatureCollection with features array.', 'MALFORMED_DATA', 400);
    }

    let importedFeatures = 0;

    for (const feature of featureCollection.features) {
      if (!feature || feature.type !== 'Feature') continue;
      const props = feature.properties || {};

      const normalizedProps = {
        ...props,
        state: props.state ? ParcelIdentity.cleanToken(props.state) : null,
        district: props.district ? ParcelIdentity.cleanToken(props.district) : null,
        taluk: props.taluk ? ParcelIdentity.cleanToken(props.taluk) : null,
        hobli: props.hobli ? ParcelIdentity.cleanToken(props.hobli) : null,
        village: props.village ? ParcelIdentity.cleanToken(props.village) : null,
        surveyNumber: props.surveyNumber ? ParcelIdentity.cleanSurveyNumber(props.surveyNumber) : null,
        hissa: props.hissa ? ParcelIdentity.cleanSurveyNumber(props.hissa) : null,
        officialId: props.officialId ? String(props.officialId).trim().toUpperCase() : null
      };

      const record = {
        properties: normalizedProps,
        geometry: feature.geometry || null,
        sourceFile: sourceLabel
      };

      if (normalizedProps.isVillageBoundary || !normalizedProps.surveyNumber) {
        if (normalizedProps.state && normalizedProps.district && normalizedProps.taluk && normalizedProps.village) {
          const vKey = OpenDatasetAdapter.buildVillageKey(normalizedProps);
          this.villageLayers.set(vKey, record);
          importedFeatures++;
        }
      } else {
        if (normalizedProps.officialId) {
          this.officialIndex.set(normalizedProps.officialId, record);
        }
        if (normalizedProps.state && normalizedProps.district && normalizedProps.taluk && normalizedProps.village && normalizedProps.surveyNumber) {
          const pKey = OpenDatasetAdapter.buildHierarchyKey(normalizedProps);
          this.parcelFeatures.set(pKey, record);
        }
        importedFeatures++;
      }
    }

    if (!this.loadedFiles.includes(sourceLabel)) {
      this.loadedFiles.push(sourceLabel);
    }

    return { importedFeatures, sourceLabel };
  }

  importCsv(csvText, sourceLabel = 'imported.csv') {
    const rows = parseCsvText(csvText);
    let importedRows = 0;

    for (const row of rows) {
      const state = row.state || row.State;
      const district = row.district || row.District;
      const taluk = row.taluk || row.Taluk;
      const village = row.village || row.Village;

      if (!state || !district || !taluk || !village) continue;

      const normalized = {
        state: ParcelIdentity.cleanToken(state),
        district: ParcelIdentity.cleanToken(district),
        taluk: ParcelIdentity.cleanToken(taluk),
        village: ParcelIdentity.cleanToken(village),
        lgdVillageCode: row.lgd_village_code || row.lgdVillageCode || null,
        lulcClass: row.lulc_class || row.lulcClass || null,
        soilType: row.soil_type || row.soilType || null,
        annualRainfallMm: row.annual_rainfall_mm ? Number(row.annual_rainfall_mm) : null,
        groundwaterStatus: row.groundwater_status || row.groundwaterStatus || null,
        sourceDataset: row.source_dataset || row.sourceDataset || sourceLabel
      };

      const vKey = OpenDatasetAdapter.buildVillageKey(normalized);
      this.villageCsvLayers.set(vKey, normalized);
      importedRows++;
    }

    if (!this.loadedFiles.includes(sourceLabel)) {
      this.loadedFiles.push(sourceLabel);
    }

    return { importedRows, sourceLabel };
  }

  findMatch(query = {}) {
    let feature = null;
    let matchPrecision = null;

    if (query.officialId) {
      const cleanId = String(query.officialId).trim().toUpperCase();
      feature = this.officialIndex.get(cleanId) || null;
      if (feature) matchPrecision = 'PARCEL_FEATURE';
    }

    if (!feature && query.state && query.district && query.taluk && query.village && query.surveyNumber) {
      const pKey = OpenDatasetAdapter.buildHierarchyKey(query);
      feature = this.parcelFeatures.get(pKey) || null;
      if (feature) matchPrecision = 'PARCEL_FEATURE';
    }

    let villageBoundary = null;
    let csvLayer = null;

    const hierarchySource = feature?.properties || query;
    if (hierarchySource.state && hierarchySource.district && hierarchySource.taluk && hierarchySource.village) {
      const vKey = OpenDatasetAdapter.buildVillageKey(hierarchySource);
      villageBoundary = this.villageLayers.get(vKey) || null;
      csvLayer = this.villageCsvLayers.get(vKey) || null;
    }

    if (!feature && (villageBoundary || csvLayer)) {
      matchPrecision = 'VILLAGE_LAYER';
    }

    if (!feature && !villageBoundary && !csvLayer) {
      return null;
    }

    return { feature, villageBoundary, csvLayer, matchPrecision };
  }

  async fetchParcel(query) {
    const match = this.findMatch(query);
    if (!match) {
      throw new SourceError(
        `No open GIS dataset entry matched query: ${JSON.stringify(query)}`,
        'NOT_FOUND',
        404
      );
    }

    const { feature, villageBoundary, csvLayer, matchPrecision } = match;
    const p = feature?.properties || villageBoundary?.properties || {};
    const geometry = feature?.geometry || villageBoundary?.geometry || null;

    const state = p.state || ParcelIdentity.cleanToken(query.state);
    const district = p.district || ParcelIdentity.cleanToken(query.district);
    const taluk = p.taluk || ParcelIdentity.cleanToken(query.taluk);
    const hobli = p.hobli || (query.hobli ? ParcelIdentity.cleanToken(query.hobli) : null);
    const village = p.village || ParcelIdentity.cleanToken(query.village);
    const surveyNumber = p.surveyNumber || (query.surveyNumber ? ParcelIdentity.cleanSurveyNumber(query.surveyNumber) : null);
    const hissa = p.hissa || (query.hissa ? ParcelIdentity.cleanSurveyNumber(query.hissa) : null);
    const officialId = p.officialId || (query.officialId ? String(query.officialId).trim().toUpperCase() : null);

    const soilType = p.soilType || csvLayer?.soilType || null;
    const lulcClass = p.lulcClass || csvLayer?.lulcClass || null;
    const areaAcres = typeof p.areaAcres === 'number' ? p.areaAcres : null;

    const sourceRecordId = officialId ||
      (p.lgdVillageCode
        ? `OPEN-LGD-${p.lgdVillageCode}${surveyNumber ? `-SY-${surveyNumber}` : ''}`
        : `OPEN-${state}-${village}${surveyNumber ? `-${surveyNumber}` : ''}`);

    return {
      sourceId: this.id,
      sourceRecordId,
      sourceEffectiveAt: p.effectiveDate || '2026-01-01T00:00:00.000Z',
      geometry,
      data: {
        officialId,
        state,
        district,
        taluk,
        hobli,
        village,
        surveyNumber,
        hissa,
        landDetails: {
          totalAreaAcres: areaAcres,
          areaHectares: p.areaHectares ?? null,
          units: areaAcres !== null ? 'Acres / Hectares (GIS Calculated)' : 'Village Reference Layer',
          landClassification: lulcClass || 'Unclassified Public Layer',
          soilType: soilType || 'Not listed in public layer'
        },
        owners: [],
        liabilities: [],
        ownershipStatus: 'UNAVAILABLE_IN_OPEN_DATASET',
        openDatasetLayers: {
          matchPrecision,
          lgdCodes: {
            state: p.lgdStateCode || null,
            district: p.lgdDistrictCode || null,
            taluk: p.lgdTalukCode || null,
            village: p.lgdVillageCode || csvLayer?.lgdVillageCode || null
          },
          lulcClass,
          soilType,
          agroClimaticZone: p.agroClimaticZone || null,
          meanElevationMeters: p.meanElevationMeters ?? null,
          watershedCode: p.watershedCode || null,
          annualRainfallMm: csvLayer?.annualRainfallMm ?? null,
          groundwaterStatus: csvLayer?.groundwaterStatus || null,
          datasetSource: p.datasetSource || csvLayer?.sourceDataset || feature?.sourceFile || 'Open Public Dataset'
        },
        isOpenPublicDataset: true,
        disclaimer: 'OPEN_PUBLIC_DATASET: Spatial, soil, and land-use attributes from open datasets only. Does not contain official ownership or encumbrance records.'
      },
      rawMetadata: {
        matchPrecision,
        loadedFiles: this.loadedFiles
      }
    };
  }

  getSummary() {
    const features = [];
    for (const item of this.parcelFeatures.values()) {
      features.push({
        type: 'PARCEL_FEATURE',
        officialId: item.properties.officialId,
        state: item.properties.state,
        district: item.properties.district,
        taluk: item.properties.taluk,
        village: item.properties.village,
        surveyNumber: item.properties.surveyNumber,
        hissa: item.properties.hissa,
        lulcClass: item.properties.lulcClass,
        soilType: item.properties.soilType,
        hasGeometry: Boolean(item.geometry),
        sourceFile: item.sourceFile
      });
    }

    const villageLayers = [];
    for (const [key, item] of this.villageLayers.entries()) {
      villageLayers.push({
        type: 'VILLAGE_BOUNDARY',
        key,
        village: item.properties.village,
        district: item.properties.district,
        state: item.properties.state,
        lgdVillageCode: item.properties.lgdVillageCode || null,
        hasGeometry: Boolean(item.geometry),
        sourceFile: item.sourceFile
      });
    }

    return {
      sourceId: this.id,
      loadedFiles: this.loadedFiles,
      parcelFeatureCount: this.parcelFeatures.size,
      villageBoundaryCount: this.villageLayers.size,
      csvEnrichmentCount: this.villageCsvLayers.size,
      features,
      villageLayers
    };
  }

  async checkHealth() {
    return {
      sourceId: this.id,
      status: this.loadedFiles.length > 0 ? 'UP' : 'DEGRADED',
      parcelFeatures: this.parcelFeatures.size,
      villageLayers: this.villageLayers.size,
      csvLayers: this.villageCsvLayers.size,
      details: `Loaded ${this.loadedFiles.length} open dataset file(s)`
    };
  }
}

module.exports = OpenDatasetAdapter;
