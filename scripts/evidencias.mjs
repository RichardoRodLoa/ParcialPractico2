// Ejecuta las operaciones de docs/operaciones contra el servicio en marcha y guarda
// las respuestas JSON y capturas de GraphiQL en docs/evidencias.
// Uso (con la base de datos vacía):  node scripts/evidencias.mjs
// Requiere Node 18+ y Playwright:    npm i --no-save playwright && npx playwright install chromium
import { mkdir, readdir, readFile, writeFile } from 'node:fs/promises';
import { chromium } from 'playwright';

const BASE = process.env.BASE_URL ?? 'http://localhost:8080';
const ENTRADA = 'docs/operaciones';
const SALIDA = 'docs/evidencias';

await mkdir(SALIDA, { recursive: true });

// En Windows el antivirus o el editor pueden bloquear un instante un PNG abierto: se reintenta.
async function guardar(ruta, datos) {
  for (let intento = 1; ; intento++) {
    try { return await writeFile(ruta, datos); } catch (e) {
      if (intento >= 10) throw e;
      await new Promise((r) => setTimeout(r, 500));
    }
  }
}
const archivos = (await readdir(ENTRADA)).filter((f) => f.endsWith('.json')).sort();
const navegador = await chromium.launch();
const reporte = ['# Evidencias de funcionamiento', '',
  `Generadas con \`scripts/evidencias.mjs\` el ${new Date().toISOString()}.`, ''];

try {
  for (const archivo of archivos) {
    const nombre = archivo.replace('.json', '');
    const { titulo, query, variables } = JSON.parse(await readFile(`${ENTRADA}/${archivo}`, 'utf8'));

    const contexto = await navegador.newContext({ viewport: { width: 1600, height: 1100 } });
    await contexto.addInitScript(([q, v]) => {
      localStorage.clear();
      localStorage.setItem('graphiql:query', q);
      localStorage.setItem('graphiql:variables', v);
      localStorage.setItem('graphiql:visiblePlugin', '');
      localStorage.setItem('graphiql:secondaryEditorFlex', '0.8');
    }, [query, JSON.stringify(variables, null, 2)]);
    const pagina = await contexto.newPage();
    pagina.on('pageerror', (e) => console.error('Error en la página:', e.message));
    pagina.on('console', (m) => m.type() === 'error' && console.error('Consola:', m.text()));
    pagina.on('requestfailed', (r) => console.error('Falló:', r.url(), r.failure()?.errorText));
    await pagina.goto(`${BASE}/graphiql?path=/graphql`, { waitUntil: 'domcontentloaded', timeout: 60000 });
    const ejecutar = pagina.locator('button.graphiql-execute-button');
    await ejecutar.waitFor({ timeout: 120000 });
    // La respuesta mostrada en la captura es la misma que se guarda en el JSON:
    // cada operación se envía una sola vez, desde GraphiQL.
    const espera = pagina.waitForResponse((r) => {
      const cuerpo = r.request().postData() ?? '';
      return r.url().endsWith('/graphql') && !cuerpo.includes('IntrospectionQuery');
    }, { timeout: 30000 });
    await ejecutar.click();
    const respuesta = await (await espera).json();
    await pagina.waitForTimeout(1500);
    await guardar(`${SALIDA}/${nombre}.png`, await pagina.screenshot());
    await contexto.close();

    const esError = nombre.includes('error');
    if (Boolean(respuesta.errors) !== esError) {
      throw new Error(`${nombre}: respuesta inesperada ${JSON.stringify(respuesta)}`);
    }
    await writeFile(`${SALIDA}/${nombre}.respuesta.json`, JSON.stringify(respuesta, null, 2) + '\n');
    reporte.push(`## ${titulo}`, '', `![${titulo}](${nombre}.png)`, '',
      'Operación:', '', '```graphql', query.trim(), '```', '',
      'Variables:', '', '```json', JSON.stringify(variables, null, 2), '```', '',
      'Respuesta:', '', '```json', JSON.stringify(respuesta, null, 2), '```', '');
  }
  // Documentación: explorador de GraphiQL con las descripciones del esquema.
  for (const tipo of ['Query', 'Mutation']) {
    const contexto = await navegador.newContext({ viewport: { width: 1600, height: 1100 } });
    const pagina = await contexto.newPage();
    await pagina.goto(`${BASE}/graphiql?path=/graphql`, { waitUntil: 'domcontentloaded', timeout: 60000 });
    await pagina.locator('button.graphiql-execute-button').waitFor({ timeout: 120000 });
    await pagina.getByRole('button', { name: /documentation explorer/i }).click();
    const explorador = pagina.locator('.graphiql-doc-explorer');
    await explorador.getByText(tipo, { exact: true }).first().click({ timeout: 30000 });
    await pagina.waitForTimeout(1000);
    const imagen = `00-documentacion-${tipo.toLowerCase()}.png`;
    await guardar(`${SALIDA}/${imagen}`, await pagina.screenshot());
    await contexto.close();
    reporte.push(`## Documentación: ${tipo}`, '', `![Documentación de ${tipo}](${imagen})`, '');
  }
  await writeFile(`${SALIDA}/README.md`, reporte.join('\n'));
} finally {
  await navegador.close();
}
