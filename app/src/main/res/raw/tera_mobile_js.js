(function () {
  var root = document.documentElement;
  var body = document.body;
  var generation = (window.__teraMobileGeneration || 0) + 1;
  window.__teraMobileGeneration = generation;
  try {
    if (window.__teraMobileObserver) {
      window.__teraMobileObserver.disconnect();
      window.__teraMobileObserver = null;
    }
  } catch (e) {}

  function panelOpen() {
    var nodes = document.querySelectorAll('.agent-result');
    for (var i = 0; i < nodes.length; i++) {
      var el = nodes[i];
      if (el.classList.contains('hidden-mode')) continue;
      var style = window.getComputedStyle(el);
      if (style.display === 'none' || style.visibility === 'hidden') continue;
      if (el.offsetWidth > 0 && el.offsetHeight > 0) return true;
    }
    return false;
  }

  function setViewport(content) {
    var meta = document.querySelector('meta[name="viewport"]');
    if (!meta) {
      meta = document.createElement('meta');
      meta.setAttribute('name', 'viewport');
      (document.head || root).appendChild(meta);
    }
    meta.setAttribute('content', content);
  }

  function syncChat() {
    var chat = !!document.querySelector('.agent-history');
    if (chat) {
      root.classList.add('tera-chat');
    } else {
      root.classList.remove('tera-chat');
    }
  }

  if (desktop) {
    root.classList.remove('tera-phone');
    root.classList.remove('tera-result-open');
    try { delete window.__teraResult; } catch (e) { window.__teraResult = null; }
    var oldReopen = document.getElementById('tera-result-reopen');
    var oldClose = document.getElementById('tera-result-close');
    if (oldReopen) oldReopen.hidden = true;
    if (oldClose) oldClose.hidden = true;
    var readerOpen = null;

    function syncDesktop() {
      var open = panelOpen();
      if (open === readerOpen) return;
      var firstRun = readerOpen === null;
      readerOpen = open;
      if (open) {
        // In desktop mode the result viewer still becomes a readable full-screen phone panel.
        root.classList.add('tera-mobile');
        root.classList.remove('tera-chat');
        setViewport('width=device-width, initial-scale=1, maximum-scale=5, user-scalable=yes');
        root.style.removeProperty('min-width');
        if (body) body.style.removeProperty('min-width');
      } else {
        root.classList.remove('tera-mobile');
        root.classList.remove('tera-chat');
        if (!firstRun) {
          var visibleWidth = root.clientWidth || window.innerWidth || 412;
          var desktopScale = Math.max(0.15, Math.min(1, visibleWidth / 1280));
          setViewport('width=1280, initial-scale=' + desktopScale.toFixed(4)
            + ', maximum-scale=5, user-scalable=yes');
        }
        root.style.setProperty('min-width', '1280px', 'important');
        if (body) body.style.setProperty('min-width', '1280px', 'important');
      }
      window.dispatchEvent(new Event('resize'));
    }

    syncDesktop();
    try {
      if (window.__teraMobileObserver) {
        window.__teraMobileObserver.disconnect();
      }
      var desktopObs = new MutationObserver(function () {
        if (generation !== window.__teraMobileGeneration) return;
        syncDesktop();
      });
      desktopObs.observe(root, {
        childList: true,
        subtree: true,
        attributes: true,
        attributeFilter: ['class', 'style']
      });
      window.__teraMobileObserver = desktopObs;
    } catch (e) {}
    return;
  }

  root.classList.add('tera-mobile');
  // Phone mode must never auto-open the web's side result panel. The user
  // can open it from the app menu ("Lihat file") and close it again.
  root.classList.add('tera-phone');
  syncChat();

  // The script can run again on the same page (for example after switching
  // dark mode), so drop the old buttons and keep the panel state instead of
  // stacking duplicate buttons.
  var wasResultOpen = root.classList.contains('tera-result-open');
  var staleButtons = document.querySelectorAll('#tera-result-reopen, #tera-result-close, #tera-sidebar-toggle');
  for (var s = 0; s < staleButtons.length; s++) {
    if (staleButtons[s].parentNode) staleButtons[s].parentNode.removeChild(staleButtons[s]);
  }

  var closeButton = null;
  var sidebarButton = null;
  var SIDEBAR_FALLBACK_SVG = '<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="3"></rect><path d="M9 4v16"></path><path d="M6 8h.01M6 11h.01M6 14h.01"></path></svg>';

  function getSidebarFold() {
    return document.querySelector('.side-bar .fold-icon-bg')
      || document.querySelector('.web-chat-history-bar .toggle-container .fold-icon-bg');
  }

  function sidebarIsOpen() {
    var bar = document.querySelector('.chat-history-bar.web-chat-history-bar');
    if (!bar) return false;
    var style = window.getComputedStyle(bar);
    return style.display !== 'none' && style.visibility !== 'hidden'
      && bar.offsetWidth > 0 && bar.offsetHeight > 0;
  }

  function ensureSidebarButton() {
    var container = document.body || root;
    if (sidebarButton && !sidebarButton.isConnected) sidebarButton = null;
    if (!sidebarButton) {
      sidebarButton = document.createElement('button');
      sidebarButton.id = 'tera-sidebar-toggle';
      sidebarButton.type = 'button';
      sidebarButton.className = 'tera-sidebar-fab';
      sidebarButton.title = 'Daftar chat';
      sidebarButton.setAttribute('aria-label', 'Daftar chat');
      sidebarButton.innerHTML = SIDEBAR_FALLBACK_SVG;
      sidebarButton.addEventListener('click', function (event) {
        event.preventDefault();
        event.stopPropagation();
        var fold = getSidebarFold();
        if (fold) {
          fold.click();
          sidebarButton.setAttribute('aria-expanded', sidebarIsOpen() ? 'true' : 'false');
        }
      });
      container.appendChild(sidebarButton);
    }
    // Use the website's own sidebar icon so the button looks familiar.
    var siteIcon = document.querySelector('.side-bar .fold-icon-bg img, .web-chat-history-bar .toggle-container .fold-icon-bg img');
    if (siteIcon && siteIcon.src) {
      var img = sidebarButton.querySelector('img');
      if (!img) {
        sidebarButton.innerHTML = '<img alt="" class="tera-sidebar-icon">';
        img = sidebarButton.querySelector('img');
      }
      if (img.getAttribute('src') !== siteIcon.src) img.src = siteIcon.src;
    }
    sidebarButton.setAttribute('aria-expanded', sidebarIsOpen() ? 'true' : 'false');
  }


  var contrastTimer = null;
  var imageRetryTimer = null;

  function parseCssColor(value) {
    if (!value) return null;
    var m = String(value).match(/rgba?\(([^)]+)\)/i);
    if (!m) return null;
    var parts = m[1].split(',');
    if (parts.length < 3) return null;
    var r = parseFloat(parts[0]);
    var g = parseFloat(parts[1]);
    var b = parseFloat(parts[2]);
    var a = parts.length > 3 ? parseFloat(parts[3]) : 1;
    if (isNaN(r) || isNaN(g) || isNaN(b) || isNaN(a)) return null;
    return [r, g, b, a];
  }

  function colorLuminance(c) {
    var vals = [c[0], c[1], c[2]].map(function (v) {
      var x = v / 255;
      return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
    });
    return 0.2126 * vals[0] + 0.7152 * vals[1] + 0.0722 * vals[2];
  }

  function contrastRatio(a, b) {
    var la = colorLuminance(a);
    var lb = colorLuminance(b);
    var hi = Math.max(la, lb);
    var lo = Math.min(la, lb);
    return (hi + 0.05) / (lo + 0.05);
  }

  function blendColor(top, bottom) {
    var a = Math.max(0, Math.min(1, top[3]));
    return [
      top[0] * a + bottom[0] * (1 - a),
      top[1] * a + bottom[1] * (1 - a),
      top[2] * a + bottom[2] * (1 - a),
      1
    ];
  }

  function effectiveBackground(el) {
    var node = el;
    var guard = 0;
    var layers = [];
    while (node && node.nodeType === 1 && guard++ < 40) {
      var style = window.getComputedStyle(node);
      var bg = parseCssColor(style.backgroundColor);
      if (bg && bg[3] > 0.02) {
        layers.push(bg);
        if (bg[3] >= 0.98) break;
      }
      node = node.parentElement;
    }
    var base = [11, 18, 32, 1];
    for (var i = layers.length - 1; i >= 0; i--) base = blendColor(layers[i], base);
    return base;
  }

  function withRetryParam(raw) {
    var hash = '';
    var cut = raw.indexOf('#');
    if (cut >= 0) { hash = raw.slice(cut); raw = raw.slice(0, cut); }
    return raw + (raw.indexOf('?') >= 0 ? '&' : '?') + 'tera_retry=1' + hash;
  }

  function retryImage(img) {
    var raw = img.getAttribute('src') || '';
    if (!raw || raw.indexOf('data:') === 0 || raw.indexOf('blob:') === 0) {
      img.classList.add('tera-img-broken');
      return;
    }
    img.dataset.teraImgRetry = '1';
    img.loading = 'eager';
    img.referrerPolicy = 'no-referrer';
    try { img.src = withRetryParam(raw); } catch (e) {
      img.classList.add('tera-img-broken');
    }
  }

  function watchImage(img) {
    if (img.dataset.teraImgWatch) return;
    img.dataset.teraImgWatch = '1';
    img.addEventListener('error', function () {
      if (this.naturalWidth > 0) return;
      if (!this.dataset.teraImgRetry) {
        retryImage(this);
        return;
      }
      this.classList.add('tera-img-broken');
    });
    img.addEventListener('load', function () {
      if (this.naturalWidth > 0) this.classList.remove('tera-img-broken');
    });
  }

  function retryBrokenImages() {
    var imgs = document.querySelectorAll('img');
    for (var i = 0; i < imgs.length; i++) {
      var img = imgs[i];
      var src = img.getAttribute('src') || '';
      if (!src || src.indexOf('data:') === 0 || src.indexOf('blob:') === 0) continue;
      watchImage(img);
      if (!img.dataset.teraImgRetry && img.complete && img.naturalWidth === 0) {
        retryImage(img);
      }
    }
  }

  function recolorSvgIcon(el, bg, target) {
    var shapes = el.querySelectorAll('path,circle,rect,line,polyline,polygon,ellipse');
    var changed = false;
    for (var k = 0; k < shapes.length; k++) {
      var ss = window.getComputedStyle(shapes[k]);
      var f = parseCssColor(ss.fill);
      var st = parseCssColor(ss.stroke);
      if (f && f[3] >= 0.2 && contrastRatio(f, bg) < 3) {
        shapes[k].style.setProperty('fill', target, 'important');
        changed = true;
      }
      if (st && st[3] >= 0.2 && contrastRatio(st, bg) < 3) {
        shapes[k].style.setProperty('stroke', target, 'important');
        changed = true;
      }
    }
    if (!changed) return false;
    el.style.setProperty('color', target, 'important');
    var sf = parseCssColor(window.getComputedStyle(el).fill);
    if (sf && sf[3] >= 0.2 && contrastRatio(sf, bg) < 3) {
      el.style.setProperty('fill', target, 'important');
    }
    return true;
  }

  function fixDarkContrast() {
    if (!root.classList.contains('tera-dark') || !document.body) return;
    var nodes = document.body.querySelectorAll('*');
    var limit = Math.min(nodes.length, 4000);
    var changed = 0;
    for (var i = 0; i < limit; i++) {
      var el = nodes[i];
      var tag = el.tagName;
      if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'IMG' || tag === 'VIDEO'
          || tag === 'CANVAS' || tag === 'IFRAME' || tag === 'INPUT' || tag === 'TEXTAREA') continue;
      if (el.classList && el.classList.contains('tera-sidebar-fab')) continue;
      var rect = el.getBoundingClientRect();
      if (rect.width < 1 || rect.height < 1) continue;
      var hasText = false;
      for (var c = el.firstChild; c; c = c.nextSibling) {
        if (c.nodeType === 3 && c.nodeValue && c.nodeValue.replace(/\s+/g, '').length > 0) {
          hasText = true;
          break;
        }
      }
      var isIcon = String(tag).toUpperCase() === 'SVG' && rect.width <= 48 && rect.height <= 48
        && !el.closest('.agent-result');
      if (!hasText && !isIcon) continue;
      if (hasText && el.closest('.agent-result') && el.querySelector('img,video,canvas')) continue;
      var bg = effectiveBackground(el);
      if (!bg) continue;
      var target = colorLuminance(bg) > 0.48
        ? 'rgb(15,23,42)' : 'rgb(248,250,252)';
      if (isIcon) {
        if (recolorSvgIcon(el, bg, target)) changed++;
        if (changed > 450) break;
        continue;
      }
      var cs = window.getComputedStyle(el);
      var fg = parseCssColor(cs.color);
      if (!fg || fg[3] < 0.2) continue;
      if (contrastRatio(fg, bg) >= 3) continue;
      el.style.setProperty('color', target, 'important');
      changed++;
      if (changed > 450) break;
    }
  }

  function scheduleContrastFix() {
    if (!root.classList.contains('tera-dark')) return;
    if (contrastTimer) return;
    contrastTimer = window.setTimeout(function () {
      contrastTimer = null;
      if (generation !== window.__teraMobileGeneration) return;
      try { fixDarkContrast(); } catch (e) {}
    }, 350);
  }

  function scheduleImageRetry() {
    if (imageRetryTimer) return;
    imageRetryTimer = window.setTimeout(function () {
      imageRetryTimer = null;
      if (generation !== window.__teraMobileGeneration) return;
      try { retryBrokenImages(); } catch (e) {}
    }, 700);
  }

  window.__teraSidebar = {
    isOpen: sidebarIsOpen,
    toggle: function () {
      var fold = getSidebarFold();
      if (!fold) return false;
      fold.click();
      ensureSidebarButton();
      return true;
    }
  };

  var lastResultPanel = getResultPanel();
  var resultOpenByUser = wasResultOpen && !!lastResultPanel;
  if (!lastResultPanel) root.classList.remove('tera-result-open');

  function panelHasContent(el) {
    if (!el) return false;
    if (el.querySelector('.html-editor-container, .word-reader-wrap, .html-editor-main, .result-md, .code-render-wrap')) return true;
    var text = el.textContent ? el.textContent.replace(/\s+/g, '') : '';
    return text.length > 0;
  }

  function getResultPanel() {
    var nodes = document.querySelectorAll('.agent-history .agent-result');
    var hiddenPanel = null;
    for (var i = 0; i < nodes.length; i++) {
      var el = nodes[i];
      if (!panelHasContent(el)) continue;
      if (!el.classList.contains('hidden-mode')) return el;
      hiddenPanel = el;
    }
    // The web page marks a closed result panel with hidden-mode. Keep it as a
    // candidate so "Lihat file" can bring the same panel back again.
    return hiddenPanel;
  }

  function ensureResultButtons() {
    var container = document.body || root;
    if (closeButton && !closeButton.isConnected) closeButton = null;
    if (!closeButton) {
      closeButton = document.createElement('button');
      closeButton.id = 'tera-result-close';
      closeButton.type = 'button';
      closeButton.className = 'tera-result-fab';
      closeButton.textContent = 'Tutup';
      closeButton.addEventListener('click', function (event) {
        event.preventDefault();
        event.stopPropagation();
        resultOpenByUser = false;
        root.classList.remove('tera-result-open');
        syncResultUi();
      });
      container.appendChild(closeButton);
    }
  }

  function syncResultUi() {
    var panel = getResultPanel();
    if (!panel) {
      lastResultPanel = null;
      resultOpenByUser = false;
      root.classList.remove('tera-result-open');
      if (closeButton) closeButton.hidden = true;
      return;
    }
    if (panel !== lastResultPanel) {
      lastResultPanel = panel;
      resultOpenByUser = false;
    }
    // If the web page closes its panel (hidden-mode), treat it as closed so
    // the menu can offer "Lihat file" again.
    if (panel.classList.contains('hidden-mode')) {
      resultOpenByUser = false;
    }
    // Keep the open state even if the page rewrites the <html> class list.
    if (resultOpenByUser) {
      root.classList.add('tera-result-open');
    } else {
      root.classList.remove('tera-result-open');
    }
    ensureResultButtons();
    if (closeButton) closeButton.hidden = !resultOpenByUser;
  }

  window.__teraResult = {
    hasPanel: function () { return !!getResultPanel(); },
    isOpen: function () { return !!getResultPanel() && root.classList.contains('tera-result-open'); },
    open: function () {
      var panel = getResultPanel();
      if (!panel) return false;
      if (panel.classList.contains('hidden-mode')) {
        panel.classList.remove('hidden-mode');
        if (!panel.classList.contains('right-side-mode') && !panel.classList.contains('full-screen-mode')) {
          panel.classList.add('right-side-mode');
        }
      }
      resultOpenByUser = true;
      root.classList.add('tera-result-open');
      syncResultUi();
      return true;
    },
    close: function () {
      resultOpenByUser = false;
      root.classList.remove('tera-result-open');
      syncResultUi();
      return true;
    }
  };

  syncResultUi();
  ensureSidebarButton();
  scheduleImageRetry();
  scheduleContrastFix();
  try {
    if (window.__teraMobileObserver) {
      window.__teraMobileObserver.disconnect();
    }
    var syncScheduled = false;
    function scheduleSync() {
      if (syncScheduled) return;
      syncScheduled = true;
      (window.requestAnimationFrame || window.setTimeout)(function () {
        syncScheduled = false;
        if (generation !== window.__teraMobileGeneration) return;
        root.classList.add('tera-mobile');
        root.classList.add('tera-phone');
        syncChat();
        syncResultUi();
        ensureSidebarButton();
        scheduleImageRetry();
        scheduleContrastFix();
      }, 0);
    }
    var obs = new MutationObserver(scheduleSync);
    obs.observe(root, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ['class']
    });
    window.__teraMobileObserver = obs;
  } catch (e) {}
})();
