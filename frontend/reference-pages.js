/* Original Webflow page templates, hydrated from the shared Java service. */
(() => {
  const page = document.documentElement.dataset.referencePage;
  const $ = (s, root = document) => root.querySelector(s);
  const $$ = (s, root = document) => [...root.querySelectorAll(s)];
  const escape = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  function set(selector, value, root = document) { const e = $(selector, root); if(e) e.textContent = value; }
  function poster(course, index = 0, wide = false, panel = '') {
    const title = course?.title || 'COURSE26';
    const code = course?.code || 'JAVA PROGRAMMING';
    const width = wide ? 1600 : 900, height = wide ? 900 : 1100;
    const size = wide ? 1.4 : 1;
    const lines = title.match(/.{1,22}(?:\s|$)|.{1,22}/g) || [title];
    const text = lines.slice(0,3).map((v,i)=>`<text x="60" y="${height - 210 + i*65}" font-family="Impact,Arial,sans-serif" font-size="${58*size}" fill="#1B211F">${escape(v.trim())}</text>`).join('');
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}" viewBox="0 0 ${width} ${height}"><rect width="100%" height="100%" fill="${['#85CED1','#E1EFED','#FDF8F5'][index%3]}"/><path d="M-50 ${height*.64}Q${width*.25} ${height*.36} ${width*.5} ${height*.64}T${width+50} ${height*.58}" fill="none" stroke="#1B211F" stroke-width="${20*size}"/><g transform="translate(${width/2},${height*.36})"><circle r="${155*size}" fill="#FDF8F5" stroke="#1B211F" stroke-width="12"/><path d="M-100 55V-80L0-20 100-80V55L0 115z" fill="#85CED1" stroke="#1B211F" stroke-width="10" stroke-linejoin="round"/></g><text x="60" y="90" font-family="Arial,sans-serif" font-size="${28*size}" fill="#1B211F">COURSE26 / ${escape(code)}</text>${text}<text x="60" y="${height-50}" font-family="Arial,sans-serif" font-size="${25*size}" fill="#1B211F">${escape(panel || `${course?.credits ?? ''} CREDITS · ${course?.category || 'REGISTRATIONS & RECORDS'}`)}</text></svg>`;
    return 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg);
  }
  function hydrateCard(item, course, index) {
    const a = $('a.project-card', item); if(a) a.href = '/courses/' + encodeURIComponent(course.id);
    set('.project-name-text', course.title, item);
    set('.project-detail-text', `${course.code} · ${course.credits} credits · ${Math.max(0, Number(course.capacity)-Number(course.enrolled||0))} seats`, item);
    const code = $('.project-logo',item);
    if(code) code.innerHTML = `<span class="reference-course-code">${escape(course.code)}</span>`;
    $$('.project-card-img-wrapper img',item).forEach((im,i)=>{ im.src=poster(course,index+i);im.alt=`${course.title} · ${course.code}`;im.removeAttribute('srcset'); });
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
    const notes=[`${course.credits} CREDITS`,course.schedule,course.instructor,`${Math.max(0,Number(course.capacity)-Number(course.enrolled||0))} SEATS AVAILABLE`,'DUPLICATE REGISTRATIONS ARE REJECTED','WITHDRAWALS PRESERVE ACADEMIC HISTORY'];
    $$('.section-project-hero img,.section-project-content img').forEach((im,i)=>{im.src=poster(course,i,im.classList.contains('project-cover-img')||im.classList.contains('image-3'),notes[i%notes.length]);im.alt=`${course.title} · ${notes[i%notes.length]}`;im.removeAttribute('srcset');});
    fillCards($('.section-projects .projects-list'),courses.filter(c=>c.id!==course.id).slice(0,3));
  }
  // Original source contact triggers must not intercept real registration links.
  document.addEventListener('click',event=>{const a=event.target.closest('a[data-registration-link]');if(a){event.preventDefault();event.stopImmediatePropagation();location.assign(a.href);}},true);
  if(page==='about'){$$('.team-card').forEach(card=>card.addEventListener('keydown',event=>{if(event.key==='Enter'||event.key===' '){event.preventDefault();card.click();}}));return;}
  loadCourses().then(courses=>{if(page==='catalog')catalog(courses);else if(page==='course')detail(courses);window.ScrollTrigger?.refresh();}).catch(error=>{set('#reference-status',error.message+' Refresh the page to retry.');if(page==='catalog')$$('.project-item').forEach(e=>e.remove());});
})();
