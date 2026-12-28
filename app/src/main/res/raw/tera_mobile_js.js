(function () {
  var root = document.documentElement;
  if (desktop) {
    root.classList.remove('tera-mobile');
    root.classList.remove('tera-chat');
    return;
  }
  root.classList.add('tera-mobile');

  function sync() {
    var chat = !!document.querySelector('.agent-history');
    if (chat) {
      root.classList.add('tera-chat');
    } else {
      root.classList.remove('tera-chat');
    }
  }

  sync();
  try {
    if (window.__teraMobileObserver) {
      window.__teraMobileObserver.disconnect();
    }
    var obs = new MutationObserver(function () { sync(); });
    obs.observe(document.documentElement, { childList: true, subtree: true });
    window.__teraMobileObserver = obs;
  } catch (e) {}
})();
