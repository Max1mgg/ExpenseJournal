(() => {
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Doughnut: the server already rendered the selected period; JS only draws it.
  const canvas = $('#category-chart');
  const dataElement = $('#chart-data');
  if (canvas && dataElement && window.Chart) {
    let data = null;
    try { data = JSON.parse(dataElement.textContent); } catch { /* the legend still works */ }
    if (data && data.slices.length) {
      const css = getComputedStyle(document.documentElement);
      const money = new Intl.NumberFormat('uk-UA', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      new Chart(canvas, {
        type: 'doughnut',
        data: {
          labels: data.slices.map(s => s.name),
          datasets: [{
            data: data.slices.map(s => Number(s.amount)),
            backgroundColor: data.slices.map(s => css.getPropertyValue(`--chart-${s.color}`).trim()),
            borderColor: css.getPropertyValue('--surface').trim(),
            borderWidth: data.slices.length > 1 ? 2 : 0,
            hoverOffset: 4
          }]
        },
        options: {
          responsive: true, maintainAspectRatio: false, cutout: '68%',
          animation: reduced ? false : { duration: 300 },
          plugins: { legend: { display: false },
            tooltip: { callbacks: { label: item => `${item.label}: ${money.format(item.raw)} ${data.currency}` } } }
        }
      });
    }
  }

  // Add-expense form: side panel on desktop, bottom sheet on mobile.
  const addDialog = $('#add-expense-dialog');
  const mobile = window.matchMedia('(max-width: 1023px)');
  const syncAddDialog = () => {
    if (!addDialog) return;
    if (mobile.matches) { if (addDialog.open) addDialog.close(); }
    else if (!addDialog.open) addDialog.show();
  };
  syncAddDialog();
  mobile.addEventListener('change', syncAddDialog);
  $$('[data-open-add]').forEach(button => button.addEventListener('click', () => {
    if (mobile.matches) { if (!addDialog.open) addDialog.showModal(); } else $('#amount')?.focus();
  }));

  // Dialogs and row menus.
  $$('[data-open-dialog]').forEach(button => button.addEventListener('click', () => {
    const dialog = document.getElementById(button.dataset.openDialog);
    if (dialog && !dialog.open) dialog.showModal();
  }));
  $$('[data-close-dialog]').forEach(button => button.addEventListener('click', () => button.closest('dialog')?.close()));
  $$('dialog').forEach(dialog => dialog.addEventListener('click', event => {
    if (event.target === dialog && dialog.id !== 'add-expense-dialog') dialog.close();
  }));
  const closeMenus = except => $$('details.expense-menu[open]').forEach(menu => { if (menu !== except) menu.removeAttribute('open'); });
  document.addEventListener('click', event => closeMenus(event.target.closest('details.expense-menu')));
  document.addEventListener('keydown', event => { if (event.key === 'Escape') closeMenus(null); });
  $$('.menu-items button').forEach(button => button.addEventListener('click', () => closeMenus(null)));

  // Delete confirmation (single and bulk).
  const confirmDialog = $('#confirm-dialog');
  let pendingForm = null;
  const askConfirm = (form, text) => {
    pendingForm = form;
    const target = $('#confirm-text');
    if (target) target.textContent = text;
    if (confirmDialog) confirmDialog.showModal(); else form.requestSubmit();
  };
  $$('[data-confirm-form]').forEach(button => button.addEventListener('click', () => {
    askConfirm(document.getElementById(button.dataset.confirmForm), 'Видалити цей запис? Дію не можна скасувати.');
  }));
  const checks = $$('.expense-check');
  $('#bulk-delete-form')?.addEventListener('submit', event => {
    const form = event.currentTarget;
    if (form.dataset.confirmed === 'true') return;
    event.preventDefault();
    const count = checks.filter(box => box.checked).length;
    if (count) askConfirm(form, `Видалити вибрані записи (${count})? Дію не можна скасувати.`);
  });
  $('#confirm-action')?.addEventListener('click', () => {
    const form = pendingForm;
    pendingForm = null;
    confirmDialog?.close();
    if (!form) return;
    form.dataset.confirmed = 'true';
    form.requestSubmit();
  });

  // Selection.
  const selectAll = $('#select-all');
  const bar = $('#bulk-actions');
  const counter = $('#selected-count');
  const bulkDelete = $('#delete-selected');
  const refreshSelection = () => {
    const chosen = checks.filter(box => box.checked);
    if (counter) counter.textContent = `Вибрано: ${chosen.length}`;
    bar?.classList.toggle('is-visible', chosen.length > 0);
    if (bulkDelete) bulkDelete.disabled = chosen.length === 0;
    if (selectAll) {
      selectAll.checked = checks.length > 0 && chosen.length === checks.length;
      selectAll.indeterminate = chosen.length > 0 && chosen.length < checks.length;
    }
  };
  checks.forEach(box => box.addEventListener('change', refreshSelection));
  selectAll?.addEventListener('change', () => { checks.forEach(box => { box.checked = selectAll.checked; }); refreshSelection(); });
  $('#cancel-selection')?.addEventListener('click', () => { checks.forEach(box => { box.checked = false; }); refreshSelection(); });
  refreshSelection();

  // Filters: the server is the single source of truth (all pages), the form is submitted automatically.
  $$('[data-autosubmit]').forEach(element => element.addEventListener('change', () => element.form?.submit()));
  const search = $('#live-search');
  if (search) {
    let timer;
    search.addEventListener('input', () => { window.clearTimeout(timer); timer = window.setTimeout(() => search.form.submit(), 400); });
    if (search.value) { search.focus({ preventScroll: true }); search.setSelectionRange(search.value.length, search.value.length); }
  }

  // Forms.
  $$('[data-add-amount]').forEach(button => button.addEventListener('click', () => {
    const input = $('#amount');
    if (input) { input.value = (Number(input.value || 0) + Number(button.dataset.addAmount)).toFixed(2); input.focus(); }
  }));
  $$('[data-toggle-password]').forEach(button => button.addEventListener('click', () => {
    const input = document.getElementById(button.dataset.togglePassword);
    if (!input) return;
    input.type = input.type === 'password' ? 'text' : 'password';
    button.setAttribute('aria-pressed', String(input.type === 'text'));
    button.textContent = input.type === 'text' ? 'Сховати' : 'Показати';
  }));
  $('#register-form')?.addEventListener('submit', event => {
    const first = $('#password'), repeated = $('#password-repeat');
    if (first && repeated && first.value !== repeated.value) {
      event.preventDefault();
      repeated.setCustomValidity('Паролі не збігаються.');
      repeated.setAttribute('aria-invalid', 'true');
      repeated.reportValidity();
    }
  });
  $('#password-repeat')?.addEventListener('input', event => {
    event.currentTarget.setCustomValidity('');
    event.currentTarget.removeAttribute('aria-invalid');
  });
  // Registered AFTER the specific handlers, so it sees defaultPrevented.
  $$('form[method="post"]').forEach(form => form.addEventListener('submit', event => {
    if (form.id === 'bulk-delete-form' || event.defaultPrevented) return;
    if (form.dataset.submitted === 'true') { event.preventDefault(); return; }
    form.dataset.submitted = 'true';
    const submit = $('button[type="submit"]', form);
    if (submit) { submit.disabled = true; submit.setAttribute('aria-busy', 'true'); }
  }));
  window.addEventListener('pageshow', event => { if (event.persisted) window.location.reload(); });

  $$('.toast').forEach(toast => {
    $('.toast-close', toast)?.addEventListener('click', () => toast.remove());
    window.setTimeout(() => toast.remove(), 4000);
  });
  const firstInvalid = $('[aria-invalid="true"]');
  if (firstInvalid) {
    if (addDialog && mobile.matches && !addDialog.open) addDialog.showModal();
    window.requestAnimationFrame(() => firstInvalid.focus());
  }
})();
