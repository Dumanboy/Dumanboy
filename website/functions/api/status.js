const MODEL = '@cf/google/gemma-4-26b-a4b-it';
export function onRequestGet({ env }) {
  const configured = typeof env.BULLX_ACCESS_CODE === 'string' && env.BULLX_ACCESS_CODE.length >= 24;
  const aiAvailable = Boolean(configured && env.AI && typeof env.AI.run === 'function');
  return Response.json({
    service: 'BULLX AI Console',
    version: '8.3.0',
    aiAvailable,
    model: MODEL,
    mode: 'READ_ONLY',
    generatedAt: new Date().toISOString()
  }, {headers:{'cache-control':'no-store','x-content-type-options':'nosniff'}});
}