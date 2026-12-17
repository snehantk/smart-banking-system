document.addEventListener('DOMContentLoaded', () => {
  const portalScene = SmartBank3D.initIntroPortal3D('intro-3d-canvas');

  const logoBtn = document.getElementById('enter-website-logo');
  const ctaPill = document.getElementById('enter-website-cta');
  const stage = document.getElementById('intro-stage');
  const flash = document.getElementById('portal-flash');

  let launched = false;
  const enterWebsite = () => {
    if (launched) return;
    launched = true;

    if (stage) stage.classList.add('launching');
    if (flash) {
      setTimeout(() => flash.classList.add('active'), 180);
    }

    portalScene.triggerLaunch(() => {
      window.location.href = 'home.html?intro=1';
    });
  };

  if (logoBtn) {
    logoBtn.addEventListener('click', enterWebsite);
  }
  if (ctaPill) {
    ctaPill.addEventListener('click', enterWebsite);
  }
});
