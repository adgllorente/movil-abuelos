// AbueloOS · formulario de la lista de espera. Sin librerías: solo fetch() a Supabase.
(function () {
  'use strict';

  var CFG = window.ABUELOOS_WAITLIST || {};
  var URL_ = String(CFG.supabaseUrl || '').replace(/\/+$/, '');
  var KEY = String(CFG.supabaseKey || '');
  var CONTACT = String(CFG.contactEmail || '');
  var REPO = String(CFG.repoUrl || 'https://github.com/htsecurity/movil-abuelos').replace(/\/+$/, '');
  var CONFIGURED = /^https:\/\/[a-z0-9-]+\.supabase\.co$/i.test(URL_) && KEY.length > 20;

  var PROVINCES = ['A Coruña', 'Álava', 'Albacete', 'Alicante', 'Almería', 'Asturias', 'Ávila', 'Badajoz',
    'Baleares', 'Barcelona', 'Burgos', 'Cáceres', 'Cádiz', 'Cantabria', 'Castellón', 'Ceuta', 'Ciudad Real',
    'Córdoba', 'Cuenca', 'Girona', 'Granada', 'Guadalajara', 'Gipuzkoa', 'Huelva', 'Huesca', 'Jaén', 'La Rioja',
    'Las Palmas', 'León', 'Lleida', 'Lugo', 'Madrid', 'Málaga', 'Melilla', 'Murcia', 'Navarra', 'Ourense',
    'Palencia', 'Pontevedra', 'Salamanca', 'Santa Cruz de Tenerife', 'Segovia', 'Sevilla', 'Soria', 'Tarragona',
    'Teruel', 'Toledo', 'Valencia', 'Valladolid', 'Bizkaia', 'Zamora', 'Zaragoza'];

  function $(id) { return document.getElementById(id); }

  function setupLinks() {
    document.querySelectorAll('[data-repo]').forEach(function (a) { a.href = REPO; });
    document.querySelectorAll('[data-repo-path]').forEach(function (a) { a.href = REPO + a.getAttribute('data-repo-path'); });
    if (CONTACT && /^[^\s@<>"]+@[^\s@<>"]+\.[a-z]{2,}$/i.test(CONTACT)) {
      document.querySelectorAll('.contact-link').forEach(function (a) {
        a.href = 'mailto:' + CONTACT;
        if (a.classList.contains('contact-text')) a.textContent = CONTACT;
      });
    }
  }

  // De dónde viene la visita: ?ref= o utm_source, si no el dominio que la envió, si no "directo".
  function source() {
    try {
      var q = new URLSearchParams(location.search);
      var s = q.get('ref') || q.get('utm_source');
      if (!s && document.referrer) {
        var h = new URL(document.referrer).hostname.replace(/^www\./, '');
        if (h && h !== location.hostname) s = h;
      }
      s = String(s || 'directo').replace(/[^\w.\-]/g, '').slice(0, 60);
      return s || 'directo';
    } catch (e) { return 'directo'; }
  }

  function radio(form, name) {
    var el = form.querySelector('input[name="' + name + '"]:checked');
    return el ? el.value : null;
  }

  function say(text, kind) {
    var st = $('wl-status');
    st.textContent = text;
    st.className = 'status' + (kind ? ' ' + kind : '');
  }

  function setupForm() {
    var form = $('wl-form');
    if (!form) return;

    var sel = $('wl-province');
    PROVINCES.slice().sort(function (a, b) { return a.localeCompare(b, 'es'); }).concat(['Fuera de España'])
      .forEach(function (p) { var o = document.createElement('option'); o.value = p; o.textContent = p; sel.appendChild(o); });

    if (!CONFIGURED) {
      $('wl-closed').hidden = false;
      form.hidden = true;
      return;
    }

    var src = source();
    var sending = false;
    form.addEventListener('submit', function (ev) {
      ev.preventDefault();
      if (sending) return;
      var email = $('wl-email').value.trim();
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email) || email.length > 254) {
        say('Revisa el correo: parece que falta algo.', 'error');
        $('wl-email').focus();
        return;
      }
      if (!$('wl-consent').checked) {
        say('Para apuntarte tienes que aceptar el aviso de privacidad.', 'error');
        $('wl-consent').focus();
        return;
      }
      var body = {
        p_email: email,
        p_name: $('wl-name').value.trim().slice(0, 80) || null,
        p_province: sel.value || null,
        p_for_whom: radio(form, 'for_whom'),
        p_has_android: radio(form, 'has_android'),
        p_source: src,
        p_consent: true,
        p_website: $('wl-website').value
      };
      var headers = { 'apikey': KEY, 'Content-Type': 'application/json' };
      if (KEY.indexOf('eyJ') === 0) headers.Authorization = 'Bearer ' + KEY;

      sending = true;
      var btn = $('wl-submit');
      btn.disabled = true;
      say('Enviando…', '');
      fetch(URL_ + '/rest/v1/rpc/join_waitlist', {
        method: 'POST', headers: headers, body: JSON.stringify(body),
        credentials: 'omit', referrerPolicy: 'no-referrer'
      }).then(function (r) {
        if (!r.ok) throw new Error('http ' + r.status);
        return r.json();
      }).then(function (res) {
        if (res === 'ok') {
          form.reset();
          say('¡Hecho! Te escribiremos cuando el móvil esté listo. No tienes que hacer nada más.', 'ok');
        } else if (res === 'busy') {
          say('Ahora mismo se está apuntando mucha gente. Prueba otra vez en unos minutos.', 'error');
        } else {
          say('Revisa el correo y los datos: algo no está bien escrito.', 'error');
        }
      }).catch(function () {
        say('No se ha podido enviar. Comprueba tu conexión y prueba otra vez.', 'error');
      }).then(function () {
        sending = false;
        btn.disabled = false;
      });
    });
  }

  function start() { setupLinks(); setupForm(); }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();
