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
  // Phone mode must never auto-open the web's side result panel.
  root.classList.add('tera-phone');
  syncChat();
  try {
    if (window.__teraMobileObserver) {
      window.__teraMobileObserver.disconnect();
    }
    var obs = new MutationObserver(function () { syncChat(); });
    obs.observe(root, { childList: true, subtree: true });
    window.__teraMobileObserver = obs;
  } catch (e) {}
})();
