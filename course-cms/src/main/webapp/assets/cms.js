'use strict';

const $ = (id) => document.getElementById(id);
const state = { user: null, view: 'public', page: 1, filters: {}, rows: [], cats: [] };
const views = {
  public: ['公开内容', '浏览已经发布的文章和内部公告。'],
  mine: ['我的稿件', '管理草稿并提交审核。', 'article:edit'],
  review: ['待我审核', '查看其他作者提交的稿件。', 'article:review'],
  publish: ['发布管理', '批量发布已通过的稿件，或将内容下架。', 'article:publish'],
  categories: ['分类管理', '维护分类层级、显示顺序和启停状态。', 'category:manage'],
  users: ['用户与角色', '为已注册的用户分配角色。', 'user:manage'],
  logs: ['操作日志', '按操作者、动作和日期筛选操作记录。', 'audit:read']
};
const statusNames = { DRAFT: '草稿', PENDING: '待审核', APPROVED: '已通过', REJECTED: '已退回', PUBLISHED: '已发布', OFFLINE: '已下架' };
const actionNames = {
  USER_REGISTER: '注册', ROLE_ASSIGN: '角色分配', LOGIN: '登录', LOGOUT: '退出',
  CATEGORY_CREATE: '新建分类', CATEGORY_UPDATE: '更新分类', CATEGORY_DELETE: '删除分类',
  ARTICLE_CREATE: '新建文章', ARTICLE_EDIT: '编辑文章', ARTICLE_SUBMIT: '送审',
  ARTICLE_APPROVE: '审核通过', ARTICLE_REJECT: '审核退回', ARTICLE_PUBLISH: '发布',
  ARTICLE_PUBLISH_BATCH: '批次拒绝', ARTICLE_OFFLINE: '下架', ARTICLE_DELETE: '逻辑删除'
};

function html(value) {
  return String(value ?? '').replace(/[&<>"']/g, (part) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[part]));
}

async function api(path, method = 'GET', body) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (method !== 'GET' && state.user?.csrfToken) headers['X-CSRF-Token'] = state.user.csrfToken;
  const response = await fetch('../api/' + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  const payload = await response.json().catch(() => null);
  if (!response.ok || payload?.code !== 0) {
    const error = new Error(payload?.message || ('请求失败（' + response.status + '）'));
    error.status = response.status;
    throw error;
  }
  return payload.data;
}

function notice(message = '', error = false) {
  $('notice').textContent = message;
  $('notice').classList.toggle('error', error);
  $('notice').hidden = !message;
}

function button(label, procedure, className = '') {
  const element = document.createElement('button');
  element.type = 'button';
  element.textContent = label;
  element.className = className;
  element.addEventListener('click', procedure);
  return element;
}

function chrome() {
  $('navigation').replaceChildren();
  for (const [id, [title, , permission]] of Object.entries(views)) {
    if (permission && !state.user?.permissions.includes(permission)) continue;
    const nav = button(title, () => {
      state.view = id;
      state.page = 1;
      state.filters = {};
      refresh();
    });
    if (id === state.view) nav.setAttribute('aria-current', 'page');
    $('navigation').append(nav);
  }
  const [title, description] = views[state.view];
  $('breadcrumb').textContent = '工作区 / ' + title;
  $('heading').textContent = title;
  $('description').textContent = description;
  $('account').replaceChildren();
  if (state.user) {
    const name = document.createElement('span');
    name.textContent = state.user.username;
    $('account').append(name, button('退出', logOut));
  } else {
    $('account').append(button('注册', () => authForm(true)), button('登录', () => authForm(false), 'primary'));
  }
  $('actions').replaceChildren();
  if (state.view === 'mine') $('actions').append(button('新建文章', () => openArticleForm(), 'primary'));
  if (state.view === 'categories') $('actions').append(button('新增分类', () => categoryForm(), 'primary'));
}

function dialog(title, markup) {
  $('dialog-title').textContent = title;
  $('dialog-content').innerHTML = markup;
  $('dialog-error').hidden = true;
  if (!$('dialog').open) $('dialog').showModal();
}

function bindForm(action) {
  const form = $('dialog-content').querySelector('form');
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const submit = form.querySelector('button[type="submit"]');
    submit.disabled = true;
    $('dialog-error').hidden = true;
    try {
      await action(new FormData(form));
      $('dialog').close();
    } catch (error) {
      $('dialog-error').textContent = error.message;
      $('dialog-error').hidden = false;
    } finally {
      submit.disabled = false;
    }
  });
  form.querySelector('[data-cancel]')?.addEventListener('click', () => $('dialog').close());
}

