function fn() {
  return {
    baseUrl: karate.properties['karate.baseUrl'] || 'http://localhost:8080',
    residentId: parseInt(karate.properties['karate.residentId'] || '1', 10),
    residentToken: karate.properties['karate.residentToken'] || '',
    adminToken: karate.properties['karate.adminToken'] || ''
  };
}
