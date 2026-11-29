// src/adapters/index.js
// Data source adapter registry and factory

const MockCadastralAdapter = require('./mock-cadastral-adapter');
const OpenDatasetAdapter = require('./open-dataset-adapter');
const UserUploadAdapter = require('./user-upload-adapter');

class SourceAdapterRegistry {
  constructor() {
    this.adapters = new Map();
    this.registerDefaults();
  }

  registerDefaults() {
    // 1. Open Public GIS & Land-Use Datasets (Option 3 public layer)
    const openDataset = new OpenDatasetAdapter();
    this.register(openDataset);

    // 2. User-Uploaded Records (Option 3 user-provided ownership layer, enriched by open datasets)
    const userUpload = new UserUploadAdapter({ openDatasetAdapter: openDataset });
    this.register(userUpload);

    // 3. Default mock adapter for tests and local development
    const mock = new MockCadastralAdapter();
    this.register(mock);
  }

  register(adapter) {
    this.adapters.set(adapter.id, adapter);
  }

  get(sourceId) {
    return this.adapters.get(sourceId) || null;
  }

  getDefault() {
    return this.adapters.get('MOCK_CADASTRAL_SANDBOX');
  }

  list() {
    return Array.from(this.adapters.values()).map(a => ({
      id: a.id,
      name: a.name,
      sourceType: a.sourceType,
      isEnabled: a.isEnabled
    }));
  }
}

const defaultRegistry = new SourceAdapterRegistry();

module.exports = {
  SourceAdapterRegistry,
  defaultRegistry
};
