(function () {
  var root = document.documentElement;
  var body = document.body;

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
      var desktopObs = new MutationObserver(function () { syncDesktop(); });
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
  // can open it on demand with the "Lihat file" button and close it again.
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

  var reopenButton = null;
  var closeButton = null;
  var lastResultPanel = getResultPanel();
  var resultOpenByUser = wasResultOpen && !!lastResultPanel;
  if (!lastResultPanel) root.classList.remove('tera-result-open');

  function getResultPanel() {
    return document.querySelector('.agent-history .agent-result:not(.hidden-mode)');
  }

  function ensureResultButtons() {
    var container = document.body || root;
    if (reopenButton && !reopenButton.isConnected) reopenButton = null;
    if (closeButton && !closeButton.isConnected) closeButton = null;
    if (!reopenButton) {
      reopenButton = document.createElement('button');
      reopenButton.id = 'tera-result-reopen';
      reopenButton.type = 'button';
      reopenButton.className = 'tera-result-fab';
      reopenButton.textContent = 'Lihat file';
      reopenButton.addEventListener('click', function (event) {
        event.preventDefault();
        event.stopPropagation();
        if (!getResultPanel()) return;
        resultOpenByUser = true;
        root.classList.add('tera-result-open');
        syncResultUi();
      });
      container.appendChild(reopenButton);
    }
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
      if (reopenButton) reopenButton.hidden = true;
      if (closeButton) closeButton.hidden = true;
      return;
    }
    if (panel !== lastResultPanel) {
      lastResultPanel = panel;
      resultOpenByUser = false;
    }
    // Keep the open state even if the page rewrites the <html> class list.
    if (resultOpenByUser) {
      root.classList.add('tera-result-open');
    } else {
      root.classList.remove('tera-result-open');
    }
    ensureResultButtons();
    if (reopenButton) reopenButton.hidden = resultOpenByUser;
    if (closeButton) closeButton.hidden = !resultOpenByUser;
  }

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
