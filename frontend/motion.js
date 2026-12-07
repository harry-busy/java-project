// Reference-inspired motion, without a second animation or scrolling framework.
// Re-run after rendering a route; all additions are reversible in destroyMotion().
let cleanup = [];
let nextId = 0;

export function destroyMotion() {
  for (const dispose of cleanup.splice(0).reverse()) dispose();
}

export function initMotion(root = document) {
  destroyMotion();
  const hero = root.querySelector('.hero');
  if (!hero) return;

  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  const animations = [];
  let frame = 0;
  let intro;
  let words = [];
  let pinExtra = 0;

  const addClass = (element, name) => {
    if (!element || element.classList.contains(name)) return;
    element.classList.add(name);
    cleanup.push(() => element.classList.remove(name));
  };
  const animate = (element, keyframes, options) => {
    if (reduced.matches || !element || !element.animate) return;
    const animation = element.animate(keyframes, options);
    animations.push(animation);
    // Cancellation during route changes is expected, not an unhandled rejection.
    animation.finished.catch(() => {});
  };

  addClass(hero, 'motion-hero');
  for (const [i, line] of [...hero.querySelectorAll('h1 > span')].entries()) {
    animate(line, [
      {transform: 'translateY(50%)', clipPath: 'inset(0 0 100% 0)', opacity: 0},
      {transform: 'translateY(0)', clipPath: 'inset(0 0 0 0)', opacity: 1}
    ], {duration: 850, delay: i * 120, easing: 'cubic-bezier(.2,.8,.2,1)', fill: 'backwards'});
  }
  for (const [i, tag] of [...hero.querySelectorAll('.sticker')].entries()) {
    const originalTransform = getComputedStyle(tag).transform;
    const transform = originalTransform === 'none' ? '' : originalTransform;
    animate(tag, [
      {transform: `${transform} translateY(18px) scale(.7)`, opacity: 0},
      {transform: `${transform} translateY(0) scale(1)`, opacity: 1}
    ], {duration: 650, delay: 300 + i * 150, easing: 'cubic-bezier(.2,1.3,.4,1)', fill: 'backwards'});
  }

  // The reference's ticker bends around an SVG path; a rotated rectangle loses
  // the broad, irregular arc. Repeated text is decorative, so hide it from AT.
  const marquee = document.createElement('div');
  marquee.className = 'motion-marquee';
  marquee.setAttribute('aria-hidden', 'true');
  const pathId = `course26-ribbon-${++nextId}`;
  const phrase = 'COURSE26  ·  STUDENTS  ·  COURSES  ·  REGISTRATIONS  ·  RECORDS  ·  ';
  marquee.innerHTML = `<svg viewBox="0 0 1440 320" xmlns="http://www.w3.org/2000/svg" focusable="false"><defs><path id="${pathId}" d="M-160 270 Q720 -30 1600 220"/></defs><use href="#${pathId}" class="motion-marquee-band"/><text class="motion-marquee-text" dominant-baseline="central"><textPath href="#${pathId}" startOffset="0">${Array.from({length: 6}, () => `<tspan>${phrase}</tspan>`).join('')}</textPath></text></svg>`;
  hero.append(marquee);
  cleanup.push(() => marquee.remove());

  let ribbonAnimation;
  const updateRibbon = () => {
    ribbonAnimation?.remove();
    ribbonAnimation = null;
    if (reduced.matches) return;
    const firstPhrase = marquee.querySelector('tspan');
    const length = firstPhrase?.getComputedTextLength?.();
    if (!Number.isFinite(length) || length <= 0) return;
    const animation = document.createElementNS('http://www.w3.org/2000/svg', 'animate');
    animation.setAttribute('attributeName', 'startOffset');
    animation.setAttribute('from', '0');
    animation.setAttribute('to', String(-length));
    animation.setAttribute('dur', `${Math.max(18, length / 65)}s`);
    animation.setAttribute('repeatCount', 'indefinite');
    marquee.querySelector('textPath').append(animation);
    ribbonAnimation = animation;
    animation.beginElement?.();
  };

  intro = root.querySelector('.intro');
  const paragraph = intro?.querySelector('p');
  if (intro && paragraph) {
    addClass(intro, 'motion-intro');
    const paragraphHTML = paragraph.innerHTML;
    const stage = document.createElement('div');
    stage.className = 'motion-intro-stage';
    while (intro.firstChild) stage.append(intro.firstChild);
    intro.append(stage);

    // Preserve the original paragraphs, emphasis and line breaks. Words remain
    // ordinary inline text for screen readers and browser selection/copying.
    const textNodes = [];
    const walker = document.createTreeWalker(paragraph, NodeFilter.SHOW_TEXT);
    while (walker.nextNode()) textNodes.push(walker.currentNode);
    for (const node of textNodes) {
      const fragment = document.createDocumentFragment();
      for (const token of node.textContent.split(/(\s+)/)) {
        if (!token || /^\s+$/.test(token)) {
          fragment.append(document.createTextNode(token));
        } else {
          const word = document.createElement('span');
          word.className = 'motion-word';
          word.textContent = token;
          fragment.append(word);
          words.push(word);
        }
      }
      node.replaceWith(fragment);
    }
    cleanup.push(() => {
      paragraph.innerHTML = paragraphHTML;
      while (stage.firstChild) intro.insertBefore(stage.firstChild, stage);
      stage.remove();
      intro.style.removeProperty('--motion-pin-extra');
    });
  }

  const services = root.querySelector('.capabilities');
  const list = services?.querySelector('.service-list');
  if (services && list) {
    addClass(services, 'motion-services');
    const windingPath = document.createElement('div');
    windingPath.className = 'motion-service-path';
    windingPath.setAttribute('aria-hidden', 'true');
    windingPath.innerHTML = '<svg viewBox="0 0 1000 800" preserveAspectRatio="none" xmlns="http://www.w3.org/2000/svg" focusable="false"><path d="M90 0C870 0 940 160 440 210S-90 400 540 420 1020 630 370 660 120 750 830 800"/></svg>';
    list.prepend(windingPath);
    cleanup.push(() => windingPath.remove());
  }

  const faq = root.querySelector('.faq-section');
  addClass(faq, 'motion-faq');
  const footer = document.querySelector('.footer');
  addClass(footer, 'motion-footer');
  const footerLogo = footer?.querySelector('.footer-logo');
  if (footer && footerLogo && 'IntersectionObserver' in window) {
    const observer = new IntersectionObserver(entries => {
      if (!entries.some(entry => entry.isIntersecting)) return;
      animate(footerLogo, [
        {transform: 'scaleY(.75)', opacity: .5},
        {transform: 'scaleY(1.06)', opacity: 1, offset: .7},
        {transform: 'scaleY(1)', opacity: 1}
      ], {duration: 900, easing: 'cubic-bezier(.2,.8,.2,1)'});
      observer.disconnect();
    }, {threshold: .15});
    observer.observe(footerLogo);
    cleanup.push(() => observer.disconnect());
  }

  const paint = () => {
    frame = 0;
    if (!intro || !words.length) return;
    const rect = intro.getBoundingClientRect();
    const progress = reduced.matches || pinExtra === 0 ? 1 : Math.max(0, Math.min(1, -rect.top / pinExtra));
    for (const [index, word] of words.entries()) {
      const amount = Math.max(0, Math.min(1, progress * (words.length + 6) - index));
      // Mild opacity changes remain readable even before the scroll reveal.
      word.style.setProperty('--motion-word-opacity', String(.32 + amount * .68));
    }
  };
  const requestPaint = () => {
    if (!frame) frame = requestAnimationFrame(paint);
  };
  const resize = () => {
    pinExtra = reduced.matches || innerHeight < 560 ? 0 : Math.round(Math.min(800, innerHeight * .85));
    intro?.style.setProperty('--motion-pin-extra', `${pinExtra}px`);
    updateRibbon();
    requestPaint();
  };
  const motionPreferenceChanged = () => {
    if (reduced.matches) for (const animation of animations) animation.cancel();
    resize();
  };
  addEventListener('scroll', requestPaint, {passive: true});
  addEventListener('resize', resize, {passive: true});
  reduced.addEventListener('change', motionPreferenceChanged);
  cleanup.push(() => {
    removeEventListener('scroll', requestPaint);
    removeEventListener('resize', resize);
    reduced.removeEventListener('change', motionPreferenceChanged);
    if (frame) cancelAnimationFrame(frame);
    for (const animation of animations) animation.cancel();
  });

  resize();
  // Re-measure after the local display font resolves, without retaining stale
  // route elements or starting animation after cleanup.
  let active = true;
  cleanup.push(() => { active = false; });
  document.fonts?.ready.then(() => { if (active) updateRibbon(); });
}
