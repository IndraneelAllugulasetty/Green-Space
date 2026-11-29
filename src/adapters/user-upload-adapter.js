// src/adapters/user-upload-adapter.js
// Adapter for User-Uploaded Land Records (Option 3: user-provided RTC/7-12/JSON until official API onboarding)
// Automatically enriches spatial/soil/LGD layers from OpenDatasetAdapter when available.

const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { DataSourceAdapter, SourceError } = require('./source-adapter');
const ParcelIdentity = require('../domain/parcel-identity');

class UserUploadAdapter extends DataSourceAdapter {
  constructor(config = {}) {
    super({
      id: config.id || 'USER_UPLOADED_RECORD',
      name: config.name || 'User-Uploaded Land Record (Unverified Until Authorized)',
      sourceType: 'USER_UPLOADED',
      isEnabled: config.isEnabled ?? true
    });

    this.storagePath = config.storagePath || path.resolve(__dirname, '../../data/uploads/user_records.json');
    this.persistToDisk = config.persistToDisk ?? true;
    this.openDatasetAdapter = config.openDatasetAdapter || null;
    this.records = new Map();

    if (this.persistToDisk) {
      this.loadFromDisk();
    }
  }

  setOpenDatasetAdapter(adapter) {
    this.openDatasetAdapter = adapter;
  }

  loadFromDisk() {
    try {
      if (fs.existsSync(this.storagePath)) {
        const raw = fs.readFileSync(this.storagePath, 'utf8');
        const list = JSON.parse(raw);
        if (Array.isArray(list)) {
          for (const rec of list) {
            if (rec.parcelId) {
              this.records.set(rec.parcelId, rec);
            }
          }
        }
      }
    } catch (err) {
      console.warn('[USER_UPLOAD_ADAPTER] Could not load persisted uploads:', err.message);
    }
  }

  saveToDisk() {
    if (!this.persistToDisk) return;
    const dir = path.dirname(this.storagePath);
    if (!fs.existsSync(dir)) {
      fs.mkdirSync(dir, { recursive: true });
    }
    const serialized = JSON.stringify(Array.from(this.records.values()), null, 2);
    fs.writeFileSync(this.storagePath, serialized, 'utf8');
  }

