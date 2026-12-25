/**
 * Smart Banking & Financial Management System - Lightweight Three.js 3D Scenes
 * Designed to degrade gracefully if WebGL is unavailable.
 */

const SmartBank3D = (() => {
  const THREE_CDN = 'https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js';
  const activeCardScenes = {};
  const latestCardArgs = {};
  const lastCardSignature = {};
  let threeLoadPromise = null;

  function ensureThree(onReady) {
    if (typeof THREE !== 'undefined') {
      if (onReady) onReady();
      return Promise.resolve();
    }
    if (!window.WebGLRenderingContext) return Promise.resolve();
    if (!threeLoadPromise) {
      if (typeof SmartBankAPI !== 'undefined' && SmartBankAPI.loadScript) {
        threeLoadPromise = SmartBankAPI.loadScript(THREE_CDN).catch(() => {});
      } else {
        threeLoadPromise = new Promise((resolve) => {
          const s = document.createElement('script');
          s.src = THREE_CDN;
          s.async = true;
          s.onload = () => resolve();
          s.onerror = () => resolve();
          document.head.appendChild(s);
        });
      }
    }
    if (onReady) {
      threeLoadPromise.then(() => {
        if (typeof THREE !== 'undefined') onReady();
      });
    }
    return threeLoadPromise;
  }

  function isWebGLAvailable() {
    try {
      if (typeof THREE === 'undefined') return false;
      const canvas = document.createElement('canvas');
      return !!(window.WebGLRenderingContext && (canvas.getContext('webgl') || canvas.getContext('experimental-webgl')));
    } catch {
      return false;
    }
  }

  function initAmbientMesh(canvasId) {
    const canvas = document.getElementById(canvasId);
    if (!canvas) return;
    if (typeof THREE === 'undefined') {
      ensureThree(() => initAmbientMesh(canvasId));
      return;
    }
    if (!isWebGLAvailable()) return;

    try {
      const renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: false });
      renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
      const parent = canvas.parentElement;
      const width = parent.clientWidth || window.innerWidth;
      const height = parent.clientHeight || 560;
      renderer.setSize(width, height);

      const scene = new THREE.Scene();
      const camera = new THREE.PerspectiveCamera(55, width / height, 0.1, 1000);
      camera.position.z = 26;

      const count = 140;
      const geometry = new THREE.BufferGeometry();
      const positions = new Float32Array(count * 3);
      for (let i = 0; i < count; i++) {
        positions[i * 3] = (Math.random() - 0.5) * 48;
        positions[i * 3 + 1] = (Math.random() - 0.5) * 28;
        positions[i * 3 + 2] = (Math.random() - 0.5) * 18;
      }
      geometry.setAttribute('position', new THREE.BufferAttribute(positions, 3));

      const material = new THREE.PointsMaterial({
        color: 0x2dd4bf,
        size: 0.28,
        transparent: true,
        opacity: 0.65
      });
      const points = new THREE.Points(geometry, material);
      scene.add(points);

      window.addEventListener('resize', () => {
        const w = parent.clientWidth || window.innerWidth;
        const h = parent.clientHeight || 560;
        camera.aspect = w / h;
        camera.updateProjectionMatrix();
        renderer.setSize(w, h);
      });

      const animate = () => {
        requestAnimationFrame(animate);
        if (document.hidden) return;
        points.rotation.y += 0.0009;
        points.rotation.x += 0.0004;
        renderer.render(scene, camera);
      };
      animate();
    } catch {
      // Fallback gracefully
    }
  }

  function initLandingHero3D(containerId) {
    const container = document.getElementById(containerId);
    if (!container) return;

    if (!isWebGLAvailable()) {
      container.innerHTML = `
        <div style="text-align:center;padding:40px;color:#e2e8f0;">
          <i class="bi bi-coin" style="font-size:4.5rem;color:#2dd4bf;"></i>
          <h3 style="margin-top:14px;">SmartBank Digital Vault</h3>
          <p style="font-size:0.88rem;color:#94a3b8;margin-top:6px;">Secure Banking & Financial Intelligence</p>
        </div>`;
      if (typeof THREE === 'undefined') {
        ensureThree(() => {
          if (isWebGLAvailable()) initLandingHero3D(containerId);
        });
      }
      return;
    }

    try {
      const width = container.clientWidth || 440;
      const height = container.clientHeight || 410;

      const scene = new THREE.Scene();
      const camera = new THREE.PerspectiveCamera(42, width / height, 0.1, 100);
      camera.position.set(0, 0.4, 7.2);

      const renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
      renderer.setSize(width, height);
      renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
      container.innerHTML = '';
      container.appendChild(renderer.domElement);

      const ambient = new THREE.AmbientLight(0xffffff, 0.75);
      scene.add(ambient);

      const keyLight = new THREE.DirectionalLight(0x2dd4bf, 1.8);
      keyLight.position.set(5, 6, 5);
      scene.add(keyLight);

      const rimLight = new THREE.DirectionalLight(0x60a5fa, 1.2);
      rimLight.position.set(-5, -3, 4);
      scene.add(rimLight);

      const root = new THREE.Group();
      scene.add(root);

      // 3D Rotating Bank Coin / Token
      const coinGeo = new THREE.CylinderGeometry(1.45, 1.45, 0.24, 48);
      const coinMat = new THREE.MeshStandardMaterial({
        color: 0x14b8a6,
        metalness: 0.72,
        roughness: 0.22
      });
      const coin = new THREE.Mesh(coinGeo, coinMat);
      coin.rotation.x = Math.PI / 2;
      root.add(coin);

      const innerRingGeo = new THREE.TorusGeometry(1.05, 0.06, 16, 48);
      const innerRingMat = new THREE.MeshStandardMaterial({
        color: 0xf8fafc,
        metalness: 0.85,
        roughness: 0.18
      });
      const innerRingFront = new THREE.Mesh(innerRingGeo, innerRingMat);
      innerRingFront.position.z = 0.13;
      root.add(innerRingFront);

      const innerRingBack = new THREE.Mesh(innerRingGeo, innerRingMat);
      innerRingBack.position.z = -0.13;
      root.add(innerRingBack);

      // Orbiting Ring
      const orbitGeo = new THREE.TorusGeometry(2.35, 0.035, 12, 64);
      const orbitMat = new THREE.MeshStandardMaterial({
        color: 0x2dd4bf,
        emissive: 0x0d9488,
        emissiveIntensity: 0.5,
        transparent: true,
        opacity: 0.8
      });
      const orbitRing = new THREE.Mesh(orbitGeo, orbitMat);
      orbitRing.rotation.x = 1.15;
      orbitRing.rotation.y = 0.4;
      scene.add(orbitRing);

      // Floating Geometric Financial Nodes
      const nodeColors = [0x2dd4bf, 0x38bdf8, 0xfbbf24, 0x14b8a6];
      const nodes = [];
      for (let i = 0; i < 4; i++) {
        const geo = i % 2 === 0 ? new THREE.OctahedronGeometry(0.24, 0) : new THREE.BoxGeometry(0.32, 0.32, 0.32);
        const mat = new THREE.MeshStandardMaterial({
          color: nodeColors[i],
          metalness: 0.55,
          roughness: 0.25
        });
        const mesh = new THREE.Mesh(geo, mat);
        nodes.push({ mesh, angle: (Math.PI / 2) * i, radius: 2.35 });
        scene.add(mesh);
      }

      // Interactive pointer & touch tilt
      let targetX = 0;
      let targetY = 0;
      const updateTilt = (clientX, clientY) => {
        const rect = container.getBoundingClientRect();
        const nx = ((clientX - rect.left) / rect.width) * 2 - 1;
        const ny = ((clientY - rect.top) / rect.height) * 2 - 1;
        targetY = nx * 0.55;
        targetX = ny * 0.35;
      };
      container.addEventListener('pointermove', (e) => updateTilt(e.clientX, e.clientY));
      container.addEventListener('touchmove', (e) => {
        if (e.touches && e.touches[0]) updateTilt(e.touches[0].clientX, e.touches[0].clientY);
      }, { passive: true });
      container.addEventListener('pointerleave', () => {
        targetX = 0;
        targetY = 0;
      });
      container.addEventListener('touchend', () => {
        targetX = 0;
        targetY = 0;
      });

      window.addEventListener('resize', () => {
        const w = container.clientWidth || 440;
        const h = container.clientHeight || 410;
        camera.aspect = w / h;
        camera.updateProjectionMatrix();
        renderer.setSize(w, h);
      });

      let clockTime = 0;
      let introBoost = 1.0;
      const animate = () => {
        requestAnimationFrame(animate);
        if (document.hidden) return;
        clockTime += 0.018;
        introBoost = Math.max(0, introBoost - 0.018);
        const s = 1 - introBoost * 0.55;
        root.scale.set(s, s, s);

        root.rotation.y += 0.012 + introBoost * 0.09 + (targetY - root.rotation.y) * 0.02;
        root.rotation.x += (targetX - root.rotation.x) * 0.06;
        root.position.y = Math.sin(clockTime) * 0.14;

        orbitRing.rotation.z += 0.006 + introBoost * 0.04;

        nodes.forEach((n, idx) => {
          const a = n.angle + clockTime * 0.7;
          n.mesh.position.x = Math.cos(a) * n.radius;
          n.mesh.position.y = Math.sin(a * 1.1) * 0.85 + Math.cos(clockTime + idx) * 0.15;
          n.mesh.position.z = Math.sin(a) * 1.4;
          n.mesh.rotation.x += 0.02;
          n.mesh.rotation.y += 0.025;
        });

        renderer.render(scene, camera);
      };
      animate();
    } catch {
      // Fallback already handled
    }
  }

  function createCardTexture(cardInfo) {
    const canvas = document.createElement('canvas');
    canvas.width = 768;
    canvas.height = 480;
    const ctx = canvas.getContext('2d');

    const grad = ctx.createLinearGradient(0, 0, 768, 480);
    grad.addColorStop(0, '#050d1a');
    grad.addColorStop(0.45, '#102a4c');
    grad.addColorStop(0.8, '#1e40af');
    grad.addColorStop(1, '#0d9488');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 768, 480);

    // Subtle decorative circles
    ctx.fillStyle = 'rgba(251, 191, 36, 0.14)';
    ctx.beginPath();
    ctx.arc(640, 95, 160, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = 'rgba(255, 255, 255, 0.06)';
    ctx.beginPath();
    ctx.arc(140, 420, 180, 0, Math.PI * 2);
    ctx.fill();

    // Brand Title
    ctx.fillStyle = '#ffffff';
    ctx.font = 'bold 30px sans-serif';
    ctx.fillText('SMARTBANK', 46, 66);

    ctx.fillStyle = '#2dd4bf';
    ctx.font = 'bold 20px sans-serif';
    ctx.fillText((cardInfo.accountType || 'SAVINGS') + ' VIRTUAL CARD', 46, 98);

    // EMV Chip
    ctx.fillStyle = '#fbbf24';
    ctx.fillRect(48, 155, 76, 56);
    ctx.strokeStyle = '#92400e';
    ctx.lineWidth = 2;
    ctx.strokeRect(48, 155, 76, 56);

    // Account / Card Number
    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 34px monospace';
    ctx.fillText(cardInfo.maskedNumber || 'SB •••• •••• 5890', 48, 290);

    // Cardholder & Balance
    ctx.fillStyle = '#94a3b8';
    ctx.font = '18px sans-serif';
    ctx.fillText('ACCOUNT HOLDER', 48, 365);
    ctx.fillText('SIMULATED BALANCE', 450, 365);

    ctx.fillStyle = '#ffffff';
    ctx.font = 'bold 24px sans-serif';
    ctx.fillText((cardInfo.holderName || 'DEMO USER').toUpperCase(), 48, 405);

    ctx.fillStyle = '#2dd4bf';
    ctx.font = 'bold 26px sans-serif';
    ctx.fillText(cardInfo.balanceText || '₹0.00', 450, 405);

    const texture = new THREE.CanvasTexture(canvas);
    texture.anisotropy = 4;
    return texture;
  }

  function initInteractiveCard3D(containerId, cardInfo = {}) {
    const container = document.getElementById(containerId);
    if (!container) return;

    latestCardArgs[containerId] = cardInfo;
    const sig = JSON.stringify(cardInfo || {});
    if (lastCardSignature[containerId] === sig && typeof THREE !== 'undefined' && activeCardScenes[containerId]) {
      return;
    }

    if (!isWebGLAvailable()) {
      container.innerHTML = `
        <div style="height:100%;padding:24px;display:flex;flex-direction:column;justify-content:space-between;color:#fff;">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <strong>SMARTBANK</strong>
            <span class="badge badge-teal">${cardInfo.accountType || 'SAVINGS'}</span>
          </div>
          <div class="mono" style="font-size:1.2rem;letter-spacing:2px;">${cardInfo.maskedNumber || 'SB •••• •••• 0000'}</div>
          <div style="display:flex;justify-content:space-between;">
            <span>${cardInfo.holderName || 'Customer'}</span>
            <strong>${cardInfo.balanceText || '₹0.00'}</strong>
          </div>
        </div>`;
      if (typeof THREE === 'undefined') {
        ensureThree(() => {
          if (isWebGLAvailable() && latestCardArgs[containerId]) {
            initInteractiveCard3D(containerId, latestCardArgs[containerId]);
          }
        });
      }
      return;
    }

    lastCardSignature[containerId] = sig;

    try {
      if (activeCardScenes[containerId]) {
        activeCardScenes[containerId]();
        delete activeCardScenes[containerId];
      }

      const width = container.clientWidth || 380;
      const height = container.clientHeight || 230;

      const scene = new THREE.Scene();
      const camera = new THREE.PerspectiveCamera(36, width / height, 0.1, 100);
      camera.position.set(0, 0, 5.2);

      const renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
      renderer.setSize(width, height);
      renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
      container.innerHTML = '<div class="card-3d-hint"><i class="bi bi-mouse"></i> Move cursor to tilt card</div>';
      container.prepend(renderer.domElement);

      const light1 = new THREE.AmbientLight(0xffffff, 1.0);
      scene.add(light1);
      const light2 = new THREE.DirectionalLight(0x2dd4bf, 0.8);
      light2.position.set(3, 4, 4);
      scene.add(light2);

      const frontTex = createCardTexture(cardInfo);
      const sideMat = new THREE.MeshStandardMaterial({ color: 0x0f2744, metalness: 0.7, roughness: 0.3 });
      const frontMat = new THREE.MeshStandardMaterial({ map: frontTex, metalness: 0.25, roughness: 0.35 });
      const backMat = new THREE.MeshStandardMaterial({ color: 0x0b1d36, metalness: 0.5, roughness: 0.4 });

      const cardGeo = new THREE.BoxGeometry(3.4, 2.12, 0.08);
      const cardMesh = new THREE.Mesh(cardGeo, [sideMat, sideMat, sideMat, sideMat, frontMat, backMat]);
      scene.add(cardMesh);

      let targetRx = 0.06;
      let targetRy = -0.14;
      const updateCardTilt = (clientX, clientY) => {
        const rect = container.getBoundingClientRect();
        const nx = ((clientX - rect.left) / rect.width) * 2 - 1;
        const ny = ((clientY - rect.top) / rect.height) * 2 - 1;
        targetRy = nx * 0.45;
        targetRx = ny * 0.32;
      };
      const onPointerMove = (e) => updateCardTilt(e.clientX, e.clientY);
      const onTouchMove = (e) => {
        if (e.touches && e.touches[0]) updateCardTilt(e.touches[0].clientX, e.touches[0].clientY);
      };
      const onPointerLeave = () => {
        targetRx = 0.06;
        targetRy = -0.14;
      };
      const onResize = () => {
        const w = container.clientWidth || 380;
        const h = container.clientHeight || 230;
        camera.aspect = w / h;
        camera.updateProjectionMatrix();
        renderer.setSize(w, h);
      };

      container.addEventListener('pointermove', onPointerMove);
      container.addEventListener('touchmove', onTouchMove, { passive: true });
      container.addEventListener('pointerleave', onPointerLeave);
      container.addEventListener('touchend', onPointerLeave);
      window.addEventListener('resize', onResize);

      let t = 0;
      let animId = null;
      let disposed = false;
      const animate = () => {
        if (disposed) return;
        animId = requestAnimationFrame(animate);
        if (document.hidden) return;
        t += 0.02;
        cardMesh.rotation.x += (targetRx - cardMesh.rotation.x) * 0.08;
        cardMesh.rotation.y += (targetRy + Math.sin(t) * 0.06 - cardMesh.rotation.y) * 0.08;
        cardMesh.position.y = Math.sin(t * 0.9) * 0.05;
        renderer.render(scene, camera);
      };
      animate();

      activeCardScenes[containerId] = () => {
        disposed = true;
        if (animId) cancelAnimationFrame(animId);
        container.removeEventListener('pointermove', onPointerMove);
        container.removeEventListener('touchmove', onTouchMove);
        container.removeEventListener('pointerleave', onPointerLeave);
        container.removeEventListener('touchend', onPointerLeave);
        window.removeEventListener('resize', onResize);
        cardGeo.dispose();
        frontTex.dispose();
        sideMat.dispose();
        frontMat.dispose();
        backMat.dispose();
        renderer.dispose();
      };
    } catch {
      // Safe fallback
    }
  }

  function initIntroPortal3D(canvasId) {
    const canvas = document.getElementById(canvasId);
    if (!canvas || !isWebGLAvailable()) {
      return { triggerLaunch: (cb) => setTimeout(cb, 320) };
    }

    try {
      const renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true });
      renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
      renderer.setSize(window.innerWidth, window.innerHeight);

      const scene = new THREE.Scene();
      const camera = new THREE.PerspectiveCamera(50, window.innerWidth / window.innerHeight, 0.1, 200);
      camera.position.set(0, 0, 14);

      scene.add(new THREE.AmbientLight(0xffffff, 0.85));
      const tealLight = new THREE.PointLight(0x2dd4bf, 2.2, 40);
      tealLight.position.set(6, 5, 8);
      scene.add(tealLight);
      const goldLight = new THREE.PointLight(0xfbbf24, 1.6, 40);
      goldLight.position.set(-6, -4, 6);
      scene.add(goldLight);

      const portalGroup = new THREE.Group();
      scene.add(portalGroup);

      // Outer & inner orbital torus rings behind the clickable logo
      const outerRing = new THREE.Mesh(
        new THREE.TorusGeometry(4.4, 0.045, 16, 96),
        new THREE.MeshStandardMaterial({ color: 0x2dd4bf, emissive: 0x0d9488, emissiveIntensity: 0.6, metalness: 0.7, roughness: 0.2 })
      );
      outerRing.rotation.x = 0.55;
      portalGroup.add(outerRing);

      const innerRing = new THREE.Mesh(
        new THREE.TorusGeometry(3.5, 0.035, 16, 80),
        new THREE.MeshStandardMaterial({ color: 0xfbbf24, emissive: 0xb45309, emissiveIntensity: 0.45, metalness: 0.8, roughness: 0.2 })
      );
      innerRing.rotation.y = 0.65;
      portalGroup.add(innerRing);

      // Floating geometric crystals
      const crystals = [];
      const crystalColors = [0x2dd4bf, 0x38bdf8, 0xfbbf24, 0x818cf8, 0x14b8a6, 0x60a5fa];
      for (let i = 0; i < 10; i++) {
        const mesh = new THREE.Mesh(
          i % 2 === 0 ? new THREE.OctahedronGeometry(0.28, 0) : new THREE.IcosahedronGeometry(0.24, 0),
          new THREE.MeshStandardMaterial({ color: crystalColors[i % crystalColors.length], metalness: 0.65, roughness: 0.22 })
        );
        const angle = (Math.PI * 2 * i) / 10;
        const radius = 5.4 + (i % 3) * 1.1;
        mesh.position.set(Math.cos(angle) * radius, Math.sin(angle) * (radius * 0.58), (Math.random() - 0.5) * 4);
        crystals.push({ mesh, angle, radius, speed: 0.25 + (i % 3) * 0.12 });
        scene.add(mesh);
      }

      // Ambient particle starfield
      const pCount = 220;
      const pGeo = new THREE.BufferGeometry();
      const pPos = new Float32Array(pCount * 3);
      for (let i = 0; i < pCount; i++) {
        pPos[i * 3] = (Math.random() - 0.5) * 38;
        pPos[i * 3 + 1] = (Math.random() - 0.5) * 24;
        pPos[i * 3 + 2] = (Math.random() - 0.5) * 20;
      }
      pGeo.setAttribute('position', new THREE.BufferAttribute(pPos, 3));
      const particles = new THREE.Points(
        pGeo,
        new THREE.PointsMaterial({ color: 0x5eead4, size: 0.14, transparent: true, opacity: 0.72 })
      );
      scene.add(particles);

      let mouseX = 0;
      let mouseY = 0;
      window.addEventListener('pointermove', (e) => {
        mouseX = (e.clientX / window.innerWidth) * 2 - 1;
        mouseY = (e.clientY / window.innerHeight) * 2 - 1;
      });

      window.addEventListener('resize', () => {
        camera.aspect = window.innerWidth / window.innerHeight;
        camera.updateProjectionMatrix();
        renderer.setSize(window.innerWidth, window.innerHeight);
      });

      let launching = false;
      let launchProgress = 0;
      let t = 0;

      const animate = () => {
        requestAnimationFrame(animate);
        if (document.hidden) return;
        t += 0.014;

        const speedMult = launching ? (1 + launchProgress * 12) : 1;
        outerRing.rotation.z += 0.004 * speedMult;
        outerRing.rotation.y += 0.003 * speedMult;
        innerRing.rotation.x -= 0.005 * speedMult;
        innerRing.rotation.z -= 0.004 * speedMult;

        portalGroup.rotation.y += (mouseX * 0.25 - portalGroup.rotation.y) * 0.04;
        portalGroup.rotation.x += (-mouseY * 0.18 - portalGroup.rotation.x) * 0.04;

        particles.rotation.y += 0.0012 * speedMult;
        crystals.forEach((c, idx) => {
          const a = c.angle + t * c.speed;
          c.mesh.position.x = Math.cos(a) * c.radius * (launching ? 1 + launchProgress * 0.8 : 1);
          c.mesh.position.y = Math.sin(a) * c.radius * 0.56 + Math.sin(t * 2 + idx) * 0.2;
          c.mesh.rotation.x += 0.018 * speedMult;
          c.mesh.rotation.y += 0.022 * speedMult;
        });

        if (launching) {
          launchProgress = Math.min(1, launchProgress + 0.035);
          camera.position.z = 14 - launchProgress * 10.5;
          portalGroup.scale.setScalar(1 + launchProgress * 1.4);
        }

        renderer.render(scene, camera);
      };
      animate();

      return {
        triggerLaunch(callback) {
          launching = true;
          setTimeout(callback, 650);
        }
      };
    } catch {
      return { triggerLaunch: (cb) => setTimeout(cb, 320) };
    }
  }

  return {
    initAmbientMesh,
    initLandingHero3D,
    initInteractiveCard3D,
    initIntroPortal3D
  };
})();