const footer = (label) => '<div class="form-buttons"><button type="button" data-cancel>取消</button><button class="primary" type="submit">' + label + '</button></div>';
const input = (label, name, value = '', attrs = '') =>
  '<label class="control">' + label + '<input name="' + name + '" value="' + html(value) + '" ' + attrs + '></label>';
const select = (label, name, choices, selected = '') => {
  const current = choices.find(([id]) => String(id) === String(selected ?? '')) || choices[0] || ['', ''];
  const currentLabel = current[1];
  return '<div class="control"><span>' + label + '</span><div class="dropdown" data-dropdown>' +
    '<input type="hidden" name="' + name + '" value="' + html(current[0]) + '">' +
    '<button type="button" class="dropdown-trigger" aria-expanded="false"><span class="dropdown-value">' + html(currentLabel) + '</span>' +
    '<svg class="caret" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 6l4 4 4-4"/></svg></button>' +
    '<div class="dropdown-menu" role="listbox">' +
    choices.map(([id, title, depth = 0]) => {
      const active = String(id) === String(current[0]);
      const cls = 'dropdown-option' + (depth > 0 ? ' child' : '') + (active ? ' active' : '');
      const prefix = depth > 0 ? '<span class="branch">└</span>' : '';
      return '<button type="button" class="' + cls + '" data-value="' + html(id) + '" data-label="' + html(title) + '">' + prefix + '<span>' + html(title) + '</span></button>';
    }).join('') + '</div></div></div>';
};

function authForm(register) {
  dialog(register ? '注册读者账号' : '登录工作台', '<form>' +
    input('用户名（3~32 位字母、数字或下划线）', 'username', '', 'required pattern="[A-Za-z0-9_]{3,32}" placeholder="例如：reader_01" title="请输入 3 至 32 位字母、数字或下划线" autocomplete="username"') +
    input('密码（10~128 位字符）', 'password', '', 'required type="password" minlength="10" maxlength="128" placeholder="请输入至少 10 位密码" title="密码长度需为 10 至 128 位" autocomplete="' + (register ? 'new-password' : 'current-password') + '"') +
    footer(register ? '注册并登录' : '登录') + '</form>');
  bindForm(async (form) => {
    const account = Object.fromEntries(form);
    if (register) await api('users', 'POST', account);
    state.user = await api('session', 'POST', account);
    await refresh(register ? '账号已注册并登录。' : '已登录。');
  });
}

async function logOut() {
  await perform(async () => {
    await api('session', 'DELETE');
    state.user = null;
    state.view = 'public';
    state.filters = {};
    state.page = 1;
  }, '已退出登录。');
}

function flatten(nodes, depth = 0) {
  return nodes.flatMap((node) => [{ ...node, depth }, ...flatten(node.children || [], depth + 1)]);
}

function categoryLabel(row) {
  return row.depth > 0 ? '　'.repeat(row.depth - 1) + '└─ ' + row.name : row.name;
}

function categoryChoices(rows, first) {
  return [[first[0], first[1], 0], ...rows.map((row) => [row.id, row.name, row.depth])];
}

function pager(data) {
  return '<div class="paging"><span>共 ' + data.total + ' 条 · 第 ' + data.current + ' / ' + Math.max(data.pages, 1) + ' 页</span>' +
    '<button data-page="' + (data.current - 1) + '"' + (data.current <= 1 ? ' disabled' : '') + '>上一页</button>' +
    '<button data-page="' + (data.current + 1) + '"' + (data.current >= data.pages ? ' disabled' : '') + '>下一页</button></div>';
}

function table(headers, rows, empty = '暂无记录') {
  if (!rows.length) return '<div class="empty">' + empty + '</div>';
  return '<div class="table-scroll"><table><thead><tr>' + headers.map((value) => '<th scope="col">' + value + '</th>').join('') +
    '</tr></thead><tbody>' + rows.map((row) => '<tr>' + row.map((cell) => '<td>' + cell + '</td>').join('') + '</tr>').join('') + '</tbody></table></div>';
}

function command(label, action, id, css = '') {
  return '<button type="button" class="' + css + '" data-action="' + action + '" data-id="' + id + '">' + html(label) + '</button>';
}

