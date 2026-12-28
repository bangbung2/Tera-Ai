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
  var staleButtons = document.querySelectorAll('#tera-result-reopen, #tera-result-close');
  for (var s = 0; s < staleButtons.length; s++) {
    if (staleButtons[s].parentNode) staleButtons[s].parentNode.removeChild(staleButtons[s]);
  }

  var closeButton = null;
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
