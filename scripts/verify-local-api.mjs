const baseUrl = (process.env.VITE_API_BASE_URL ?? 'http://127.0.0.1:18080/api').replace(/\/+$/, '');
const frontendOrigin = process.env.FRONTEND_ORIGIN ?? 'http://localhost:5173';
const requestHeaders = {
  Accept: 'application/json',
  Origin: frontendOrigin,
};

const healthResponse = await fetch(`${baseUrl}/health`, {
  headers: requestHeaders,
});
if (!healthResponse.ok) {
  throw new Error(`Health check failed with HTTP ${healthResponse.status}`);
}
const health = await healthResponse.json();
if (health.status !== 'ok') {
  throw new Error('Health endpoint did not report status "ok"');
}
if (healthResponse.headers.get('access-control-allow-origin') !== frontendOrigin) {
  throw new Error('Backend did not allow the configured frontend origin');
}

const toolsResponse = await fetch(`${baseUrl}/tools`, {
  headers: requestHeaders,
});
if (!toolsResponse.ok) {
  throw new Error(`Tools request failed with HTTP ${toolsResponse.status}`);
}
const toolList = await toolsResponse.json();
const passportTool = toolList.tools?.find((tool) => tool.id === 'passport-photo-maker');
if (!passportTool || !['AVAILABLE', 'COMING_SOON'].includes(passportTool.availability)) {
  throw new Error('Passport Photo Maker metadata is missing or has an incorrect availability');
}

console.log('Frontend API smoke check passed: health and Passport Photo Maker metadata received.');