function actionGroup(items) {
  return '<div class="actions">' + items.join('') + '</div>';
}

function chip(status) {
  return '<span class="tag ' + html(status.toLowerCase()) + '">' + html(statusNames[status] || status) + '</span>';
}

function articleActions(row) {
  const items = [];
  if (state.view === 'mine') {
    if (['DRAFT', 'REJECTED', 'OFFLINE'].includes(row.status)) {
      items.push(command('编辑', 'edit', row.id), command('删除', 'delete', row.id, 'danger'));
    }
    if (row.status === 'DRAFT') items.push(command('送审', 'submit', row.id, 'primary'));
  }
  if (state.view === 'review') items.push(command('通过并发布', 'approve', row.id, 'primary'), command('仅通过', 'approveOnly', row.id), command('退回', 'reject', row.id));
  if (state.view === 'publish' && row.status === 'PUBLISHED') items.push(command('下架', 'offline', row.id));
  return actionGroup(items);
}

function renderArticles(data) {
  const publishing = state.view === 'publish';
  const filter = '<form class="filter" id="filter">' +
    '<div class="grow">' + input('文章标题', 'q', state.filters.q, 'placeholder="输入标题关键词" maxlength="100"') + '</div>' +
    select('分类', 'categoryId', categoryChoices(state.cats, ['', '全部分类']), state.filters.categoryId) +
    input('作者', 'author', state.filters.author, 'maxlength="64"') +
    (state.view !== 'public' ? select('状态', 'status', [['', '全部'], ...Object.entries(statusNames)], state.filters.status) : '') +
    select('排序', 'sort', [['updated', '最近更新'], ['published', '发布时间'], ['title', '标题']], state.filters.sort || 'updated') +
    '<button class="primary">查询</button>' + (publishing ? '<button type="button" id="publish-batch">发布选中</button>' : '') + '</form>';
  const headings = ['标题', '分类', '作者', '状态', '更新时间'];
  if (state.view !== 'public') headings.push('操作');
  if (publishing) headings.unshift('选中');
  const rows = data.records.map((row) => {
    const cols = [command(row.title, 'read', row.id, 'link'), html(row.categoryName), html(row.author), chip(row.status),
      html(row.updatedAt?.slice(0, 16))];
    if (state.view !== 'public') cols.push(articleActions(row));
    if (publishing) cols.unshift(row.status === 'APPROVED' ? '<input class="pick" type="checkbox" value="' + row.id + '" aria-label="选中文章 ' + html(row.title) + '">' : '');
    return cols;
  });
  return '<div class="card">' + filter + table(headings, rows, '没有符合条件的文章') + pager(data) + '</div>';
}

function renderCategories(rows) {
  return '<div class="card">' + table(['分类名称', '编码', '排序', '状态', '操作'], rows.map((row) => [
    html(categoryLabel(row)), html(row.slug), row.sortOrder,
    '<span class="tag' + (row.enabled ? '' : ' offline') + '">' + (row.enabled ? '启用' : '停用') + '</span>',
    actionGroup([command('编辑', 'category-edit', row.id), command('删除', 'category-delete', row.id, 'danger')])
  ])) + '</div>';
}

function renderUsers(data) {
  return '<div class="card">' + table(['编号', '用户名', '状态', '角色', '操作'], data.records.map((row) => [
    row.id, html(row.username), row.enabled ? '启用' : '停用', html((row.roleCodes || '').split(',').map((role) => state.roles[role] || role).join('、')),
    String(row.id) === String(state.user.id) ? '' : command('设置角色', 'roles', row.id)
  ])) + pager(data) + '</div>';
}

function renderLogs(data) {
  const fields = '<form class="filter" id="filter">' + input('操作者编号', 'actorId', state.filters.actorId, 'type="number" min="1"') +
    select('动作', 'action', [['', '全部'], ...Object.entries(actionNames)], state.filters.action) +
    input('开始日期', 'from', state.filters.from, 'type="date"') + input('结束日期（不含）', 'until', state.filters.until, 'type="date"') +
    '<button class="primary">查询</button></form>';
  return '<div class="card">' + fields + table(['时间', '操作者', '动作', '资源', '结果', '请求编号'], data.records.map((row) => [
    html(row.createdAt?.slice(0, 19)), html(row.username || '系统'), html(actionNames[row.action] || row.action),
    html(row.targetType + (row.targetId == null ? '' : ' #' + row.targetId)), row.outcome === 'SUCCESS' ? '成功' : '拒绝',
    '<span class="small">' + html(row.requestId) + '</span>'
  ])) + pager(data) + '</div>';
}

