/* Original Webflow page templates, hydrated from the shared Java service. */
(() => {
  const page = document.documentElement.dataset.referencePage;
  const $ = (s, root = document) => root.querySelector(s);
  const $$ = (s, root = document) => [...root.querySelectorAll(s)];
  const escape = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  function set(selector, value, root = document) { const e = $(selector, root); if(e) e.textContent = value; }
  function sceneIndex(course) {
    const title = String(course?.title || '').trim().toLowerCase().replace(/\s+/g, ' ');
    const seedSubjects = {
      'java programming': 0,
      'data structures': 1,
      'database management': 2,
      'web development': 3,
      'business analytics': 4,
      'computer networks': 5
    };
    if (Object.prototype.hasOwnProperty.call(seedSubjects, title)) return seedSubjects[title];
    // Custom courses use a relevant subject only when their title/category identifies it.
    // An unrelated course receives general academic artwork, never a random seeded subject.
    const subject = `${title} ${String(course?.category || '').toLowerCase()}`;
    const subjects = [
      /\bjava\b/,
      /\b(data structures?|algorithms?)\b/,
      /\b(databases?|sql|postgresql|relational)\b/,
      /\b(web|html|css|javascript|frontend|react)\b/,
      /\b(business|analytics|statistics)\b/,
      /\b(networks?|networking|protocols?|routing)\b/
    ];
    const found = subjects.findIndex(pattern => pattern.test(subject));
    return found < 0 ? null : found;
  }
  function sceneKey(course) {
    const subject = sceneIndex(course);
    return subject === null ? 'general' : String(subject + 1);
  }
  function poster(course, index = 0, detail = false) {
    const subject = sceneKey(course);
    return `/reference-assets/course-${subject}${detail ? `-detail-${index % 2 + 1}` : ''}.svg`;
  }
  function diagramDescription(course, index) {
    const descriptions = [
      ['Java classes and objects', 'Inheritance and interfaces'],
      ['Tree data structure', 'Stacks and queues'],
      ['Relational database relationships', 'Database transactions'],
      ['Document Object Model', 'HTTP request and response'],
      ['Business data and charts', 'Decision metrics'],
      ['Network routes', 'Protocols and packets']
    ];
    return (descriptions[sceneIndex(course)] || ['Academic learning workflow', 'Student and course records'])[index % 2];
  }
  function hydrateCard(item, course, index) {
    const a = $('a.project-card', item); if(a) a.href = '/courses/' + encodeURIComponent(course.id);
    set('.project-name-text', course.title, item);
    set('.project-detail-text', `${course.code} · ${course.credits} credits · ${Math.max(0, Number(course.capacity)-Number(course.enrolled||0))} seats`, item);
    const code = $('.project-logo',item);
    if(code) code.innerHTML = `<img class="project-logo-img" src="/reference-assets/course-badge-${sceneKey(course)}.svg" alt="${escape(course.code)} course emblem">`;
    $$('.project-card-img-wrapper img',item).forEach((im,i)=>{ im.src=poster(course);im.alt=`${course.title} · ${course.code}`;im.removeAttribute('srcset'); });
    item.dataset.category = course.category || 'Courses';
    item.dataset.search = `${course.title} ${course.code} ${course.description || ''}`.toLowerCase();
  }
  function fillCards(list, courses) {
    if(!list) return;
    const original = $$('.project-item',list);
    const template = original[0]?.cloneNode(true);
    courses.forEach((course,index)=>{
      const item = original[index] || template?.cloneNode(true);
      if(!item) return;
      if(!original[index])list.append(item);
      hydrateCard(item,course,index);
    });
    original.slice(courses.length).forEach(e=>e.remove());
  }
  async function loadCourses() {
    const response = await fetch('/api/courses', {headers:{Accept:'application/json'}});
    const result = await response.json();
    if(!response.ok || !Array.isArray(result.data)) throw new Error(result.error || 'The course catalogue could not be loaded.');
    return result.data;
  }
  function catalog(courses) {
    const list=$('.section-projects .projects-list'); fillCards(list,courses);
    set('#reference-status', courses.length ? '' : 'No courses have been added yet. Open the workspace to create a course.');
    const category=$('#reference-category');
    [...new Set(courses.map(c=>c.category || 'Courses'))].sort().forEach(c=>{const option=document.createElement('option');option.value=c;option.textContent=c;category?.append(option);});
    function filter(){let count=0;const query=($('#reference-search')?.value || '').toLowerCase();const selected=category?.value || '';$$('.project-item',list).forEach(item=>{const show=(!selected || item.dataset.category===selected) && item.dataset.search.includes(query);item.hidden=!show;item.style.display=show?'':'none';if(show)count++;});set('#reference-count',`${count} ${count===1?'course':'courses'}`);window.ScrollTrigger?.refresh();}
    $('#reference-search')?.addEventListener('input',filter);category?.addEventListener('change',filter);filter();
  }
  function detail(courses) {
    const id=decodeURIComponent(location.pathname.replace(/^\/courses\//,''));
    const course=courses.find(c=>String(c.id)===id);
    if(!course){set('.project-page-heading','Course not found');set('#reference-status','This course is not in the current catalogue. Choose a course from /courses.');$('.section-project-content .collection-list')?.remove();$('.section-projects')?.remove();return;}
    document.title=`${course.title} — Course26`;set('.project-page-heading',course.title);set('#reference-status','');
    const content=$$('.project-content');
    if(content[0]){set('.prj-content-topic',course.category,content[0]);set('.content-para',course.description,content[0]);}
    if(content[1]){set('.prj-content-topic',`${course.code} · ${course.credits} credits`,content[1]);const body=$('.content-para',content[1]);if(body){body.innerHTML=`<p>Choose an existing student in the academic workspace. The Java service checks duplicate registrations and course capacity before committing the record.</p><dl class="reference-course-facts"><dt>Instructor</dt><dd>${escape(course.instructor)}</dd><dt>Schedule</dt><dd>${escape(course.schedule)}</dd><dt>Available seats</dt><dd>${Math.max(0,Number(course.capacity)-Number(course.enrolled||0))} of ${Number(course.capacity)}</dd></dl><a class="reference-register" data-registration-link href="/workspace?tab=enrollments&amp;course=${encodeURIComponent(course.id)}">Register for this course ↗</a>`;}}
    $$('.text-block-2').forEach((e,i)=>e.textContent=[course.code,`${course.credits} credits`,`${course.capacity} seats`,course.category][i%4]);
    $$('.section-project-hero img').forEach(im=>{
      im.src=poster(course);
      im.alt=`${course.title} · original subject illustration`;
      im.removeAttribute('srcset');
    });
    $$('.section-project-content img').forEach((im,index)=>{
      im.src=poster(course,index,true);
      im.alt=`${course.title}: ${diagramDescription(course,index)}`;
      im.removeAttribute('srcset');
    });
    fillCards($('.section-projects .projects-list'),courses.filter(c=>c.id!==course.id).slice(0,3));
  }
  // Original source contact triggers must not intercept real registration links.
  document.addEventListener('click',event=>{const a=event.target.closest('a[data-registration-link]');if(a){event.preventDefault();event.stopImmediatePropagation();location.assign(a.href);}},true);
  if(page==='about'){$$('.team-card').forEach(card=>card.addEventListener('keydown',event=>{if(event.key==='Enter'||event.key===' '){event.preventDefault();card.click();}}));return;}
  loadCourses().then(courses=>{if(page==='catalog')catalog(courses);else if(page==='course')detail(courses);window.ScrollTrigger?.refresh();}).catch(error=>{set('#reference-status',error.message+' Refresh the page to retry.');if(page==='catalog')$$('.project-item').forEach(e=>e.remove());});
})();