  /**
   * Validates, enriches with open GIS layers (if matched), and stores a user-uploaded record.
   */
  async registerUpload(payload) {
    const validation = ParcelIdentity.validate(payload);
    if (!validation.isValid) {
      throw new SourceError(`Invalid uploaded land record: ${validation.errors.join('; ')}`, 'MALFORMED_DATA', 400);
    }

    const parcelId = ParcelIdentity.buildParcelId(payload);
    const hierarchy = ParcelIdentity.normalizeHierarchy({
      officialId: payload.officialId,
      state: payload.state || 'UNSPECIFIED',
      district: payload.district || 'UNSPECIFIED',
      taluk: payload.taluk || 'UNSPECIFIED',
      hobli: payload.hobli,
      village: payload.village || 'UNSPECIFIED',
      surveyNumber: payload.surveyNumber || 'NA',
      hissa: payload.hissa
    });

    // Attempt spatial/soil/LULC enrichment from OpenDatasetAdapter
    let openEnrichment = null;
    if (this.openDatasetAdapter) {
      try {
        openEnrichment = await this.openDatasetAdapter.fetchParcel({
          officialId: hierarchy.officialId,
          state: hierarchy.state,
          district: hierarchy.district,
          taluk: hierarchy.taluk,
          village: hierarchy.village,
          surveyNumber: hierarchy.surveyNumber,
          hissa: hierarchy.hissa
        });
      } catch (_) {
        openEnrichment = null;
      }
    }

    const openData = openEnrichment?.data || {};
    const geometry = payload.geometry || openEnrichment?.geometry || null;

    const normalizedOwners = Array.isArray(payload.owners)
      ? payload.owners.map(o => ({
          name: o.name || 'Unnamed Owner',
          relation: o.relation || null,
          khataNumber: o.khataNumber || null,
          sharePercentage: o.sharePercentage !== undefined && o.sharePercentage !== null ? Number(o.sharePercentage) : null,
          acquisitionType: o.acquisitionType || 'User Provided'
        }))
      : [];

    const normalizedLiabilities = Array.isArray(payload.liabilities)
      ? payload.liabilities.map(l => ({
          bankName: l.bankName || 'Unspecified Institution',
          amountInr: Number(l.amountInr || 0),
          chargeType: l.chargeType || 'Declared Encumbrance',
          chargeStatus: l.chargeStatus || 'ACTIVE',
          registeredDate: l.registeredDate || null
        }))
      : [];

    const landDetailsInput = payload.landDetails || {};
    const mergedLandDetails = {
      totalAreaAcres: landDetailsInput.totalAreaAcres !== undefined
        ? Number(landDetailsInput.totalAreaAcres)
        : (openData.landDetails?.totalAreaAcres ?? null),
      units: landDetailsInput.units || openData.landDetails?.units || 'Acres',
      areaBreakup: landDetailsInput.areaBreakup || null,
      landClassification: landDetailsInput.landClassification || openData.landDetails?.landClassification || 'User Declared',
      soilType: landDetailsInput.soilType || openData.landDetails?.soilType || null,
      annualAssessmentInr: landDetailsInput.annualAssessmentInr ?? null
    };

    const uploadId = `UPL-${crypto.createHash('sha1').update(`${parcelId}:${Date.now()}`).digest('hex').slice(0, 12).toUpperCase()}`;
    const effectiveDate = payload.effectiveDate || new Date().toISOString();

    const fetchResult = {
      sourceId: this.id,
      sourceRecordId: payload.documentReference || uploadId,
      sourceEffectiveAt: effectiveDate,
      geometry,
      data: {
        officialId: hierarchy.officialId,
        state: hierarchy.state,
        district: hierarchy.district,
        taluk: hierarchy.taluk,
        hobli: hierarchy.hobli,
        village: hierarchy.village,
        surveyNumber: hierarchy.surveyNumber,
        hissa: hierarchy.hissa,
        landDetails: mergedLandDetails,
        owners: normalizedOwners,
        liabilities: normalizedLiabilities,
        documentReference: payload.documentReference || null,
        uploadedBy: payload.uploadedBy || 'USER_SELF_REPORTED',
        openDatasetLayers: openData.openDatasetLayers || null,
        isUserUploaded: true,
        disclaimer: 'USER_UPLOADED_RECORD: Self-reported land record uploaded by user (enriched with open GIS layers where available). Not verified with official government authority.'
      },
      rawMetadata: {
        uploadId,
        enrichedWithOpenDataset: Boolean(openEnrichment)
      }
    };

    this.records.set(parcelId, { parcelId, hierarchy, fetchResult });
    if (hierarchy.officialId) {
      this.records.set(`OFFICIAL:${hierarchy.officialId.toUpperCase()}`, { parcelId, hierarchy, fetchResult });
    }
    this.saveToDisk();

    return {
      parcelId,
      parcelParams: {
        parcelId,
        ...hierarchy
      },
      fetchResult
    };
  }

  async fetchParcel(query) {
    let entry = null;
    if (query.parcelId) {
      entry = this.records.get(query.parcelId);
    }
    if (!entry && query.officialId) {
      entry = this.records.get(`OFFICIAL:${String(query.officialId).trim().toUpperCase()}`);
    }
    if (!entry && query.state && query.district && query.taluk && query.village && query.surveyNumber) {
      const id = ParcelIdentity.buildParcelId(query);
      entry = this.records.get(id);
    }

    if (!entry) {
      throw new SourceError(
        `No user-uploaded record found for query: ${JSON.stringify(query)}`,
        'NOT_FOUND',
        404
      );
    }

    return entry.fetchResult;
  }

  async checkHealth() {
    return {
      sourceId: this.id,
      status: 'UP',
      storedUploads: this.records.size,
      details: 'User upload adapter operational'
    };
  }
}

module.exports = UserUploadAdapter;
