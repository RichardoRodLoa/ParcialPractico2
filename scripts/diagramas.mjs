// Convierte los bloques Mermaid de docs/arquitectura/README.md en imágenes PNG.
// Uso: node scripts/diagramas.mjs   (requiere Playwright y conexión a internet para cargar Mermaid)
import { readFile } from 'node:fs/promises';
import { chromium } from 'playwright';

const DIR = 'docs/arquitectura';
const texto = await readFile(`${DIR}/README.md`, 'utf8');
const bloques = [...texto.matchAll(/```mermaid\n([\s\S]*?)```/g)].map((m) => m[1]);
const nombres = ['01-contenedores-c4', '02-despliegue-uml'];

const navegador = await chromium.launch();
try {
  for (const [i, codigo] of bloques.entries()) {
    const pagina = await navegador.newPage({ viewport: { width: 1800, height: 1200 }, deviceScaleFactor: 2 });
    await pagina.setContent(`<!doctype html><html><body style="margin:0;background:#fff">
      <div id="d" style="padding:24px;display:inline-block"></div>
      <script type="module">
        import mermaid from 'https://cdn.jsdelivr.net/npm/mermaid@11.4.1/dist/mermaid.esm.min.mjs';
        mermaid.initialize({ startOnLoad: false, theme: 'default', flowchart: { htmlLabels: true } });
        const { svg } = await mermaid.render('g', ${JSON.stringify(codigo)});
        document.getElementById('d').innerHTML = svg;
        window.listo = true;
      </script></body></html>`);
    await pagina.waitForFunction(() => window.listo === true, null, { timeout: 60000 });
    await pagina.locator('#d').screenshot({ path: `${DIR}/${nombres[i] ?? `diagrama-${i + 1}`}.png` });
    await pagina.close();
    console.log('Diagrama:', nombres[i]);
  }
} finally {
  await navegador.close();
}
