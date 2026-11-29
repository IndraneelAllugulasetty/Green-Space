// src/api/controllers/dataset-controller.js
// Handles Open GIS dataset inspection, GeoJSON/CSV import, and User-Uploaded Land Records (Option 3)

const { SourceError } = require('../../adapters/source-adapter');

class DatasetController {
  constructor({ adapterRegistry, versioningService }) {
    this.adapterRegistry = adapterRegistry;
    this.versioningService = versioningService;
  }

  getDatasets(req, res) {
    try {
      const openAdapter = this.adapterRegistry.get('OPEN_GIS_DATASET');
      const summary = openAdapter ? openAdapter.getSummary() : {
        sourceId: 'OPEN_GIS_DATASET',
        loadedFiles: [],
        parcelFeatureCount: 0,
        villageBoundaryCount: 0,
        csvEnrichmentCount: 0,
        features: [],
        villageLayers: []
      };

      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({
        openDataset: summary,
        registeredSources: this.adapterRegistry.list()
      }, null, 2));
    } catch (err) {
      console.error('[API] getDatasets error:', err);
      res.writeHead(500, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: 'INTERNAL_ERROR', message: err.message }));
    }
  }

  async importDataset(req, res, params, url, body) {
    try {
      const openAdapter = this.adapterRegistry.get('OPEN_GIS_DATASET');
      if (!openAdapter) {
        res.writeHead(500, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'ADAPTER_MISSING', message: 'OPEN_GIS_DATASET adapter is not registered.' }));
        return;
      }

      if (!body || (typeof body !== 'object')) {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'INVALID_INPUT', message: 'Request body is required.' }));
        return;
      }

      // Support either direct GeoJSON FeatureCollection or wrapped { format, label, data }
      let result;
      if (body.type === 'FeatureCollection') {
        result = openAdapter.importGeoJson(body, 'api-import.geojson');
      } else if (body.format === 'csv' && typeof body.data === 'string') {
        result = openAdapter.importCsv(body.data, body.label || 'api-import.csv');
      } else if (body.format === 'geojson' && body.data) {
        const geo = typeof body.data === 'string' ? JSON.parse(body.data) : body.data;
        result = openAdapter.importGeoJson(geo, body.label || 'api-import.geojson');
      } else {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({
          error: 'INVALID_FORMAT',
          message: 'Provide a GeoJSON FeatureCollection or { format: "geojson" | "csv", data: ... }.'
        }));
        return;
      }

      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({
        status: 'DATASET_IMPORTED',
        ...result,
        summary: openAdapter.getSummary()
      }, null, 2));
    } catch (err) {
      const statusCode = err instanceof SourceError ? err.statusCode : 400;
      res.writeHead(statusCode, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: err.category || 'IMPORT_ERROR', message: err.message }));
    }
  }

  async uploadRecord(req, res, params, url, body) {
    try {
      const uploadAdapter = this.adapterRegistry.get('USER_UPLOADED_RECORD');
      if (!uploadAdapter) {
        res.writeHead(500, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'ADAPTER_MISSING', message: 'USER_UPLOADED_RECORD adapter is not registered.' }));
        return;
      }

      if (!body || typeof body !== 'object') {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'INVALID_INPUT', message: 'JSON record payload is required.' }));
        return;
      }

      const registered = await uploadAdapter.registerUpload(body);
      const versionResult = await this.versioningService.processFetchedData({
        parcelParams: registered.parcelParams,
        fetchResult: registered.fetchResult,
        actor: body.uploadedBy || 'USER_UPLOAD_API'
      });

      res.writeHead(201, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({
        status: 'UPLOADED_AND_VERSIONED',
        parcelId: registered.parcelId,
        enrichedWithOpenDataset: registered.fetchResult.rawMetadata?.enrichedWithOpenDataset || false,
        versionResult
      }, null, 2));
    } catch (err) {
      const statusCode = err instanceof SourceError ? err.statusCode : 400;
      res.writeHead(statusCode, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: err.category || 'UPLOAD_ERROR', message: err.message }));
    }
  }
}

module.exports = DatasetController;
