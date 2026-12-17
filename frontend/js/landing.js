document.addEventListener('DOMContentLoaded', () => {
  const params = new URLSearchParams(window.location.search);
  const curtain = document.getElementById('site-enter-curtain');
  if (curtain && params.get('intro') === '1') {
    curtain.classList.add('active');
    setTimeout(() => {
      curtain.classList.remove('active');
    }, 900);
  }

  SmartBank3D.initAmbientMesh('ambient-bg-canvas');
  SmartBank3D.initLandingHero3D('landing-hero-3d');

  const mobileBtn = document.getElementById('landing-mobile-btn');
  const navLinks = document.getElementById('landing-nav-links');
  const navActions = document.querySelector('.nav-actions');
  if (mobileBtn && navLinks) {
    mobileBtn.addEventListener('click', () => {
      const opening = !navLinks.classList.contains('mobile-open');
      navLinks.classList.toggle('mobile-open', opening);
      if (navActions) navActions.classList.toggle('mobile-open', opening);
    });
    navLinks.querySelectorAll('a').forEach(link => {
      link.addEventListener('click', () => {
        navLinks.classList.remove('mobile-open');
        if (navActions) navActions.classList.remove('mobile-open');
      });
    });
  }

  const contactForm = document.getElementById('landing-contact-form');
  if (contactForm) {
    contactForm.addEventListener('submit', (e) => {
      e.preventDefault();
      SmartBankAPI.showToast('Thank you! Your inquiry has been received by SmartBank Customer Support.', 'success');
      contactForm.reset();
    });
  }
});
