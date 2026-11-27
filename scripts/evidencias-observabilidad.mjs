// Genera tráfico contra la API y captura evidencias de caché, paginación y observabilidad.
// Requiere el stack completo en marcha (docker compose up -d) y datos registrados
// (ejecute antes scripts/evidencias.mjs o registre proyectos desde el frontend).
// Uso:  node scripts/evidencias-observabilidad.mjs
import { mkdir, writeFile } from 'node:fs/promises';
import { execFileSync } from 'node:child_process';
import { chromium } from 'playwright';

const API = process.env.BASE_URL ?? 'http://localhost:8080';
const GRAFANA = process.env.GRAFANA_URL ?? 'http://localhost:3000';
const PROMETHEUS = process.env.PROMETHEUS_URL ?? 'http://localhost:9090';
const FRONTEND = process.env.FRONTEND_URL ?? 'http://localhost:5173';
const SALIDA = 'docs/evidencias/observabilidad';
const CEDULA = '1017000001';

await mkdir(SALIDA, { recursive: true });
const reporte = ['# Evidencias de caché, paginación y observabilidad', '',
  `Generadas con \`scripts/evidencias-observabilidad.mjs\` el ${new Date().toISOString()}.`, ''];

async function gql(query, variables) {
  const inicio = performance.now();
  const r = await fetch(`${API}/graphql`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query, variables }) });
  const json = await r.json();
  return { json, ms: performance.now() - inicio };
}
const redis = (...args) => execFileSync('docker', ['exec', 'redis', 'redis-cli', ...args], { encoding: 'utf8' }).trim();

const CONSULTA = `query ($cedula: String!, $pagina: Int!, $tamano: Int!) {
  proyectosPorEmpleado(cedula: $cedula, pagina: $pagina, tamano: $tamano) {
    contenido { nombre } pagina totalElementos totalPaginas } }`;

// ---------- 1. Caché: misma consulta tres veces, partiendo de Redis vacío ----------
redis('FLUSHALL');
const tiempos = [];
for (let i = 1; i <= 3; i++) {
  const { ms } = await gql(CONSULTA, { cedula: CEDULA, pagina: 0, tamano: 10 });
  tiempos.push(ms);
}
const claves = redis('--scan');
const clave = claves.split('\n')[0];
const ttl = clave ? redis('TTL', clave) : '-';
const valor = clave ? redis('GET', clave) : '';
reporte.push('## Caché en Redis', '',
  '| Llamada | Resultado esperado | Tiempo |', '|---|---|---|',
  ...tiempos.map((t, i) => `| ${i + 1} | ${i === 0 ? 'Cache miss (consulta la base)' : 'Cache hit (Redis)'} | ${t.toFixed(1)} ms |`), '',
  'Claves en Redis (`redis-cli --scan`):', '', '```', claves, '```', '',
  `TTL de \`${clave}\`: ${ttl} s`, '', 'Valor guardado (JSON):', '', '```json', valor.slice(0, 1500), '```', '');

// Invalidación: registrar un proyecto vacía la caché.
await gql(`mutation ($input: ProyectoInput!) { registrarProyecto(input: $input) { id } }`, { input: {
  nombre: `Proyecto de carga ${Date.now()}`, descripcion: 'Generado por el script de evidencias',
  fechaInicio: '2026-06-01', fechaFin: '2026-12-31', estado: 'INACTIVO',
  empleados: [{ nombre: 'Ana', apellido: 'Gómez', cedula: CEDULA, rol: 'Revisora' }] } });
reporte.push('Después de `registrarProyecto`, claves en Redis:', '', '```', redis('--scan') || '(vacío: caché invalidada)', '```', '');

// ---------- 2. Tráfico durante ~60 s para las gráficas ----------
console.log('Generando tráfico durante 60 s...');
const fin = Date.now() + 60_000;
let peticiones = 0;
while (Date.now() < fin) {
  const tamano = [1, 2, 5][peticiones % 3];
  await Promise.all([
    gql(CONSULTA, { cedula: CEDULA, pagina: peticiones % 2, tamano }),
    gql(`{ proyectos(pagina: 0, tamano: ${tamano}) { totalElementos } }`),
    peticiones % 7 === 0 ? gql(CONSULTA, { cedula: '99999', pagina: 0, tamano: 5 }) : null, // error NOT_FOUND
    peticiones % 11 === 0 ? gql(`{ proyectos(tamano: 500) { totalElementos } }`) : null,   // error BAD_REQUEST
  ]);
  peticiones++;
  await new Promise((r) => setTimeout(r, 150));
}
reporte.push(`## Tráfico generado`, '', `${peticiones} rondas de consultas (con aciertos, fallos de caché y errores).`, '');
console.log('Esperando a que Prometheus recoja las métricas...');
await new Promise((r) => setTimeout(r, 15_000));

// ---------- 3. Capturas ----------
const navegador = await chromium.launch();
async function capturar(nombre, titulo, url, { alto = 1100, espera = 4000, accion, completa = true } = {}) {
  const contexto = await navegador.newContext({ viewport: { width: 1600, height: alto } });
  const pagina = await contexto.newPage();
  await pagina.goto(url, { waitUntil: 'load', timeout: 60000 });
  if (accion) await accion(pagina);
  await pagina.waitForTimeout(espera);
  await pagina.screenshot({ path: `${SALIDA}/${nombre}.png`, fullPage: completa });
  await contexto.close();
  reporte.push(`## ${titulo}`, '', `URL: ${url}`, '', `![${titulo}](${nombre}.png)`, '');
  console.log('Captura:', nombre);
}
try {
  await capturar('01-prometheus-targets', 'Prometheus: objetivos de scraping', `${PROMETHEUS}/targets`);
  await capturar('02-prometheus-consulta', 'Prometheus: peticiones GraphQL por segundo',
    `${PROMETHEUS}/query?g0.expr=${encodeURIComponent('sum by (graphql_operation_type) (rate(graphql_request_seconds_count[1m]))')}&g0.tab=graph&g0.range_input=15m`);
  await capturar('03-prometheus-cache', 'Prometheus: aciertos y fallos de caché',
    `${PROMETHEUS}/query?g0.expr=${encodeURIComponent('sum by (cache, result) (cache_gets_total{result=~"hit|miss"})')}&g0.tab=table`);
  await capturar('04-grafana-dashboard', 'Grafana: dashboard del servicio',
    `${GRAFANA}/d/proyectos-graphql?orgId=1&from=now-5m&to=now`, { alto: 2700, espera: 15000, completa: false });
  await capturar('05-actuator-health', 'Actuator: estado del servicio (BD y Redis)', `${API}/actuator/health`, { espera: 500 });
  await capturar('06-frontend', 'Frontend: consulta paginada', FRONTEND, {
    espera: 1500,
    accion: async (p) => {
      await p.fill('input[name=cedula]', CEDULA);
      await p.selectOption('select[name=tamano]', '2');
      await p.click('#form-consulta button[type=submit]');
      await p.waitForSelector('.proyecto');
    },
  });
  await writeFile(`${SALIDA}/README.md`, reporte.join('\n'));
} finally {
  await navegador.close();
}
