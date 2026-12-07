/* Academic bindings for the preserved reference layout and source animations. */
(() => {
  const ready = callback => document.readyState === 'loading'
    ? document.addEventListener('DOMContentLoaded', callback, {once: true}) : callback();

  // Workspace is a real Java application, so source enquiry-modal handlers must
  // never consume its links. Modifier clicks retain ordinary browser behavior.
  document.addEventListener('click', event => {
    const link = event.target.closest('a[href]');
    if (!link || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    const url = new URL(link.href, location.href);
    if (url.origin === location.origin && url.pathname === '/workspace') {
      event.preventDefault();
      event.stopImmediatePropagation();
      location.assign(url.href);
    }
  }, true);

  ready(() => {
    document.querySelectorAll('.faq-item').forEach((item, index) => {
      const trigger = item.querySelector('.question-block');
      const answer = item.querySelector('.faq-block-btm');
      if (!trigger || !answer) return;
      answer.id = `course26-answer-${index}`;
      trigger.setAttribute('role', 'button');
      trigger.setAttribute('tabindex', '0');
      trigger.setAttribute('aria-controls', answer.id);
      const sync = () => trigger.setAttribute('aria-expanded', String(item.classList.contains('is-open')));
      sync();
      new MutationObserver(sync).observe(item, {attributes: true, attributeFilter: ['class']});
      trigger.addEventListener('keydown', event => {
        if (event.key === 'Enter' || event.key === ' ') {
          event.preventDefault();
          trigger.click();
        }
      });
    });

    const reduce = matchMedia('(prefers-reduced-motion: reduce)');
    const showStaticContent = () => {
      window.lenis?.destroy();
      window.ScrollTrigger?.getAll().forEach(trigger => trigger.kill(true));
      window.gsap?.globalTimeline.clear();
      document.querySelector('.loader')?.remove();
      document.querySelectorAll('video').forEach(video => video.pause());
      document.querySelectorAll('.hero-text h1,.hero-line,.hero-pill,.hero-pill-text,.section-heading,.about-pill,.project-btn,.footer-heading-line,.footer-btm').forEach(element => {
        element.style.opacity = '1';
        element.style.visibility = 'visible';
        element.style.transform = 'none';
      });
      document.querySelectorAll('.section-about .about-para span').forEach(element => {
        element.style.color = '#000';element.style.transform = 'none';element.style.opacity = '1';
      });
      document.querySelectorAll('svg path').forEach(path => {
        path.style.removeProperty('stroke-dashoffset');
        path.style.removeProperty('stroke-dasharray');
        path.style.removeProperty('stroke-width');
      });
    };
    // Registered after original DOMContentLoaded handlers, so all source GSAP
    // setup can be safely reverted if reduced motion is requested.
    if (reduce.matches) showStaticContent();
    reduce.addEventListener('change', () => { if (reduce.matches) showStaticContent(); });

    // Do not strand visitors behind the source loading transition if a runtime
    // or media decoder fails. Normal playback completes well before this guard.
    setTimeout(() => {
      const loader = document.querySelector('.loader');
      if (loader && getComputedStyle(loader).display !== 'none') {
        loader.style.display = 'none';loader.style.pointerEvents = 'none';
        document.querySelectorAll('.hero-text h1,.hero-line,.hero-pill').forEach(element => {
          element.style.opacity = '1';element.style.transform = 'none';
        });
      }
      if (!window.gsap) showStaticContent();
    }, 8500);

    const cards = [...document.querySelectorAll('[data-course-id]')];
    if (!cards.length) return;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 5000);
    fetch('/api/courses', {signal: controller.signal})
      .then(response => response.ok ? response.json() : Promise.reject(new Error('Catalogue unavailable')))
      .then(result => {
        const courses = Array.isArray(result) ? result : result.data;
        if (!Array.isArray(courses)) return;
        cards.forEach((card, index) => {
          const course = courses[index];
          if (!course) { card.closest('.project-item')?.remove(); return; }
          card.href = `/courses/${encodeURIComponent(course.id)}`;
          card.dataset.courseId = course.id;
          const name = card.querySelector('.project-name-text');
          const category = card.querySelector('.project-detail-text');
          if (name) name.textContent = course.title || course.name || 'Course';
          if (category) category.textContent = course.department || course.category || 'Course catalogue';
        });
        if (!courses.length) {
          const list = document.querySelector('.projects-list');
          if (list) {
            const message = document.createElement('p');message.className = 'source-course-unavailable';
            message.textContent = 'No courses have been added yet. Open the workspace to add the first course.';
            list.append(message);
          }
        }
        window.ScrollTrigger?.refresh();
      })
      // Seeded static labels stay available when previewing the files without
      // the Java server. No live state or success claims are fabricated.
      .catch(() => {})
      .finally(() => clearTimeout(timeout));
  });
})();
