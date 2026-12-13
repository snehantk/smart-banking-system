document.addEventListener('DOMContentLoaded', () => {
  SmartBank3D.initAmbientMesh('ambient-bg-canvas');
  SmartBank3D.initLandingHero3D('landing-hero-3d');

  const mobileBtn = document.getElementById('landing-mobile-btn');
  const navLinks = document.getElementById('landing-nav-links');
  if (mobileBtn && navLinks) {
    mobileBtn.addEventListener('click', () => navLinks.classList.toggle('mobile-open'));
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