let renderId = 0;
async function refresh(message = '') {
  const run = ++renderId;
  chrome();
  notice(message);
  $('panel').innerHTML = '<p class="empty">正在加载…</p>';
  const params = new URLSearchParams({ ...state.filters, page: state.page, size: 10 });
  try {
    let data, markup;
    switch (state.view) {
      case 'categories':
        data = flatten(await api('manage/categories'));
        if (run !== renderId) return;
        state.cats = data;
        markup = renderCategories(data);
        break;
      case 'users': {
        const [users, roles] = await Promise.all([api('users?' + params), api('roles')]);
        if (run !== renderId) return;
        state.roles = Object.fromEntries(roles.map((r) => [r.code, r.name]));
        data = users;
        markup = renderUsers(data);
        break;
      }
      case 'logs':
        data = await api('logs?' + params);
        if (run !== renderId) return;
        markup = renderLogs(data);
        break;
      default: {
        params.set('scope', state.view);
        const [articles, categories] = await Promise.all([api('articles?' + params), api('categories')]);
        if (run !== renderId) return;
        state.cats = flatten(categories);
        data = articles;
        markup = renderArticles(data);
      }
    }
    state.rows = data.records || data;
    $('panel').innerHTML = markup;
  } catch (error) {
    if (run !== renderId) return;
    $('panel').replaceChildren();
    notice(error.message, true);
  }
}

function articleForm(detail) {
  dialog(detail ? '编辑稿件' : '新建稿件', '<form>' +
    input('标题', 'title', detail?.title, 'required maxlength="180"') +
    select('文章分类', 'categoryId', categoryChoices(state.cats, ['', '请选择分类']), detail?.categoryId) +
    '<label class="control">正文<textarea name="body" required maxlength="65535">' + html(detail?.body) + '</textarea></label>' +
    footer('保存稿件') + '</form>');
  bindForm(async (form) => {
    const categoryId = Number(form.get('categoryId'));
    if (!categoryId) throw new Error('请选择分类。');
    const data = { title: form.get('title'), categoryId, body: form.get('body') };
    if (detail) data.version = detail.version;
    await api(detail ? 'articles/' + detail.id : 'articles', detail ? 'PUT' : 'POST', data);
    await refresh('稿件已保存。');
  });
}

async function openArticleForm(id) {
  try {
    const detail = id ? await api('articles/' + id) : null;
    articleForm(detail);
  } catch (error) {
    notice(error.message, true);
  }
}

function categoryForm(row) {
  dialog(row ? '编辑分类' : '新增分类', '<form><div class="form-grid">' +
    input('分类名称', 'name', row?.name, 'required maxlength="100"') + input('分类编码', 'slug', row?.slug, 'required maxlength="80" placeholder="例如 company-news"') +
    select('父分类', 'parentId', categoryChoices(state.cats.filter((c) => c.id !== row?.id), ['', '根分类']), row?.parentId) +
    input('排序值', 'sortOrder', row?.sortOrder ?? 10, 'required type="number" min="0" max="1000000"') +
    '</div><label><input type="checkbox" name="enabled"' + (row?.enabled === false ? '' : ' checked') + '> 启用分类</label>' +
    footer('保存分类') + '</form>');
  bindForm(async (form) => {
    await api(row ? 'categories/' + row.id : 'categories', row ? 'PUT' : 'POST', {
      name: form.get('name'), slug: form.get('slug'), parentId: Number(form.get('parentId')) || null,
      sortOrder: Number(form.get('sortOrder')), enabled: form.has('enabled')
    });
    await refresh('分类已保存。');
  });
}

function roleForm(row) {
  const assigned = (row.roleCodes || '').split(',');
  dialog('设置 ' + row.username + ' 的角色', '<form>' +
    Object.entries(state.roles).map(([code, label]) =>
      '<label class="role-option"><input type="checkbox" name="role" value="' + html(code) + '"' +
      (assigned.includes(code) ? ' checked' : '') + '>' + html(label) + '</label>').join('') + footer('保存角色') + '</form>');
  bindForm(async (form) => {
    const roles = form.getAll('role');
    if (!roles.length) throw new Error('至少选择一种角色。');
    await api('users/' + row.id + '/roles', 'PUT', { roles });
    await refresh('角色已更新。');
  });
}

