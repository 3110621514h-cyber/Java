const fixture = pm.response.json();
const fixtureBase = 'http://127.0.0.1:18103';
const records = [];
const state = {};
const password = 'OnlyLocalQA-' + fixture.suffix;
const user = (role) => ({ username: role + '_' + fixture.suffix, password });
const editor = user('fxed');
const reviewer = user('fxrv');
const publisher = user('fxpb');
const reader = user('fxrd');
const root = { parentId: null, name: '联调分类', slug: 'fx-root-' + fixture.suffix, sortOrder: 31, enabled: true };
const child = () => ({ parentId: state.root, name: '联调子分类', slug: 'fx-child-' + fixture.suffix, sortOrder: 32, enabled: true });
const article = (prefix) => ({categoryId: state.child, title: prefix + fixture.suffix, body: 'Apifox 本地复测正文'});
const steps = [];

function step(name, method, path, expected = 200, body = null, assert = () => true, options = {}) {
  steps.push({ name, method, path, expected, body, assert, options });
}
const capture = (key) => (id) => {
  state[key] = Number(id);
  return Number.isSafeInteger(state[key]) && state[key] > 0;
};
const login = (name, account, role) => step(name, 'POST', 'session', 200, account, (data) => {
  state.token = data.csrfToken;
  return Boolean(state.token && data.roles.includes(role));
});
const logout = (name) => step(name, 'DELETE', 'session', 200, null, () => {
  state.token = null;
  return true;
});

step('健康检查', 'GET', 'status', 200, null, x => Number.isInteger(x.enabledRootCategories));
step('匿名访问管理接口', 'GET', 'users', 401);
login('管理员登录', () => state.admin, 'ADMIN');
step('新增根分类', 'POST', 'categories', 200, root, capture('root'));
step('新增子分类', 'POST', 'categories', 200, child, capture('child'));
step('读取父子分类', 'GET', 'categories', 200, null, x => x.some(c => c.id === state.root && c.children.some(item => item.id === state.child)));
step('拒绝分类环', 'PUT', () => 'categories/' + state.root, 409, () => ({...root, parentId: state.child}));
step('注册编辑候选', 'POST', 'users', 200, editor, capture('editor'));
step('注册审核候选', 'POST', 'users', 200, reviewer, capture('reviewer'));
step('注册发布候选', 'POST', 'users', 200, publisher, capture('publisher'));
step('注册读者', 'POST', 'users', 200, reader, capture('reader'));
step('拒绝重复用户名', 'POST', 'users', 409, reader);
step('授予编辑权限', 'PUT', () => 'users/' + state.editor + '/roles', 200, {roles: ['READER','EDITOR']});
step('授予审核权限', 'PUT', () => 'users/' + state.reviewer + '/roles', 200, {roles: ['READER','REVIEWER']});
step('授予发布权限', 'PUT', () => 'users/' + state.publisher + '/roles', 200, {roles: ['READER','PUBLISHER']});
logout('管理员注销');
login('读者登录并核对默认角色', reader, 'READER');
step('拒绝读者写入', 'POST', 'articles', 403, () => article('读者'));
logout('读者注销');
login('编辑登录', editor, 'EDITOR');
step('拒绝缺少 CSRF 令牌的写请求', 'POST', 'articles', 403, () => article('无令牌'), () => true, {token: false});
step('创建主稿件', 'POST', 'articles', 200, () => article('Apifox主稿'), capture('a'));
step('创建对照草稿', 'POST', 'articles', 200, () => article('Apifox草稿'), capture('b'));
step('拒绝陈旧版本编辑', 'PUT', () => 'articles/' + state.a, 409, () => ({...article('主稿'), version: 5}));
step('提交审核', 'POST', () => 'articles/' + state.a + '/submit', 200, {version: 0});
logout('编辑注销');
login('审核员登录', reviewer, 'REVIEWER');
step('待审队列检索', 'GET', () => 'articles?scope=review&author=' + editor.username, 200, null, x => x.total === 1 && x.records[0].id === state.a);
step('审核通过', 'POST', () => 'articles/' + state.a + '/review', 200, {version: 1, approved: true});
logout('审核员注销');
login('发布员登录', publisher, 'PUBLISHER');
step('混合状态批量发布拒绝', 'POST', 'articles/publish-batch', 409,
  () => ({items: [{id: state.a, version: 2}, {id: state.b, version: 0}]}));
step('批次回滚后版本不变', 'GET', () => 'articles/' + state.a, 200, null, x => x.status === 'APPROVED' && x.version === 2);
step('发布审核通过稿件', 'POST', 'articles/publish-batch', 200, () => ({items: [{id: state.a, version: 2}]}));
step('组合过滤与分页', 'GET', () => 'articles?q=' + fixture.suffix + '&categoryId=' + state.child + '&author=' + editor.username + '&size=1',
  200, null, x => x.total === 1 && x.records[0].id === state.a);
step('下架已发布稿件', 'POST', () => 'articles/' + state.a + '/offline', 200, {version: 3});
logout('发布员注销');
step('匿名无法读取下架内容', 'GET', () => 'articles/' + state.a, 404);
login('管理员重新登录', () => state.admin, 'ADMIN');
step('失败批次审计可追溯', 'GET', () => 'logs?action=ARTICLE_PUBLISH_BATCH&actorId=' + state.publisher,
  200, null, x => x.records.some(row => row.outcome === 'REJECTED' && row.actorId === state.publisher && row.requestId));
logout('管理员退出');
step('退出后原会话失效', 'GET', 'session', 401);

function resolve(value) {
  return typeof value === 'function' ? value() : value;
}

function next(index) {
  if (index === steps.length) {
    const passed = records.filter(row => row.passed).length;
    return pm.sendRequest({
      url: fixtureBase + '/results', method: 'POST',
      header: {'X-Local-Suite': fixture.nonce, 'Content-Type': 'application/json'},
      body: {mode: 'raw', raw: JSON.stringify(records)}
    }, (error, response) => {
      pm.test('本地联调结果已导出', () => pm.expect(!error && response.code === 200).to.eql(true));
      console.log('CMS Apifox ' + passed + '/' + records.length + ' passed. Export HTTP ' + (response ? response.code : 'error'));
    });
  }
  const item = steps[index];
  const path = resolve(item.path);
  const body = resolve(item.body);
  const header = {Accept: 'application/json'};
  if (state.token && item.options.token !== false) header['X-CSRF-Token'] = state.token;
  const request = {url: fixture.base + path, method: item.method, header};
  if (body != null) {
    header['Content-Type'] = 'application/json';
    request.body = {mode: 'raw', raw: JSON.stringify(body)};
  }
  pm.sendRequest(request, (error, response) => {
    let actual = null;
    let passed = false;
    try {
      if (error) throw error;
      actual = response.code;
      const json = response.json();
      passed = actual === item.expected && json.code === (item.expected === 200 ? 0 : item.expected) &&
        Boolean(item.assert(json.data));
    } catch {
      passed = false;
    }
    records.push({name: item.name, method: item.method, path, expected: item.expected, actual, passed});
    pm.test(item.name, () => pm.expect(passed).to.eql(true));
    next(index + 1);
  });
}

pm.sendRequest({url: fixtureBase + '/admin', method: 'POST', header: {'X-Local-Suite': fixture.nonce}}, (error, response) => {
  if (error || response.code !== 200) throw new Error('本地联调凭据加载失败');
  state.admin = response.json();
  next(0);
});
