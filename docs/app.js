const $ = (id) => document.getElementById(id);
const raiz = document.documentElement;
const REPO = 'NamiDev-79/AoiMelody-Desktop';

// ── Modo claro u oscuro
const oscuro = matchMedia('(prefers-color-scheme: dark)');
const delSistema = () => (oscuro.matches ? 'oscuro' : 'claro');
function ponerModo(m) {
  raiz.dataset.modo = m;
  $('modo').setAttribute('aria-label', m === 'oscuro' ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro');
  document.querySelector('meta[name="theme-color"]').content = m === 'oscuro' ? '#0A0F2C' : '#F3F6FF';
}
ponerModo(raiz.dataset.modo);
$('modo').addEventListener('click', () => {
  const m = raiz.dataset.modo === 'oscuro' ? 'claro' : 'oscuro';
  ponerModo(m);
  // Si coincide con el del sistema no se guarda: así la página vuelve a seguirlo
  try { m === delSistema() ? localStorage.removeItem('modo') : localStorage.setItem('modo', m); } catch {}
});
const seguir = () => {
  let m;
  try { m = localStorage.getItem('modo'); } catch {}
  ponerModo(m || delSistema());
};
oscuro.addEventListener('change', seguir);
addEventListener('storage', seguir); // cambiado en otra pestaña

// ── Descarga directa del último .exe. Si GitHub no responde, el botón lleva a la página de la versión
(async () => {
  let v;
  try { v = JSON.parse(sessionStorage.getItem('version')); } catch {}
  if (!v) {
    try {
      const r = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`);
      if (!r.ok) return;
      const { tag_name, assets } = await r.json();
      const exe = assets.find((a) => a.name.toLowerCase().endsWith('.exe'));
      if (!exe) return;
      v = { url: exe.browser_download_url, texto: `Versión ${tag_name.replace(/^v/i, '')}, ${Math.round(exe.size / 1048576)} MB.` };
      try { sessionStorage.setItem('version', JSON.stringify(v)); } catch {}
    } catch { return; }
  }
  document.querySelectorAll('[data-descarga]').forEach((a) => { a.href = v.url; });
  document.querySelectorAll('[data-version]').forEach((e) => { e.textContent = v.texto; });
})();

// ── Letra de prueba
$('controles').addEventListener('change', (e) => {
  if (e.target.type === 'checkbox') $('versos').classList.toggle(`sin-${e.target.value}`, !e.target.checked);
});
document.querySelectorAll('.traduccion').forEach((p) => { p.dataset.es = p.textContent; });
$('idioma').addEventListener('change', (e) => {
  document.querySelectorAll('.traduccion').forEach((p) => { p.lang = e.target.value; p.textContent = p.dataset[p.lang]; });
});

// ── «¿Te sale un aviso al instalar?» lleva a su respuesta ya abierta
const abrir = () => { if (location.hash === '#aviso') $('aviso').open = true; };
addEventListener('hashchange', abrir);
document.querySelector('a[href="#aviso"]').addEventListener('click', () => { $('aviso').open = true; });
abrir();