function confirmAction(title, text, action) {
  dialog(title, '<form><p>' + html(text) + '</p>' + footer('确认') + '</form>');
  bindForm(action);
}

async function perform(action, message) {
  try {
    await action();
    await refresh(message);
  } catch (error) {
    notice(error.message, true);
  }
}

async function rowAction(action, row) {
  if (action === 'category-edit') return categoryForm(row);
  if (action === 'roles') return roleForm(row);
  if (action === 'edit') return openArticleForm(row.id);
  if (action === 'category-delete') return confirmAction('删除分类', '删除 ' + row.name + '？', async () => {
    await api('categories/' + row.id, 'DELETE');
    await refresh('分类已删除。');
  });
  if (action === 'read') {
    try {
      const detail = await api('articles/' + row.id);
      dialog(detail.title, '<p class="meta">' + html(detail.categoryName + ' · ' + detail.author) + '</p><p class="body-text">' + html(detail.body) + '</p>');
    } catch (error) {
      notice(error.message, true);
    }
    return;
  }
  const verb = { delete: '删除稿件', submit: '提交审核', approve: '审核通过并立即发布', approveOnly: '审核通过（待批量发布）', reject: '退回稿件', offline: '下架文章' }[action];
  confirmAction(verb, row.title, async () => {
    const path = 'articles/' + row.id;
    const data = { version: row.version };
    if (action === 'approve' || action === 'approveOnly' || action === 'reject') {
      await api(path + '/review', 'POST', { ...data, approved: action !== 'reject', publishNow: action === 'approve' });
    } else if (action === 'delete') {
      await api(path, 'DELETE', data);
    } else {
      await api(path + '/' + action, 'POST', data);
    }
    await refresh(verb + '成功。');
  });
}

function closeDropdowns(except = null) {
  document.querySelectorAll('.dropdown.open').forEach((node) => {
    if (node === except) return;
    node.classList.remove('open');
    node.querySelector('.dropdown-trigger')?.setAttribute('aria-expanded', 'false');
  });
}

document.addEventListener('click', (event) => {
  const trigger = event.target.closest('.dropdown-trigger');
  if (trigger) {
    const box = trigger.closest('.dropdown');
    const opening = !box.classList.contains('open');
    closeDropdowns(box);
    box.classList.toggle('open', opening);
    trigger.setAttribute('aria-expanded', String(opening));
    return;
  }
  const option = event.target.closest('.dropdown-option');
  if (option) {
    const box = option.closest('.dropdown');
    box.querySelector('input[type="hidden"]').value = option.dataset.value;
    box.querySelector('.dropdown-value').textContent = option.dataset.label;
    box.querySelectorAll('.dropdown-option').forEach((item) => item.classList.toggle('active', item === option));
    closeDropdowns();
    return;
  }
  if (!event.target.closest('.dropdown')) closeDropdowns();
});

document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape') closeDropdowns();
});

$('close').addEventListener('click', () => $('dialog').close());
$('panel').addEventListener('submit', (event) => {
  if (event.target.id !== 'filter') return;
  event.preventDefault();
  state.filters = Object.fromEntries([...new FormData(event.target)].filter(([, value]) => value !== ''));
  state.page = 1;
  refresh();
});
$('panel').addEventListener('click', (event) => {
  const hit = event.target.closest('button');
  if (!hit) return;
  if (hit.dataset.page) {
    state.page = Number(hit.dataset.page);
    refresh();
  } else if (hit.dataset.action) {
    const row = state.rows.find((item) => String(item.id) === hit.dataset.id);
    if (row) rowAction(hit.dataset.action, row);
  } else if (hit.id === 'publish-batch') {
    const picks = [...$('panel').querySelectorAll('.pick:checked')].map((input) => input.value);
    const items = state.rows.filter((row) => picks.includes(String(row.id))).map(({ id, version }) => ({ id, version }));
    if (!items.length) return notice('请先选中已通过的文章。', true);
    confirmAction('批量发布', '发布选中的 ' + items.length + ' 篇文章？', async () => {
      await api('articles/publish-batch', 'POST', { items });
      await refresh('已发布选中的文章。');
    });
  }
});

api('session').then((user) => { state.user = user; }).catch((error) => {
  if (error.status !== 401) notice(error.message, true);
}).finally(() => refresh());
